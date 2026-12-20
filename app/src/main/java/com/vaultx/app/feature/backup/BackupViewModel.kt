package com.vaultx.app.feature.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vaultx.app.core.backup.SafBackupStorage
import com.vaultx.app.core.backup.SafWriteOutcome
import com.vaultx.app.core.backup.WeeklyBackupScheduler
import com.vaultx.app.core.storage.AppPreferencesRepository
import com.vaultx.app.core.storage.BackupHistoryItem
import com.vaultx.app.core.storage.BackupRunStatus
import com.vaultx.app.data.local.BackupCodec
import com.vaultx.app.data.repository.VaultService
import com.vaultx.app.domain.model.VaultPayload
import com.vaultx.app.domain.usecase.ConflictResolution
import com.vaultx.app.domain.usecase.MergeConflict
import com.vaultx.app.domain.usecase.PasswordIssue
import com.vaultx.app.domain.usecase.PasswordPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class BackupError {
    GENERIC,
    WRITE,
    PERMISSION_REVOKED,
    WRONG_PASSWORD,
    INVALID,
    UNSUPPORTED,
    SAVE,
}

enum class RestoreMode { MERGE, REPLACE }

sealed interface BackupUi {
    data object Idle : BackupUi
    data object Working : BackupUi
    data class ReadyToSaveFallback(val fileName: String) : BackupUi
    data class Saved(val fileName: String, val sizeBytes: Long) : BackupUi
    data class Preview(
        val totalEntries: Int,
        val newEntries: Int,
        val skippedEntries: Int,
        val conflicts: List<MergeConflict>,
        val notesCount: Int,
        val categoriesCount: Int,
        val formatVersion: Int = BackupCodec.VERSION_1,
    ) : BackupUi
    data class Merged(val added: Int, val skipped: Int) : BackupUi
    data object Replaced : BackupUi
    data object WeeklyEnabled : BackupUi
    data class Failed(val error: BackupError) : BackupUi
}

/**
 * Coordinates manual SAF folder backups, weekly automatic backup scheduling,
 * and previewed/transactional restore (merge with conflict resolution or replace) (spec 13-16, 43-44).
 */
class BackupViewModel(
    private val service: VaultService,
    private val preferences: AppPreferencesRepository,
) : ViewModel() {

    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var showPasswordError by mutableStateOf<PasswordIssue?>(null)
    var showMismatch by mutableStateOf(false)

    var weeklyPassword by mutableStateOf("")
    var weeklyConfirm by mutableStateOf("")
    var weeklyPasswordIssue by mutableStateOf<PasswordIssue?>(null)
    var weeklyMismatch by mutableStateOf(false)
    var showWeeklySetupDialog by mutableStateOf(false)

    var restorePassword by mutableStateOf("")
    var restoreFileLoaded by mutableStateOf(false)
    var restoreMode by mutableStateOf(RestoreMode.MERGE)
    var createSafetyBackupFirst by mutableStateOf(true)
    var showReplaceConfirmDialog by mutableStateOf(false)
    val conflictResolutions = mutableStateMapOf<String, ConflictResolution>()

    private val _ui = MutableStateFlow<BackupUi>(BackupUi.Idle)
    val ui: StateFlow<BackupUi> = _ui

    private var pendingBytes: ByteArray? = null
    private var pendingSafetyBytes: ByteArray? = null
    private var restoreBytes: ByteArray? = null
    private var pendingPayload: VaultPayload? = null

    fun onFolderSelected(context: Context, treeUri: Uri?) {
        if (treeUri == null) return
        val ok = SafBackupStorage.takePersistablePermission(context, treeUri)
        if (!ok) {
            _ui.value = BackupUi.Failed(BackupError.PERMISSION_REVOKED)
            return
        }
        val name = SafBackupStorage.folderDisplayName(context, treeUri)
        viewModelScope.launch {
            preferences.setBackupDestination(treeUri.toString(), name)
        }
    }

    fun createManualBackup(context: Context) {
        if (_ui.value is BackupUi.Working) return
        showPasswordError = PasswordPolicy.validate(password)
        if (showPasswordError != null) return
        showMismatch = !PasswordPolicy.matches(password, confirm)
        if (showMismatch) return

        _ui.value = BackupUi.Working
        val chars = password.toCharArray()
        viewModelScope.launch {
            val bytes = try { service.createBackup(chars) } catch (_: Exception) { null }
            chars.fill('\u0000')
            if (bytes == null) {
                _ui.value = BackupUi.Failed(BackupError.GENERIC)
                return@launch
            }
            password = ""
            confirm = ""
            val now = System.currentTimeMillis()
            val fileName = SafBackupStorage.backupFileName(now)
            val settings = preferences.current()
            val treeStr = settings.backupTreeUri

            if (!treeStr.isNullOrBlank()) {
                val outcome = withContext(Dispatchers.IO) {
                    SafBackupStorage.writeVerifiedBackup(
                        context = context,
                        treeUri = Uri.parse(treeStr),
                        fileName = fileName,
                        bytes = bytes,
                        isAutomatic = false,
                        retentionCount = settings.backupRetentionCount,
                        nowMillis = now,
                    )
                }
                when (outcome) {
                    is SafWriteOutcome.Success -> {
                        preferences.recordBackupOutcome(
                            attemptAt = now,
                            status = BackupRunStatus.SUCCESS,
                            addedHistory = BackupHistoryItem(
                                id = UUID.randomUUID().toString(),
                                createdAtMillis = now,
                                fileName = outcome.fileName,
                                sizeBytes = outcome.sizeBytes,
                                isAutomatic = false,
                                formatVersion = BackupCodec.VERSION_1,
                            ),
                        )
                        _ui.value = BackupUi.Saved(outcome.fileName, outcome.sizeBytes)
                    }
                    SafWriteOutcome.PermissionRevoked -> {
                        preferences.recordBackupOutcome(now, BackupRunStatus.PERMISSION_REVOKED, errorKey = "permission_revoked")
                        _ui.value = BackupUi.Failed(BackupError.PERMISSION_REVOKED)
                    }
                    SafWriteOutcome.WriteOrVerifyFailed -> {
                        preferences.recordBackupOutcome(now, BackupRunStatus.FAILED, errorKey = "write_failed")
                        _ui.value = BackupUi.Failed(BackupError.WRITE)
                    }
                }
            } else {
                // Fallback to CreateDocument if user has not picked a folder yet
                pendingBytes = bytes
                _ui.value = BackupUi.ReadyToSaveFallback(fileName)
            }
        }
    }

    fun onFallbackSaveTargetChosen(resolver: ContentResolver, uri: Uri?, fileName: String) {
        val bytes = pendingBytes
        pendingBytes = null
        if (uri == null || bytes == null) {
            _ui.value = BackupUi.Idle
            return
        }
        _ui.value = BackupUi.Working
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val ok = withContext(Dispatchers.IO) {
                try {
                    resolver.openOutputStream(uri, "wt")?.use { it.write(bytes); it.flush() } ?: return@withContext false
                    SafBackupStorage.readBounded(resolver, uri)?.contentEquals(bytes) == true
                } catch (_: Exception) {
                    false
                }
            }
            if (ok) {
                preferences.recordBackupOutcome(
                    attemptAt = now,
                    status = BackupRunStatus.SUCCESS,
                    addedHistory = BackupHistoryItem(
                        id = UUID.randomUUID().toString(),
                        createdAtMillis = now,
                        fileName = fileName,
                        sizeBytes = bytes.size.toLong(),
                        isAutomatic = false,
                        formatVersion = BackupCodec.VERSION_1,
                    ),
                )
                _ui.value = BackupUi.Saved(fileName, bytes.size.toLong())
            } else {
                _ui.value = BackupUi.Failed(BackupError.WRITE)
            }
            bytes.fill(0)
        }
    }

    fun requestEnableWeeklyBackup(context: Context) {
        viewModelScope.launch {
            val settings = preferences.current()
            if (settings.backupTreeUri.isNullOrBlank() || !SafBackupStorage.hasValidPermission(context, settings.backupTreeUri)) {
                preferences.setBackupFolderNeedsAttention(true)
                _ui.value = BackupUi.Failed(BackupError.PERMISSION_REVOKED)
                return@launch
            }
            weeklyPassword = ""
            weeklyConfirm = ""
            weeklyPasswordIssue = null
            weeklyMismatch = false
            showWeeklySetupDialog = true
        }
    }

    fun confirmEnableWeeklyBackup(context: Context) {
        weeklyPasswordIssue = PasswordPolicy.validate(weeklyPassword)
        if (weeklyPasswordIssue != null) return
        weeklyMismatch = !PasswordPolicy.matches(weeklyPassword, weeklyConfirm)
        if (weeklyMismatch) return

        val chars = weeklyPassword.toCharArray()
        showWeeklySetupDialog = false
        _ui.value = BackupUi.Working
        viewModelScope.launch {
            val ok = service.enableAutoBackupKey(chars)
            chars.fill('\u0000')
            weeklyPassword = ""
            weeklyConfirm = ""
            if (ok) {
                preferences.setWeeklyBackupEnabled(true)
                WeeklyBackupScheduler.scheduleWeekly(context)
                _ui.value = BackupUi.WeeklyEnabled
            } else {
                _ui.value = BackupUi.Failed(BackupError.GENERIC)
            }
        }
    }

    fun disableWeeklyBackup(context: Context) {
        viewModelScope.launch {
            preferences.setWeeklyBackupEnabled(false)
            WeeklyBackupScheduler.cancelWeekly(context)
            service.disableAutoBackupKey()
        }
    }

    fun setRetention(count: Int) {
        viewModelScope.launch { preferences.setBackupRetentionCount(count) }
    }

    fun runScheduledBackupNow(context: Context) {
        viewModelScope.launch {
            if (!service.hasAutoBackupKey()) {
                requestEnableWeeklyBackup(context)
                return@launch
            }
            service.refreshStagedWeeklyBackup()
            WeeklyBackupScheduler.runNow(context)
        }
    }

    // ---------------- Restore ----------------
    fun onRestoreFileChosen(resolver: ContentResolver, uri: Uri?) {
        if (uri == null) return
        _ui.value = BackupUi.Working
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { SafBackupStorage.readBounded(resolver, uri) }.getOrNull() }
            if (bytes == null) {
                _ui.value = BackupUi.Failed(BackupError.INVALID)
                return@launch
            }
            restoreBytes = bytes
            restoreFileLoaded = true
            _ui.value = BackupUi.Idle
        }
    }

    fun checkRestore() {
        val bytes = restoreBytes ?: return
        if (_ui.value is BackupUi.Working || restorePassword.isEmpty()) return
        _ui.value = BackupUi.Working
        val chars = restorePassword.toCharArray()
        viewModelScope.launch {
            val r = service.readBackup(bytes, chars)
            chars.fill('\u0000')
            when (r) {
                is VaultService.BackupReadResult.Success -> {
                    pendingPayload = r.payload
                    conflictResolutions.clear()
                    val plan = service.planMerge(r.payload.entries)
                    plan.conflicts.forEach { conflictResolutions[it.incoming.id] = ConflictResolution.KEEP_EXISTING }
                    _ui.value = BackupUi.Preview(
                        totalEntries = r.payload.entries.size,
                        newEntries = plan.toAdd.size,
                        skippedEntries = plan.skipped,
                        conflicts = plan.conflicts,
                        notesCount = r.payload.notes.size,
                        categoriesCount = r.payload.customCategories.size,
                        formatVersion = r.formatVersion,
                    )
                }
                VaultService.BackupReadResult.WrongPasswordOrDamaged -> _ui.value = BackupUi.Failed(BackupError.WRONG_PASSWORD)
                VaultService.BackupReadResult.Invalid -> _ui.value = BackupUi.Failed(BackupError.INVALID)
                VaultService.BackupReadResult.Unsupported -> _ui.value = BackupUi.Failed(BackupError.UNSUPPORTED)
            }
        }
    }

    fun setConflictResolution(incomingId: String, resolution: ConflictResolution) {
        conflictResolutions[incomingId] = resolution
    }

    fun requestApplyRestore(context: Context) {
        if (_ui.value !is BackupUi.Preview) return
        if (restoreMode == RestoreMode.REPLACE) {
            showReplaceConfirmDialog = true
        } else {
            applyRestore(context)
        }
    }

    fun applyRestore(context: Context) {
        val payload = pendingPayload ?: return
        if (_ui.value !is BackupUi.Preview) return
        showReplaceConfirmDialog = false
        _ui.value = BackupUi.Working
        viewModelScope.launch {
            if (restoreMode == RestoreMode.REPLACE && createSafetyBackupFirst) {
                val settings = preferences.current()
                val treeStr = settings.backupTreeUri
                if (!treeStr.isNullOrBlank()) {
                    val safetyPw = restorePassword.toCharArray()
                    if (safetyPw.isEmpty()) {
                        _ui.value = BackupUi.Failed(BackupError.WRITE)
                        return@launch
                    }
                    val safetyBytes = try {
                        service.createBackup(safetyPw)
                    } finally {
                        safetyPw.fill('\u0000')
                    }
                    if (safetyBytes == null) {
                        _ui.value = BackupUi.Failed(BackupError.WRITE)
                        return@launch
                    }
                    val safetyOutcome = withContext(Dispatchers.IO) {
                        SafBackupStorage.writeVerifiedBackup(
                            context = context,
                            treeUri = Uri.parse(treeStr),
                            fileName = "VaultX_Safety_" + SafBackupStorage.backupFileName().removePrefix("VaultX_Backup_"),
                            bytes = safetyBytes,
                            isAutomatic = false,
                            retentionCount = settings.backupRetentionCount,
                        )
                    }
                    safetyBytes.fill(0)
                    if (safetyOutcome !is SafWriteOutcome.Success) {
                        _ui.value = BackupUi.Failed(
                            if (safetyOutcome == SafWriteOutcome.PermissionRevoked) BackupError.PERMISSION_REVOKED
                            else BackupError.WRITE,
                        )
                        return@launch
                    }
                }
            }

            if (restoreMode == RestoreMode.MERGE) {
                val r = service.mergeBackup(payload, conflictResolutions.toMap())
                if (r == null) {
                    _ui.value = BackupUi.Failed(BackupError.SAVE)
                } else {
                    cancelRestore(keepState = true)
                    _ui.value = BackupUi.Merged(r.added, r.skipped)
                }
            } else {
                val ok = service.replaceVaultFromBackup(payload)
                if (!ok) {
                    _ui.value = BackupUi.Failed(BackupError.SAVE)
                } else {
                    cancelRestore(keepState = true)
                    _ui.value = BackupUi.Replaced
                }
            }
        }
    }

    fun cancelRestore(keepState: Boolean = false) {
        restoreBytes?.fill(0)
        pendingSafetyBytes?.fill(0)
        restoreBytes = null
        pendingPayload = null
        pendingSafetyBytes = null
        restoreFileLoaded = false
        restorePassword = ""
        showReplaceConfirmDialog = false
        conflictResolutions.clear()
        if (!keepState) _ui.value = BackupUi.Idle
    }

    fun reset() {
        _ui.value = BackupUi.Idle
    }
}
