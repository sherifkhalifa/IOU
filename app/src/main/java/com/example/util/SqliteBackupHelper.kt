package com.example.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.PersonEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val sizeBytes: Long
)

object SqliteBackupHelper {
    private const val MAX_BACKUPS = 3
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun getBackupDirectory(context: Context): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun createBackup(context: Context): File = withContext(Dispatchers.IO) {
        val backupDir = getBackupDirectory(context)
        val timestamp = System.currentTimeMillis()
        val filename = "iou_backup_${dateFormat.format(Date(timestamp))}.sqlite"
        val destFile = File(backupDir, filename)

        val db = AppDatabase.getInstance(context)
        // Read directly from Room DAOs to generate clean SQLite file
        val persons = db.personDao().getAllPersons()
        val debts = db.debtPaybackDao().getAllItems()

        // Create new SQLite file with exact schema matching user's .sqlite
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
                    "phone" TEXT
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
            outDb.execSQL("CREATE INDEX idx_person_search ON person (phone, address);")
            outDb.execSQL("CREATE INDEX idx_debt_payback_perf ON debt_payback (person_id, is_debt, date);")
            outDb.execSQL("CREATE INDEX idx_debt_payback_person ON debt_payback (person_id);")
            outDb.execSQL("CREATE INDEX name_index ON person (name);")

            // Insert records
            outDb.beginTransaction()
            try {
                persons.forEach { p ->
                    val stmt = outDb.compileStatement("INSERT INTO person (id, name, profile_img_color_index, address, phone) VALUES (?, ?, ?, ?, ?)")
                    stmt.bindLong(1, p.id)
                    stmt.bindString(2, p.name)
                    stmt.bindLong(3, p.profileImgColorIndex.toLong())
                    if (p.address != null) stmt.bindString(4, p.address) else stmt.bindNull(4)
                    if (p.phone != null) stmt.bindString(5, p.phone) else stmt.bindNull(5)
                    stmt.executeInsert()
                }

                debts.forEach { d ->
                    val stmt = outDb.compileStatement("INSERT INTO debt_payback (id, person_id, amount, date, is_debt, note) VALUES (?, ?, ?, ?, ?, ?)")
                    stmt.bindLong(1, d.id)
                    stmt.bindLong(2, d.personId)
                    stmt.bindDouble(3, d.amount)
                    stmt.bindLong(4, d.date)
                    stmt.bindLong(5, d.isDebt.toLong())
                    if (d.note != null) stmt.bindString(6, d.note) else stmt.bindNull(6)
                    stmt.executeInsert()
                }
                outDb.setTransactionSuccessful()
            } finally {
                outDb.endTransaction()
            }
        } finally {
            outDb.close()
        }

        pruneOldBackups(context)
        destFile
    }

    fun pruneOldBackups(context: Context) {
        val backupDir = getBackupDirectory(context)
        val files = backupDir.listFiles { f -> f.isFile && (f.name.endsWith(".sqlite") || f.name.endsWith(".db")) } ?: return
        if (files.size > MAX_BACKUPS) {
            val sorted = files.sortedByDescending { it.lastModified() }
            for (i in MAX_BACKUPS until sorted.size) {
                sorted[i].delete()
            }
        }
    }

    fun getLocalBackups(context: Context): List<BackupFileInfo> {
        val backupDir = getBackupDirectory(context)
        val files = backupDir.listFiles { f -> f.isFile && (f.name.endsWith(".sqlite") || f.name.endsWith(".db") || f.name.endsWith(".txt")) } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }
            .take(MAX_BACKUPS)
            .map { file ->
                BackupFileInfo(
                    file = file,
                    name = file.name,
                    formattedDate = displayDateFormat.format(Date(file.lastModified())),
                    sizeBytes = file.length()
                )
            }
    }

    suspend fun restoreFromSqliteFile(context: Context, sqliteFile: File): Boolean = withContext(Dispatchers.IO) {
        val inDb = SQLiteDatabase.openDatabase(sqliteFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        val personList = mutableListOf<PersonEntity>()
        val debtList = mutableListOf<DebtPaybackEntity>()

        try {
            // Read person table
            inDb.rawQuery("SELECT id, name, profile_img_color_index, address, phone FROM person", null).use { cursor ->
                while (cursor.moveToNext()) {
                    personList.add(
                        PersonEntity(
                            id = cursor.getLong(0),
                            name = cursor.getString(1) ?: "Contact",
                            profileImgColorIndex = cursor.getInt(2),
                            address = if (cursor.isNull(3)) null else cursor.getString(3),
                            phone = if (cursor.isNull(4)) null else cursor.getString(4)
                        )
                    )
                }
            }

            // Read debt_payback table
            inDb.rawQuery("SELECT id, person_id, amount, date, is_debt, note FROM debt_payback", null).use { cursor ->
                while (cursor.moveToNext()) {
                    debtList.add(
                        DebtPaybackEntity(
                            id = cursor.getLong(0),
                            personId = cursor.getLong(1),
                            amount = cursor.getDouble(2),
                            date = cursor.getLong(3),
                            isDebt = cursor.getInt(4),
                            note = if (cursor.isNull(5)) null else cursor.getString(5)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext false
        } finally {
            inDb.close()
        }

        val appDb = AppDatabase.getInstance(context)
        appDb.runInTransaction {
            kotlinx.coroutines.runBlocking {
                appDb.debtPaybackDao().clearAll()
                appDb.personDao().clearAll()
                appDb.personDao().insertAll(personList)
                appDb.debtPaybackDao().insertAll(debtList)
            }
        }
        true
    }

    suspend fun exportToUri(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        // First generate fresh backup file
        val tempBackup = createBackup(context)
        FileInputStream(tempBackup).use { input ->
            context.contentResolver.openOutputStream(uri)?.use { output ->
                input.copyTo(output)
            }
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "temp_restore.sqlite")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext false

        val success = restoreFromSqliteFile(context, tempFile)
        tempFile.delete()
        success
    }
}
