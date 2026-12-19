package com.vaultx.app.data.local

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

enum class SetupStatus { NONE, EXISTS, INCOMPLETE }

/**
 * Vault storage files inside `filesDir/vault/`:
 * - `metadata.vxm`: KDF params + salt + wrapped DEK
 * - `data.vxv`: encrypted vault payload
 * - `auto_backup_key.vxk`: public EC key + Argon2id-wrapped EC private key for sealed weekly snapshots
 * - `staged_weekly.vxb`: sealed v2 portable backup snapshot (decryptable only with Backup Password)
 *
 * Creation order is data first, metadata LAST, so "metadata exists" == "vault is complete".
 * Every write is temp file + fsync + atomic rename; the old valid copy survives any crash.
 */
class VaultFiles(private val dir: File) {
    private val metadata = File(dir, "metadata.vxm")
    private val data = File(dir, "data.vxv")
    private val autoBackupKey = File(dir, "auto_backup_key.vxk")
    private val stagedWeekly = File(dir, "staged_weekly.vxb")

    fun directory(): File = dir

    fun status(): SetupStatus = when {
        metadata.exists() -> SetupStatus.EXISTS
        data.exists() || File(dir, "data.vxv.tmp").exists() -> SetupStatus.INCOMPLETE
        else -> SetupStatus.NONE
    }

    @Throws(IOException::class) fun readMetadata(): ByteArray = metadata.readBytes()
    @Throws(IOException::class) fun readData(): ByteArray = data.readBytes()
    @Throws(IOException::class) fun writeMetadata(bytes: ByteArray) = writeAtomic(metadata, bytes)
    @Throws(IOException::class) fun writeData(bytes: ByteArray) = writeAtomic(data, bytes)

    fun hasAutoBackupKey(): Boolean = autoBackupKey.exists()
    @Throws(IOException::class) fun readAutoBackupKey(): ByteArray = autoBackupKey.readBytes()
    @Throws(IOException::class) fun writeAutoBackupKey(bytes: ByteArray) = writeAtomic(autoBackupKey, bytes)
    fun deleteAutoBackupKey() {
        autoBackupKey.delete()
        File(dir, "auto_backup_key.vxk.tmp").delete()
    }

    fun hasStagedWeeklyBackup(): Boolean = stagedWeekly.exists()
    fun stagedWeeklyModifiedAt(): Long? = if (stagedWeekly.exists()) stagedWeekly.lastModified() else null
    @Throws(IOException::class) fun readStagedWeeklyBackup(): ByteArray = stagedWeekly.readBytes()
    @Throws(IOException::class) fun writeStagedWeeklyBackup(bytes: ByteArray) = writeAtomic(stagedWeekly, bytes)
    fun deleteStagedWeeklyBackup() {
        stagedWeekly.delete()
        File(dir, "staged_weekly.vxb.tmp").delete()
    }

    /** Only removes leftovers of an interrupted setup: never touches a vault that has metadata. */
    fun cleanupIncomplete() { if (!metadata.exists()) deleteAll() }

    fun deleteAll() {
        listOf(
            metadata,
            data,
            autoBackupKey,
            stagedWeekly,
            File(dir, "metadata.vxm.tmp"),
            File(dir, "data.vxv.tmp"),
            File(dir, "auto_backup_key.vxk.tmp"),
            File(dir, "staged_weekly.vxb.tmp"),
            File(dir, "biometric.vxbk"),
            File(dir, "biometric.vxbk.tmp"),
        ).forEach { it.delete() }
    }

    private fun writeAtomic(target: File, bytes: ByteArray) {
        if (!dir.exists() && !dir.mkdirs()) throw IOException("cannot create storage directory")
        val tmp = File(dir, target.name + ".tmp")
        FileOutputStream(tmp).use { it.write(bytes); it.flush(); it.fd.sync() }
        if (target.exists() && !tmp.renameTo(target)) {
            // On some filesystems renameTo fails if target exists; write backup copy before replacing
            val bak = File(dir, target.name + ".bak")
            bak.delete()
            if (!target.renameTo(bak)) throw IOException("atomic replace failed")
            if (!tmp.renameTo(target)) {
                bak.renameTo(target)
                throw IOException("atomic replace failed")
            }
            bak.delete()
        } else if (!target.exists() && !tmp.renameTo(target)) {
            throw IOException("atomic replace failed")
        }
    }
}
