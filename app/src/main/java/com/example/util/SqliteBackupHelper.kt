package com.example.util

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupFileInfo(
    val file: File,
    val name: String,
    val formattedDate: String,
    val sizeBytes: Long,
    val timestamp: Long = file.lastModified(),
    val sizeText: String = SqliteBackupHelper.formatFileSize(sizeBytes)
)

data class BackupInspection(
    val isValid: Boolean,
    val format: String,
    val personCount: Int = 0,
    val folderCount: Int = 0,
    val debtCount: Int = 0,
    val recurringCount: Int = 0,
    val archivedCount: Int = 0,
    val recycleBinCount: Int = 0,
    val settingsCount: Int = 0,
    val hasFullSchema: Boolean = false,
    val integrityOk: Boolean = false,
    val errorMessage: String? = null,
    val warnings: List<String> = emptyList()
)

data class RestoreReport(
    val success: Boolean,
    val personCount: Int = 0,
    val folderCount: Int = 0,
    val debtCount: Int = 0,
    val recurringCount: Int = 0,
    val settingsRestoredCount: Int = 0,
    val safetyBackupPath: String? = null,
    val warnings: List<String> = emptyList(),
    val errorMessage: String? = null
)

data class RecycledBackupInfo(
    val originalName: String,
    val recycledName: String,
    val recycledAtMillis: Long,
    val sizeBytes: Long,
    val isRemote: Boolean = false,
    val localFile: File? = null,
    val remoteUrl: String? = null
) {
    val sizeText: String
        get() = SqliteBackupHelper.formatFileSize(sizeBytes)
}

object SqliteBackupHelper {
    private const val BACKUP_FORMAT_VERSION = 4
    const val BACKUP_FILE_PREFIX = "iou_backup_"
    const val DEBTRECORD_FILE_PREFIX = "DebtRecord_DB_"
    const val LOCAL_RECYCLE_BIN_DIR = ".recycle_bin"
    const val RECYCLED_PREFIX = "recycled_"
    private const val SAFETY_BACKUP_DIR = "restore_safety"
    private const val SAFETY_BACKUP_NAME = "pre_restore_latest.sqlite"
    const val LIVE_DB_DIR_NAME = "database"
    const val LIVE_DB_FILE_NAME = "iou_database.db"
    private const val LIVE_DB_DEBOUNCE_MILLIS = 600L
    private val SQLITE_MAGIC_BYTES = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val RECYCLED_NAME_REGEX = Regex("^recycled_(\\d+)_(.+)$")

    private val liveDbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val liveDbMutex = Mutex()
    @Volatile private var pendingLiveDbJob: Job? = null
    @Volatile private var settingsListenerRegistered = false
    private val prefChangeListeners = mutableListOf<android.content.SharedPreferences.OnSharedPreferenceChangeListener>()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
    private val debtRecordDateFormat = SimpleDateFormat("yyyy-MM-dd_HH_mm_ss", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun buildRecycledFileName(originalName: String, recycledAtMillis: Long = System.currentTimeMillis()): String {
        val already = parseRecycledFileName(originalName)
        val cleanOriginal = already?.second ?: originalName
        return "${RECYCLED_PREFIX}${recycledAtMillis}_$cleanOriginal"
    }

    fun parseRecycledFileName(name: String): Pair<Long, String>? {
        val match = RECYCLED_NAME_REGEX.matchEntire(name) ?: return null
        val ts = match.groupValues[1].toLongOrNull() ?: return null
        val original = match.groupValues[2]
        return ts to original
    }

    fun getDebtRecordExportWarningList(hasMultipleCurrencies: Boolean): List<String> {
        val items = mutableListOf(
            "Folders & subfolders (both contact folders and per-contact debt folders)",
            "Pinned to top & pinned to bottom flags (contacts, folders, and debts)",
            "Favorites list flags",
            "Recurring debt schedules, series history, and active/paused status (saved as regular single entries)",
            "Archived status (archived contacts and folders are omitted or treated as normal if included)",
            "Recycle Bin / soft-deleted items (permanently excluded from DebtRecord export)",
            "Exact millisecond timestamps (converted to whole Unix seconds)",
            "Contact creation date (created_at)",
            "All app settings (theme, colors, dark mode, language, currency, date format, lock/PIN, view mode, sort order, backup folder, recycle bin retention, WebDAV & cloud settings)"
        )
        if (hasMultipleCurrencies) {
            items.add(0, "Multiple currencies (DebtRecord supports only one currency — currency codes per debt are stripped, raw amounts are kept)")
        } else {
            items.add("Per-debt currency codes (DebtRecord uses a single currency)")
        }
        return items
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun getBackupDirectory(context: Context): File {
        val customPath = ThemeHelper.getCustomBackupFolderPath(context)
        if (!customPath.isNullOrBlank()) {
            val customDir = File(customPath)
            if (customDir.exists() || customDir.mkdirs()) {
                return customDir
            }
        }

        val docsDir = File(
            android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS),
            "IOU_Backups"
        )
        if (docsDir.exists() || docsDir.mkdirs()) {
            return docsDir
        }

        val downDir = File(
            android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS),
            "IOU_Backups"
        )
        if (downDir.exists() || downDir.mkdirs()) {
            return downDir
        }

        val ext = context.getExternalFilesDir("Backups")
        if (ext != null && (ext.exists() || ext.mkdirs())) {
            return ext
        }

        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getDisplayFolderPath(context: Context): String {
        val path = getBackupDirectory(context).absolutePath
        return when {
            path.contains("/Documents/IOU_Backups") -> "Documents / IOU_Backups"
            path.contains("/Download/IOU_Backups") -> "Download / IOU_Backups"
            path.contains("/Android/data/") -> "App Storage / Backups"
            else -> path
        }
    }

    fun getPreRestoreSafetyBackupFile(context: Context): File {
        val dir = File(context.filesDir, SAFETY_BACKUP_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, SAFETY_BACKUP_NAME)
    }

    fun getLiveDatabaseDirectory(context: Context): File {
        val dir = File(getBackupDirectory(context), LIVE_DB_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getLiveDatabaseFile(context: Context): File {
        return File(getLiveDatabaseDirectory(context), LIVE_DB_FILE_NAME)
    }

    fun getLiveDatabaseDisplayPath(context: Context): String {
        return "${getDisplayFolderPath(context)} / $LIVE_DB_DIR_NAME / $LIVE_DB_FILE_NAME"
    }

    /**
     * Atomically writes a single self-contained SQLite file (all tables + all app settings)
     * into `<Backup Folder>/database/iou_database.db` so it survives uninstalling the app.
     */
    suspend fun saveLiveDatabaseNow(context: Context): File = withContext(Dispatchers.IO) {
        liveDbMutex.withLock {
            val appCtx = context.applicationContext
            val targetDir = getLiveDatabaseDirectory(appCtx)
            val destFile = File(targetDir, LIVE_DB_FILE_NAME)
            val tempFile = File(targetDir, "$LIVE_DB_FILE_NAME.tmp")
            val timestamp = System.currentTimeMillis()
            try {
                createVerifiedSnapshotToFile(
                    context = appCtx,
                    targetFile = tempFile,
                    timestamp = timestamp,
                    includeSettings = true
                )
                if (destFile.exists() && !tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                } else if (!destFile.exists()) {
                    if (!tempFile.renameTo(destFile)) {
                        tempFile.copyTo(destFile, overwrite = true)
                        tempFile.delete()
                    }
                }
                destFile
            } catch (e: Exception) {
                try { tempFile.delete() } catch (_: Exception) {}
                throw e
            }
        }
    }

    /**
     * Coalesces rapid edits/settings changes into a single background atomic write
     * after a short debounce so the UI stays completely responsive.
     */
    fun scheduleLiveDatabaseSave(context: Context) {
        val appCtx = context.applicationContext
        pendingLiveDbJob?.cancel()
        pendingLiveDbJob = liveDbScope.launch {
            delay(LIVE_DB_DEBOUNCE_MILLIS)
            try {
                saveLiveDatabaseNow(appCtx)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Watches all app SharedPreferences files so every setting change also triggers
     * an automatic debounced save to `database/iou_database.db`.
     */
    fun registerSettingsAutoSaveListener(context: Context) {
        if (settingsListenerRegistered) return
        settingsListenerRegistered = true
        val appCtx = context.applicationContext
        val ignoredKeys = setOf(
            "last_local_backup_time",
            "last_sync_time",
            "last_sync_status",
            "last_backup_prune_time",
            "last_webdav_sync_time",
            "last_webdav_sync_status",
            "last_drive_sync_time",
            "sync_status"
        )
        val prefNames = listOf(
            "iou_theme_prefs",
            "iou_webdav_prefs",
            "google_drive_prefs",
            "debt_manager_prefs"
        )
        prefNames.forEach { name ->
            val prefs = appCtx.getSharedPreferences(name, Context.MODE_PRIVATE)
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key != null && key !in ignoredKeys) {
                    scheduleLiveDatabaseSave(appCtx)
                }
            }
            prefChangeListeners.add(listener)
            prefs.registerOnSharedPreferenceChangeListener(listener)
        }
    }

    private fun isSqliteFile(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_MAGIC_BYTES.size) return false
        return try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(SQLITE_MAGIC_BYTES.size)
                val read = fis.read(header)
                read == SQLITE_MAGIC_BYTES.size && header.contentEquals(SQLITE_MAGIC_BYTES)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun canonicalizeDateMillis(raw: Long): Long {
        return when {
            raw in 1L..99_999_999_999L -> raw * 1000L
            raw < 0L -> 0L
            else -> raw
        }
    }

    private fun computeChecksum(
        persons: List<PersonEntity>,
        folders: List<FolderEntity>,
        debts: List<DebtPaybackEntity>,
        settings: Map<String, String>
    ): String {
        val md = MessageDigest.getInstance("SHA-256")
        val sb = StringBuilder()
        sb.append("P=").append(persons.size)
            .append("|F=").append(folders.size)
            .append("|D=").append(debts.size)
            .append("|S=").append(settings.size)
            .append("|")
        persons.sortedBy { it.id }.forEach { p ->
            sb.append(p.id).append('|')
                .append(p.name).append('|')
                .append(p.profileImgColorIndex).append('|')
                .append(p.address ?: "").append('|')
                .append(p.phone ?: "").append('|')
                .append(p.folderId).append('|')
                .append(p.isPinned).append('|')
                .append(p.isPinnedBottom).append('|')
                .append(p.isFavorite).append('|')
                .append(p.isArchived).append('|')
                .append(p.isDeleted).append('|')
                .append(p.deletedTimestamp).append('|')
                .append(p.createdAt).append('|')
                .append(p.autoDeleteDays).append(';')
        }
        folders.sortedBy { it.id }.forEach { f ->
            sb.append(f.id).append('|')
                .append(f.name).append('|')
                .append(f.colorIndex).append('|')
                .append(f.iconIndex).append('|')
                .append(f.parentFolderId ?: -1L).append('|')
                .append(f.personId).append('|')
                .append(f.isPinned).append('|')
                .append(f.isPinnedBottom).append('|')
                .append(f.isArchived).append('|')
                .append(f.isDeleted).append('|')
                .append(f.deletedTimestamp).append(';')
        }
        debts.sortedBy { it.id }.forEach { d ->
            val dbIsDebt = if (d.amount < 0 || d.isDebt == 1) 1 else 0
            sb.append(d.id).append('|')
                .append(d.personId).append('|')
                .append(d.folderId).append('|')
                .append(java.lang.Double.doubleToLongBits(kotlin.math.abs(d.amount))).append('|')
                .append(canonicalizeDateMillis(d.date)).append('|')
                .append(dbIsDebt).append('|')
                .append(d.note ?: "").append('|')
                .append(d.currencyCode ?: "").append('|')
                .append(d.isPinned).append('|')
                .append(d.isPinnedBottom).append('|')
                .append(d.isDeleted).append('|')
                .append(d.deletedTimestamp).append('|')
                .append(d.isRecurring).append('|')
                .append(d.recurrenceInterval ?: "").append('|')
                .append(d.recurrenceEndType ?: "").append('|')
                .append(d.recurrenceEndDate?.let { if (it <= 0L) -1L else canonicalizeDateMillis(it) } ?: -1L).append('|')
                .append(d.recurrenceMaxCount ?: -1).append('|')
                .append(d.isRecurrenceActive).append('|')
                .append(d.recurrenceSeriesId ?: -1L).append('|')
                .append(d.recurrenceInstanceDay ?: -1L).append('|')
                .append(d.recurrenceLastGeneratedDay ?: -1L).append(';')
        }
        settings.keys.sorted().forEach { k ->
            sb.append(k).append('=').append(settings[k]).append(';')
        }
        return md.digest(sb.toString().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private suspend fun createVerifiedSnapshotToFile(
        context: Context,
        targetFile: File,
        timestamp: Long,
        includeSettings: Boolean
    ): Int {
        val db = AppDatabase.getInstance(context)
        val stagingFile = File(context.cacheDir, "staging_backup_${timestamp}_${System.nanoTime()}.sqlite")
        if (stagingFile.exists()) stagingFile.delete()

        val persons: List<PersonEntity>
        val debts: List<DebtPaybackEntity>
        val folders: List<FolderEntity>
        val settings: Map<String, String>

        // Read all 3 tables in a single consistent database snapshot
        val snapshot = db.withTransaction {
            Triple(
                db.personDao().getAllPersonsIncludingDeletedAndArchived(),
                db.debtPaybackDao().getAllItemsIncludingDeleted(),
                db.folderDao().getAllFoldersIncludingDeletedAndArchived()
            )
        }
        persons = snapshot.first
        debts = snapshot.second
        folders = snapshot.third
        settings = if (includeSettings) ThemeHelper.getAllSettingsMap(context) else emptyMap()
        val checksum = computeChecksum(persons, folders, debts, settings)

        val outDb = SQLiteDatabase.openOrCreateDatabase(stagingFile, null)
        try {
            outDb.execSQL(
                """
                CREATE TABLE "person" (
                    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    "name" TEXT NOT NULL,
                    "profile_img_color_index" INTEGER NOT NULL,
                    "address" TEXT,
                    "phone" TEXT,
                    "folder_id" INTEGER NOT NULL DEFAULT 0,
                    "is_pinned" INTEGER NOT NULL DEFAULT 0,
                    "is_pinned_bottom" INTEGER NOT NULL DEFAULT 0,
                    "is_favorite" INTEGER NOT NULL DEFAULT 0,
                    "is_archived" INTEGER NOT NULL DEFAULT 0,
                    "is_deleted" INTEGER NOT NULL DEFAULT 0,
                    "deleted_timestamp" INTEGER NOT NULL DEFAULT 0,
                    "created_at" INTEGER NOT NULL DEFAULT 0,
                    "auto_delete_days" INTEGER NOT NULL DEFAULT 0
                );
                """.trimIndent()
            )
            outDb.execSQL(
                """
                CREATE TABLE "debt_payback" (
                    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    "person_id" INTEGER NOT NULL,
                    "folder_id" INTEGER NOT NULL DEFAULT 0,
                    "amount" REAL NOT NULL,
                    "date" INTEGER NOT NULL,
                    "date_millis" INTEGER NOT NULL DEFAULT 0,
                    "is_debt" INTEGER NOT NULL,
                    "note" TEXT,
                    "currency_code" TEXT,
                    "is_pinned" INTEGER NOT NULL DEFAULT 0,
                    "is_pinned_bottom" INTEGER NOT NULL DEFAULT 0,
                    "is_deleted" INTEGER NOT NULL DEFAULT 0,
                    "deleted_timestamp" INTEGER NOT NULL DEFAULT 0,
                    "is_recurring" INTEGER NOT NULL DEFAULT 0,
                    "recurrence_interval" TEXT,
                    "recurrence_end_type" TEXT,
                    "recurrence_end_date" INTEGER,
                    "recurrence_max_count" INTEGER,
                    "is_recurrence_active" INTEGER NOT NULL DEFAULT 1,
                    "recurrence_series_id" INTEGER,
                    "recurrence_instance_day" INTEGER,
                    "recurrence_last_generated_day" INTEGER,
                    CONSTRAINT fk_persons FOREIGN KEY(person_id) REFERENCES person(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            outDb.execSQL(
                """
                CREATE TABLE "iou_folder" (
                    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    "name" TEXT NOT NULL,
                    "color_index" INTEGER NOT NULL DEFAULT 0,
                    "icon_index" INTEGER NOT NULL DEFAULT 0,
                    "parent_folder_id" INTEGER,
                    "person_id" INTEGER NOT NULL DEFAULT 0,
                    "is_pinned" INTEGER NOT NULL DEFAULT 0,
                    "is_pinned_bottom" INTEGER NOT NULL DEFAULT 0,
                    "is_archived" INTEGER NOT NULL DEFAULT 0,
                    "is_deleted" INTEGER NOT NULL DEFAULT 0,
                    "deleted_timestamp" INTEGER NOT NULL DEFAULT 0
                );
                """.trimIndent()
            )
            outDb.execSQL(
                """
                CREATE TABLE "backup_meta" (
                    "key" TEXT PRIMARY KEY NOT NULL,
                    "value" TEXT NOT NULL
                );
                """.trimIndent()
            )
            if (includeSettings) {
                outDb.execSQL(
                    """
                    CREATE TABLE "app_settings" (
                        "key" TEXT PRIMARY KEY NOT NULL,
                        "value" TEXT NOT NULL
                    );
                    """.trimIndent()
                )
            }

            outDb.execSQL("CREATE INDEX idx_person_search ON person (phone, address);")
            outDb.execSQL("CREATE INDEX idx_debt_payback_perf ON debt_payback (person_id, is_debt, date);")
            outDb.execSQL("CREATE INDEX idx_debt_payback_person ON debt_payback (person_id);")
            outDb.execSQL("CREATE INDEX name_index ON person (name);")

            outDb.beginTransaction()
            try {
                val folderStmt = outDb.compileStatement(
                    """
                    INSERT INTO iou_folder (
                        id, name, color_index, icon_index, parent_folder_id, person_id,
                        is_pinned, is_pinned_bottom, is_archived, is_deleted, deleted_timestamp
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                )
                folders.forEach { f ->
                    folderStmt.clearBindings()
                    folderStmt.bindLong(1, f.id)
                    folderStmt.bindString(2, f.name)
                    folderStmt.bindLong(3, f.colorIndex.toLong())
                    folderStmt.bindLong(4, f.iconIndex.toLong())
                    if (f.parentFolderId != null) folderStmt.bindLong(5, f.parentFolderId) else folderStmt.bindNull(5)
                    folderStmt.bindLong(6, f.personId)
                    folderStmt.bindLong(7, if (f.isPinned) 1L else 0L)
                    folderStmt.bindLong(8, if (f.isPinnedBottom) 1L else 0L)
                    folderStmt.bindLong(9, if (f.isArchived) 1L else 0L)
                    folderStmt.bindLong(10, if (f.isDeleted) 1L else 0L)
                    folderStmt.bindLong(11, f.deletedTimestamp)
                    folderStmt.executeInsert()
                }
                folderStmt.close()

                val personStmt = outDb.compileStatement(
                    """
                    INSERT INTO person (
                        id, name, profile_img_color_index, address, phone, folder_id,
                        is_pinned, is_pinned_bottom, is_favorite, is_archived,
                        is_deleted, deleted_timestamp, created_at, auto_delete_days
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                )
                persons.forEach { p ->
                    personStmt.clearBindings()
                    personStmt.bindLong(1, p.id)
                    personStmt.bindString(2, p.name)
                    personStmt.bindLong(3, p.profileImgColorIndex.toLong())
                    if (p.address != null) personStmt.bindString(4, p.address) else personStmt.bindNull(4)
                    if (p.phone != null) personStmt.bindString(5, p.phone) else personStmt.bindNull(5)
                    personStmt.bindLong(6, p.folderId)
                    personStmt.bindLong(7, if (p.isPinned) 1L else 0L)
                    personStmt.bindLong(8, if (p.isPinnedBottom) 1L else 0L)
                    personStmt.bindLong(9, if (p.isFavorite) 1L else 0L)
                    personStmt.bindLong(10, if (p.isArchived) 1L else 0L)
                    personStmt.bindLong(11, if (p.isDeleted) 1L else 0L)
                    personStmt.bindLong(12, p.deletedTimestamp)
                    personStmt.bindLong(13, p.createdAt)
                    personStmt.bindLong(14, p.autoDeleteDays.toLong())
                    personStmt.executeInsert()
                }
                personStmt.close()

                val debtStmt = outDb.compileStatement(
                    """
                    INSERT INTO debt_payback (
                        id, person_id, folder_id, amount, date, date_millis, is_debt, note, currency_code,
                        is_pinned, is_pinned_bottom, is_deleted, deleted_timestamp,
                        is_recurring, recurrence_interval, recurrence_end_type, recurrence_end_date,
                        recurrence_max_count, is_recurrence_active,
                        recurrence_series_id, recurrence_instance_day, recurrence_last_generated_day
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                )
                debts.forEach { d ->
                    debtStmt.clearBindings()
                    debtStmt.bindLong(1, d.id)
                    debtStmt.bindLong(2, d.personId)
                    debtStmt.bindLong(3, d.folderId)
                    debtStmt.bindDouble(4, kotlin.math.abs(d.amount))
                    // Keep `date` in 10-digit seconds for external SQLite readers; store exact millis in `date_millis`
                    val exportDateSec = if (d.date > 99_999_999_999L) d.date / 1000L else d.date
                    val exactDateMillis = if (d.date in 1L..99_999_999_999L) d.date * 1000L else d.date
                    debtStmt.bindLong(5, exportDateSec)
                    debtStmt.bindLong(6, exactDateMillis)
                    val dbIsDebt = if (d.amount < 0 || d.isDebt == 1) 1 else 0
                    debtStmt.bindLong(7, dbIsDebt.toLong())
                    if (d.note != null) debtStmt.bindString(8, d.note) else debtStmt.bindNull(8)
                    if (d.currencyCode != null) debtStmt.bindString(9, d.currencyCode) else debtStmt.bindNull(9)
                    debtStmt.bindLong(10, if (d.isPinned) 1L else 0L)
                    debtStmt.bindLong(11, if (d.isPinnedBottom) 1L else 0L)
                    debtStmt.bindLong(12, if (d.isDeleted) 1L else 0L)
                    debtStmt.bindLong(13, d.deletedTimestamp)
                    debtStmt.bindLong(14, if (d.isRecurring) 1L else 0L)
                    if (d.recurrenceInterval != null) debtStmt.bindString(15, d.recurrenceInterval) else debtStmt.bindNull(15)
                    if (d.recurrenceEndType != null) debtStmt.bindString(16, d.recurrenceEndType) else debtStmt.bindNull(16)
                    val canonicalEndDate = d.recurrenceEndDate?.let { if (it <= 0L) null else canonicalizeDateMillis(it) }
                    if (canonicalEndDate != null) debtStmt.bindLong(17, canonicalEndDate) else debtStmt.bindNull(17)
                    if (d.recurrenceMaxCount != null) debtStmt.bindLong(18, d.recurrenceMaxCount.toLong()) else debtStmt.bindNull(18)
                    debtStmt.bindLong(19, if (d.isRecurrenceActive) 1L else 0L)
                    if (d.recurrenceSeriesId != null) debtStmt.bindLong(20, d.recurrenceSeriesId) else debtStmt.bindNull(20)
                    if (d.recurrenceInstanceDay != null) debtStmt.bindLong(21, d.recurrenceInstanceDay) else debtStmt.bindNull(21)
                    if (d.recurrenceLastGeneratedDay != null) debtStmt.bindLong(22, d.recurrenceLastGeneratedDay) else debtStmt.bindNull(22)
                    debtStmt.executeInsert()
                }
                debtStmt.close()

                if (includeSettings) {
                    val settingsStmt = outDb.compileStatement(
                        "INSERT OR REPLACE INTO app_settings (\"key\", \"value\") VALUES (?, ?)"
                    )
                    settings.forEach { (k, v) ->
                        settingsStmt.clearBindings()
                        settingsStmt.bindString(1, k)
                        settingsStmt.bindString(2, v)
                        settingsStmt.executeInsert()
                    }
                    settingsStmt.close()
                }

                val metaEntries = mapOf(
                    "format_version" to BACKUP_FORMAT_VERSION.toString(),
                    "created_at_millis" to timestamp.toString(),
                    "person_count" to persons.size.toString(),
                    "folder_count" to folders.size.toString(),
                    "debt_count" to debts.size.toString(),
                    "settings_count" to settings.size.toString(),
                    "settings_included" to includeSettings.toString(),
                    "checksum_sha256" to checksum
                )
                val metaStmt = outDb.compileStatement(
                    "INSERT OR REPLACE INTO backup_meta (\"key\", \"value\") VALUES (?, ?)"
                )
                metaEntries.forEach { (k, v) ->
                    metaStmt.clearBindings()
                    metaStmt.bindString(1, k)
                    metaStmt.bindString(2, v)
                    metaStmt.executeInsert()
                }
                metaStmt.close()

                outDb.setTransactionSuccessful()
            } finally {
                outDb.endTransaction()
            }
        } finally {
            outDb.close()
        }

        // Verify written staging SQLite file BEFORE moving into place
        val verification = inspectSqliteFileInternal(stagingFile)
        if (!verification.isValid || !verification.integrityOk ||
            verification.personCount != persons.size ||
            verification.folderCount != folders.size ||
            verification.debtCount != debts.size ||
            (includeSettings && verification.settingsCount != settings.size)
        ) {
            stagingFile.delete()
            throw IllegalStateException(
                verification.errorMessage ?: "Backup verification failed: row counts did not match"
            )
        }

        targetFile.parentFile?.mkdirs()
        val tempInTargetDir = File(targetFile.parentFile, ".tmp_${targetFile.name}")
        try {
            if (tempInTargetDir.exists()) tempInTargetDir.delete()
            FileInputStream(stagingFile).use { input ->
                FileOutputStream(tempInTargetDir).use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            }
            if (tempInTargetDir.length() != stagingFile.length()) {
                tempInTargetDir.delete()
                throw IllegalStateException("Backup copy size mismatch")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempInTargetDir.renameTo(targetFile)) {
                // Fallback direct copy if filesystem forbids rename overwrite
                FileInputStream(tempInTargetDir).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                        output.fd.sync()
                    }
                }
                tempInTargetDir.delete()
            }
        } finally {
            stagingFile.delete()
            if (tempInTargetDir.exists()) tempInTargetDir.delete()
        }

        if (!targetFile.exists() || targetFile.length() <= 0L) {
            throw IllegalStateException("Failed to write verified backup file")
        }

        return persons.size + folders.size + debts.size
    }

    suspend fun createBackup(context: Context): File = withContext(Dispatchers.IO) {
        val backupDir = getBackupDirectory(context)
        val timestamp = System.currentTimeMillis()
        val filename = "${BACKUP_FILE_PREFIX}${dateFormat.format(Date(timestamp))}.sqlite"
        val destFile = File(backupDir, filename)
        val includeSettings = ThemeHelper.isIncludeSettingsInBackup(context)

        createVerifiedSnapshotToFile(
            context = context,
            targetFile = destFile,
            timestamp = timestamp,
            includeSettings = includeSettings
        )

        // Copy verified backup to custom SAF backup URI if configured
        val customUriStr = ThemeHelper.getCustomBackupUri(context)
        if (customUriStr != null) {
            try {
                val treeUri = Uri.parse(customUriStr)
                val docUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                )
                val newDocUri = android.provider.DocumentsContract.createDocument(
                    context.contentResolver,
                    docUri,
                    "application/x-sqlite3",
                    filename
                )
                if (newDocUri != null) {
                    var bytesCopied = 0L
                    try {
                        context.contentResolver.openOutputStream(newDocUri)?.use { out ->
                            FileInputStream(destFile).use { input ->
                                bytesCopied = input.copyTo(out)
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (bytesCopied != destFile.length()) {
                        try {
                            android.provider.DocumentsContract.deleteDocument(context.contentResolver, newDocUri)
                        } catch (_: Exception) {}
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Prune old backups ONLY AFTER the new backup is written, verified, and copied
        pruneOldBackups(context, protectedFileName = filename)
        ThemeHelper.setLastLocalBackupTime(context, timestamp)
        destFile
    }

    suspend fun createBackupToUri(context: Context, uri: Uri): Result<BackupInspection> = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val tempFile = File(context.cacheDir, "export_backup_${timestamp}.sqlite")
        try {
            val includeSettings = ThemeHelper.isIncludeSettingsInBackup(context)
            createVerifiedSnapshotToFile(
                context = context,
                targetFile = tempFile,
                timestamp = timestamp,
                includeSettings = includeSettings
            )
            var bytesWritten = 0L
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    bytesWritten = input.copyTo(out)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open destination file for writing"))

            if (bytesWritten != tempFile.length()) {
                return@withContext Result.failure(IllegalStateException("Exported file size mismatch ($bytesWritten vs ${tempFile.length()} bytes)"))
            }
            Result.success(inspectSqliteFileInternal(tempFile))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempFile.delete()
        }
    }

    suspend fun createPreRestoreSafetySnapshot(context: Context): File? = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            val hasAnyData = db.withTransaction {
                db.personDao().getAllPersonsIncludingDeletedAndArchived().isNotEmpty() ||
                    db.folderDao().getAllFoldersIncludingDeletedAndArchived().isNotEmpty() ||
                    db.debtPaybackDao().getAllItemsIncludingDeleted().isNotEmpty()
            }
            if (!hasAnyData) return@withContext null

            val safetyFile = getPreRestoreSafetyBackupFile(context)
            createVerifiedSnapshotToFile(
                context = context,
                targetFile = safetyFile,
                timestamp = System.currentTimeMillis(),
                includeSettings = true
            )
            safetyFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun suggestDebtRecordBackupFileName(): String {
        val ts = System.currentTimeMillis()
        return "${DEBTRECORD_FILE_PREFIX}${debtRecordDateFormat.format(Date(ts))}.sqlite"
    }

    suspend fun hasMultipleCurrencies(context: Context): Boolean = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val defaultCode = CurrencyHelper.getSelectedCurrency(context).code.uppercase(Locale.ROOT)
        val codes = db.debtPaybackDao().getAllItemsIncludingDeleted()
            .filter { !it.isDeleted }
            .map { (it.currencyCode?.trim()?.takeIf { c -> c.isNotEmpty() } ?: defaultCode).uppercase(Locale.ROOT) }
            .toSet()
        codes.size > 1
    }

    /**
     * Exports a standalone DebtRecord-compatible SQLite file matching the exact schema:
     * - PRAGMA user_version = 4
     * - PRAGMA journal_mode = delete
     * - Tables: person(id, name, profile_img_color_index, address, phone)
     *           debt_payback(id, person_id, amount, date [unix seconds], is_debt, note)
     * - Indexes: idx_debt_payback_perf, idx_debt_payback_person, idx_person_search, name_index
     * Never writes to or modifies the app's active backup folder.
     */
    suspend fun createDebtRecordBackupToUri(context: Context, uri: Uri): Result<BackupInspection> = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val tempFile = File(context.cacheDir, "debtrecord_export_${timestamp}.sqlite")
        if (tempFile.exists()) tempFile.delete()
        try {
            val db = AppDatabase.getInstance(context)
            val snapshot = db.withTransaction {
                Pair(
                    db.personDao().getAllPersonsIncludingDeletedAndArchived().filter { !it.isDeleted },
                    db.debtPaybackDao().getAllItemsIncludingDeleted().filter { !it.isDeleted }
                )
            }
            val persons = snapshot.first
            val validPersonIds = persons.map { it.id }.toSet()
            val debts = snapshot.second.filter { it.personId in validPersonIds }

            val outDb = SQLiteDatabase.openOrCreateDatabase(tempFile, null)
            try {
                outDb.rawQuery("PRAGMA journal_mode=DELETE", null).use { it.moveToFirst() }
                outDb.execSQL(
                    """
                    CREATE TABLE "person" ("id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, "name" TEXT NOT NULL, "profile_img_color_index" INTEGER NOT NULL, "address" TEXT, "phone" TEXT)
                    """.trimIndent()
                )
                outDb.execSQL(
                    """
                    CREATE TABLE "debt_payback" ("id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, "person_id" INTEGER NOT NULL, "amount" REAL NOT NULL, "date" INTEGER NOT NULL, "is_debt" INTEGER NOT NULL, "note" TEXT, CONSTRAINT fk_persons FOREIGN KEY(person_id)REFERENCES person(id)ON DELETE CASCADE)
                    """.trimIndent()
                )
                outDb.execSQL("CREATE INDEX idx_person_search ON person (phone, address)")
                outDb.execSQL("CREATE INDEX idx_debt_payback_perf ON debt_payback (person_id, is_debt, date)")
                outDb.execSQL("CREATE INDEX idx_debt_payback_person ON debt_payback (person_id)")
                outDb.execSQL("CREATE INDEX name_index ON person (name)")

                outDb.beginTransaction()
                try {
                    val pStmt = outDb.compileStatement(
                        "INSERT INTO person (id, name, profile_img_color_index, address, phone) VALUES (?, ?, ?, ?, ?)"
                    )
                    persons.sortedBy { it.id }.forEach { p ->
                        pStmt.clearBindings()
                        pStmt.bindLong(1, p.id)
                        pStmt.bindString(2, p.name)
                        pStmt.bindLong(3, p.profileImgColorIndex.toLong())
                        pStmt.bindString(4, p.address ?: "")
                        pStmt.bindString(5, p.phone ?: "")
                        pStmt.executeInsert()
                    }
                    pStmt.close()

                    val dStmt = outDb.compileStatement(
                        "INSERT INTO debt_payback (id, person_id, amount, date, is_debt, note) VALUES (?, ?, ?, ?, ?, ?)"
                    )
                    debts.sortedBy { it.id }.forEach { d ->
                        dStmt.clearBindings()
                        dStmt.bindLong(1, d.id)
                        dStmt.bindLong(2, d.personId)
                        dStmt.bindDouble(3, kotlin.math.abs(d.amount))
                        val epochSeconds = if (d.date > 99_999_999_999L) d.date / 1000L else d.date
                        dStmt.bindLong(4, epochSeconds)
                        val dbIsDebt = if (d.amount < 0 || d.isDebt == 1) 1L else 0L
                        dStmt.bindLong(5, dbIsDebt)
                        dStmt.bindString(6, d.note ?: "")
                        dStmt.executeInsert()
                    }
                    dStmt.close()

                    outDb.version = 4
                    outDb.setTransactionSuccessful()
                } finally {
                    outDb.endTransaction()
                }
            } finally {
                outDb.close()
            }

            val inspection = inspectSqliteFileInternal(tempFile)
            if (!inspection.isValid || !inspection.integrityOk ||
                inspection.personCount != persons.size || inspection.debtCount != debts.size
            ) {
                return@withContext Result.failure(IllegalStateException("DebtRecord export verification failed"))
            }

            var bytesWritten = 0L
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    bytesWritten = input.copyTo(out)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open destination file for writing"))

            if (bytesWritten != tempFile.length()) {
                return@withContext Result.failure(IllegalStateException("Exported file size mismatch ($bytesWritten vs ${tempFile.length()} bytes)"))
            }
            Result.success(inspection)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempFile.delete()
        }
    }

    fun getLocalRecycleBinDirectory(context: Context): File {
        val dir = File(getBackupDirectory(context), LOCAL_RECYCLE_BIN_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun isAppBackupFileName(name: String, insideDedicatedFolder: Boolean): Boolean {
        if (name == ".nomedia" || name.startsWith(".tmp_")) return false
        val lower = name.lowercase(Locale.US)
        if (lower.startsWith(BACKUP_FILE_PREFIX)) return true
        if (lower.startsWith(DEBTRECORD_FILE_PREFIX.lowercase(Locale.US))) return true
        if (!insideDedicatedFolder) return false
        return lower.endsWith(".sqlite") ||
            lower.endsWith(".db") ||
            lower.endsWith(".json") ||
            lower.endsWith(".bak")
    }

    private fun moveFileToLocalRecycleBin(context: Context, source: File, recycleDir: File): Boolean {
        if (!source.exists() || !source.isFile) return false
        if (!recycleDir.exists()) recycleDir.mkdirs()
        var target = File(recycleDir, buildRecycledFileName(source.name, System.currentTimeMillis()))
        var bump = 1L
        while (target.exists()) {
            target = File(recycleDir, buildRecycledFileName(source.name, System.currentTimeMillis() + bump))
            bump++
        }
        return try {
            if (source.renameTo(target)) {
                true
            } else {
                FileInputStream(source).use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output)
                        output.fd.sync()
                    }
                }
                if (target.length() == source.length()) {
                    forceDeleteFile(context, source)
                    true
                } else {
                    target.delete()
                    false
                }
            }
        } catch (_: Exception) {
            if (target.exists() && target.length() != source.length()) target.delete()
            false
        }
    }

    /**
     * Counts ONLY app-owned backup files (and recycled backups) inside [folderPath].
     * Never touches unrelated user files.
     */
    fun countAppBackupsInFolder(folderPath: String): Int {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return 0
        val activeCount = dir.listFiles { f ->
            f.isFile && isAppBackupFileName(f.name, insideDedicatedFolder = false)
        }?.size ?: 0
        val recycleDir = File(dir, LOCAL_RECYCLE_BIN_DIR)
        val recycledCount = if (recycleDir.exists() && recycleDir.isDirectory) {
            recycleDir.listFiles { f -> f.isFile && f.name.startsWith(RECYCLED_PREFIX) }?.size ?: 0
        } else 0
        return activeCount + recycledCount
    }

    /**
     * Deletes ONLY app-owned backup files (and app recycle bin entries) inside [folderPath]
     * when the user explicitly confirms deleting old backups after changing backup folder.
     * Unrelated user files and the folder itself (if non-empty) are preserved.
     */
    fun deleteAppBackupsInFolder(context: Context, folderPath: String): Int {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return 0
        var deleted = 0
        dir.listFiles { f ->
            f.isFile && isAppBackupFileName(f.name, insideDedicatedFolder = false)
        }?.forEach { f ->
            if (forceDeleteFile(context, f)) deleted++
        }
        val recycleDir = File(dir, LOCAL_RECYCLE_BIN_DIR)
        if (recycleDir.exists() && recycleDir.isDirectory) {
            recycleDir.listFiles { f -> f.isFile && f.name.startsWith(RECYCLED_PREFIX) }?.forEach { f ->
                if (forceDeleteFile(context, f)) deleted++
            }
            if (recycleDir.listFiles().isNullOrEmpty()) {
                recycleDir.delete()
            }
        }
        return deleted
    }

    fun getRecycledLocalBackups(context: Context): List<RecycledBackupInfo> {
        val recycleDir = File(getBackupDirectory(context), LOCAL_RECYCLE_BIN_DIR)
        if (!recycleDir.exists() || !recycleDir.isDirectory) return emptyList()
        val files = recycleDir.listFiles { f -> f.isFile && f.length() > 0L && f.name.startsWith(RECYCLED_PREFIX) }
            ?: return emptyList()
        return files.mapNotNull { f ->
            val parsed = parseRecycledFileName(f.name) ?: return@mapNotNull null
            RecycledBackupInfo(
                originalName = parsed.second,
                recycledName = f.name,
                recycledAtMillis = parsed.first,
                sizeBytes = f.length(),
                isRemote = false,
                localFile = f
            )
        }.sortedByDescending { it.recycledAtMillis }
    }

    fun restoreRecycledLocalBackup(context: Context, info: RecycledBackupInfo): Boolean {
        val src = info.localFile ?: return false
        if (!src.exists()) return false
        val backupDir = getBackupDirectory(context)
        if (!backupDir.exists()) backupDir.mkdirs()
        val dest = File(backupDir, info.originalName)
        return try {
            if (dest.exists()) {
                // Keep existing file safely with a unique name instead of overwriting it
                val dot = info.originalName.lastIndexOf('.')
                val base = if (dot > 0) info.originalName.substring(0, dot) else info.originalName
                val ext = if (dot > 0) info.originalName.substring(dot) else ""
                val alt = File(backupDir, "${base}_restored_${System.currentTimeMillis()}$ext")
                src.renameTo(alt) || run {
                    src.copyTo(alt, overwrite = false)
                    forceDeleteFile(context, src)
                }
            } else {
                src.renameTo(dest) || run {
                    src.copyTo(dest, overwrite = false)
                    forceDeleteFile(context, src)
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    fun deleteRecycledLocalBackupPermanently(context: Context, info: RecycledBackupInfo): Boolean {
        val src = info.localFile ?: return false
        return forceDeleteFile(context, src)
    }

    fun emptyLocalBackupRecycleBin(context: Context): Int {
        val items = getRecycledLocalBackups(context)
        var deleted = 0
        items.forEach { if (deleteRecycledLocalBackupPermanently(context, it)) deleted++ }
        return deleted
    }

    /**
     * Strictly scoped to the SINGLE active backup folder (`getBackupDirectory(context)`).
     * Never touches old folders, custom export URIs, or unrelated files.
     * - Removes 0-byte corrupted temp/backup files created by this app.
     * - Moves valid backups beyond `maxRetainedBackups` into `<backupDir>/.recycle_bin/`.
     * - Permanently deletes recycled backups older than `backupRecycleBinDays` (default 30 days).
     */
    fun pruneOldBackups(
        context: Context,
        targetExtension: String? = null,
        targetKeepOverride: Int? = null,
        protectedFileName: String? = null
    ): Int {
        val max = ThemeHelper.getMaxRetainedBackups(context)
        val recycleRetentionDays = ThemeHelper.getBackupRecycleBinDays(context)
        val cutoffMillis = System.currentTimeMillis() - recycleRetentionDays.toLong() * 86_400_000L

        val activeDir = getBackupDirectory(context)
        if (!activeDir.exists() || !activeDir.isDirectory) return 0
        val recycleDir = File(activeDir, LOCAL_RECYCLE_BIN_DIR)

        // Only scan app-owned backup files inside the SINGLE active backup directory
        val allBackupFiles = activeDir.listFiles { f ->
            f.isFile && isAppBackupFileName(f.name, insideDedicatedFolder = false)
        }?.toList() ?: emptyList()

        var affectedCount = 0
        val scannedPathsToNotify = mutableListOf<String>()

        // Step 1: Purge 0-byte zombie files belonging to this app inside active folder
        for (f in allBackupFiles) {
            if (f.name == protectedFileName) continue
            if (f.exists() && f.length() == 0L) {
                val path = f.absolutePath
                if (forceDeleteFile(context, f)) {
                    affectedCount++
                    scannedPathsToNotify.add(path)
                }
            }
        }

        // Step 2: Move valid backups exceeding maxRetainedBackups into `.recycle_bin`
        val validBackups = allBackupFiles.filter { it.exists() && it.length() > 0L }
        val groupedByExt = validBackups.groupBy { it.extension.lowercase(Locale.US) }

        for ((ext, files) in groupedByExt) {
            val sorted = files.sortedWith { a, b ->
                val timeA = extractTimestampFromFilename(a.name).let {
                    if (it > 0L) it else if (a.lastModified() > 1_000_000_000L) a.lastModified() else 0L
                }
                val timeB = extractTimestampFromFilename(b.name).let {
                    if (it > 0L) it else if (b.lastModified() > 1_000_000_000L) b.lastModified() else 0L
                }
                if (timeA != timeB) timeB.compareTo(timeA) else b.name.lowercase(Locale.US).compareTo(a.name.lowercase(Locale.US))
            }
            val effectiveKeep = if (targetKeepOverride != null && (targetExtension == null || targetExtension.equals(ext, ignoreCase = true))) {
                targetKeepOverride
            } else if (max > 0) max else Int.MAX_VALUE

            if (sorted.size > effectiveKeep) {
                var kept = 0
                for (f in sorted) {
                    if (f.name == protectedFileName || kept < effectiveKeep) {
                        kept++
                    } else {
                        val path = f.absolutePath
                        if (moveFileToLocalRecycleBin(context, f, recycleDir)) {
                            affectedCount++
                            scannedPathsToNotify.add(path)
                        }
                    }
                }
            }
        }

        // Step 3: Permanently delete expired backups inside `.recycle_bin` (older than N days)
        //         and enforce per-day cap if enabled (default: 2 per day).
        if (recycleDir.exists() && recycleDir.isDirectory) {
            val recycledFiles = recycleDir.listFiles { f -> f.isFile && f.name.startsWith(RECYCLED_PREFIX) }?.toList() ?: emptyList()
            val toDeleteFiles = LinkedHashSet<File>()
            val remainingFiles = mutableListOf<Pair<File, Long>>()

            recycledFiles.forEach { rf ->
                val recycledAt = parseRecycledFileName(rf.name)?.first ?: rf.lastModified()
                if (recycledAt in 1L..cutoffMillis) {
                    toDeleteFiles.add(rf)
                } else {
                    remainingFiles.add(rf to recycledAt)
                }
            }

            if (ThemeHelper.isBackupRecycleDailyLimitEnabled(context)) {
                val maxPerDay = ThemeHelper.getBackupRecycleMaxPerDay(context)
                val excess = PersonAutoDeleteHelper.findExcessRecycledPerDay(
                    entries = remainingFiles.map { (file, ts) ->
                        PersonAutoDeleteHelper.RecycledEntryRef(file, ts, file.name)
                    },
                    maxPerDay = maxPerDay
                )
                toDeleteFiles.addAll(excess)
            }

            toDeleteFiles.forEach { rf ->
                val path = rf.absolutePath
                if (forceDeleteFile(context, rf)) {
                    affectedCount++
                    scannedPathsToNotify.add(path)
                }
            }
        }

        if (scannedPathsToNotify.isNotEmpty()) {
            try {
                android.media.MediaScannerConnection.scanFile(
                    context.applicationContext,
                    scannedPathsToNotify.toTypedArray(),
                    null
                ) { _, _ -> }
            } catch (_: Exception) {}
        }

        return affectedCount
    }

    fun forceDeleteFile(context: Context, f: File): Boolean {
        if (!f.exists()) return true

        try {
            f.setWritable(true, false)
            if (f.delete()) {
                try {
                    File("${f.absolutePath}-journal").delete()
                    File("${f.absolutePath}-wal").delete()
                    File("${f.absolutePath}-shm").delete()
                } catch (_: Exception) {}
                return true
            }
        } catch (_: Exception) {}

        try {
            File("${f.absolutePath}-journal").delete()
            File("${f.absolutePath}-wal").delete()
            File("${f.absolutePath}-shm").delete()
        } catch (_: Exception) {}

        try {
            val resolver = context.contentResolver
            val filesUri = android.provider.MediaStore.Files.getContentUri("external")
            resolver.query(
                filesUri,
                arrayOf(android.provider.MediaStore.MediaColumns._ID),
                "${android.provider.MediaStore.MediaColumns.DATA} = ?",
                arrayOf(f.absolutePath),
                null
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns._ID)
                while (c.moveToNext()) {
                    val itemUri = android.content.ContentUris.withAppendedId(filesUri, c.getLong(idCol))
                    try {
                        resolver.delete(itemUri, null, null)
                    } catch (_: Exception) {}
                }
            }
            if (!f.exists()) return true
        } catch (_: Exception) {}

        return !f.exists()
    }

    fun getZeroByteFiles(context: Context): List<File> {
        val backupDir = getBackupDirectory(context)
        return backupDir.listFiles { f -> f.isFile && f.length() == 0L }?.toList() ?: emptyList()
    }

    fun extractTimestampFromFilename(name: String): Long {
        return try {
            val r1 = Regex("""(\d{4})-(\d{2})-(\d{2})_(\d{2})-(\d{2})-(\d{2})""")
            val m1 = r1.find(name)
            if (m1 != null) {
                val cal = java.util.Calendar.getInstance()
                cal.set(
                    m1.groupValues[1].toInt(), m1.groupValues[2].toInt() - 1, m1.groupValues[3].toInt(),
                    m1.groupValues[4].toInt(), m1.groupValues[5].toInt(), m1.groupValues[6].toInt()
                )
                return cal.timeInMillis
            }
            val r2 = Regex("""(\d{4})(\d{2})(\d{2})_?(\d{2})(\d{2})(\d{2})""")
            val m2 = r2.find(name)
            if (m2 != null) {
                val cal = java.util.Calendar.getInstance()
                cal.set(
                    m2.groupValues[1].toInt(), m2.groupValues[2].toInt() - 1, m2.groupValues[3].toInt(),
                    m2.groupValues[4].toInt(), m2.groupValues[5].toInt(), m2.groupValues[6].toInt()
                )
                return cal.timeInMillis
            }
            val r3 = Regex("""(\d{4})-(\d{2})-(\d{2})""")
            val m3 = r3.find(name)
            if (m3 != null) {
                val cal = java.util.Calendar.getInstance()
                cal.set(m3.groupValues[1].toInt(), m3.groupValues[2].toInt() - 1, m3.groupValues[3].toInt(), 0, 0, 0)
                return cal.timeInMillis
            }
            val r4 = Regex("""\b(1[67]\d{11})\b""")
            val m4 = r4.find(name)
            if (m4 != null) {
                return m4.groupValues[1].toLong()
            }
            0L
        } catch (_: Exception) {
            0L
        }
    }

    // Read-only listing: NEVER deletes files as a side effect of viewing the backup list.
    fun getLocalBackups(context: Context): List<BackupFileInfo> {
        val backupDir = getBackupDirectory(context)
        val isDedicated = backupDir.name.equals("IOU_Backups", ignoreCase = true) ||
            backupDir.name.equals("Backups", ignoreCase = true)
        val files = backupDir.listFiles { f ->
            f.isFile && f.length() > 0L && isAppBackupFileName(f.name, isDedicated)
        } ?: return emptyList()

        return files.sortedWith { a, b ->
            val timeA = extractTimestampFromFilename(a.name).takeIf { it > 0L } ?: a.lastModified()
            val timeB = extractTimestampFromFilename(b.name).takeIf { it > 0L } ?: b.lastModified()
            timeB.compareTo(timeA)
        }.map { file ->
            val ts = extractTimestampFromFilename(file.name).takeIf { it > 0L } ?: file.lastModified()
            BackupFileInfo(
                file = file,
                name = file.name,
                formattedDate = IouDatePickerDefaults.sanitizeMonthText(displayDateFormat.format(Date(ts))),
                sizeBytes = file.length(),
                timestamp = ts
            )
        }
    }

    private fun readTimestampMillis(raw: Long): Long {
        return when {
            raw in 1L..99_999_999_999L -> raw * 1000L
            raw <= 0L -> System.currentTimeMillis()
            else -> raw
        }
    }

    private fun readNullableTimestampMillis(raw: Long?): Long? {
        if (raw == null || raw <= 0L) return null
        return if (raw in 1L..99_999_999_999L) raw * 1000L else raw
    }

    private fun Cursor.getLongOrDefault(name: String, default: Long = 0L): Long {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else default
    }

    private fun Cursor.getNullableLong(name: String): Long? {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else null
    }

    private fun Cursor.getIntOrDefault(name: String, default: Int = 0): Int {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else default
    }

    private fun Cursor.getNullableInt(name: String): Int? {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else null
    }

    private fun Cursor.getBoolOrDefault(name: String, default: Boolean = false): Boolean {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) != 0 else default
    }

    private fun Cursor.getNullableString(name: String): String? {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else null
    }

    private fun tableHasColumn(db: SQLiteDatabase, table: String, column: String): Boolean {
        return db.rawQuery("PRAGMA table_info(\"$table\")", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            var found = false
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx).equals(column, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        }
    }

    private fun tableExists(db: SQLiteDatabase, table: String): Boolean {
        return db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(table)
        ).use { it.moveToFirst() }
    }

    suspend fun inspectBackupFile(file: File): BackupInspection = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 0L) {
            return@withContext BackupInspection(
                isValid = false,
                format = "INVALID",
                errorMessage = "Backup file is missing or empty"
            )
        }
        if (isSqliteFile(file)) {
            inspectSqliteFileInternal(file)
        } else {
            val content = try {
                file.readText(Charsets.UTF_8)
            } catch (e: Exception) {
                return@withContext BackupInspection(
                    isValid = false,
                    format = "INVALID",
                    errorMessage = "Unrecognized or unreadable backup file"
                )
            }
            inspectJsonStringInternal(content)
        }
    }

    suspend fun inspectBackupUri(context: Context, uri: Uri): BackupInspection = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.tmp")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext BackupInspection(
                isValid = false,
                format = "INVALID",
                errorMessage = "Could not open selected backup file"
            )
            inspectBackupFile(tempFile)
        } catch (e: Exception) {
            BackupInspection(
                isValid = false,
                format = "INVALID",
                errorMessage = e.message ?: "Failed to read backup file"
            )
        } finally {
            tempFile.delete()
        }
    }

    private fun inspectSqliteFileInternal(file: File): BackupInspection {
        if (!isSqliteFile(file)) {
            return BackupInspection(
                isValid = false,
                format = "INVALID",
                errorMessage = "File is not a valid SQLite backup"
            )
        }
        var db: SQLiteDatabase? = null
        return try {
            db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val quickCheck = db.rawQuery("PRAGMA quick_check", null).use { c ->
                if (c.moveToFirst()) c.getString(0) else "error"
            }
            val integrityOk = quickCheck.equals("ok", ignoreCase = true)
            if (!integrityOk) {
                return BackupInspection(
                    isValid = false,
                    format = "SQLITE_CORRUPT",
                    integrityOk = false,
                    errorMessage = "Backup database failed integrity check ($quickCheck)"
                )
            }
            if (!tableExists(db, "person") || !tableExists(db, "debt_payback")) {
                return BackupInspection(
                    isValid = false,
                    format = "INVALID",
                    integrityOk = true,
                    errorMessage = "Backup file is missing required IOU tables"
                )
            }

            val hasFolderTable = tableExists(db, "iou_folder")
            val hasSettingsTable = tableExists(db, "app_settings")
            val hasFolderIdCol = tableHasColumn(db, "debt_payback", "folder_id")
            val hasRecurringCol = tableHasColumn(db, "debt_payback", "is_recurring")
            val hasPersonIdOnFolder = hasFolderTable && tableHasColumn(db, "iou_folder", "person_id")
            val hasFullSchema = hasFolderTable && hasFolderIdCol && hasRecurringCol && hasPersonIdOnFolder

            val personCount = db.rawQuery("SELECT COUNT(*) FROM person", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            val folderCount = if (hasFolderTable) {
                db.rawQuery("SELECT COUNT(*) FROM iou_folder", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val debtCount = db.rawQuery("SELECT COUNT(*) FROM debt_payback", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            val recurringCount = if (hasRecurringCol) {
                db.rawQuery("SELECT COUNT(*) FROM debt_payback WHERE is_recurring = 1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val archivedPersons = if (tableHasColumn(db, "person", "is_archived")) {
                db.rawQuery("SELECT COUNT(*) FROM person WHERE is_archived = 1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val archivedFolders = if (hasFolderTable && tableHasColumn(db, "iou_folder", "is_archived")) {
                db.rawQuery("SELECT COUNT(*) FROM iou_folder WHERE is_archived = 1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val deletedPersons = if (tableHasColumn(db, "person", "is_deleted")) {
                db.rawQuery("SELECT COUNT(*) FROM person WHERE is_deleted = 1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val deletedDebts = if (tableHasColumn(db, "debt_payback", "is_deleted")) {
                db.rawQuery("SELECT COUNT(*) FROM debt_payback WHERE is_deleted = 1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val deletedFolders = if (hasFolderTable && tableHasColumn(db, "iou_folder", "is_deleted")) {
                db.rawQuery("SELECT COUNT(*) FROM iou_folder WHERE is_deleted = 1", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0
            val settingsCount = if (hasSettingsTable) {
                db.rawQuery("SELECT COUNT(*) FROM app_settings", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            } else 0

            val isDebtRecordFormat = !hasFolderTable && !hasFolderIdCol && !hasRecurringCol &&
                !tableHasColumn(db, "person", "is_pinned") &&
                !tableHasColumn(db, "debt_payback", "is_pinned")

            val warnings = mutableListOf<String>()
            val detectedFormat = when {
                hasFullSchema -> "SQLITE_FULL"
                isDebtRecordFormat -> "SQLITE_DEBTRECORD"
                else -> "SQLITE_LEGACY"
            }
            if (isDebtRecordFormat) {
                warnings.add("DebtRecord format: imports contacts (including colors, phone & address) and debts/payments. Folders, pins, favorites, recurring schedules, archive, Recycle Bin, multi-currency codes, and settings are not in this format.")
            } else if (!hasFullSchema) {
                warnings.add("Legacy backup format: missing folder links or recurring schedule fields.")
            }
            if (!isDebtRecordFormat && (!hasSettingsTable || settingsCount == 0)) {
                warnings.add("No app settings stored inside this backup.")
            }

            BackupInspection(
                isValid = true,
                format = detectedFormat,
                personCount = personCount,
                folderCount = folderCount,
                debtCount = debtCount,
                recurringCount = recurringCount,
                archivedCount = archivedPersons + archivedFolders,
                recycleBinCount = deletedPersons + deletedDebts + deletedFolders,
                settingsCount = settingsCount,
                hasFullSchema = hasFullSchema,
                integrityOk = true,
                warnings = warnings
            )
        } catch (e: Exception) {
            BackupInspection(
                isValid = false,
                format = "INVALID",
                integrityOk = false,
                errorMessage = e.message ?: "Failed to inspect SQLite backup"
            )
        } finally {
            db?.close()
        }
    }

    private fun inspectJsonStringInternal(jsonStr: String): BackupInspection {
        return try {
            val root = JSONObject(jsonStr)
            val persons = root.optJSONArray("persons") ?: JSONArray()
            val debts = root.optJSONArray("debts") ?: JSONArray()
            val folders = root.optJSONArray("folders") ?: JSONArray()
            val settings = root.optJSONObject("settings")
            val version = root.optInt("version", 1)

            var recurringCount = 0
            var deletedCount = 0
            var archivedCount = 0
            for (i in 0 until debts.length()) {
                val obj = debts.getJSONObject(i)
                if (obj.optBoolean("isRecurring", false)) recurringCount++
                if (obj.optBoolean("isDeleted", false)) deletedCount++
            }
            for (i in 0 until persons.length()) {
                val obj = persons.getJSONObject(i)
                if (obj.optBoolean("isArchived", false)) archivedCount++
                if (obj.optBoolean("isDeleted", false)) deletedCount++
            }
            for (i in 0 until folders.length()) {
                val obj = folders.getJSONObject(i)
                if (obj.optBoolean("isArchived", false)) archivedCount++
                if (obj.optBoolean("isDeleted", false)) deletedCount++
            }
            val settingsCount = settings?.length() ?: 0
            val hasFullSchema = version >= 3
            val warnings = mutableListOf<String>()
            if (!hasFullSchema) {
                warnings.add("Legacy JSON backup: may be missing folder links or recurring schedule fields.")
            }
            if (settingsCount == 0) {
                warnings.add("No app settings stored inside this backup.")
            }
            BackupInspection(
                isValid = true,
                format = if (hasFullSchema) "JSON_FULL" else "JSON_LEGACY",
                personCount = persons.length(),
                folderCount = folders.length(),
                debtCount = debts.length(),
                recurringCount = recurringCount,
                archivedCount = archivedCount,
                recycleBinCount = deletedCount,
                settingsCount = settingsCount,
                hasFullSchema = hasFullSchema,
                integrityOk = true,
                warnings = warnings
            )
        } catch (e: Exception) {
            BackupInspection(
                isValid = false,
                format = "INVALID",
                integrityOk = false,
                errorMessage = "Invalid JSON backup: ${e.message}"
            )
        }
    }

    suspend fun restoreFromSqliteFileDetailed(
        context: Context,
        sqliteFile: File,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): RestoreReport = withContext(Dispatchers.IO) {
        val inspection = inspectSqliteFileInternal(sqliteFile)
        if (!inspection.isValid) {
            return@withContext RestoreReport(
                success = false,
                errorMessage = inspection.errorMessage ?: "Invalid backup file"
            )
        }

        val inDb = SQLiteDatabase.openDatabase(sqliteFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        val personList = mutableListOf<PersonEntity>()
        val debtList = mutableListOf<DebtPaybackEntity>()
        val folderList = mutableListOf<FolderEntity>()
        val settingsMap = LinkedHashMap<String, String>()
        var expectedChecksum: String? = null

        try {
            inDb.rawQuery("SELECT * FROM person", null).use { cursor ->
                while (cursor.moveToNext()) {
                    personList.add(
                        PersonEntity(
                            id = cursor.getLongOrDefault("id"),
                            name = cursor.getNullableString("name") ?: "Contact",
                            profileImgColorIndex = cursor.getIntOrDefault("profile_img_color_index"),
                            address = cursor.getNullableString("address"),
                            phone = cursor.getNullableString("phone"),
                            folderId = cursor.getLongOrDefault("folder_id", 0L),
                            isPinned = cursor.getBoolOrDefault("is_pinned", false),
                            isPinnedBottom = cursor.getBoolOrDefault("is_pinned_bottom", false),
                            isFavorite = cursor.getBoolOrDefault("is_favorite", false),
                            isArchived = cursor.getBoolOrDefault("is_archived", false),
                            isDeleted = cursor.getBoolOrDefault("is_deleted", false),
                            deletedTimestamp = cursor.getLongOrDefault("deleted_timestamp", 0L),
                            createdAt = cursor.getLongOrDefault("created_at", 0L),
                            autoDeleteDays = cursor.getIntOrDefault("auto_delete_days", 0)
                        )
                    )
                }
            }

            inDb.rawQuery("SELECT * FROM debt_payback", null).use { cursor ->
                val hasDateMillis = cursor.getColumnIndex("date_millis") >= 0
                while (cursor.moveToNext()) {
                    val amtIdx = cursor.getColumnIndex("amount")
                    val rawAmount = if (amtIdx >= 0 && !cursor.isNull(amtIdx)) cursor.getDouble(amtIdx) else 0.0
                    val rawIsDebt = cursor.getIntOrDefault("is_debt", 1)
                    val rawDateMillisCol = if (hasDateMillis) cursor.getNullableLong("date_millis") else null
                    val normalizedDate = when {
                        rawDateMillisCol != null -> canonicalizeDateMillis(rawDateMillisCol)
                        else -> readTimestampMillis(cursor.getLongOrDefault("date", 0L))
                    }
                    val signedAmount = when {
                        rawAmount == 0.0 -> 0.0
                        rawIsDebt == 1 -> -kotlin.math.abs(rawAmount)
                        else -> kotlin.math.abs(rawAmount)
                    }
                    debtList.add(
                        DebtPaybackEntity(
                            id = cursor.getLongOrDefault("id"),
                            personId = cursor.getLongOrDefault("person_id"),
                            folderId = cursor.getLongOrDefault("folder_id", 0L),
                            amount = signedAmount,
                            date = normalizedDate,
                            isDebt = rawIsDebt,
                            note = cursor.getNullableString("note"),
                            currencyCode = cursor.getNullableString("currency_code"),
                            isPinned = cursor.getBoolOrDefault("is_pinned", false),
                            isPinnedBottom = cursor.getBoolOrDefault("is_pinned_bottom", false),
                            isDeleted = cursor.getBoolOrDefault("is_deleted", false),
                            deletedTimestamp = cursor.getLongOrDefault("deleted_timestamp", 0L),
                            isRecurring = cursor.getBoolOrDefault("is_recurring", false),
                            recurrenceInterval = cursor.getNullableString("recurrence_interval"),
                            recurrenceEndType = cursor.getNullableString("recurrence_end_type"),
                            recurrenceEndDate = readNullableTimestampMillis(cursor.getNullableLong("recurrence_end_date")),
                            recurrenceMaxCount = cursor.getNullableInt("recurrence_max_count"),
                            isRecurrenceActive = cursor.getBoolOrDefault("is_recurrence_active", true),
                            recurrenceSeriesId = cursor.getNullableLong("recurrence_series_id"),
                            recurrenceInstanceDay = cursor.getNullableLong("recurrence_instance_day"),
                            recurrenceLastGeneratedDay = cursor.getNullableLong("recurrence_last_generated_day")
                        )
                    )
                }
            }

            if (tableExists(inDb, "iou_folder")) {
                inDb.rawQuery("SELECT * FROM iou_folder", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        folderList.add(
                            FolderEntity(
                                id = cursor.getLongOrDefault("id"),
                                name = cursor.getNullableString("name") ?: "Folder",
                                colorIndex = cursor.getIntOrDefault("color_index", 0),
                                iconIndex = cursor.getIntOrDefault("icon_index", 0),
                                parentFolderId = cursor.getNullableLong("parent_folder_id"),
                                personId = cursor.getLongOrDefault("person_id", 0L),
                                isPinned = cursor.getBoolOrDefault("is_pinned", false),
                                isPinnedBottom = cursor.getBoolOrDefault("is_pinned_bottom", false),
                                isArchived = cursor.getBoolOrDefault("is_archived", false),
                                isDeleted = cursor.getBoolOrDefault("is_deleted", false),
                                deletedTimestamp = cursor.getLongOrDefault("deleted_timestamp", 0L)
                            )
                        )
                    }
                }
            }

            if (tableExists(inDb, "app_settings")) {
                inDb.rawQuery("SELECT \"key\", \"value\" FROM app_settings", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val k = cursor.getString(0)
                        val v = cursor.getString(1)
                        if (k != null && v != null) {
                            settingsMap[k] = v
                        }
                    }
                }
            }

            if (tableExists(inDb, "backup_meta")) {
                inDb.rawQuery("SELECT \"key\", \"value\" FROM backup_meta WHERE \"key\" = 'checksum_sha256'", null).use { c ->
                    if (c.moveToFirst()) expectedChecksum = c.getString(0)
                }
            }
        } catch (e: Exception) {
            return@withContext RestoreReport(
                success = false,
                errorMessage = "Failed to read backup file: ${e.message}"
            )
        } finally {
            inDb.close()
        }

        // Verify SHA-256 checksum if present (protects against silent corruption/truncation)
        if (!expectedChecksum.isNullOrBlank()) {
            val actualChecksum = computeChecksum(personList, folderList, debtList, settingsMap)
            if (!actualChecksum.equals(expectedChecksum, ignoreCase = true)) {
                return@withContext RestoreReport(
                    success = false,
                    errorMessage = "Backup checksum mismatch — file may be corrupted or modified. Live data was NOT changed."
                )
            }
        }

        // Automatically take a pre-restore safety snapshot before modifying live database
        val safetyFile = createPreRestoreSafetySnapshot(context)
        val warnings = inspection.warnings.toMutableList()
        val appDb = AppDatabase.getInstance(context)

        try {
            applyRestoreToDatabase(
                appDb = appDb,
                personList = personList,
                folderList = folderList,
                debtList = debtList,
                merge = merge,
                warnings = warnings
            )
        } catch (e: Exception) {
            return@withContext RestoreReport(
                success = false,
                safetyBackupPath = safetyFile?.absolutePath,
                errorMessage = "Restore rolled back safely: ${e.message}"
            )
        }

        val settingsRestored = if (restoreSettings && settingsMap.isNotEmpty()) {
            ThemeHelper.restoreSettingsFromMap(context, settingsMap, replaceAll = !merge)
        } else 0

        val verifiedCounts = appDb.withTransaction {
            Triple(
                appDb.personDao().getAllPersonsIncludingDeletedAndArchived().size,
                appDb.folderDao().getAllFoldersIncludingDeletedAndArchived().size,
                appDb.debtPaybackDao().getAllItemsIncludingDeleted()
            )
        }

        RestoreReport(
            success = true,
            personCount = verifiedCounts.first,
            folderCount = verifiedCounts.second,
            debtCount = verifiedCounts.third.size,
            recurringCount = verifiedCounts.third.count { it.isRecurring && !it.isDeleted },
            settingsRestoredCount = settingsRestored,
            safetyBackupPath = safetyFile?.absolutePath,
            warnings = warnings
        )
    }

    private suspend fun applyRestoreToDatabase(
        appDb: AppDatabase,
        personList: List<PersonEntity>,
        folderList: List<FolderEntity>,
        debtList: List<DebtPaybackEntity>,
        merge: Boolean,
        warnings: MutableList<String>
    ) {
        if (!merge) {
            val validFolderIds = folderList.map { it.id }.toSet()
            val validPersonIds = personList.map { it.id }.toSet()

            var orphanedParents = 0
            var orphanedPersonFolders = 0
            var orphanedDebtFolders = 0
            var orphanedDebts = 0

            val sanitizedFolders = folderList.map { f ->
                val cleanParent = if (f.parentFolderId != null && f.parentFolderId !in validFolderIds) {
                    orphanedParents++
                    null
                } else f.parentFolderId
                val cleanPerson = if (f.personId > 0L && f.personId !in validPersonIds) {
                    orphanedPersonFolders++
                    0L
                } else f.personId
                f.copy(parentFolderId = cleanParent, personId = cleanPerson)
            }
            val sanitizedPersons = personList.map { p ->
                val cleanFolder = if (p.folderId > 0L && p.folderId !in validFolderIds) {
                    orphanedPersonFolders++
                    0L
                } else p.folderId
                p.copy(folderId = cleanFolder)
            }
            val sanitizedDebts = debtList.mapNotNull { d ->
                if (d.personId !in validPersonIds) {
                    orphanedDebts++
                    null
                } else {
                    val cleanFolder = if (d.folderId > 0L && d.folderId !in validFolderIds) {
                        orphanedDebtFolders++
                        0L
                    } else d.folderId
                    d.copy(folderId = cleanFolder)
                }
            }

            if (orphanedDebts > 0) warnings.add("Skipped $orphanedDebts orphaned transaction(s) with missing contact.")
            if (orphanedDebtFolders > 0) warnings.add("Reset folder link on $orphanedDebtFolders transaction(s) with missing folder.")
            if (orphanedParents > 0 || orphanedPersonFolders > 0) warnings.add("Cleaned invalid folder link(s).")

            appDb.withTransaction {
                appDb.debtPaybackDao().clearAll()
                appDb.personDao().clearAll()
                appDb.folderDao().clearAll()

                if (sanitizedFolders.isNotEmpty()) appDb.folderDao().insertAll(sanitizedFolders)
                if (sanitizedPersons.isNotEmpty()) appDb.personDao().insertAll(sanitizedPersons)
                if (sanitizedDebts.isNotEmpty()) appDb.debtPaybackDao().insertAll(sanitizedDebts)

                // Verify exact row counts inside the transaction before committing
                val actualP = appDb.personDao().getAllPersonsIncludingDeletedAndArchived().size
                val actualF = appDb.folderDao().getAllFoldersIncludingDeletedAndArchived().size
                val actualD = appDb.debtPaybackDao().getAllItemsIncludingDeleted().size
                if (actualP != sanitizedPersons.size || actualF != sanitizedFolders.size || actualD != sanitizedDebts.size) {
                    throw IllegalStateException("Post-restore verification mismatch (P:$actualP/${sanitizedPersons.size}, F:$actualF/${sanitizedFolders.size}, D:$actualD/${sanitizedDebts.size})")
                }
            }
        } else {
            appDb.withTransaction {
                val existingPersons = appDb.personDao().getAllPersonsIncludingDeletedAndArchived()
                val personIdMap = mutableMapOf<Long, Long>()

                personList.forEach { incomingPerson ->
                    val matched = existingPersons.find {
                        it.isDeleted == incomingPerson.isDeleted &&
                            it.name.trim().equals(incomingPerson.name.trim(), ignoreCase = true)
                    }
                    if (matched != null) {
                        personIdMap[incomingPerson.id] = matched.id
                    } else {
                        val insertedId = appDb.personDao().insert(incomingPerson.copy(id = 0, folderId = 0L))
                        personIdMap[incomingPerson.id] = insertedId
                    }
                }

                val existingFolders = appDb.folderDao().getAllFoldersIncludingDeletedAndArchived().toMutableList()
                val folderIdMap = mutableMapOf<Long, Long>()
                val pendingParentUpdates = mutableListOf<Pair<Long, Long>>()

                folderList.forEach { incomingFolder ->
                    val mappedPersonId = if (incomingFolder.personId > 0L) {
                        personIdMap[incomingFolder.personId] ?: 0L
                    } else 0L
                    val matched = existingFolders.find {
                        it.isDeleted == incomingFolder.isDeleted &&
                            it.personId == mappedPersonId &&
                            it.name.trim().equals(incomingFolder.name.trim(), ignoreCase = true)
                    }
                    val targetFolderId = if (matched != null) {
                        matched.id
                    } else {
                        val inserted = appDb.folderDao().insert(
                            incomingFolder.copy(id = 0L, personId = mappedPersonId, parentFolderId = null)
                        )
                        existingFolders.add(
                            incomingFolder.copy(id = inserted, personId = mappedPersonId, parentFolderId = null)
                        )
                        inserted
                    }
                    folderIdMap[incomingFolder.id] = targetFolderId
                    incomingFolder.parentFolderId?.let { oldParentId ->
                        pendingParentUpdates.add(targetFolderId to oldParentId)
                    }
                }

                pendingParentUpdates.forEach { (newFolderId, oldParentId) ->
                    val newParentId = folderIdMap[oldParentId]
                    if (newParentId != null && newParentId != newFolderId) {
                        val existing = appDb.folderDao().getFolderById(newFolderId)
                        if (existing != null && existing.parentFolderId == null) {
                            appDb.folderDao().update(existing.copy(parentFolderId = newParentId))
                        }
                    }
                }

                personList.forEach { incomingPerson ->
                    val mappedPersonId = personIdMap[incomingPerson.id] ?: return@forEach
                    val mappedFolderId = folderIdMap[incomingPerson.folderId] ?: 0L
                    if (mappedFolderId > 0L) {
                        val currentPerson = appDb.personDao().getPersonById(mappedPersonId)
                        if (currentPerson != null && currentPerson.folderId == 0L) {
                            appDb.personDao().updatePersonFolder(mappedPersonId, mappedFolderId)
                        }
                    }
                }

                val existingDebts = appDb.debtPaybackDao().getAllItemsIncludingDeleted()
                val seriesIdMap = mutableMapOf<Long, Long>()

                debtList.forEach { incomingDebt ->
                    val mappedPersonId = personIdMap[incomingDebt.personId] ?: return@forEach
                    val mappedFolderId = if (incomingDebt.folderId > 0L) {
                        folderIdMap[incomingDebt.folderId] ?: 0L
                    } else 0L
                    val isDuplicate = existingDebts.any {
                        it.personId == mappedPersonId &&
                            it.amount == incomingDebt.amount &&
                            it.date == incomingDebt.date &&
                            it.isDebt == incomingDebt.isDebt &&
                            it.note == incomingDebt.note &&
                            it.isDeleted == incomingDebt.isDeleted
                    }
                    if (!isDuplicate) {
                        val oldSeriesId = incomingDebt.recurrenceSeriesId
                        val mappedSeriesId = oldSeriesId?.let { seriesIdMap[it] }
                        val insertedId = appDb.debtPaybackDao().insert(
                            incomingDebt.copy(
                                id = 0L,
                                personId = mappedPersonId,
                                folderId = mappedFolderId,
                                recurrenceSeriesId = mappedSeriesId
                            )
                        )
                        if (oldSeriesId != null && mappedSeriesId == null) {
                            seriesIdMap[oldSeriesId] = insertedId
                            val day = incomingDebt.recurrenceInstanceDay
                                ?: RecurrenceScheduler.toDayKey(incomingDebt.date)
                            appDb.debtPaybackDao().stampSeriesIdentity(insertedId, insertedId, day)
                        }
                    }
                }
            }
        }
    }

    suspend fun restoreFromSqliteFile(
        context: Context,
        sqliteFile: File,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): Boolean = restoreFromSqliteFileDetailed(context, sqliteFile, merge, restoreSettings).success

    suspend fun restoreFromAnyUriDetailed(
        context: Context,
        uri: Uri,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): RestoreReport = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "temp_restore_${System.currentTimeMillis()}.tmp")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext RestoreReport(success = false, errorMessage = "Could not open selected file")

            if (tempFile.length() <= 0L) {
                return@withContext RestoreReport(success = false, errorMessage = "Selected backup file is empty")
            }

            if (isSqliteFile(tempFile)) {
                restoreFromSqliteFileDetailed(context, tempFile, merge, restoreSettings)
            } else {
                val jsonStr = tempFile.readText(Charsets.UTF_8)
                restoreFromJsonStringDetailed(context, jsonStr, merge, restoreSettings)
            }
        } catch (e: Exception) {
            RestoreReport(success = false, errorMessage = "Error reading backup file: ${e.message}")
        } finally {
            tempFile.delete()
        }
    }

    suspend fun restoreFromAnyUri(
        context: Context,
        uri: Uri,
        merge: Boolean = false,
        restoreSettings: Boolean = true,
        invertDebtPayment: Boolean = false,
        swapDirection: Boolean = false
    ): Boolean = restoreFromAnyUriDetailed(context, uri, merge, restoreSettings).success

    suspend fun restoreFromUri(
        context: Context,
        uri: Uri,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): Boolean = restoreFromAnyUriDetailed(context, uri, merge, restoreSettings).success

    suspend fun exportToJsonString(context: Context): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val snapshot = db.withTransaction {
            Triple(
                db.personDao().getAllPersonsIncludingDeletedAndArchived(),
                db.debtPaybackDao().getAllItemsIncludingDeleted(),
                db.folderDao().getAllFoldersIncludingDeletedAndArchived()
            )
        }
        val persons = snapshot.first
        val debts = snapshot.second
        val folders = snapshot.third
        val settings = if (ThemeHelper.isIncludeSettingsInBackup(context)) {
            ThemeHelper.getAllSettingsMap(context)
        } else emptyMap()

        val root = JSONObject()
        root.put("version", BACKUP_FORMAT_VERSION)
        root.put("timestamp", System.currentTimeMillis())

        val personsArray = JSONArray()
        persons.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("color", p.profileImgColorIndex)
            obj.put("phone", p.phone ?: "")
            obj.put("address", p.address ?: "")
            obj.put("folderId", p.folderId)
            obj.put("isPinned", p.isPinned)
            obj.put("isPinnedBottom", p.isPinnedBottom)
            obj.put("isFavorite", p.isFavorite)
            obj.put("isArchived", p.isArchived)
            obj.put("isDeleted", p.isDeleted)
            obj.put("deletedTimestamp", p.deletedTimestamp)
            obj.put("createdAt", p.createdAt)
            obj.put("autoDeleteDays", p.autoDeleteDays)
            personsArray.put(obj)
        }
        root.put("persons", personsArray)

        val debtsArray = JSONArray()
        debts.forEach { d ->
            val obj = JSONObject()
            obj.put("id", d.id)
            obj.put("personId", d.personId)
            obj.put("folderId", d.folderId)
            obj.put("amount", d.amount)
            obj.put("date", d.date)
            obj.put("isDebt", d.isDebt)
            obj.put("note", d.note ?: "")
            d.currencyCode?.let { obj.put("currencyCode", it) }
            obj.put("isPinned", d.isPinned)
            obj.put("isPinnedBottom", d.isPinnedBottom)
            obj.put("isDeleted", d.isDeleted)
            obj.put("deletedTimestamp", d.deletedTimestamp)
            obj.put("isRecurring", d.isRecurring)
            d.recurrenceInterval?.let { obj.put("recurrenceInterval", it) }
            d.recurrenceEndType?.let { obj.put("recurrenceEndType", it) }
            d.recurrenceEndDate?.let { obj.put("recurrenceEndDate", it) }
            d.recurrenceMaxCount?.let { obj.put("recurrenceMaxCount", it) }
            obj.put("isRecurrenceActive", d.isRecurrenceActive)
            d.recurrenceSeriesId?.let { obj.put("recurrenceSeriesId", it) }
            d.recurrenceInstanceDay?.let { obj.put("recurrenceInstanceDay", it) }
            d.recurrenceLastGeneratedDay?.let { obj.put("recurrenceLastGeneratedDay", it) }
            debtsArray.put(obj)
        }
        root.put("debts", debtsArray)

        val foldersArray = JSONArray()
        folders.forEach { f ->
            val obj = JSONObject()
            obj.put("id", f.id)
            obj.put("name", f.name)
            obj.put("color", f.colorIndex)
            obj.put("iconIndex", f.iconIndex)
            f.parentFolderId?.let { obj.put("parent", it) }
            obj.put("personId", f.personId)
            obj.put("isPinned", f.isPinned)
            obj.put("isPinnedBottom", f.isPinnedBottom)
            obj.put("isArchived", f.isArchived)
            obj.put("isDeleted", f.isDeleted)
            obj.put("deletedTimestamp", f.deletedTimestamp)
            foldersArray.put(obj)
        }
        root.put("folders", foldersArray)

        val settingsObj = JSONObject()
        settings.forEach { (k, v) -> settingsObj.put(k, v) }
        root.put("settings", settingsObj)
        root.put("checksum", computeChecksum(persons, folders, debts, settings))

        root.toString()
    }

    suspend fun restoreFromJsonStringDetailed(
        context: Context,
        jsonStr: String,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): RestoreReport = withContext(Dispatchers.IO) {
        val inspection = inspectJsonStringInternal(jsonStr)
        if (!inspection.isValid) {
            return@withContext RestoreReport(success = false, errorMessage = inspection.errorMessage)
        }

        val root = JSONObject(jsonStr)
        val personsArray = root.optJSONArray("persons") ?: JSONArray()
        val debtsArray = root.optJSONArray("debts") ?: JSONArray()
        val foldersArray = root.optJSONArray("folders") ?: JSONArray()
        val settingsObj = root.optJSONObject("settings")
        val expectedChecksum = root.optString("checksum", "").ifBlank { null }

        val personList = mutableListOf<PersonEntity>()
        for (i in 0 until personsArray.length()) {
            val obj = personsArray.getJSONObject(i)
            personList.add(
                PersonEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.optString("name", "Contact"),
                    profileImgColorIndex = obj.optInt("color", 0),
                    phone = obj.optString("phone").ifEmpty { null },
                    address = obj.optString("address").ifEmpty { null },
                    folderId = obj.optLong("folderId", 0L),
                    isPinned = obj.optBoolean("isPinned", false),
                    isPinnedBottom = obj.optBoolean("isPinnedBottom", false),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isDeleted = obj.optBoolean("isDeleted", false),
                    deletedTimestamp = obj.optLong("deletedTimestamp", 0L),
                    createdAt = obj.optLong("createdAt", 0L),
                    autoDeleteDays = obj.optInt("autoDeleteDays", 0)
                )
            )
        }

        val debtList = mutableListOf<DebtPaybackEntity>()
        for (i in 0 until debtsArray.length()) {
            val obj = debtsArray.getJSONObject(i)
            val normalizedDate = if (obj.has("date") && !obj.isNull("date")) {
                canonicalizeDateMillis(obj.optLong("date", 0L))
            } else {
                System.currentTimeMillis()
            }
            debtList.add(
                DebtPaybackEntity(
                    id = obj.optLong("id", 0L),
                    personId = obj.optLong("personId", 0L),
                    folderId = obj.optLong("folderId", 0L),
                    amount = obj.optDouble("amount", 0.0),
                    date = normalizedDate,
                    isDebt = obj.optInt("isDebt", 1),
                    note = obj.optString("note").ifBlank { null },
                    currencyCode = obj.optString("currencyCode").ifBlank { null },
                    isPinned = obj.optBoolean("isPinned", false),
                    isPinnedBottom = obj.optBoolean("isPinnedBottom", false),
                    isDeleted = obj.optBoolean("isDeleted", false),
                    deletedTimestamp = obj.optLong("deletedTimestamp", 0L),
                    isRecurring = obj.optBoolean("isRecurring", false),
                    recurrenceInterval = obj.optString("recurrenceInterval").ifBlank { null },
                    recurrenceEndType = obj.optString("recurrenceEndType").ifBlank { null },
                    recurrenceEndDate = if (obj.has("recurrenceEndDate") && !obj.isNull("recurrenceEndDate")) {
                        readNullableTimestampMillis(obj.optLong("recurrenceEndDate", 0L))
                    } else null,
                    recurrenceMaxCount = if (obj.has("recurrenceMaxCount") && !obj.isNull("recurrenceMaxCount")) {
                        obj.optInt("recurrenceMaxCount")
                    } else null,
                    isRecurrenceActive = obj.optBoolean("isRecurrenceActive", true),
                    recurrenceSeriesId = if (obj.has("recurrenceSeriesId") && !obj.isNull("recurrenceSeriesId")) {
                        obj.optLong("recurrenceSeriesId")
                    } else null,
                    recurrenceInstanceDay = if (obj.has("recurrenceInstanceDay") && !obj.isNull("recurrenceInstanceDay")) {
                        obj.optLong("recurrenceInstanceDay")
                    } else null,
                    recurrenceLastGeneratedDay = if (obj.has("recurrenceLastGeneratedDay") && !obj.isNull("recurrenceLastGeneratedDay")) {
                        obj.optLong("recurrenceLastGeneratedDay")
                    } else null
                )
            )
        }

        val folderList = mutableListOf<FolderEntity>()
        for (i in 0 until foldersArray.length()) {
            val obj = foldersArray.getJSONObject(i)
            folderList.add(
                FolderEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.optString("name", "Folder"),
                    colorIndex = obj.optInt("color", 0),
                    iconIndex = obj.optInt("iconIndex", 0),
                    parentFolderId = if (obj.has("parent") && !obj.isNull("parent")) obj.getLong("parent") else null,
                    personId = obj.optLong("personId", 0L),
                    isPinned = obj.optBoolean("isPinned", false),
                    isPinnedBottom = obj.optBoolean("isPinnedBottom", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isDeleted = obj.optBoolean("isDeleted", false),
                    deletedTimestamp = obj.optLong("deletedTimestamp", 0L)
                )
            )
        }

        val settingsMap = LinkedHashMap<String, String>()
        settingsObj?.keys()?.forEach { k ->
            settingsMap[k] = settingsObj.getString(k)
        }

        if (expectedChecksum != null) {
            val actualChecksum = computeChecksum(personList, folderList, debtList, settingsMap)
            if (!actualChecksum.equals(expectedChecksum, ignoreCase = true)) {
                return@withContext RestoreReport(
                    success = false,
                    errorMessage = "Backup checksum mismatch — file may be corrupted or modified. Live data was NOT changed."
                )
            }
        }

        val safetyFile = createPreRestoreSafetySnapshot(context)
        val warnings = inspection.warnings.toMutableList()
        val appDb = AppDatabase.getInstance(context)

        try {
            applyRestoreToDatabase(
                appDb = appDb,
                personList = personList,
                folderList = folderList,
                debtList = debtList,
                merge = merge,
                warnings = warnings
            )
        } catch (e: Exception) {
            return@withContext RestoreReport(
                success = false,
                safetyBackupPath = safetyFile?.absolutePath,
                errorMessage = "Restore rolled back safely: ${e.message}"
            )
        }

        val settingsRestored = if (restoreSettings && settingsMap.isNotEmpty()) {
            ThemeHelper.restoreSettingsFromMap(context, settingsMap, replaceAll = !merge)
        } else 0

        val verifiedCounts = appDb.withTransaction {
            Triple(
                appDb.personDao().getAllPersonsIncludingDeletedAndArchived().size,
                appDb.folderDao().getAllFoldersIncludingDeletedAndArchived().size,
                appDb.debtPaybackDao().getAllItemsIncludingDeleted()
            )
        }

        RestoreReport(
            success = true,
            personCount = verifiedCounts.first,
            folderCount = verifiedCounts.second,
            debtCount = verifiedCounts.third.size,
            recurringCount = verifiedCounts.third.count { it.isRecurring && !it.isDeleted },
            settingsRestoredCount = settingsRestored,
            safetyBackupPath = safetyFile?.absolutePath,
            warnings = warnings
        )
    }

    suspend fun restoreFromJsonString(
        context: Context,
        jsonStr: String,
        merge: Boolean = false
    ): Boolean = restoreFromJsonStringDetailed(context, jsonStr, merge, restoreSettings = true).success

    fun shareBackupFile(context: Context, file: File) {
        try {
            val uri: Uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Backup File"))
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "Error sharing file: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
