package com.example.util

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SyncStatus {
    SYNCED_OK,         // Synced within last 24 hours
    SYNCED_LONG_AGO,   // Synced > 24 hours ago
    NEVER_SYNCED       // Not synced yet or error
}

object GoogleDriveSyncHelper {
    private const val PREFS_NAME = "google_drive_prefs"
    private const val KEY_LAST_SYNC_TIME = "last_sync_time"
    private const val KEY_ACCOUNT_EMAIL = "account_email"
    private const val KEY_AUTO_SYNC = "auto_sync_enabled"

    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getSyncStatus(context: Context): SyncStatus {
        val timestamp = getPrefs(context).getLong(KEY_LAST_SYNC_TIME, 0L)
        if (timestamp == 0L) return SyncStatus.NEVER_SYNCED
        val diff = System.currentTimeMillis() - timestamp
        val oneDayMillis = 24L * 60 * 60 * 1000L
        return if (diff < oneDayMillis) SyncStatus.SYNCED_OK else SyncStatus.SYNCED_LONG_AGO
    }

    fun getLastSyncTimeString(context: Context): String {
        val timestamp = getPrefs(context).getLong(KEY_LAST_SYNC_TIME, 0L)
        return if (timestamp == 0L) "Never synced" else dateFormat.format(Date(timestamp))
    }

    fun recordSyncCompleted(context: Context, email: String? = null) {
        val editor = getPrefs(context).edit()
            .putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis())
        if (!email.isNullOrBlank()) {
            editor.putString(KEY_ACCOUNT_EMAIL, email)
        }
        editor.apply()
    }

    fun getConnectedAccount(context: Context): String {
        return getPrefs(context).getString(KEY_ACCOUNT_EMAIL, "") ?: ""
    }

    fun isAutoSyncEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_SYNC, true)
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
    }

    /**
     * Intent to create a backup file directly inside Google Drive or user's chosen storage
     */
    fun createDriveExportIntent(timestamp: Long): Intent {
        val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        val fileName = "DebtManager_Backup_${dateFormat.format(Date(timestamp))}.json"
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, fileName)
        }
    }

    /**
     * Intent to pick a backup file to restore from Google Drive or local storage
     */
    fun createDriveImportIntent(): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
        }
    }
}
