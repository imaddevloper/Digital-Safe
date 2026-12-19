package com.vaultx.app.core.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BiometricEligibility {
    ELIGIBLE,
    NONE_ENROLLED,
    WEAK_OR_UNSUPPORTED,
    UNAVAILABLE,
}

enum class BiometricPromptError {
    CANCELED,
    LOCKOUT,
    LOCKOUT_PERMANENT,
    NO_BIOMETRICS,
    UNAVAILABLE,
    OTHER,
}

sealed interface BiometricCryptoResult {
    data class Success(val cipher: Cipher) : BiometricCryptoResult
    data object Invalidated : BiometricCryptoResult
    data object Unavailable : BiometricCryptoResult
}

/**
 * Strong-biometric Keystore key wrapping for the vault DEK.
 *
 * Security invariants:
 * - Only [BiometricManager.Authenticators.BIOMETRIC_STRONG] is permitted for vault key access.
 * - Weak face unlock or device-credential fallback is never accepted for Keystore key release.
 * - Enrollment changes invalidate the Keystore key; the user must unlock with Master Password and re-enroll.
 * - Master Password remains the primary fallback at all times.
 */
class BiometricKeyManager(private val vaultDir: File) {

    private val blobFile = File(vaultDir, "biometric.vxbk")

    fun checkEligibility(context: Context): BiometricEligibility {
        val bm = BiometricManager.from(context)
        return when (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricEligibility.ELIGIBLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricEligibility.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED,
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricEligibility.WEAK_OR_UNSUPPORTED
            else -> BiometricEligibility.UNAVAILABLE
        }
    }

    /**
     * Informational check only: detects when the device has weak/convenience biometrics (e.g., 2D face)
     * without strong hardware, so settings can explain why biometric unlock is unavailable.
     * Never used to authorize authentication or key release.
     */
    fun hasWeakBiometricOnly(context: Context): Boolean {
        if (checkEligibility(context) == BiometricEligibility.ELIGIBLE) return false
        val bm = BiometricManager.from(context)
        return bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isEnrolled(): Boolean = blobFile.exists() && hasKeystoreKey()

    fun prepareEncryptCipher(): Cipher? = try {
        val key = generateKey()
        Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }
    } catch (_: Exception) {
        null
    }

    fun prepareDecryptCipher(): BiometricCryptoResult {
        if (!blobFile.exists()) return BiometricCryptoResult.Unavailable
        val parsed = readBlob() ?: return BiometricCryptoResult.Invalidated
        val key = getKeystoreKey() ?: return BiometricCryptoResult.Invalidated
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(AesGcm.TAG_LEN * 8, parsed.iv))
            BiometricCryptoResult.Success(cipher)
        } catch (_: KeyPermanentlyInvalidatedException) {
            clearEnrollment()
            BiometricCryptoResult.Invalidated
        } catch (_: Exception) {
            BiometricCryptoResult.Unavailable
        }
    }

    fun saveWrappedDek(cipher: Cipher, dek: ByteArray): Boolean {
        return try {
            val iv = cipher.iv
            val ct = cipher.doFinal(dek)
            if (iv == null || iv.size != AesGcm.NONCE_LEN) return false
            val bos = ByteArrayOutputStream()
            DataOutputStream(bos).use {
                it.write(MAGIC)
                it.writeByte(VERSION)
                it.writeByte(iv.size)
                it.write(iv)
                it.writeShort(ct.size)
                it.write(ct)
            }
            if (!vaultDir.exists() && !vaultDir.mkdirs()) return false
            val tmp = File(vaultDir, "biometric.vxbk.tmp")
            FileOutputStream(tmp).use { it.write(bos.toByteArray()); it.flush(); it.fd.sync() }
            tmp.renameTo(blobFile)
        } catch (_: Exception) {
            false
        }
    }

    fun unwrapDek(cipher: Cipher): ByteArray? {
        val parsed = readBlob() ?: return null
        return try {
            val dek = cipher.doFinal(parsed.ciphertext)
            if (dek.size == AesGcm.KEY_LEN) dek else {
                dek.fill(0)
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun clearEnrollment() {
        blobFile.delete()
        File(vaultDir, "biometric.vxbk.tmp").delete()
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) ks.deleteEntry(KEY_ALIAS)
        }
    }

    fun showPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButton: String,
        cipher: Cipher,
        onSuccess: (Cipher) -> Unit,
        onError: (BiometricPromptError) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val authed = result.cryptoObject?.cipher
                    if (authed != null) onSuccess(authed) else onError(BiometricPromptError.OTHER)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val mapped = when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> BiometricPromptError.CANCELED
                        BiometricPrompt.ERROR_LOCKOUT -> BiometricPromptError.LOCKOUT
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> BiometricPromptError.LOCKOUT_PERMANENT
                        BiometricPrompt.ERROR_NO_BIOMETRICS -> BiometricPromptError.NO_BIOMETRICS
                        BiometricPrompt.ERROR_HW_UNAVAILABLE,
                        BiometricPrompt.ERROR_HW_NOT_PRESENT -> BiometricPromptError.UNAVAILABLE
                        else -> BiometricPromptError.OTHER
                    }
                    onError(mapped)
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButton)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }

    private fun hasKeystoreKey(): Boolean = getKeystoreKey() != null

    private fun getKeystoreKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        ks.getKey(KEY_ALIAS, null) as? SecretKey
    }.getOrNull()

    private fun generateKey(): SecretKey {
        clearKeystoreOnly()
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= 30) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        kg.init(builder.build())
        return kg.generateKey()
    }

    private fun clearKeystoreOnly() {
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) ks.deleteEntry(KEY_ALIAS)
        }
    }

    private class ParsedBlob(val iv: ByteArray, val ciphertext: ByteArray)

    private fun readBlob(): ParsedBlob? = runCatching {
        val bytes = blobFile.readBytes()
        if (bytes.size > 512) return null
        val input = DataInputStream(ByteArrayInputStream(bytes))
        val magic = ByteArray(MAGIC.size).also { input.readFully(it) }
        if (!magic.contentEquals(MAGIC)) return null
        if (input.readUnsignedByte() != VERSION) return null
        val ivLen = input.readUnsignedByte()
        if (ivLen != AesGcm.NONCE_LEN) return null
        val iv = ByteArray(ivLen).also { input.readFully(it) }
        val ctLen = input.readUnsignedShort()
        if (ctLen !in (AesGcm.KEY_LEN + AesGcm.TAG_LEN)..256) return null
        val ct = ByteArray(ctLen).also { input.readFully(it) }
        if (input.available() != 0) return null
        ParsedBlob(iv, ct)
    }.getOrNull()

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "vaultx_biometric_dek_wrap_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val VERSION = 1
        val MAGIC = "VXBM".toByteArray(Charsets.US_ASCII)
    }
}
