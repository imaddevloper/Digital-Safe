package com.vaultx.app.core.backup

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.storage.BackupHistoryItem
import com.vaultx.app.core.storage.BackupRunStatus
import com.vaultx.app.data.local.BackupCodec
import java.util.UUID

/**
 * Deferrable weekly backup worker (spec 15).
 *
 * Never stores or accesses the Master Password or Backup Password. Instead, when the user enables
 * weekly backup with a Backup Password, [VaultService] keeps a sealed v2 `.vxb` snapshot on disk
 * encrypted under the recipient public key of [AutoBackupKeyBundle]. This worker copies that
 * verified sealed file to the user's SAF destination folder and enforces retention.
 */
class WeeklyBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as VaultXApplication
        val prefs = app.preferences
        val settings = prefs.current()
        val now = System.currentTimeMillis()
        val isOneOff = inputData.getBoolean(KEY_ONE_OFF, false)

        if (!settings.weeklyBackupEnabled && !isOneOff) {
            return Result.success()
        }

        val treeStr = settings.backupTreeUri
        if (treeStr.isNullOrBlank() || !SafBackupStorage.hasValidPermission(applicationContext, treeStr)) {
            prefs.recordBackupOutcome(now, BackupRunStatus.PERMISSION_REVOKED, errorKey = "permission_revoked")
            return Result.failure()
        }

        val stagedBytes = app.vaultService.readStagedWeeklyBackup()
        if (stagedBytes == null) {
            prefs.recordBackupOutcome(now, BackupRunStatus.NOT_READY, errorKey = "not_ready")
            return Result.success()
        }

        val fileName = SafBackupStorage.backupFileName(now)
        return when (
            val outcome = SafBackupStorage.writeVerifiedBackup(
                context = applicationContext,
                treeUri = Uri.parse(treeStr),
                fileName = fileName,
                bytes = stagedBytes,
                isAutomatic = true,
                retentionCount = settings.backupRetentionCount,
                nowMillis = now,
            )
        ) {
            is SafWriteOutcome.Success -> {
                prefs.recordBackupOutcome(
                    attemptAt = now,
                    status = BackupRunStatus.SUCCESS,
                    addedHistory = BackupHistoryItem(
                        id = UUID.randomUUID().toString(),
                        createdAtMillis = now,
                        fileName = outcome.fileName,
                        sizeBytes = outcome.sizeBytes,
                        isAutomatic = true,
                        formatVersion = BackupCodec.VERSION_2,
                    ),
                )
                Result.success()
            }
            SafWriteOutcome.PermissionRevoked -> {
                prefs.recordBackupOutcome(now, BackupRunStatus.PERMISSION_REVOKED, errorKey = "permission_revoked")
                Result.failure()
            }
            SafWriteOutcome.WriteOrVerifyFailed -> {
                prefs.recordBackupOutcome(now, BackupRunStatus.FAILED, errorKey = "write_failed")
                Result.failure()
            }
        }
    }

    companion object {
        const val KEY_ONE_OFF = "one_off"
    }
}
