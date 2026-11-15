package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.util.SqliteBackupHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

data class PickedContactData(
    val name: String,
    val phoneNumbers: List<String>
)

class DebtRepository(
    private val db: AppDatabase,
    private val context: Context
) {
    private val personDao = db.personDao()
    private val debtPaybackDao = db.debtPaybackDao()
    private val folderDao = db.folderDao()

    val allPersonsFlow: Flow<List<PersonEntity>> = personDao.getAllPersonsFlow()
    val favoritePersonsFlow: Flow<List<PersonEntity>> = personDao.getFavoritePersonsFlow()
    val allItemsFlow: Flow<List<DebtPaybackEntity>> = debtPaybackDao.getAllItemsFlow()
    val allFoldersFlow: Flow<List<FolderEntity>> = folderDao.getAllFoldersFlow()

    // Recycle bin flows
    val recycleBinPersonsFlow: Flow<List<PersonEntity>> = personDao.getRecycleBinPersonsFlow()
    val recycleBinDebtsFlow: Flow<List<DebtPaybackEntity>> = debtPaybackDao.getRecycleBinDebtsFlow()

    // Archive flows
    val archivedPersonsFlow: Flow<List<PersonEntity>> = personDao.getArchivedPersonsFlow()
    val archivedFoldersFlow: Flow<List<FolderEntity>> = folderDao.getArchivedFoldersFlow()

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

    val favoriteSummariesFlow: Flow<List<PersonSummary>> = combine(
        favoritePersonsFlow,
        allItemsFlow
    ) { favorites, items ->
        favorites.map { person ->
            val personItems = items.filter { it.personId == person.id }
            PersonSummary(person = person, items = personItems)
        }
    }.flowOn(Dispatchers.Default)

    suspend fun addPerson(
        name: String,
        phone: String = "",
        address: String? = null,
        folderId: Long = 0L,
        colorIndex: Int = (abs(name.hashCode()) % 12)
    ): Long = withContext(Dispatchers.IO) {
        val person = PersonEntity(
            name = name.trim(),
            phone = if (phone.isNotBlank()) phone.trim() else null,
            address = if (!address.isNullOrBlank()) address.trim() else null,
            folderId = folderId,
            profileImgColorIndex = colorIndex,
            createdAt = System.currentTimeMillis()
        )
        val id = personDao.insert(person)
        triggerAutoBackup()
        id
    }

    suspend fun updatePerson(person: PersonEntity) = withContext(Dispatchers.IO) {
        personDao.update(person)
        triggerAutoBackup()
    }

    suspend fun updateAvatar(personId: Long, colorIndex: Int, customInitials: String?) = withContext(Dispatchers.IO) {
        personDao.updateAvatar(personId, colorIndex, customInitials)
    }

    suspend fun setPersonPinned(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        personDao.setPinned(id, isPinned)
    }

    suspend fun setPersonPinnedBottom(id: Long, isPinnedBottom: Boolean) = withContext(Dispatchers.IO) {
        personDao.setPinnedBottom(id, isPinnedBottom)
    }

    suspend fun unpinPerson(id: Long) = withContext(Dispatchers.IO) {
        personDao.unpin(id)
    }

    suspend fun setPersonFavorite(id: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        personDao.setFavorite(id, isFavorite)
    }

    suspend fun setDebtPinned(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        debtPaybackDao.setPinned(id, isPinned)
    }

    suspend fun setDebtPinnedBottom(id: Long, isPinnedBottom: Boolean) = withContext(Dispatchers.IO) {
        debtPaybackDao.setPinnedBottom(id, isPinnedBottom)
    }

    suspend fun unpinDebt(id: Long) = withContext(Dispatchers.IO) {
        debtPaybackDao.unpin(id)
    }

    suspend fun setFolderPinned(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        folderDao.setPinned(id, isPinned)
    }

    suspend fun setFolderPinnedBottom(id: Long, isPinnedBottom: Boolean) = withContext(Dispatchers.IO) {
        folderDao.setPinnedBottom(id, isPinnedBottom)
    }

    suspend fun unpinFolder(id: Long) = withContext(Dispatchers.IO) {
        folderDao.unpin(id)
    }

    // Soft delete to Recycle Bin (cascades person's debts to recycle bin)
    suspend fun moveToRecycleBin(personId: Long) = withContext(Dispatchers.IO) {
        personDao.moveToRecycleBin(personId)
        debtPaybackDao.moveByPersonIdToRecycleBin(personId)
        triggerAutoBackup()
    }

    suspend fun moveDebtToRecycleBin(debtId: Long) = withContext(Dispatchers.IO) {
        debtPaybackDao.moveToRecycleBin(debtId)
        triggerAutoBackup()
    }

    suspend fun moveMultipleDebtsToRecycleBin(ids: List<Long>) = withContext(Dispatchers.IO) {
        debtPaybackDao.moveMultipleToRecycleBin(ids)
        triggerAutoBackup()
    }

    suspend fun moveMultiplePersonsToRecycleBin(ids: List<Long>) = withContext(Dispatchers.IO) {
        personDao.moveMultipleToRecycleBin(ids)
        debtPaybackDao.moveMultipleByPersonIdsToRecycleBin(ids)
        triggerAutoBackup()
    }

    // Restore from Recycle Bin
    suspend fun restorePersonFromRecycleBin(personId: Long) = withContext(Dispatchers.IO) {
        personDao.restoreFromRecycleBin(personId)
        debtPaybackDao.restoreByPersonIdFromRecycleBin(personId)
        triggerAutoBackup()
    }

    suspend fun restoreMultiplePersonsFromRecycleBin(personIds: List<Long>) = withContext(Dispatchers.IO) {
        personDao.restoreMultipleFromRecycleBin(personIds)
        debtPaybackDao.restoreMultipleByPersonIdsFromRecycleBin(personIds)
        triggerAutoBackup()
    }

    suspend fun restoreDebtFromRecycleBin(debtId: Long) = withContext(Dispatchers.IO) {
        debtPaybackDao.restoreFromRecycleBin(debtId)
        triggerAutoBackup()
    }

    suspend fun restoreMultipleDebtsFromRecycleBin(debtIds: List<Long>) = withContext(Dispatchers.IO) {
        debtPaybackDao.restoreMultipleFromRecycleBin(debtIds)
        triggerAutoBackup()
    }

    suspend fun restoreAllFromRecycleBin() = withContext(Dispatchers.IO) {
        personDao.restoreAll()
        debtPaybackDao.restoreAll()
        triggerAutoBackup()
    }

    // Permanent delete
    suspend fun deletePersonPermanently(id: Long) = withContext(Dispatchers.IO) {
        personDao.deletePermanently(id)
        debtPaybackDao.deletePermanentlyByPersonId(id)
        triggerAutoBackup()
    }

    suspend fun deleteMultiplePersonsPermanently(ids: List<Long>) = withContext(Dispatchers.IO) {
        personDao.deletePermanentlyByIds(ids)
        debtPaybackDao.deletePermanentlyByPersonIds(ids)
        triggerAutoBackup()
    }

    suspend fun deleteDebtPermanently(id: Long) = withContext(Dispatchers.IO) {
        debtPaybackDao.deletePermanently(id)
        triggerAutoBackup()
    }

    suspend fun deleteMultipleDebtsPermanently(ids: List<Long>) = withContext(Dispatchers.IO) {
        debtPaybackDao.deletePermanentlyByIds(ids)
        triggerAutoBackup()
    }

    suspend fun emptyRecycleBin() = withContext(Dispatchers.IO) {
        personDao.emptyRecycleBin()
        debtPaybackDao.emptyRecycleBin()
        triggerAutoBackup()
    }

    suspend fun purgeExpiredRecycleBinItems() = withContext(Dispatchers.IO) {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000L)
        personDao.purgeOldDeleted(thirtyDaysAgo)
        debtPaybackDao.purgeOldDeleted(thirtyDaysAgo)
    }

    suspend fun cleanupOrphanedDebts() = withContext(Dispatchers.IO) {
        try {
            debtPaybackDao.syncDeletedPersonDebts()
            debtPaybackDao.deleteOrphanedDebts()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Legacy delete methods
    suspend fun deletePerson(person: PersonEntity) = moveToRecycleBin(person.id)
    suspend fun deletePersonById(id: Long) = moveToRecycleBin(id)
    suspend fun deletePersonsByIds(ids: List<Long>) = moveMultiplePersonsToRecycleBin(ids)

    suspend fun addDebt(
        personId: Long,
        amount: Double,
        isIOwe: Boolean, // true = I owe them (negative), false = they owe me (positive)
        note: String?,
        date: Long = System.currentTimeMillis(),
        currencyCode: String? = null,
        isRecurring: Boolean = false,
        recurrenceInterval: String? = null,
        recurrenceEndType: String? = null,
        recurrenceEndDate: Long? = null,
        recurrenceMaxCount: Int? = null,
        isRecurrenceActive: Boolean = true,
        folderId: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val signedAmount = if (amount == 0.0) 0.0 else if (isIOwe) -abs(amount) else abs(amount)
        val entry = DebtPaybackEntity(
            personId = personId,
            folderId = folderId,
            amount = signedAmount,
            date = date,
            isDebt = if (isIOwe) 1 else 0,
            note = note,
            currencyCode = currencyCode,
            isRecurring = isRecurring,
            recurrenceInterval = recurrenceInterval,
            recurrenceEndType = recurrenceEndType,
            recurrenceEndDate = recurrenceEndDate,
            recurrenceMaxCount = recurrenceMaxCount,
            isRecurrenceActive = isRecurrenceActive
        )
        val id = debtPaybackDao.insert(entry)
        triggerAutoBackup()
        id
    }

    suspend fun setRecurrenceActive(debtId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        debtPaybackDao.setRecurrenceActive(debtId, isActive)
        triggerAutoBackup()
    }

    suspend fun setMultipleRecurrenceActive(debtIds: List<Long>, isActive: Boolean) = withContext(Dispatchers.IO) {
        debtPaybackDao.setMultipleRecurrenceActive(debtIds, isActive)
        triggerAutoBackup()
    }

    suspend fun addPayment(
        personId: Long,
        amount: Double,
        note: String = "Payment",
        date: Long = System.currentTimeMillis(),
        currencyCode: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val entry = DebtPaybackEntity(
            personId = personId,
            amount = amount,
            date = date,
            isDebt = 0,
            note = note,
            currencyCode = currencyCode
        )
        val id = debtPaybackDao.insert(entry)
        triggerAutoBackup()
        id
    }

    suspend fun settleAll(personId: Long) = withContext(Dispatchers.IO) {
        val items = debtPaybackDao.getItemsForPerson(personId)
        val tempSummary = PersonSummary(
            person = PersonEntity(id = personId, name = ""),
            items = items
        )
        val net = tempSummary.netBalance
        if (net != 0.0) {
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

    suspend fun invertAllDebtsAndPayments() = withContext(Dispatchers.IO) {
        val all = debtPaybackDao.getAllItems()
        val inverted = all.map { it.copy(isDebt = if (it.isDebt == 1) 0 else 1) }
        debtPaybackDao.updateAll(inverted)
        triggerAutoBackup()
    }

    suspend fun swapTheyOweAndIOwe() = withContext(Dispatchers.IO) {
        val all = debtPaybackDao.getAllItems()
        val inverted = all.map { it.copy(amount = -it.amount) }
        debtPaybackDao.updateAll(inverted)
        triggerAutoBackup()
    }

    suspend fun getDebtById(id: Long): DebtPaybackEntity? = withContext(Dispatchers.IO) {
        debtPaybackDao.getItemById(id)
    }

    suspend fun deleteItem(item: DebtPaybackEntity) = moveDebtToRecycleBin(item.id)
    suspend fun deleteDebtsByIds(ids: List<Long>) = moveMultipleDebtsToRecycleBin(ids)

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

    private fun triggerAutoBackup() {
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            try {
                SqliteBackupHelper.createBackup(context)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun resolveContactFromUri(contactUri: Uri): PickedContactData? {
        return try {
            val resolver = context.contentResolver
            var name = ""
            val phoneNumbers = mutableListOf<String>()

            // 1. Query contactUri directly to retrieve display name
            try {
                resolver.query(contactUri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            val n = cursor.getString(nameIdx)
                            if (!n.isNullOrBlank()) name = n.trim()
                        }
                        // Check if direct phone column exists
                        val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        if (numIdx >= 0) {
                            val num = cursor.getString(numIdx)?.trim()
                            if (!num.isNullOrBlank()) phoneNumbers.add(num)
                        }
                    }
                }
            } catch (_: Throwable) {}

            // 2. Query descendant Data directory under the granted contactUri (zero-permission safe)
            try {
                val dataUri = Uri.withAppendedPath(contactUri, ContactsContract.Contacts.Data.CONTENT_DIRECTORY)
                resolver.query(
                    dataUri,
                    arrayOf(
                        ContactsContract.Contacts.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        ContactsContract.Data.MIMETYPE
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val mimeIdx = cursor.getColumnIndex(ContactsContract.Data.MIMETYPE)

                    while (cursor.moveToNext()) {
                        if (name.isBlank() && nameIdx >= 0) {
                            val n = cursor.getString(nameIdx)
                            if (!n.isNullOrBlank()) name = n.trim()
                        }
                        if (mimeIdx >= 0) {
                            val mime = cursor.getString(mimeIdx)
                            if (mime == ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE && numIdx >= 0) {
                                val num = cursor.getString(numIdx)?.trim()
                                if (!num.isNullOrBlank() && !phoneNumbers.contains(num)) {
                                    phoneNumbers.add(num)
                                }
                            }
                        } else if (numIdx >= 0) {
                            val num = cursor.getString(numIdx)?.trim()
                            if (!num.isNullOrBlank() && !phoneNumbers.contains(num)) {
                                phoneNumbers.add(num)
                            }
                        }
                    }
                }
            } catch (_: Throwable) {}

            if (name.isNotBlank() || phoneNumbers.isNotEmpty()) {
                PickedContactData(name.ifBlank { "Contact" }, phoneNumbers)
            } else null
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    fun queryAllDeviceContacts(): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        try {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.READ_CONTACTS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                return list
            }
            val resolver = context.contentResolver
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = mutableSetOf<String>()
                while (cursor.moveToNext()) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx) ?: "" else ""
                    if (name.isNotBlank()) {
                        val key = "${name.trim().lowercase()}::${num.trim()}"
                        if (!seen.contains(key)) {
                            seen.add(key)
                            list.add(Pair(name.trim(), num.trim()))
                        }
                    }
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        return list
    }

    suspend fun insertRawDebtItem(item: DebtPaybackEntity): Long = withContext(Dispatchers.IO) {
        val id = debtPaybackDao.insert(item)
        triggerAutoBackup()
        id
    }

    suspend fun createFolder(name: String, colorIndex: Int = 0, iconIndex: Int = 0): Long = withContext(Dispatchers.IO) {
        val f = FolderEntity(name = name.trim(), colorIndex = colorIndex, iconIndex = iconIndex)
        val id = folderDao.insert(f)
        triggerAutoBackup()
        id
    }

    suspend fun updateFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        folderDao.update(folder)
        triggerAutoBackup()
    }

    suspend fun updateFolderDetails(id: Long, name: String, iconIndex: Int, colorIndex: Int) = withContext(Dispatchers.IO) {
        folderDao.updateFolderDetails(id, name.trim(), iconIndex, colorIndex)
        triggerAutoBackup()
    }

    suspend fun setFolderArchived(id: Long, isArchived: Boolean) = withContext(Dispatchers.IO) {
        folderDao.setArchived(id, isArchived)
        triggerAutoBackup()
    }

    suspend fun setPersonArchived(id: Long, isArchived: Boolean) = withContext(Dispatchers.IO) {
        personDao.setArchived(id, isArchived)
        triggerAutoBackup()
    }

    suspend fun setMultiplePersonsArchived(ids: List<Long>, isArchived: Boolean) = withContext(Dispatchers.IO) {
        personDao.setMultipleArchived(ids, isArchived)
        triggerAutoBackup()
    }

    suspend fun deleteFolder(id: Long) = withContext(Dispatchers.IO) {
        folderDao.deleteById(id)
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

    fun getFoldersForPersonFlow(personId: Long): Flow<List<FolderEntity>> =
        folderDao.getFoldersForPersonFlow(personId)

    suspend fun createFolderForPerson(
        personId: Long,
        name: String,
        parentFolderId: Long? = null,
        colorIndex: Int = 0,
        iconIndex: Int = 0
    ): Long = withContext(Dispatchers.IO) {
        val f = FolderEntity(
            name = name.trim(),
            personId = personId,
            parentFolderId = parentFolderId,
            colorIndex = colorIndex,
            iconIndex = iconIndex,
            isPinned = false
        )
        val id = folderDao.insert(f)
        triggerAutoBackup()
        id
    }

    suspend fun setDebtFolder(debtId: Long, folderId: Long) = withContext(Dispatchers.IO) {
        debtPaybackDao.updateDebtFolder(debtId, folderId)
        triggerAutoBackup()
    }

    fun getDatabase(): AppDatabase = db
}
