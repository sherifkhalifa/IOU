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
     * "an entry with the net amount and note settlement is added but previous debts not changed"
     */
    suspend fun settleAll(personId: Long) = withContext(Dispatchers.IO) {
        val items = debtPaybackDao.getItemsForPerson(personId)
        val tempSummary = PersonSummary(
            person = PersonEntity(id = personId, name = ""),
            items = items
        )
        val net = tempSummary.netBalance
        if (net != 0.0) {
            val settlementEntry = DebtPaybackEntity(
                personId = personId,
                amount = abs(net),
                date = System.currentTimeMillis(),
                isDebt = 0, // 0 = Payback / settlement
                note = "Settlement"
            )
            debtPaybackDao.insert(settlementEntry)
            triggerAutoBackup()
        }
    }

    suspend fun deleteItem(item: DebtPaybackEntity) = withContext(Dispatchers.IO) {
        debtPaybackDao.delete(item)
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

            resolver.query(contactUri, arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: ""
                    val contactId = if (idIdx >= 0) cursor.getString(idIdx) else null

                    if (contactId != null) {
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
                    }
                }
            }

            if (name.isNotBlank()) Pair(name, phone) else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getDatabase(): AppDatabase = db
}
