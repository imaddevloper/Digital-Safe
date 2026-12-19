package com.vaultx.app.core.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Manages the unique periodic WorkManager schedule for weekly backups (spec 15.1, 15.2).
 */
object WeeklyBackupScheduler {
    private const val PERIODIC_WORK_NAME = "vaultx_weekly_backup"
    private const val ONE_OFF_WORK_NAME = "vaultx_run_backup_now"

    fun scheduleWeekly(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<WeeklyBackupWorker>(7, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancelWeekly(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<WeeklyBackupWorker>()
            .setInputData(Data.Builder().putBoolean(WeeklyBackupWorker.KEY_ONE_OFF, true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            ONE_OFF_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
