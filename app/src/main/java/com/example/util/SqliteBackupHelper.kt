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
        val max = ThemeHelper.getMaxRetainedBackups(context)
        // Aggressively prune before creating so only (max - 1) existing .sqlite backups remain
        if (max > 0) {
            val keepBefore = maxOf(0, max - 1)
            try {
                pruneOldBackups(context, targetExtension = "sqlite", targetKeepOverride = keepBefore)
            } catch (_: Exception) {}
        }

        val backupDir = getBackupDirectory(context)
        val timestamp = System.currentTimeMillis()
        val filename = "iou_backup_${dateFormat.format(Date(timestamp))}.sqlite"
        val destFile = File(backupDir, filename)

        val db = AppDatabase.getInstance(context)
        val persons = db.personDao().getAllPersons()
        val debts = db.debtPaybackDao().getAllItems()
        val folders = db.folderDao().getAllFolders()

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
                    "folder_id" INTEGER DEFAULT 0
                );
                """.trimIndent()
            )
            outDb.execSQL(
                """
                CREATE TABLE "debt_payback" (
                    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    "person_id" INTEGER NOT NULL,
                    "amount" REAL NOT NULL,
                    "date" INTEGER NOT NULL,
                    "is_debt" INTEGER NOT NULL,
                    "note" TEXT,
                    CONSTRAINT fk_persons FOREIGN KEY(person_id) REFERENCES person(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            outDb.execSQL(
                """
                CREATE TABLE "iou_folder" (
                    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    "name" TEXT NOT NULL,
                    "color_index" INTEGER DEFAULT 0,
                    "parent_folder_id" INTEGER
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
                folders.forEach { f ->
                    val stmt = outDb.compileStatement("INSERT INTO iou_folder (id, name, color_index, parent_folder_id) VALUES (?, ?, ?, ?)")
                    stmt.bindLong(1, f.id)
                    stmt.bindString(2, f.name)
                    stmt.bindLong(3, f.colorIndex.toLong())
                    if (f.parentFolderId != null) stmt.bindLong(4, f.parentFolderId) else stmt.bindNull(4)
                    stmt.executeInsert()
                }

                persons.forEach { p ->
                    val stmt = outDb.compileStatement("INSERT INTO person (id, name, profile_img_color_index, address, phone, folder_id) VALUES (?, ?, ?, ?, ?, ?)")
                    stmt.bindLong(1, p.id)
                    stmt.bindString(2, p.name)
                    stmt.bindLong(3, p.profileImgColorIndex.toLong())
                    if (p.address != null) stmt.bindString(4, p.address) else stmt.bindNull(4)
                    if (p.phone != null) stmt.bindString(5, p.phone) else stmt.bindNull(5)
                    stmt.bindLong(6, p.folderId)
                    stmt.executeInsert()
                }

                debts.forEach { d ->
                    val stmt = outDb.compileStatement("INSERT INTO debt_payback (id, person_id, amount, date, is_debt, note) VALUES (?, ?, ?, ?, ?, ?)")
                    stmt.bindLong(1, d.id)
                    stmt.bindLong(2, d.personId)
                    stmt.bindDouble(3, kotlin.math.abs(d.amount))
                    // Store in seconds (10-digits) for external app compatibility, matching SQLite standard
                    val exportDate = if (d.date > 99_999_999_999L) d.date / 1000L else d.date
                    stmt.bindLong(4, exportDate)
                    val dbIsDebt = if (d.amount < 0 || d.isDebt == 1) 1 else 0
                    stmt.bindLong(5, dbIsDebt.toLong())
                    if (d.note != null) stmt.bindString(6, d.note) else stmt.bindNull(6)
                    stmt.executeInsert()
                }

                if (includeSettings) {
                    val settings = ThemeHelper.getAllSettingsMap(context)
                    settings.forEach { (k, v) ->
                        val stmt = outDb.compileStatement("INSERT OR REPLACE INTO app_settings (\"key\", \"value\") VALUES (?, ?)")
                        stmt.bindString(1, k)
                        stmt.bindString(2, v)
                        stmt.executeInsert()
                    }
                }

                outDb.setTransactionSuccessful()
            } finally {
                outDb.endTransaction()
            }
        } finally {
            outDb.close()
        }

        pruneOldBackups(context)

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

            // Sort and prune this specific directory if files exceed max
            if (max > 0) {
                val nonZeroInDir = list.filter { it.length() > 0L }.sortedByDescending {
                    maxOf(it.lastModified(), extractTimestampFromFilename(it.name))
                }
                if (nonZeroInDir.size > max) {
                    for (i in max until nonZeroInDir.size) {
                        forceDeleteFile(context, nonZeroInDir[i])
                    }
                }
            }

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

        // 0. Delete any SQLite journal, wal, or shm auxiliary files
        try {
            File("${f.absolutePath}-journal").delete()
            File("${f.absolutePath}-wal").delete()
            File("${f.absolutePath}-shm").delete()
        } catch (_: Exception) {}

        // 0b. Truncate file to zero bytes immediately so it frees up storage and won't be counted as a valid backup
        try {
            java.io.RandomAccessFile(f, "rw").use { raf ->
                raf.setLength(0)
            }
        } catch (_: Exception) {}

        // 1. Direct standard file delete
        try {
            f.setWritable(true, false)
            if (f.delete()) return true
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
            // Check person table columns
            var hasFolderIdCol = false
            inDb.rawQuery("PRAGMA table_info(person)", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val colName = cursor.getString(1)
                    if (colName == "folder_id") hasFolderIdCol = true
                }
            }

            // Read person table
            val personQuery = if (hasFolderIdCol) {
                "SELECT id, name, profile_img_color_index, address, phone, folder_id FROM person"
            } else {
                "SELECT id, name, profile_img_color_index, address, phone FROM person"
            }

            inDb.rawQuery(personQuery, null).use { cursor ->
                while (cursor.moveToNext()) {
                    val folderId = if (hasFolderIdCol && !cursor.isNull(5)) cursor.getLong(5) else 0L
                    personList.add(
                        PersonEntity(
                            id = cursor.getLong(0),
                            name = cursor.getString(1) ?: "Contact",
                            profileImgColorIndex = cursor.getInt(2),
                            address = if (cursor.isNull(3)) null else cursor.getString(3),
                            phone = if (cursor.isNull(4)) null else cursor.getString(4),
                            folderId = folderId
                        )
                    )
                }
            }

            // Read debt_payback table
            // In the external SQLite database:
            // is_debt == 1 means "I Owe" (Debt record, negative net balance)
            // is_debt == 0 means "They Owe" (Payment / credit, positive net balance)
            inDb.rawQuery("SELECT id, person_id, amount, date, is_debt, note FROM debt_payback", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val rawAmount = cursor.getDouble(2)
                    val rawIsDebt = cursor.getInt(4)
                    val rawDate = cursor.getLong(3)

                    // Normalize date timestamp:
                    // If in seconds (10 digits, e.g. 1793919344), convert to milliseconds (* 1000L).
                    // This fixes the 'all debts dated 21/1/1970' bug when importing from external SQLite databases.
                    val normalizedDate = if (rawDate in 1L..99_999_999_999L) {
                        rawDate * 1000L
                    } else if (rawDate <= 0L) {
                        System.currentTimeMillis()
                    } else {
                        rawDate
                    }

                    val signedAmount = if (rawIsDebt == 1) -kotlin.math.abs(rawAmount) else kotlin.math.abs(rawAmount)

                    debtList.add(
                        DebtPaybackEntity(
                            id = cursor.getLong(0),
                            personId = cursor.getLong(1),
                            amount = signedAmount,
                            date = normalizedDate,
                            isDebt = rawIsDebt,
                            note = if (cursor.isNull(5)) null else cursor.getString(5)
                        )
                    )
                }
            }

            // Check if iou_folder table exists
            val hasFolderTable = inDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='iou_folder'", null).use { it.moveToFirst() }
            if (hasFolderTable) {
                inDb.rawQuery("SELECT id, name, color_index, parent_folder_id FROM iou_folder", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        folderList.add(
                            FolderEntity(
                                id = cursor.getLong(0),
                                name = cursor.getString(1) ?: "Folder",
                                colorIndex = cursor.getInt(2),
                                parentFolderId = if (cursor.isNull(3)) null else cursor.getLong(3)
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
            // Standard Replace Mode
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
            // Merge Mode: Combine with existing data without deleting
            appDb.runInTransaction {
                kotlinx.coroutines.runBlocking {
                    val existingPersons = appDb.personDao().getAllPersons()
                    val personIdMap = mutableMapOf<Long, Long>()

                    personList.forEach { incomingPerson ->
                        val matched = existingPersons.find { it.name.trim().equals(incomingPerson.name.trim(), ignoreCase = true) }
                        if (matched != null) {
                            personIdMap[incomingPerson.id] = matched.id
                        } else {
                            val newPerson = incomingPerson.copy(id = 0)
                            val insertedId = appDb.personDao().insert(newPerson)
                            personIdMap[incomingPerson.id] = insertedId
                        }
                    }

                    val existingDebts = appDb.debtPaybackDao().getAllItems()
                    val debtsToInsert = mutableListOf<DebtPaybackEntity>()

                    debtList.forEach { incomingDebt ->
                        val mappedPersonId = personIdMap[incomingDebt.personId] ?: incomingDebt.personId
                        val isDuplicate = existingDebts.any {
                            it.personId == mappedPersonId &&
                                    it.amount == incomingDebt.amount &&
                                    it.date == incomingDebt.date &&
                                    it.isDebt == incomingDebt.isDebt &&
                                    it.note == incomingDebt.note
                        }
                        if (!isDuplicate) {
                            debtsToInsert.add(incomingDebt.copy(id = 0, personId = mappedPersonId))
                        }
                    }

                    if (debtsToInsert.isNotEmpty()) {
                        appDb.debtPaybackDao().insertAll(debtsToInsert)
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
        val persons = db.personDao().getAllPersons()
        val debts = db.debtPaybackDao().getAllItems()
        val folders = db.folderDao().getAllFolders()
        val settings = ThemeHelper.getAllSettingsMap(context)

        val root = JSONObject()
        root.put("version", 2)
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
            personsArray.put(obj)
        }
        root.put("persons", personsArray)

        val debtsArray = JSONArray()
        debts.forEach { d ->
            val obj = JSONObject()
            obj.put("id", d.id)
            obj.put("personId", d.personId)
            obj.put("amount", d.amount)
            obj.put("date", d.date)
            obj.put("isDebt", d.isDebt)
            obj.put("note", d.note ?: "")
            debtsArray.put(obj)
        }
        root.put("debts", debtsArray)

        val foldersArray = JSONArray()
        folders.forEach { f ->
            val obj = JSONObject()
            obj.put("id", f.id)
            obj.put("name", f.name)
            obj.put("color", f.colorIndex)
            f.parentFolderId?.let { obj.put("parent", it) }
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
                        folderId = obj.optLong("folderId", 0L)
                    )
                )
            }

            val debtList = mutableListOf<DebtPaybackEntity>()
            for (i in 0 until debtsArray.length()) {
                val obj = debtsArray.getJSONObject(i)
                val rawDate = obj.optLong("date", System.currentTimeMillis())
                val normalizedDate = if (rawDate in 1L..99_999_999_999L) rawDate * 1000L else if (rawDate <= 0L) System.currentTimeMillis() else rawDate
                debtList.add(
                    DebtPaybackEntity(
                        id = obj.optLong("id", 0L),
                        personId = obj.optLong("personId", 0L),
                        amount = obj.optDouble("amount", 0.0),
                        date = normalizedDate,
                        isDebt = obj.optInt("isDebt", 1),
                        note = obj.optString("note").ifBlank { null }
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
                        parentFolderId = if (obj.has("parent")) obj.getLong("parent") else null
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
                        appDb.folderDao().insertAll(folderList)
                        appDb.personDao().insertAll(personList)
                        appDb.debtPaybackDao().insertAll(debtList)
                    }
                }
            } else {
                appDb.runInTransaction {
                    kotlinx.coroutines.runBlocking {
                        val existingPersons = appDb.personDao().getAllPersons()
                        val personIdMap = mutableMapOf<Long, Long>()
                        personList.forEach { incoming ->
                            val matched = existingPersons.find { it.name.trim().equals(incoming.name.trim(), ignoreCase = true) }
                            if (matched != null) {
                                personIdMap[incoming.id] = matched.id
                            } else {
                                val insertedId = appDb.personDao().insert(incoming.copy(id = 0))
                                personIdMap[incoming.id] = insertedId
                            }
                        }
                        val debtsToInsert = debtList.map { d ->
                            d.copy(id = 0, personId = personIdMap[d.personId] ?: d.personId)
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
