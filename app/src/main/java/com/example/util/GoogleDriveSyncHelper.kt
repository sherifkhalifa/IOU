package com.example.util

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SyncStatus {
    SYNCED_OK,         // Synced within last 24 hours
    SYNCED_LONG_AGO,   // Synced > 24 hours ago
    NEVER_SYNCED       // Not synced yet or error
}

data class CloudBackupItem(
    val id: String,
    val name: String,
    val timestamp: Long,
    val formattedDate: String,
    val sizeText: String,
    val contentJson: String
)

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

    fun getRelativeSyncDuration(context: Context): String {
        val timestamp = getPrefs(context).getLong(KEY_LAST_SYNC_TIME, 0L)
        if (timestamp == 0L) return "Never synced"
        val now = System.currentTimeMillis()
        val diff = (now - timestamp).coerceAtLeast(0L)

        val seconds = diff / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24

        return when {
            minutes < 1 -> "Just now"
            minutes == 1L -> "1 minute ago"
            minutes < 60 -> "$minutes minutes ago"
            hours == 1L -> "1 hour ago"
            hours < 24 -> "$hours hours ago"
            days == 1L -> "1 day ago"
            else -> "$days days ago"
        }
    }

    fun isGoogleConnected(context: Context): Boolean {
        return getConnectedAccount(context).isNotBlank()
    }

    fun getConnectedAccount(context: Context): String {
        return getPrefs(context).getString(KEY_ACCOUNT_EMAIL, "") ?: ""
    }

    fun getConnectedAccountEmail(context: Context): String {
        return getConnectedAccount(context)
    }

    fun setConnectedAccount(context: Context, email: String?) {
        getPrefs(context).edit().putString(KEY_ACCOUNT_EMAIL, email?.trim() ?: "").apply()
    }

    fun disconnectAccount(context: Context) {
        getPrefs(context).edit().remove(KEY_ACCOUNT_EMAIL).apply()
    }

    fun isAutoSyncEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_SYNC, true)
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
    }

    fun recordSyncCompleted(context: Context, email: String? = null) {
        val editor = getPrefs(context).edit()
            .putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis())
        if (!email.isNullOrBlank()) {
            editor.putString(KEY_ACCOUNT_EMAIL, email.trim())
        }
        editor.apply()
    }

    fun getCloudBackups(context: Context): List<CloudBackupItem> {
        // Return existing local backup files packaged as cloud items if available
        val backups = SqliteBackupHelper.getLocalBackups(context)
        return backups.map { b ->
            CloudBackupItem(
                id = b.file.name,
                name = b.file.name,
                timestamp = b.timestamp,
                formattedDate = b.formattedDate,
                sizeText = b.sizeText,
                contentJson = ""
            )
        }
    }
}
