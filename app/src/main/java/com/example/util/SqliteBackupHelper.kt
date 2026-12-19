package com.example.util

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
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

object SqliteBackupHelper {
    private const val MAX_BACKUPS = 3
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun getBackupDirectory(context: Context): File {
        // 1. Custom folder path if configured by user
        val customPath = ThemeHelper.getCustomBackupFolderPath(context)
        if (!customPath.isNullOrBlank()) {
            val customDir = File(customPath)
            if (customDir.exists() || customDir.mkdirs()) {
                return customDir
            }
        }

        // 2. Standard public Documents folder (easy to reach in phone file manager)
        val docsDir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS), "IOU_Backups")
        if (docsDir.exists() || docsDir.mkdirs()) {
            return docsDir
        }

        // 3. Fallback to public Download folder
        val downDir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "IOU_Backups")
        if (downDir.exists() || downDir.mkdirs()) {
            return downDir
        }

        // 4. Fallback to app external files dir
        val ext = context.getExternalFilesDir("Backups")
        if (ext != null && (ext.exists() || ext.mkdirs())) {
            return ext
        }

        // 5. Fallback to internal storage
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getDisplayFolderPath(context: Context): String {
        val dir = getBackupDirectory(context)
        val path = dir.absolutePath
        return when {
            path.contains("/Documents/IOU_Backups") -> "Documents / IOU_Backups"
            path.contains("/Download/IOU_Backups") -> "Download / IOU_Backups"
            path.contains("/Android/data/") -> "App Storage / Backups"
            else -> path
        }
    }

    suspend fun createBackup(context: Context): File = withContext(Dispatchers.IO) {
        val backupDir = getBackupDirectory(context)
        val timestamp = System.currentTimeMillis()
        val filename = "iou_backup_${dateFormat.format(Date(timestamp))}.sqlite"
        val destFile = File(backupDir, filename)

        val db = AppDatabase.getInstance(context)
        // Export ALL records including per-contact folders, archived items, and recycle bin items
        val persons = db.personDao().getAllPersonsIncludingDeletedAndArchived()
        val debts = db.debtPaybackDao().getAllItemsIncludingDeleted()
        val folders = db.folderDao().getAllFoldersIncludingDeletedAndArchived()

        val includeSettings = ThemeHelper.isIncludeSettingsInBackup(context)

        if (destFile.exists()) destFile.delete()
        val outDb = SQLiteDatabase.openOrCreateDatabase(destFile, null)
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
                    "created_at" INTEGER NOT NULL DEFAULT 0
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

            // Insert records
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
                        is_deleted, deleted_timestamp, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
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
                    personStmt.executeInsert()
                }
                personStmt.close()

                val debtStmt = outDb.compileStatement(
                    """
                    INSERT INTO debt_payback (
                        id, person_id, folder_id, amount, date, is_debt, note, currency_code,
                        is_pinned, is_pinned_bottom, is_deleted, deleted_timestamp,
                        is_recurring, recurrence_interval, recurrence_end_type, recurrence_end_date,
                        recurrence_max_count, is_recurrence_active,
                        recurrence_series_id, recurrence_instance_day, recurrence_last_generated_day
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                )
                debts.forEach { d ->
                    debtStmt.clearBindings()
                    debtStmt.bindLong(1, d.id)
                    debtStmt.bindLong(2, d.personId)
                    debtStmt.bindLong(3, d.folderId)
                    debtStmt.bindDouble(4, kotlin.math.abs(d.amount))
                    // Store in seconds (10-digits) for external app compatibility, matching SQLite standard
                    val exportDate = if (d.date > 99_999_999_999L) d.date / 1000L else d.date
                    debtStmt.bindLong(5, exportDate)
                    val dbIsDebt = if (d.amount < 0 || d.isDebt == 1) 1 else 0
                    debtStmt.bindLong(6, dbIsDebt.toLong())
                    if (d.note != null) debtStmt.bindString(7, d.note) else debtStmt.bindNull(7)
                    if (d.currencyCode != null) debtStmt.bindString(8, d.currencyCode) else debtStmt.bindNull(8)
                    debtStmt.bindLong(9, if (d.isPinned) 1L else 0L)
                    debtStmt.bindLong(10, if (d.isPinnedBottom) 1L else 0L)
                    debtStmt.bindLong(11, if (d.isDeleted) 1L else 0L)
                    debtStmt.bindLong(12, d.deletedTimestamp)
                    debtStmt.bindLong(13, if (d.isRecurring) 1L else 0L)
                    if (d.recurrenceInterval != null) debtStmt.bindString(14, d.recurrenceInterval) else debtStmt.bindNull(14)
                    if (d.recurrenceEndType != null) debtStmt.bindString(15, d.recurrenceEndType) else debtStmt.bindNull(15)
                    if (d.recurrenceEndDate != null) debtStmt.bindLong(16, d.recurrenceEndDate) else debtStmt.bindNull(16)
                    if (d.recurrenceMaxCount != null) debtStmt.bindLong(17, d.recurrenceMaxCount.toLong()) else debtStmt.bindNull(17)
                    debtStmt.bindLong(18, if (d.isRecurrenceActive) 1L else 0L)
                    if (d.recurrenceSeriesId != null) debtStmt.bindLong(19, d.recurrenceSeriesId) else debtStmt.bindNull(19)
                    if (d.recurrenceInstanceDay != null) debtStmt.bindLong(20, d.recurrenceInstanceDay) else debtStmt.bindNull(20)
                    if (d.recurrenceLastGeneratedDay != null) debtStmt.bindLong(21, d.recurrenceLastGeneratedDay) else debtStmt.bindNull(21)
                    debtStmt.executeInsert()
                }
                debtStmt.close()

                if (includeSettings) {
                    val settings = ThemeHelper.getAllSettingsMap(context)
                    val settingsStmt = outDb.compileStatement("INSERT OR REPLACE INTO app_settings (\"key\", \"value\") VALUES (?, ?)")
                    settings.forEach { (k, v) ->
                        settingsStmt.clearBindings()
                        settingsStmt.bindString(1, k)
                        settingsStmt.bindString(2, v)
                        settingsStmt.executeInsert()
                    }
                    settingsStmt.close()
                }

                outDb.setTransactionSuccessful()
            } finally {
                outDb.endTransaction()
            }
        } finally {
            outDb.close()
        }

        // Prune old backups ONLY after the new backup has been written cleanly and is non-empty
        if (destFile.exists() && destFile.length() > 0L) {
            pruneOldBackups(context)
        }

        // Save to custom backup URI if configured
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
                    var written = false
                    try {
                        context.contentResolver.openOutputStream(newDocUri)?.use { out ->
                            FileInputStream(destFile).use { input ->
                                input.copyTo(out)
                                written = true
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (!written) {
                        try {
                            android.provider.DocumentsContract.deleteDocument(context.contentResolver, newDocUri)
                        } catch (_: Exception) {}
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        pruneOldBackups(context)
        ThemeHelper.setLastLocalBackupTime(context, timestamp)
        destFile
    }

    fun pruneOldBackups(
        context: Context,
        targetExtension: String? = null,
        targetKeepOverride: Int? = null
    ): Int {
        val max = ThemeHelper.getMaxRetainedBackups(context)

        val targetDirs = mutableListOf<File>()
        targetDirs.add(getBackupDirectory(context))

        try {
            val docs = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS), "IOU_Backups")
            if (docs.exists() && !targetDirs.contains(docs)) targetDirs.add(docs)
        } catch (_: Exception) {}

        try {
            val down = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "IOU_Backups")
            if (down.exists() && !targetDirs.contains(down)) targetDirs.add(down)
        } catch (_: Exception) {}

        try {
            val docsRoot = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS)
            if (docsRoot != null && docsRoot.exists() && !targetDirs.contains(docsRoot)) targetDirs.add(docsRoot)
        } catch (_: Exception) {}

        try {
            val downRoot = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            if (downRoot != null && downRoot.exists() && !targetDirs.contains(downRoot)) targetDirs.add(downRoot)
        } catch (_: Exception) {}

        try {
            val ext = context.getExternalFilesDir("Backups")
            if (ext != null && ext.exists() && !targetDirs.contains(ext)) targetDirs.add(ext)
        } catch (_: Exception) {}

        try {
            val intBackups = File(context.filesDir, "backups")
            if (intBackups.exists() && !targetDirs.contains(intBackups)) targetDirs.add(intBackups)
        } catch (_: Exception) {}

        val allBackupFiles = mutableListOf<File>()
        val seenPaths = mutableSetOf<String>()

        for (dir in targetDirs) {
            val isIouFolder = dir.name.equals("IOU_Backups", ignoreCase = true) || dir.name.equals("Backups", ignoreCase = true)
            val list = dir.listFiles { f ->
                f.isFile && f.name != ".nomedia" && (
                    f.name.endsWith(".sqlite", ignoreCase = true) ||
                    f.name.endsWith(".db", ignoreCase = true) ||
                    f.name.endsWith(".json", ignoreCase = true) ||
                    f.name.endsWith(".bak", ignoreCase = true) ||
                    f.name.endsWith(".txt", ignoreCase = true) ||
                    f.name.contains("iou_backup", ignoreCase = true) ||
                    f.name.contains("backup", ignoreCase = true) ||
                    isIouFolder
                )
            } ?: continue

            for (f in list) {
                if (seenPaths.add(f.absolutePath)) {
                    allBackupFiles.add(f)
                }
            }
        }

        // Also query MediaStore directly to discover files that might be indexed but missed by dir.listFiles()
        try {
            val proj = arrayOf(
                android.provider.MediaStore.MediaColumns.DATA,
                android.provider.MediaStore.MediaColumns.DISPLAY_NAME
            )
            val selection = "${android.provider.MediaStore.MediaColumns.DATA} LIKE '%IOU_Backups%' OR ${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} LIKE 'iou_backup%' OR ${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} LIKE 'backup%'"
            context.contentResolver.query(
                android.provider.MediaStore.Files.getContentUri("external"),
                proj,
                selection,
                null,
                null
            )?.use { cursor ->
                val dataCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns.DATA)
                while (cursor.moveToNext()) {
                    val p = cursor.getString(dataCol)
                    if (!p.isNullOrBlank()) {
                        val f = File(p)
                        if (seenPaths.add(f.absolutePath)) {
                            allBackupFiles.add(f)
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        var deletedCount = 0
        val scannedPathsToNotify = mutableListOf<String>()

        // Step 1: Immediately purge ALL 0-byte zombie / truncated files across all target backup directories
        for (f in allBackupFiles) {
            if (f.exists() && f.length() == 0L) {
                val path = f.absolutePath
                if (forceDeleteFile(context, f)) {
                    deletedCount++
                    scannedPathsToNotify.add(path)
                }
            }
        }

        // Step 2: Prune SAF Custom directory if set (delete 0-byte files and files past max)
        val customUriStr = ThemeHelper.getCustomBackupUri(context)
        if (customUriStr != null) {
            try {
                val treeUri = Uri.parse(customUriStr)
                val treeDocId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
                val projection = arrayOf(
                    android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    android.provider.DocumentsContract.Document.COLUMN_SIZE,
                    android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED
                )
                val safBackups = mutableListOf<Triple<Uri, Long, Long>>()
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    while (cursor.moveToNext()) {
                        val docId = cursor.getString(idCol)
                        val name = cursor.getString(nameCol) ?: ""
                        val size = if (cursor.isNull(sizeCol)) 0L else cursor.getLong(sizeCol)
                        val mod = if (cursor.isNull(modCol)) 0L else cursor.getLong(modCol)

                        val isBackup = name.endsWith(".sqlite", ignoreCase = true) ||
                                name.endsWith(".db", ignoreCase = true) ||
                                name.endsWith(".bak", ignoreCase = true) ||
                                name.contains("iou_backup", ignoreCase = true)

                        if (isBackup) {
                            val docUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            if (size == 0L) {
                                try {
                                    if (android.provider.DocumentsContract.deleteDocument(context.contentResolver, docUri)) {
                                        deletedCount++
                                    }
                                } catch (_: Exception) {}
                            } else {
                                safBackups.add(Triple(docUri, size, mod))
                            }
                        }
                    }
                }
                if (max > 0 && safBackups.size > max) {
                    val sortedSaf = safBackups.sortedByDescending { it.third }
                    for (i in max until sortedSaf.size) {
                        try {
                            if (android.provider.DocumentsContract.deleteDocument(context.contentResolver, sortedSaf[i].first)) {
                                deletedCount++
                            }
                        } catch (_: Exception) {}
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Step 3: Group non-zero backup files by extension and aggressively prune each group
        val validBackups = allBackupFiles.filter { it.exists() && it.length() > 0L }
        val groupedByExt = validBackups.groupBy { it.extension.lowercase() }

        for ((ext, files) in groupedByExt) {
            val sorted = files.sortedWith { a, b ->
                val timeA = extractTimestampFromFilename(a.name).let { if (it > 0L) it else if (a.lastModified() > 1000000000L) a.lastModified() else 0L }
                val timeB = extractTimestampFromFilename(b.name).let { if (it > 0L) it else if (b.lastModified() > 1000000000L) b.lastModified() else 0L }
                if (timeA != timeB) timeB.compareTo(timeA) else b.name.lowercase().compareTo(a.name.lowercase())
            }
            val effectiveKeep = if (targetKeepOverride != null && (targetExtension == null || targetExtension.equals(ext, ignoreCase = true))) {
                targetKeepOverride
            } else if (max > 0) max else Int.MAX_VALUE

            if (sorted.size > effectiveKeep) {
                for (i in effectiveKeep until sorted.size) {
                    val f = sorted[i]
                    val path = f.absolutePath
                    if (forceDeleteFile(context, f)) {
                        deletedCount++
                        scannedPathsToNotify.add(path)
                    }
                }
            }
        }

        // Broadcast media scan so deleted files disappear instantly from MiXplorer, Files, etc.
        if (scannedPathsToNotify.isNotEmpty()) {
            try {
                android.media.MediaScannerConnection.scanFile(
                    context.applicationContext,
                    scannedPathsToNotify.toTypedArray(),
                    null
                ) { _, _ -> }
            } catch (_: Exception) {}
        }

        return deletedCount
    }

    fun forceDeleteFile(context: Context, f: File): Boolean {
        if (!f.exists()) return true

        // 1. Direct standard file delete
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

        // 1b. Delete any SQLite journal, wal, or shm auxiliary files
        try {
            File("${f.absolutePath}-journal").delete()
            File("${f.absolutePath}-wal").delete()
            File("${f.absolutePath}-shm").delete()
        } catch (_: Exception) {}

        // 2. Query MediaStore.Files by DATA or DISPLAY_NAME and delete by specific ContentUri
        try {
            val resolver = context.contentResolver
            val filesUri = android.provider.MediaStore.Files.getContentUri("external")
            val cursor = resolver.query(
                filesUri,
                arrayOf(android.provider.MediaStore.MediaColumns._ID),
                "${android.provider.MediaStore.MediaColumns.DATA} = ? OR ${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(f.absolutePath, f.name),
                null
            )
            var deleted = false
            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns._ID)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val itemUri = android.content.ContentUris.withAppendedId(filesUri, id)
                    try {
                        val count = resolver.delete(itemUri, null, null)
                        if (count > 0) deleted = true
                    } catch (_: Exception) {}
                }
            }
            if (deleted || !f.exists()) return true
        } catch (_: Exception) {}

        // 3. Query MediaStore.Downloads by DISPLAY_NAME on Android 10+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            try {
                val resolver = context.contentResolver
                val downUri = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val cursor = resolver.query(
                    downUri,
                    arrayOf(android.provider.MediaStore.MediaColumns._ID),
                    "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(f.name),
                    null
                )
                var deleted = false
                cursor?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns._ID)
                    while (c.moveToNext()) {
                        val id = c.getLong(idCol)
                        val itemUri = android.content.ContentUris.withAppendedId(downUri, id)
                        try {
                            val count = resolver.delete(itemUri, null, null)
                            if (count > 0) deleted = true
                        } catch (_: Exception) {}
                    }
                }
                if (deleted || !f.exists()) return true
            } catch (_: Exception) {}
        }

        // 4. Try Linux rm -f shell command
        try {
            val process = Runtime.getRuntime().exec(arrayOf("rm", "-f", f.absolutePath))
            process.waitFor()
            if (!f.exists()) return true
        } catch (_: Exception) {}

        return !f.exists()
    }

    fun getMediaStoreUrisForFiles(context: Context, files: List<File>): List<android.net.Uri> {
        val uris = mutableListOf<android.net.Uri>()
        val resolver = context.contentResolver
        val filesUri = android.provider.MediaStore.Files.getContentUri("external")
        for (f in files) {
            try {
                resolver.query(
                    filesUri,
                    arrayOf(android.provider.MediaStore.MediaColumns._ID),
                    "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(f.name),
                    null
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns._ID)
                    while (c.moveToNext()) {
                        val id = c.getLong(idCol)
                        uris.add(android.content.ContentUris.withAppendedId(filesUri, id))
                    }
                }
            } catch (_: Exception) {}
        }
        return uris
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
                cal.set(m1.groupValues[1].toInt(), m1.groupValues[2].toInt() - 1, m1.groupValues[3].toInt(),
                        m1.groupValues[4].toInt(), m1.groupValues[5].toInt(), m1.groupValues[6].toInt())
                return cal.timeInMillis
            }
            val r2 = Regex("""(\d{4})(\d{2})(\d{2})_?(\d{2})(\d{2})(\d{2})""")
            val m2 = r2.find(name)
            if (m2 != null) {
                val cal = java.util.Calendar.getInstance()
                cal.set(m2.groupValues[1].toInt(), m2.groupValues[2].toInt() - 1, m2.groupValues[3].toInt(),
                        m2.groupValues[4].toInt(), m2.groupValues[5].toInt(), m2.groupValues[6].toInt())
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

    fun getLocalBackups(context: Context): List<BackupFileInfo> {
        try {
            pruneOldBackups(context)
        } catch (_: Exception) {}

        val max = ThemeHelper.getMaxRetainedBackups(context)
        val backupDir = getBackupDirectory(context)
        val files = backupDir.listFiles { f ->
            f.isFile && f.length() > 0L && (
                f.name.endsWith(".sqlite", ignoreCase = true) ||
                f.name.endsWith(".db", ignoreCase = true) ||
                f.name.endsWith(".json", ignoreCase = true) ||
                f.name.endsWith(".bak", ignoreCase = true) ||
                f.name.endsWith(".txt", ignoreCase = true) ||
                f.name.contains("iou_backup", ignoreCase = true) ||
                f.name.contains("backup", ignoreCase = true)
            )
        } ?: return emptyList()
        val sorted = files.sortedByDescending { it.lastModified() }
        val limited = if (max > 0) sorted.take(max) else sorted
        return limited.map { file ->
            BackupFileInfo(
                file = file,
                name = file.name,
                formattedDate = displayDateFormat.format(Date(file.lastModified())),
                sizeBytes = file.length()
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

    private fun android.database.Cursor.getLongOrDefault(name: String, default: Long = 0L): Long {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else default
    }

    private fun android.database.Cursor.getNullableLong(name: String): Long? {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else null
    }

    private fun android.database.Cursor.getIntOrDefault(name: String, default: Int = 0): Int {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else default
    }

    private fun android.database.Cursor.getNullableInt(name: String): Int? {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else null
    }

    private fun android.database.Cursor.getBoolOrDefault(name: String, default: Boolean = false): Boolean {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) != 0 else default
    }

    private fun android.database.Cursor.getNullableString(name: String): String? {
        val idx = getColumnIndex(name)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else null
    }

    suspend fun restoreFromSqliteFile(
        context: Context,
        sqliteFile: File,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val inDb = SQLiteDatabase.openDatabase(sqliteFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        val personList = mutableListOf<PersonEntity>()
        val debtList = mutableListOf<DebtPaybackEntity>()
        val folderList = mutableListOf<FolderEntity>()
        val settingsMap = mutableMapOf<String, String>()

        try {
            // Read person table (supports both old minimal backups and full v10+ backups)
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
                            createdAt = cursor.getLongOrDefault("created_at", 0L)
                        )
                    )
                }
            }

            // Read debt_payback table (supports both old minimal backups and full v10+ backups)
            inDb.rawQuery("SELECT * FROM debt_payback", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val amtIdx = cursor.getColumnIndex("amount")
                    val rawAmount = if (amtIdx >= 0 && !cursor.isNull(amtIdx)) cursor.getDouble(amtIdx) else 0.0
                    val rawIsDebt = cursor.getIntOrDefault("is_debt", 1)
                    val normalizedDate = readTimestampMillis(cursor.getLongOrDefault("date", 0L))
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

            // Read iou_folder table if present
            val hasFolderTable = inDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='iou_folder'", null).use { it.moveToFirst() }
            if (hasFolderTable) {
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

            // Check if app_settings table exists
            val hasSettingsTable = inDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='app_settings'", null).use { it.moveToFirst() }
            if (hasSettingsTable) {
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
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext false
        } finally {
            inDb.close()
        }

        val appDb = AppDatabase.getInstance(context)

        if (!merge) {
            // Standard Replace Mode (preserves exact IDs, folders, per-contact folders, and recurring metadata)
            val validFolderIds = folderList.map { it.id }.toSet()
            val validPersonIds = personList.map { it.id }.toSet()
            val sanitizedFolders = folderList.map { f ->
                val cleanParent = f.parentFolderId?.takeIf { it in validFolderIds }
                val cleanPerson = if (f.personId > 0L && f.personId in validPersonIds) f.personId else 0L
                f.copy(parentFolderId = cleanParent, personId = cleanPerson)
            }
            val sanitizedPersons = personList.map { p ->
                val cleanFolder = if (p.folderId > 0L && p.folderId in validFolderIds) p.folderId else 0L
                p.copy(folderId = cleanFolder)
            }
            val sanitizedDebts = debtList
                .filter { it.personId in validPersonIds }
                .map { d ->
                    val cleanFolder = if (d.folderId > 0L && d.folderId in validFolderIds) d.folderId else 0L
                    d.copy(folderId = cleanFolder)
                }

            appDb.runInTransaction {
                kotlinx.coroutines.runBlocking {
                    appDb.debtPaybackDao().clearAll()
                    appDb.personDao().clearAll()
                    appDb.folderDao().clearAll()

                    if (sanitizedFolders.isNotEmpty()) {
                        appDb.folderDao().insertAll(sanitizedFolders)
                    }
                    appDb.personDao().insertAll(sanitizedPersons)
                    appDb.debtPaybackDao().insertAll(sanitizedDebts)
                }
            }
        } else {
            // Merge Mode: Combine with existing data, preserving folders (global & per-contact) and recurring metadata
            appDb.runInTransaction {
                kotlinx.coroutines.runBlocking {
                    val existingPersons = appDb.personDao().getAllPersonsIncludingDeletedAndArchived()
                    val personIdMap = mutableMapOf<Long, Long>()

                    personList.forEach { incomingPerson ->
                        val matched = existingPersons.find {
                            !it.isDeleted && it.name.trim().equals(incomingPerson.name.trim(), ignoreCase = true)
                        }
                        if (matched != null) {
                            personIdMap[incomingPerson.id] = matched.id
                        } else {
                            val newPerson = incomingPerson.copy(id = 0, folderId = 0L)
                            val insertedId = appDb.personDao().insert(newPerson)
                            personIdMap[incomingPerson.id] = insertedId
                        }
                    }

                    // Merge folders (global and per-contact)
                    val existingFolders = appDb.folderDao().getAllFoldersIncludingDeletedAndArchived().toMutableList()
                    val folderIdMap = mutableMapOf<Long, Long>()
                    val pendingParentUpdates = mutableListOf<Pair<Long, Long>>()

                    folderList.forEach { incomingFolder ->
                        val mappedPersonId = if (incomingFolder.personId > 0L) {
                            personIdMap[incomingFolder.personId] ?: 0L
                        } else 0L
                        val matched = existingFolders.find {
                            !it.isDeleted &&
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

                    // Assign folderId to newly merged persons whose incoming folder mapped cleanly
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
                                it.note == incomingDebt.note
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

        // Restore settings if present and requested
        if (restoreSettings && settingsMap.isNotEmpty()) {
            ThemeHelper.restoreSettingsFromMap(context, settingsMap)
        }

        true
    }

    suspend fun restoreFromAnyUri(
        context: Context,
        uri: Uri,
        merge: Boolean = false,
        restoreSettings: Boolean = true,
        invertDebtPayment: Boolean = false,
        swapDirection: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "temp_restore_${System.currentTimeMillis()}.sqlite")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false

            val success = restoreFromSqliteFile(
                context = context,
                sqliteFile = tempFile,
                merge = merge,
                restoreSettings = restoreSettings
            )
            tempFile.delete()
            success
        } catch (e: Exception) {
            e.printStackTrace()
            tempFile.delete()
            false
        }
    }

    suspend fun restoreFromUri(
        context: Context,
        uri: Uri,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): Boolean = restoreFromAnyUri(
        context = context,
        uri = uri,
        merge = merge,
        restoreSettings = restoreSettings
    )

    // JSON export for Google Drive cloud sync representation
    suspend fun exportToJsonString(context: Context): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val persons = db.personDao().getAllPersonsIncludingDeletedAndArchived()
        val debts = db.debtPaybackDao().getAllItemsIncludingDeleted()
        val folders = db.folderDao().getAllFoldersIncludingDeletedAndArchived()
        val settings = ThemeHelper.getAllSettingsMap(context)

        val root = JSONObject()
        root.put("version", 3)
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

        root.toString()
    }

    suspend fun restoreFromJsonString(context: Context, jsonStr: String, merge: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonStr)
            val personsArray = root.optJSONArray("persons") ?: JSONArray()
            val debtsArray = root.optJSONArray("debts") ?: JSONArray()
            val foldersArray = root.optJSONArray("folders") ?: JSONArray()
            val settingsObj = root.optJSONObject("settings")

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
                        createdAt = obj.optLong("createdAt", 0L)
                    )
                )
            }

            val debtList = mutableListOf<DebtPaybackEntity>()
            for (i in 0 until debtsArray.length()) {
                val obj = debtsArray.getJSONObject(i)
                val normalizedDate = readTimestampMillis(obj.optLong("date", System.currentTimeMillis()))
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

            val appDb = AppDatabase.getInstance(context)
            if (!merge) {
                appDb.runInTransaction {
                    kotlinx.coroutines.runBlocking {
                        appDb.debtPaybackDao().clearAll()
                        appDb.personDao().clearAll()
                        appDb.folderDao().clearAll()
                        if (folderList.isNotEmpty()) {
                            appDb.folderDao().insertAll(folderList)
                        }
                        appDb.personDao().insertAll(personList)
                        appDb.debtPaybackDao().insertAll(debtList)
                    }
                }
            } else {
                appDb.runInTransaction {
                    kotlinx.coroutines.runBlocking {
                        val existingPersons = appDb.personDao().getAllPersonsIncludingDeletedAndArchived()
                        val personIdMap = mutableMapOf<Long, Long>()
                        personList.forEach { incoming ->
                            val matched = existingPersons.find {
                                !it.isDeleted && it.name.trim().equals(incoming.name.trim(), ignoreCase = true)
                            }
                            if (matched != null) {
                                personIdMap[incoming.id] = matched.id
                            } else {
                                val insertedId = appDb.personDao().insert(incoming.copy(id = 0, folderId = 0L))
                                personIdMap[incoming.id] = insertedId
                            }
                        }
                        val existingFolders = appDb.folderDao().getAllFoldersIncludingDeletedAndArchived().toMutableList()
                        val folderIdMap = mutableMapOf<Long, Long>()
                        folderList.forEach { incomingFolder ->
                            val mappedPersonId = if (incomingFolder.personId > 0L) personIdMap[incomingFolder.personId] ?: 0L else 0L
                            val matched = existingFolders.find {
                                !it.isDeleted && it.personId == mappedPersonId &&
                                    it.name.trim().equals(incomingFolder.name.trim(), ignoreCase = true)
                            }
                            val targetId = matched?.id ?: appDb.folderDao().insert(
                                incomingFolder.copy(id = 0L, personId = mappedPersonId, parentFolderId = null)
                            )
                            folderIdMap[incomingFolder.id] = targetId
                        }
                        personList.forEach { incoming ->
                            val mappedPersonId = personIdMap[incoming.id] ?: return@forEach
                            val mappedFolderId = folderIdMap[incoming.folderId] ?: 0L
                            if (mappedFolderId > 0L) {
                                val cur = appDb.personDao().getPersonById(mappedPersonId)
                                if (cur != null && cur.folderId == 0L) {
                                    appDb.personDao().updatePersonFolder(mappedPersonId, mappedFolderId)
                                }
                            }
                        }
                        val debtsToInsert = debtList.mapNotNull { d ->
                            val mappedPersonId = personIdMap[d.personId] ?: return@mapNotNull null
                            val mappedFolderId = if (d.folderId > 0L) folderIdMap[d.folderId] ?: 0L else 0L
                            d.copy(id = 0L, personId = mappedPersonId, folderId = mappedFolderId)
                        }
                        appDb.debtPaybackDao().insertAll(debtsToInsert)
                    }
                }
            }

            if (settingsObj != null) {
                val map = mutableMapOf<String, String>()
                settingsObj.keys().forEach { k ->
                    map[k] = settingsObj.getString(k)
                }
                ThemeHelper.restoreSettingsFromMap(context, map)
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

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
