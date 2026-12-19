package com.vaultx.app.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AutoLockTimeout(val millis: Long) {
    IMMEDIATE(0L),
    SECONDS_30(30_000L),
    MINUTE_1(60_000L),
    MINUTES_5(5 * 60_000L),
    MINUTES_15(15 * 60_000L),
    MANUAL(-1L),
}

enum class BackupRunStatus { NEVER, SUCCESS, FAILED, PERMISSION_REVOKED, NOT_READY }

data class BackupHistoryItem(
    val id: String,
    val createdAtMillis: Long,
    val fileName: String,
    val sizeBytes: Long,
    val isAutomatic: Boolean,
    val formatVersion: Int,
)

/**
 * Non-secret application preferences persisted in DataStore (spec 6.1, 8.2, 42).
 * NEVER stores Master Password, Backup Password, DEK, or vault entries.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Opt-in Material You wallpaper colors (Android 12+). Off by default so the CAVR palette stays the brand. */
    val dynamicColorEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val lockOnScreenOff: Boolean = true,
    val flagSecureEnabled: Boolean = true,
    val clipboardClearSeconds: Int = 30,
    val biometricEnabled: Boolean = false,
    val backupTreeUri: String? = null,
    val backupFolderName: String? = null,
    val backupFolderNeedsAttention: Boolean = false,
    val weeklyBackupEnabled: Boolean = false,
    val backupRetentionCount: Int = 4,
    val lastBackupAttemptAt: Long? = null,
    val lastBackupSuccessAt: Long? = null,
    val lastBackupStatus: BackupRunStatus = BackupRunStatus.NEVER,
    val lastBackupErrorKey: String? = null,
    val lastAutoBackupSnapshotAt: Long? = null,
    val backupHistory: List<BackupHistoryItem> = emptyList(),
)

private val Context.vaultXDataStore: DataStore<Preferences> by preferencesDataStore(name = "vaultx_prefs")

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AUTO_LOCK = stringPreferencesKey("auto_lock_timeout")
        val LOCK_SCREEN_OFF = booleanPreferencesKey("lock_on_screen_off")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val CLIPBOARD_SEC = intPreferencesKey("clipboard_clear_sec")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BACKUP_TREE_URI = stringPreferencesKey("backup_tree_uri")
        val BACKUP_FOLDER_NAME = stringPreferencesKey("backup_folder_name")
        val BACKUP_FOLDER_ATTENTION = booleanPreferencesKey("backup_folder_attention")
        val WEEKLY_BACKUP_ENABLED = booleanPreferencesKey("weekly_backup_enabled")
        val BACKUP_RETENTION = intPreferencesKey("backup_retention_count")
        val LAST_ATTEMPT_AT = longPreferencesKey("last_backup_attempt_at")
        val LAST_SUCCESS_AT = longPreferencesKey("last_backup_success_at")
        val LAST_STATUS = stringPreferencesKey("last_backup_status")
        val LAST_ERROR_KEY = stringPreferencesKey("last_backup_error_key")
        val LAST_AUTO_SNAPSHOT_AT = longPreferencesKey("last_auto_snapshot_at")
        val BACKUP_HISTORY = stringPreferencesKey("backup_history_json")
    }

    val settings: Flow<AppSettings> = context.vaultXDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            AppSettings(
                themeMode = p[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                dynamicColorEnabled = p[Keys.DYNAMIC_COLOR] ?: false,
                autoLockTimeout = p[Keys.AUTO_LOCK]?.let { runCatching { AutoLockTimeout.valueOf(it) }.getOrNull() } ?: AutoLockTimeout.IMMEDIATE,
                lockOnScreenOff = p[Keys.LOCK_SCREEN_OFF] ?: true,
                flagSecureEnabled = p[Keys.FLAG_SECURE] ?: true,
                clipboardClearSeconds = p[Keys.CLIPBOARD_SEC] ?: 30,
                biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
                backupTreeUri = p[Keys.BACKUP_TREE_URI],
                backupFolderName = p[Keys.BACKUP_FOLDER_NAME],
                backupFolderNeedsAttention = p[Keys.BACKUP_FOLDER_ATTENTION] ?: false,
                weeklyBackupEnabled = p[Keys.WEEKLY_BACKUP_ENABLED] ?: false,
                backupRetentionCount = (p[Keys.BACKUP_RETENTION] ?: 4).let { if (it in listOf(4, 8, 12)) it else 4 },
                lastBackupAttemptAt = p[Keys.LAST_ATTEMPT_AT],
                lastBackupSuccessAt = p[Keys.LAST_SUCCESS_AT],
                lastBackupStatus = p[Keys.LAST_STATUS]?.let { runCatching { BackupRunStatus.valueOf(it) }.getOrNull() } ?: BackupRunStatus.NEVER,
                lastBackupErrorKey = p[Keys.LAST_ERROR_KEY],
                lastAutoBackupSnapshotAt = p[Keys.LAST_AUTO_SNAPSHOT_AT],
                backupHistory = decodeHistory(p[Keys.BACKUP_HISTORY]),
            )
        }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultXDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.vaultXDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        context.vaultXDataStore.edit { it[Keys.AUTO_LOCK] = timeout.name }
    }

    suspend fun setLockOnScreenOff(enabled: Boolean) {
        context.vaultXDataStore.edit { it[Keys.LOCK_SCREEN_OFF] = enabled }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.vaultXDataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setClipboardClearSeconds(seconds: Int) {
        context.vaultXDataStore.edit { it[Keys.CLIPBOARD_SEC] = seconds }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.vaultXDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setBackupDestination(uri: String?, folderName: String?) {
        context.vaultXDataStore.edit {
            if (uri == null) {
                it.remove(Keys.BACKUP_TREE_URI)
                it.remove(Keys.BACKUP_FOLDER_NAME)
            } else {
                it[Keys.BACKUP_TREE_URI] = uri
                if (folderName != null) it[Keys.BACKUP_FOLDER_NAME] = folderName
            }
            it[Keys.BACKUP_FOLDER_ATTENTION] = false
        }
    }

    suspend fun setBackupFolderNeedsAttention(needsAttention: Boolean) {
        context.vaultXDataStore.edit { it[Keys.BACKUP_FOLDER_ATTENTION] = needsAttention }
    }

    suspend fun setWeeklyBackupEnabled(enabled: Boolean) {
        context.vaultXDataStore.edit { it[Keys.WEEKLY_BACKUP_ENABLED] = enabled }
    }

    suspend fun setBackupRetentionCount(count: Int) {
        val safe = if (count in listOf(4, 8, 12)) count else 4
        context.vaultXDataStore.edit { it[Keys.BACKUP_RETENTION] = safe }
    }

    suspend fun recordBackupOutcome(
        attemptAt: Long,
        status: BackupRunStatus,
        errorKey: String? = null,
        addedHistory: BackupHistoryItem? = null,
        autoSnapshotAt: Long? = null,
    ) {
        context.vaultXDataStore.edit { prefs ->
            prefs[Keys.LAST_ATTEMPT_AT] = attemptAt
            prefs[Keys.LAST_STATUS] = status.name
            if (errorKey != null) prefs[Keys.LAST_ERROR_KEY] = errorKey else prefs.remove(Keys.LAST_ERROR_KEY)
            if (status == BackupRunStatus.SUCCESS) {
                prefs[Keys.LAST_SUCCESS_AT] = attemptAt
                prefs[Keys.BACKUP_FOLDER_ATTENTION] = false
            }
            if (status == BackupRunStatus.PERMISSION_REVOKED) {
                prefs[Keys.BACKUP_FOLDER_ATTENTION] = true
            }
            if (autoSnapshotAt != null) {
                prefs[Keys.LAST_AUTO_SNAPSHOT_AT] = autoSnapshotAt
            }
            if (addedHistory != null) {
                val updated = (listOf(addedHistory) + decodeHistory(prefs[Keys.BACKUP_HISTORY])).take(20)
                prefs[Keys.BACKUP_HISTORY] = encodeHistory(updated)
            }
        }
    }

    suspend fun clearAllOnVaultWipe() {
        context.vaultXDataStore.edit {
            it.remove(Keys.BIOMETRIC_ENABLED)
            it.remove(Keys.WEEKLY_BACKUP_ENABLED)
            it.remove(Keys.LAST_ATTEMPT_AT)
            it.remove(Keys.LAST_SUCCESS_AT)
            it.remove(Keys.LAST_STATUS)
            it.remove(Keys.LAST_ERROR_KEY)
            it.remove(Keys.LAST_AUTO_SNAPSHOT_AT)
            it.remove(Keys.BACKUP_HISTORY)
        }
    }

    private fun decodeHistory(raw: String?): List<BackupHistoryItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                BackupHistoryItem(
                    id = o.getString("id"),
                    createdAtMillis = o.getLong("at"),
                    fileName = o.getString("name"),
                    sizeBytes = o.getLong("size"),
                    isAutomatic = o.optBoolean("auto", false),
                    formatVersion = o.optInt("ver", 1),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHistory(items: List<BackupHistoryItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("at", item.createdAtMillis)
                    .put("name", item.fileName)
                    .put("size", item.sizeBytes)
                    .put("auto", item.isAutomatic)
                    .put("ver", item.formatVersion),
            )
        }
        return arr.toString()
    }
}
