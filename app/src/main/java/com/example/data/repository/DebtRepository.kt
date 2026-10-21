package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.util.SqliteBackupHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

class DebtRepository(
    private val db: AppDatabase,
    private val context: Context
) {
    private val personDao = db.personDao()
    private val debtPaybackDao = db.debtPaybackDao()

    val allPersonsFlow: Flow<List<PersonEntity>> = personDao.getAllPersonsFlow()
    val allItemsFlow: Flow<List<DebtPaybackEntity>> = debtPaybackDao.getAllItemsFlow()

    fun getPersonByIdFlow(id: Long): Flow<PersonEntity?> = personDao.getPersonByIdFlow(id)

    fun getItemsForPersonFlow(personId: Long): Flow<List<DebtPaybackEntity>> =
        debtPaybackDao.getItemsForPersonFlow(personId)

    val personSummariesFlow: Flow<List<PersonSummary>> = combine(
        allPersonsFlow,
        allItemsFlow
    ) { persons, items ->
        persons.map { person ->
            val personItems = items.filter { it.personId == person.id }
            PersonSummary(person = person, items = personItems)
        }
    }.flowOn(Dispatchers.Default)

    suspend fun addPerson(
        name: String,
        phone: String = "",
        address: String? = null,
        colorIndex: Int = (abs(name.hashCode()) % 12)
    ): Long = withContext(Dispatchers.IO) {
        val person = PersonEntity(
            name = name.trim(),
            phone = if (phone.isNotBlank()) phone.trim() else null,
            address = if (!address.isNullOrBlank()) address.trim() else null,
            profileImgColorIndex = colorIndex
        )
        personDao.insert(person)
    }

    suspend fun updateAvatar(personId: Long, colorIndex: Int, customInitials: String?) = withContext(Dispatchers.IO) {
        personDao.updateAvatar(personId, colorIndex, customInitials)
    }

    suspend fun deletePerson(person: PersonEntity) = withContext(Dispatchers.IO) {
        personDao.delete(person)
    }

    suspend fun deletePersonById(id: Long) = withContext(Dispatchers.IO) {
        personDao.deleteById(id)
    }

    suspend fun deletePersonsByIds(ids: List<Long>) = withContext(Dispatchers.IO) {
        personDao.deleteByIds(ids)
    }

    suspend fun addDebt(
        personId: Long,
        amount: Double,
        isIOwe: Boolean, // true = I owe them (negative), false = they owe me (positive)
        note: String?,
        date: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val signedAmount = if (isIOwe) -abs(amount) else abs(amount)
        val entry = DebtPaybackEntity(
            personId = personId,
            amount = signedAmount,
            date = date,
            isDebt = 1,
            note = note
        )
        val id = debtPaybackDao.insert(entry)
        triggerAutoBackup()
        id
    }

    suspend fun addPayment(
        personId: Long,
        amount: Double,
        note: String = "Payment",
        date: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val entry = DebtPaybackEntity(
            personId = personId,
            amount = abs(amount),
            date = date,
            isDebt = 0, // Payback
            note = note
        )
        val id = debtPaybackDao.insert(entry)
        triggerAutoBackup()
        id
    }

    /**
     * Settle All as requested by user:
     * "Settlement just add an entry with same net balance so I get zero with normal owe or owed and description settlement"
     */
    suspend fun settleAll(personId: Long) = withContext(Dispatchers.IO) {
        val items = debtPaybackDao.getItemsForPerson(personId)
        val tempSummary = PersonSummary(
            person = PersonEntity(id = personId, name = ""),
            items = items
        )
        val net = tempSummary.netBalance
        if (net != 0.0) {
            // Adding -net with isDebt = 1 ensures net + (-net) = 0 exactly.
            val settlementAmount = -net
            val settlementEntry = DebtPaybackEntity(
                personId = personId,
                amount = settlementAmount,
                date = System.currentTimeMillis(),
                isDebt = 1,
                note = "Settlement"
            )
            debtPaybackDao.insert(settlementEntry)
            triggerAutoBackup()
        }
    }

    suspend fun updateDebt(item: DebtPaybackEntity) = withContext(Dispatchers.IO) {
        debtPaybackDao.update(item)
        triggerAutoBackup()
    }

    suspend fun deleteItem(item: DebtPaybackEntity) = withContext(Dispatchers.IO) {
        debtPaybackDao.delete(item)
        triggerAutoBackup()
    }

    suspend fun deleteDebtsByIds(ids: List<Long>) = withContext(Dispatchers.IO) {
        debtPaybackDao.deleteByIds(ids)
        triggerAutoBackup()
    }

    suspend fun separatePaymentsToNormalEntries(personId: Long) = withContext(Dispatchers.IO) {
        val items = debtPaybackDao.getItemsForPerson(personId)
        val refRegex = Regex("\\[ref:\\d+\\]")
        items.forEach { item ->
            if (item.note != null && refRegex.containsMatchIn(item.note)) {
                val cleanedNote = item.note.replace(refRegex, "").trim()
                val updated = item.copy(note = cleanedNote.ifEmpty { "Payment" })
                debtPaybackDao.update(updated)
            }
        }
        triggerAutoBackup()
    }

    suspend fun triggerAutoBackup() = withContext(Dispatchers.IO) {
        try {
            SqliteBackupHelper.createBackup(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resolveContactFromUri(contactUri: Uri): Pair<String, String>? {
        return try {
            val resolver = context.contentResolver
            var name = ""
            var phone = ""

            // 1. Direct query from picked URI (always permitted by Android picker result)
            try {
                resolver.query(contactUri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: ""

                        val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        if (phoneIdx >= 0) phone = cursor.getString(phoneIdx) ?: ""

                        val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                        val contactId = if (idIdx >= 0) cursor.getString(idIdx) else null

                        // 2. Query phone safely in isolated try block so SecurityException doesn't drop name
                        if (phone.isBlank() && contactId != null) {
                            try {
                                resolver.query(
                                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                    arrayOf(contactId),
                                    null
                                )?.use { pCursor ->
                                    if (pCursor.moveToFirst()) {
                                        val pIdx = pCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                        if (pIdx >= 0) phone = pCursor.getString(pIdx) ?: ""
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                    }
                }
            } catch (_: Exception) {}

            if (name.isNotBlank()) Pair(name, phone) else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private val folderDao = db.folderDao()

    val allFoldersFlow: Flow<List<com.example.data.model.FolderEntity>> = folderDao.getAllFoldersFlow()

    suspend fun createFolder(name: String, colorIndex: Int = 0): Long = withContext(Dispatchers.IO) {
        val f = com.example.data.model.FolderEntity(name = name.trim(), colorIndex = colorIndex)
        val id = folderDao.insert(f)
        triggerAutoBackup()
        id
    }

    suspend fun updateFolder(folder: com.example.data.model.FolderEntity) = withContext(Dispatchers.IO) {
        folderDao.update(folder)
        triggerAutoBackup()
    }

    suspend fun deleteFolder(id: Long) = withContext(Dispatchers.IO) {
        folderDao.deleteById(id)
        // Reset persons that were in this folder
        val allPersons = personDao.getAllPersons()
        allPersons.filter { it.folderId == id }.forEach {
            personDao.updatePersonFolder(it.id, 0L)
        }
        triggerAutoBackup()
    }

    suspend fun setPersonFolder(personId: Long, folderId: Long) = withContext(Dispatchers.IO) {
        personDao.updatePersonFolder(personId, folderId)
        triggerAutoBackup()
    }

    fun getDatabase(): AppDatabase = db
}
