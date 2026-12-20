package com.vaultx.app.data.repository

import com.vaultx.app.core.security.AuthenticationFailedException
import com.vaultx.app.core.security.AutoBackupKeyBundle
import com.vaultx.app.core.security.BiometricKeyManager
import com.vaultx.app.core.security.KdfParams
import com.vaultx.app.core.security.VaultCrypto
import com.vaultx.app.core.security.VaultFormatException
import com.vaultx.app.core.security.VaultMetadata
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.data.local.SetupStatus
import com.vaultx.app.data.local.VaultFiles
import com.vaultx.app.data.local.VaultPayloadCodec
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.CustomCategory
import com.vaultx.app.domain.model.LoginEntry
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.SecureNote
import com.vaultx.app.domain.model.VaultPayload
import com.vaultx.app.domain.model.VaultState
import com.vaultx.app.domain.usecase.BackupMerge
import com.vaultx.app.domain.usecase.ConflictResolution
import com.vaultx.app.domain.usecase.TrashPolicy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID
import javax.crypto.Cipher

enum class CreateStage { VALIDATING, DERIVING, WRITING, VERIFYING }
enum class CreateFailure { STORAGE, CRYPTO, VERIFY, OTHER }

sealed interface CreateResult {
    data object Success : CreateResult
    data object AlreadyExists : CreateResult
    data object Busy : CreateResult
    data object Timeout : CreateResult
    data class Failure(val reason: CreateFailure) : CreateResult
}

enum class UnlockResult { SUCCESS, WRONG_PASSWORD, CORRUPT, UNSUPPORTED, STORAGE_ERROR, BUSY }

enum class ChangePasswordResult { SUCCESS, WRONG_CURRENT, LOCKED, STORAGE_ERROR, CRYPTO_ERROR, BUSY }

/**
 * The single audited boundary for vault secrets (spec 11.1). Owns the in-memory session; the DEK
 * and decrypted payload exist only between unlock and lock and are never persisted.
 * All crypto/disk work runs on [io]; creation, unlock, and writes are guarded by mutexes.
 */
class VaultService(
    private val files: VaultFiles,
    private val crypto: VaultCrypto,
    private val backupCodec: BackupCodec,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
    private val kdfParams: KdfParams = KdfParams.DEFAULT,
    private val createTimeoutMillis: Long = 90_000,
) {
    private class Session(val metadata: VaultMetadata, val dek: ByteArray)

    private val _state = MutableStateFlow<VaultState>(VaultState.Locked)
    val state: StateFlow<VaultState> = _state

    @Volatile private var session: Session? = null
    private val createGuard = Mutex()
    private val unlockGuard = Mutex()
    private val writeGuard = Mutex()

    // ---------------- create & restore-as-new ----------------
    suspend fun createVault(profile: Profile, password: CharArray, onStage: (CreateStage) -> Unit = {}): CreateResult =
        createVaultWithPayload(VaultPayload(profile = profile), password, allowReplaceExisting = false, onStage = onStage)

    suspend fun restoreAsNewVault(
        restoredPayload: VaultPayload,
        profileOverride: Profile?,
        newMasterPassword: CharArray,
        allowReplaceExisting: Boolean = false,
        onStage: (CreateStage) -> Unit = {},
    ): CreateResult {
        val effectiveProfile = profileOverride ?: restoredPayload.profile ?: Profile("Digital", "Safe")
        val cleanPayload = restoredPayload.copy(
            schemaVersion = VaultPayload.CURRENT_SCHEMA,
            profile = effectiveProfile,
        )
        return createVaultWithPayload(cleanPayload, newMasterPassword, allowReplaceExisting, onStage)
    }

    private suspend fun createVaultWithPayload(
        initialPayload: VaultPayload,
        password: CharArray,
        allowReplaceExisting: Boolean,
        onStage: (CreateStage) -> Unit,
    ): CreateResult {
        if (!createGuard.tryLock()) return CreateResult.Busy
        val pw = password.copyOf()
        return try {
            withTimeout(createTimeoutMillis) {
                withContext(io) { doCreate(initialPayload, pw, allowReplaceExisting, onStage) }
            }
        } catch (e: TimeoutCancellationException) {
            CreateResult.Timeout
        } catch (e: IOException) {
            CreateResult.Failure(CreateFailure.STORAGE)
        } catch (e: GeneralSecurityException) {
            CreateResult.Failure(CreateFailure.CRYPTO)
        } catch (e: OutOfMemoryError) {
            CreateResult.Failure(CreateFailure.OTHER)
        } finally {
            pw.fill('\u0000')
            createGuard.unlock()
        }
    }

    private suspend fun doCreate(
        initialPayload: VaultPayload,
        pw: CharArray,
        allowReplaceExisting: Boolean,
        onStage: (CreateStage) -> Unit,
    ): CreateResult {
        onStage(CreateStage.VALIDATING)
        val existedBefore = files.status() == SetupStatus.EXISTS
        if (existedBefore && !allowReplaceExisting) return CreateResult.AlreadyExists
        if (!existedBefore) files.cleanupIncomplete()

        onStage(CreateStage.DERIVING)
        val created = crypto.create(pw, kdfParams, clock())
        var published = false
        try {
            currentCoroutineContext().ensureActive()
            val blob = crypto.encryptPayload(created.dek, created.metadata.vaultId, VaultPayloadCodec.encode(initialPayload))
            onStage(CreateStage.WRITING)
            // Keep previous vault bytes in memory only if replacing so a write/verify error can roll back
            val previousMeta = if (existedBefore) runCatching { files.readMetadata() }.getOrNull() else null
            val previousData = if (existedBefore) runCatching { files.readData() }.getOrNull() else null

            try {
                files.writeData(blob)
                files.writeMetadata(created.metadata.toBytes())
                onStage(CreateStage.VERIFYING)
                val md = VaultMetadata.parse(files.readMetadata())
                val back = VaultPayloadCodec.decode(crypto.decryptPayload(created.dek, md.vaultId, files.readData()))
                if (!md.toBytes().contentEquals(created.metadata.toBytes()) || back != initialPayload) {
                    if (existedBefore && previousData != null && previousMeta != null) {
                        files.writeData(previousData)
                        files.writeMetadata(previousMeta)
                    } else {
                        files.deleteAll()
                    }
                    return CreateResult.Failure(CreateFailure.VERIFY)
                }
                session?.dek?.fill(0)
                session = Session(md, created.dek)
                _state.value = VaultState.Unlocked(initialPayload)
                published = true
                return CreateResult.Success
            } catch (t: Throwable) {
                if (existedBefore && previousData != null && previousMeta != null) {
                    runCatching { files.writeData(previousData); files.writeMetadata(previousMeta) }
                } else if (!existedBefore) {
                    files.deleteAll()
                }
                throw t
            }
        } finally {
            if (!published) created.dek.fill(0)
        }
    }

    // ---------------- unlock / lock / biometric ----------------
    suspend fun unlock(password: CharArray): UnlockResult {
        if (!unlockGuard.tryLock()) return UnlockResult.BUSY
        val pw = password.copyOf()
        return try {
            withContext(io) { doUnlock(pw) }
        } catch (e: OutOfMemoryError) {
            UnlockResult.STORAGE_ERROR
        } finally {
            pw.fill('\u0000')
            unlockGuard.unlock()
        }
    }

    private fun doUnlock(pw: CharArray): UnlockResult {
        val md = try {
            VaultMetadata.parse(files.readMetadata())
        } catch (e: IOException) {
            return UnlockResult.STORAGE_ERROR
        } catch (e: VaultFormatException) {
            return if (e.kind == VaultFormatException.Kind.UNSUPPORTED) UnlockResult.UNSUPPORTED else UnlockResult.CORRUPT
        }
        val dek = try {
            crypto.unwrap(pw, md)
        } catch (e: AuthenticationFailedException) {
            return UnlockResult.WRONG_PASSWORD
        }
        return finishUnlockWithDek(md, dek)
    }

    suspend fun unlockWithBiometric(cipher: Cipher, biometricKeyManager: BiometricKeyManager): UnlockResult {
        if (!unlockGuard.tryLock()) return UnlockResult.BUSY
        return try {
            withContext(io) {
                val md = try {
                    VaultMetadata.parse(files.readMetadata())
                } catch (e: IOException) {
                    return@withContext UnlockResult.STORAGE_ERROR
                } catch (e: VaultFormatException) {
                    return@withContext if (e.kind == VaultFormatException.Kind.UNSUPPORTED) UnlockResult.UNSUPPORTED else UnlockResult.CORRUPT
                }
                val dek = biometricKeyManager.unwrapDek(cipher) ?: return@withContext UnlockResult.WRONG_PASSWORD
                finishUnlockWithDek(md, dek)
            }
        } catch (e: OutOfMemoryError) {
            UnlockResult.STORAGE_ERROR
        } finally {
            unlockGuard.unlock()
        }
    }

    private fun finishUnlockWithDek(md: VaultMetadata, dek: ByteArray): UnlockResult {
        return try {
            val rawPayload = VaultPayloadCodec.decode(crypto.decryptPayload(dek, md.vaultId, files.readData()))
            val cleaned = TrashPolicy.purgeExpired(rawPayload, clock())
            if (cleaned != rawPayload) {
                runCatching {
                    val updatedBlob = crypto.encryptPayload(dek, md.vaultId, VaultPayloadCodec.encode(cleaned))
                    files.writeData(updatedBlob)
                }
            }
            session?.dek?.fill(0)
            session = Session(md, dek)
            _state.value = VaultState.Unlocked(cleaned)
            refreshStagedBackupLocked(cleaned)
            UnlockResult.SUCCESS
        } catch (e: IOException) {
            dek.fill(0); UnlockResult.STORAGE_ERROR
        } catch (e: AuthenticationFailedException) {
            dek.fill(0); UnlockResult.CORRUPT
        } catch (e: VaultFormatException) {
            dek.fill(0)
            if (e.kind == VaultFormatException.Kind.UNSUPPORTED) UnlockResult.UNSUPPORTED else UnlockResult.CORRUPT
        } catch (e: JSONException) {
            dek.fill(0); UnlockResult.CORRUPT
        }
    }

    suspend fun enrollBiometric(cipher: Cipher, biometricKeyManager: BiometricKeyManager): Boolean = writeGuard.withLock {
        val s = session ?: return@withLock false
        withContext(io) {
            synchronized(s) {
                if (session !== s) false else biometricKeyManager.saveWrappedDek(cipher, s.dek)
            }
        }
    }

    /** Drops all decrypted state. Safe to call from any thread, including onStop. */
    fun lock() {
        val s = session
        session = null
        _state.value = VaultState.Locked
        if (s != null) synchronized(s) { s.dek.fill(0) }
    }

    // ---------------- Master Password change & wipe ----------------
    suspend fun changeMasterPassword(currentPassword: CharArray, newPassword: CharArray): ChangePasswordResult {
        if (!writeGuard.tryLock()) return ChangePasswordResult.BUSY
        val cur = currentPassword.copyOf()
        val next = newPassword.copyOf()
        return try {
            val s = session ?: return ChangePasswordResult.LOCKED
            withContext(io) {
                val mdOnDisk = try {
                    VaultMetadata.parse(files.readMetadata())
                } catch (_: Exception) {
                    return@withContext ChangePasswordResult.STORAGE_ERROR
                }
                val verifiedDek = try {
                    crypto.unwrap(cur, mdOnDisk)
                } catch (_: AuthenticationFailedException) {
                    return@withContext ChangePasswordResult.WRONG_CURRENT
                }
                try {
                    val newMeta = crypto.rewrap(next, verifiedDek, mdOnDisk)
                    // Verify the newly wrapped metadata unwraps with newPassword BEFORE committing to disk
                    val roundTripDek = crypto.unwrap(next, newMeta)
                    try {
                        if (!roundTripDek.contentEquals(verifiedDek)) return@withContext ChangePasswordResult.CRYPTO_ERROR
                    } finally {
                        roundTripDek.fill(0)
                    }
                    files.writeMetadata(newMeta.toBytes())
                    synchronized(s) {
                        if (session === s) {
                            session = Session(newMeta, s.dek)
                        }
                    }
                    ChangePasswordResult.SUCCESS
                } catch (_: IOException) {
                    ChangePasswordResult.STORAGE_ERROR
                } catch (_: GeneralSecurityException) {
                    ChangePasswordResult.CRYPTO_ERROR
                } finally {
                    verifiedDek.fill(0)
                }
            }
        } finally {
            cur.fill('\u0000')
            next.fill('\u0000')
            writeGuard.unlock()
        }
    }

    suspend fun wipeLocalVault(currentPassword: CharArray, biometricKeyManager: BiometricKeyManager? = null): Boolean {
        if (!writeGuard.tryLock()) return false
        val pw = currentPassword.copyOf()
        return try {
            val verified = withContext(io) {
                val md = runCatching { VaultMetadata.parse(files.readMetadata()) }.getOrNull() ?: return@withContext false
                val dek = runCatching { crypto.unwrap(pw, md) }.getOrNull() ?: return@withContext false
                dek.fill(0)
                true
            }
            if (!verified) return false
            lock()
            withContext(io) {
                biometricKeyManager?.clearEnrollment()
                files.deleteAll()
            }
            true
        } finally {
            pw.fill('\u0000')
            writeGuard.unlock()
        }
    }

    // ---------------- entries & trash ----------------
    suspend fun saveEntry(entry: LoginEntry): Boolean = mutate { p ->
        val exists = p.entries.any { it.id == entry.id }
        p.copy(entries = if (exists) p.entries.map { if (it.id == entry.id) entry else it } else p.entries + entry)
    }

    suspend fun markEntryUsed(id: String): Boolean {
        val now = clock()
        return mutate { p ->
            p.copy(entries = p.entries.map { if (it.id == id) it.copy(lastUsedAt = now) else it })
        }
    }

    /** Permanent delete (kept for direct deletion & tests). */
    suspend fun deleteEntry(id: String): Boolean = mutate { p -> p.copy(entries = p.entries.filterNot { it.id == id }) }

    suspend fun moveEntryToTrash(id: String): Boolean {
        val now = clock()
        return mutate { p ->
            p.copy(entries = p.entries.map { if (it.id == id) it.copy(deletedAt = now) else it })
        }
    }

    suspend fun restoreEntryFromTrash(id: String): Boolean = mutate { p ->
        val builtIn = Categories.builtIn.toSet()
        val custom = p.customCategories.map { it.id }.toSet()
        p.copy(
            entries = p.entries.map {
                if (it.id == id) {
                    val cat = TrashPolicy.resolveRestoreCategory(it.categoryId, custom, builtIn, Categories.OTHER)
                    it.copy(deletedAt = null, categoryId = cat)
                } else it
            },
        )
    }

    suspend fun emptyTrash(): Boolean = mutate { p ->
        p.copy(
            entries = p.entries.filter { it.deletedAt == null },
            notes = p.notes.filter { it.deletedAt == null },
        )
    }

    suspend fun setFavorite(id: String, favorite: Boolean): Boolean = mutate { p ->
        p.copy(entries = p.entries.map { if (it.id == id) it.copy(isFavorite = favorite) else it })
    }

    // ---------------- custom categories ----------------
    suspend fun saveCustomCategory(category: CustomCategory): Boolean = mutate { p ->
        val exists = p.customCategories.any { it.id == category.id }
        val next = if (exists) p.customCategories.map { if (it.id == category.id) category else it }
        else p.customCategories + category.copy(sortOrder = p.customCategories.size)
        p.copy(customCategories = next)
    }

    suspend fun reorderCustomCategories(orderedIds: List<String>): Boolean = mutate { p ->
        val byId = p.customCategories.associateBy { it.id }
        val reordered = orderedIds.mapIndexedNotNull { idx, id -> byId[id]?.copy(sortOrder = idx) }
        val remaining = p.customCategories.filterNot { it.id in orderedIds }
        p.copy(customCategories = reordered + remaining)
    }

    suspend fun deleteCustomCategory(id: String, reassignToCategoryId: String = Categories.OTHER): Boolean = mutate { p ->
        val target = if (reassignToCategoryId == id) Categories.OTHER else reassignToCategoryId
        p.copy(
            customCategories = p.customCategories.filterNot { it.id == id },
            entries = p.entries.map { if (it.categoryId == id) it.copy(categoryId = target) else it },
            notes = p.notes.map { if (it.categoryId == id) it.copy(categoryId = target) else it },
        )
    }

    // ---------------- secure notes ----------------
    suspend fun saveNote(note: SecureNote): Boolean = mutate { p ->
        val exists = p.notes.any { it.id == note.id }
        p.copy(notes = if (exists) p.notes.map { if (it.id == note.id) note else it } else p.notes + note)
    }

    suspend fun setNoteFavorite(id: String, favorite: Boolean): Boolean = mutate { p ->
        p.copy(notes = p.notes.map { if (it.id == id) it.copy(isFavorite = favorite) else it })
    }

    suspend fun moveNoteToTrash(id: String): Boolean {
        val now = clock()
        return mutate { p ->
            p.copy(notes = p.notes.map { if (it.id == id) it.copy(deletedAt = now) else it })
        }
    }

    suspend fun restoreNoteFromTrash(id: String): Boolean = mutate { p ->
        val builtIn = Categories.builtIn.toSet()
        val custom = p.customCategories.map { it.id }.toSet()
        p.copy(
            notes = p.notes.map {
                if (it.id == id) {
                    val cat = TrashPolicy.resolveRestoreCategory(it.categoryId, custom, builtIn, Categories.OTHER)
                    it.copy(deletedAt = null, categoryId = cat)
                } else it
            },
        )
    }

    suspend fun permanentlyDeleteNote(id: String): Boolean = mutate { p ->
        p.copy(notes = p.notes.filterNot { it.id == id })
    }

    /** Encrypt + atomically persist FIRST; in-memory state only changes after the write succeeded. */
    private suspend fun mutate(transform: (VaultPayload) -> VaultPayload): Boolean =
        mutateWith { p -> transform(p) to true } == true

    private suspend fun <T> mutateWith(transform: (VaultPayload) -> Pair<VaultPayload, T>): T? = writeGuard.withLock {
        val s = session ?: return@withLock null
        val current = (_state.value as? VaultState.Unlocked)?.payload ?: return@withLock null
        val (next, result) = transform(current)
        try {
            withContext(io) {
                val blob = synchronized(s) {
                    if (session !== s) null
                    else crypto.encryptPayload(s.dek, s.metadata.vaultId, VaultPayloadCodec.encode(next))
                } ?: throw IOException("locked")
                files.writeData(blob)
                refreshStagedBackupLocked(next)
            }
        } catch (e: IOException) {
            return@withLock null
        } catch (e: GeneralSecurityException) {
            return@withLock null
        }
        if (session === s) _state.value = VaultState.Unlocked(next)
        result
    }

    // ---------------- backup & restore ----------------
    sealed interface BackupReadResult {
        data class Success(val payload: VaultPayload, val formatVersion: Int) : BackupReadResult
        data object WrongPasswordOrDamaged : BackupReadResult
        data object Invalid : BackupReadResult
        data object Unsupported : BackupReadResult
    }
    data class MergeResult(val added: Int, val skipped: Int)

    /** Encrypts the current decrypted vault under a user-chosen Backup Password. Null while locked. */
    suspend fun createBackup(backupPassword: CharArray): ByteArray? {
        val payload = (_state.value as? VaultState.Unlocked)?.payload ?: return null
        val pw = backupPassword.copyOf()
        return try {
            withContext(io) { backupCodec.encode(payload, pw) }
        } finally {
            pw.fill('\u0000')
        }
    }

    /** Fully validates and authenticates the file; nothing is imported until explicitly applied. */
    suspend fun readBackup(bytes: ByteArray, backupPassword: CharArray): BackupReadResult {
        val pw = backupPassword.copyOf()
        return try {
            withContext(io) {
                val header = backupCodec.parseHeader(bytes)
                val payload = backupCodec.decode(bytes, pw)
                if (VaultPayloadCodec.validateForRestore(payload).isNotEmpty()) {
                    return@withContext BackupReadResult.Invalid
                }
                BackupReadResult.Success(payload, header.version)
            }
        } catch (e: AuthenticationFailedException) {
            BackupReadResult.WrongPasswordOrDamaged
        } catch (e: VaultFormatException) {
            if (e.kind == VaultFormatException.Kind.UNSUPPORTED) BackupReadResult.Unsupported else BackupReadResult.Invalid
        } catch (e: OutOfMemoryError) {
            BackupReadResult.Invalid
        } finally {
            pw.fill('\u0000')
        }
    }

    /** Preview without committing. */
    fun planMerge(incoming: List<LoginEntry>) =
        BackupMerge.plan((_state.value as? VaultState.Unlocked)?.payload?.entries.orEmpty(), incoming)

    /** Adds only new entries, atomically; null when locked or the write failed (vault unchanged). */
    suspend fun mergeEntries(incoming: List<LoginEntry>): MergeResult? = mutateWith { p ->
        val plan = BackupMerge.plan(p.entries, incoming)
        p.copy(entries = p.entries + plan.toAdd) to MergeResult(plan.toAdd.size, plan.skipped)
    }

    suspend fun mergeBackup(
        incoming: VaultPayload,
        conflictResolutions: Map<String, ConflictResolution> = emptyMap(),
    ): MergeResult? = mutateWith { p ->
        val plan = BackupMerge.plan(p.entries, incoming.entries)
        var nextEntries = p.entries.toMutableList()
        nextEntries.addAll(plan.toAdd)
        var added = plan.toAdd.size
        var skipped = plan.skipped

        for (conflict in plan.conflicts) {
            when (conflictResolutions[conflict.incoming.id] ?: ConflictResolution.KEEP_EXISTING) {
                ConflictResolution.KEEP_EXISTING -> Unit
                ConflictResolution.KEEP_BOTH -> {
                    nextEntries.add(conflict.incoming.copy(id = UUID.randomUUID().toString()))
                    added++
                    skipped = maxOf(0, skipped - 1)
                }
                ConflictResolution.REPLACE_WITH_INCOMING -> {
                    nextEntries = nextEntries.map {
                        if (it.id == conflict.existing.id) conflict.incoming.copy(id = it.id) else it
                    }.toMutableList()
                    added++
                    skipped = maxOf(0, skipped - 1)
                }
            }
        }

        val existingCatIds = p.customCategories.mapTo(HashSet()) { it.id }
        val newCats = incoming.customCategories.filter { it.id !in existingCatIds }
        val existingNoteIds = p.notes.mapTo(HashSet()) { it.id }
        val newNotes = incoming.notes.filter { it.id !in existingNoteIds }

        p.copy(
            entries = nextEntries,
            customCategories = p.customCategories + newCats,
            notes = p.notes + newNotes,
        ) to MergeResult(added, skipped)
    }

    suspend fun replaceVaultFromBackup(incoming: VaultPayload): Boolean = mutate { current ->
        incoming.copy(
            schemaVersion = VaultPayload.CURRENT_SCHEMA,
            profile = incoming.profile ?: current.profile,
        )
    }

    // ---------------- automatic weekly backup sealing ----------------
    suspend fun enableAutoBackupKey(backupPassword: CharArray): Boolean {
        val pw = backupPassword.copyOf()
        return try {
            withContext(io) {
                val bundle = AutoBackupKeyBundle.generate(pw, backupCodec.kdf)
                files.writeAutoBackupKey(bundle.toBytes())
                val current = (_state.value as? VaultState.Unlocked)?.payload
                if (current != null) {
                    val sealed = backupCodec.encodeSealed(current, bundle)
                    files.writeStagedWeeklyBackup(sealed)
                }
                true
            }
        } catch (_: Exception) {
            false
        } finally {
            pw.fill('\u0000')
        }
    }

    suspend fun disableAutoBackupKey() {
        withContext(io) {
            files.deleteAutoBackupKey()
            files.deleteStagedWeeklyBackup()
        }
    }

    suspend fun refreshStagedWeeklyBackup(): Long? {
        val payload = (_state.value as? VaultState.Unlocked)?.payload ?: return null
        return withContext(io) { refreshStagedBackupLocked(payload) }
    }

    suspend fun readStagedWeeklyBackup(): ByteArray? = withContext(io) {
        if (!files.hasStagedWeeklyBackup()) return@withContext null
        runCatching { files.readStagedWeeklyBackup() }.getOrNull()
    }

    fun hasAutoBackupKey(): Boolean = files.hasAutoBackupKey()

    private fun refreshStagedBackupLocked(payload: VaultPayload): Long? {
        if (!files.hasAutoBackupKey()) return null
        return runCatching {
            val bundle = AutoBackupKeyBundle.parse(files.readAutoBackupKey())
            val sealed = backupCodec.encodeSealed(payload, bundle)
            files.writeStagedWeeklyBackup(sealed)
            clock()
        }.getOrNull()
    }
}
