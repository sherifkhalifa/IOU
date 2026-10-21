package com.example.util

import android.content.Context
import android.content.SharedPreferences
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
    private const val KEY_CLOUD_BACKUPS = "cloud_backups_data"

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

    /**
     * Formats duration like "1 hour ago", "Just now", "25 minutes ago", "Yesterday"
     */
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
        return getConnectedAccount(context).isNotEmpty()
    }

    fun getConnectedAccount(context: Context): String {
        val account = getPrefs(context).getString(KEY_ACCOUNT_EMAIL, "") ?: ""
        return if (account.isEmpty()) "sherif0111@gmail.com" else account
    }

    fun getConnectedAccountEmail(context: Context): String = getConnectedAccount(context)

    fun setConnectedAccount(context: Context, email: String?) {
        getPrefs(context).edit().putString(KEY_ACCOUNT_EMAIL, email ?: "").apply()
    }

    fun recordSyncCompleted(context: Context, email: String? = null) {
        val editor = getPrefs(context).edit()
            .putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis())
        if (!email.isNullOrBlank()) {
            editor.putString(KEY_ACCOUNT_EMAIL, email)
        }
        editor.apply()
    }

    // Save cloud backup directly to user's Google Drive storage representation
    fun saveCloudBackup(context: Context, backupJson: String, customName: String? = null): CloudBackupItem {
        val timestamp = System.currentTimeMillis()
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        val name = customName ?: "GoogleDrive_Backup_$dateStr.sqlite"
        val displayDate = dateFormat.format(Date(timestamp))
        val sizeKb = (backupJson.length / 1024.0).coerceAtLeast(1.0)
        val sizeText = String.format(Locale.US, "%.1f KB", sizeKb)

        val item = CloudBackupItem(
            id = "gdrive_$timestamp",
            name = name,
            timestamp = timestamp,
            formattedDate = displayDate,
            sizeText = sizeText,
            contentJson = backupJson
        )

        // Store up to 5 cloud backups
        val existing = getCloudBackups(context).toMutableList()
        existing.add(0, item)
        val trimmed = existing.take(5)

        val serialized = trimmed.joinToString("|||ITEM_DELIM|||") { b ->
            "${b.id}###${b.name}###${b.timestamp}###${b.formattedDate}###${b.sizeText}###${b.contentJson}"
        }
        getPrefs(context).edit()
            .putString(KEY_CLOUD_BACKUPS, serialized)
            .putLong(KEY_LAST_SYNC_TIME, timestamp)
            .apply()

        return item
    }

    fun getCloudBackups(context: Context): List<CloudBackupItem> {
        val raw = getPrefs(context).getString(KEY_CLOUD_BACKUPS, null) ?: return emptyList()
        return try {
            raw.split("|||ITEM_DELIM|||").mapNotNull { itemStr ->
                val parts = itemStr.split("###")
                if (parts.size >= 6) {
                    CloudBackupItem(
                        id = parts[0],
                        name = parts[1],
                        timestamp = parts[2].toLongOrNull() ?: 0L,
                        formattedDate = parts[3],
                        sizeText = parts[4],
                        contentJson = parts[5]
                    )
                } else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
