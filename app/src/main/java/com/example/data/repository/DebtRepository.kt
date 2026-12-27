package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.util.CurrencyHelper
import com.example.util.PersonAutoDeleteHelper
import com.example.util.PersonIntegrityHelper
import com.example.util.RecurrenceScheduler
import com.example.util.SqliteBackupHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.TimeZone
import kotlin.math.abs

data class PickedContactData(
    val name: String,
    val phoneNumbers: List<String>
)

data class UpdateDebtResult(
    val recurringMovedToLatest: Boolean = false,
    val latestEntryId: Long? = null,
    val latestEntryDateMillis: Long? = null,
    val recurrenceCleared: Boolean = false
)

class DebtRepository(
    private val db: AppDatabase,
    private val context: Context
) {
    private val personDao = db.personDao()
    private val debtPaybackDao = db.debtPaybackDao()
    private val folderDao = db.folderDao()
    private val recurrenceMutex = Mutex()

    val allPersonsFlow: Flow<List<PersonEntity>> = personDao.getAllPersonsFlow()
    val favoritePersonsFlow: Flow<List<PersonEntity>> = personDao.getFavoritePersonsFlow()
    val allItemsFlow: Flow<List<DebtPaybackEntity>> = debtPaybackDao.getAllItemsFlow()
    val allFoldersFlow: Flow<List<FolderEntity>> = folderDao.getAllFoldersFlow()

    // Recycle bin flows
    val recycleBinPersonsFlow: Flow<List<PersonEntity>> = personDao.getRecycleBinPersonsFlow()
    val recycleBinDebtsFlow: Flow<List<DebtPaybackEntity>> = debtPaybackDao.getRecycleBinDebtsFlow()
    val allPersonsIncludingAllFlow: Flow<List<PersonEntity>> = personDao.getAllPersonsIncludingDeletedAndArchivedFlow()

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
        val cleanName = PersonIntegrityHelper.cleanDisplayName(name)
        require(cleanName.isNotEmpty()) { "Contact name cannot be empty" }
        val id = db.withTransaction {
            val allPersons = personDao.getAllPersonsIncludingDeletedAndArchived()
            if (PersonIntegrityHelper.isNameTaken(cleanName, allPersons)) {
                throw IllegalArgumentException("A contact named '$cleanName' already exists")
            }
            val safeFolderId = if (folderId > 0L) {
                val folder = folderDao.getFolderById(folderId)
                if (folder != null && !folder.isDeleted && !folder.isArchived && folder.personId == 0L) folderId else 0L
            } else 0L
            val person = PersonEntity(
                name = cleanName,
                phone = if (phone.isNotBlank()) phone.trim() else null,
                address = if (!address.isNullOrBlank()) address.trim() else null,
                folderId = safeFolderId,
                profileImgColorIndex = colorIndex,
                createdAt = System.currentTimeMillis()
            )
            personDao.insert(person)
        }
        triggerAutoBackup()
        id
    }

    suspend fun updatePerson(person: PersonEntity) = withContext(Dispatchers.IO) {
        val cleanName = PersonIntegrityHelper.cleanDisplayName(person.name)
        require(cleanName.isNotEmpty()) { "Contact name cannot be empty" }
        db.withTransaction {
            val allPersons = personDao.getAllPersonsIncludingDeletedAndArchived()
            if (PersonIntegrityHelper.isNameTaken(cleanName, allPersons, excludePersonId = person.id)) {
                throw IllegalArgumentException("A contact named '$cleanName' already exists")
            }
            val safeFolderId = if (!person.isArchived && person.folderId > 0L) {
                val folder = folderDao.getFolderById(person.folderId)
                if (folder != null && !folder.isDeleted && !folder.isArchived && folder.personId == 0L) person.folderId else 0L
            } else person.folderId
            personDao.update(person.copy(name = cleanName, folderId = safeFolderId))
        }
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
        processDueRecurringDebts()
        triggerAutoBackup()
    }

    suspend fun moveMultipleDebtsToRecycleBin(ids: List<Long>) = withContext(Dispatchers.IO) {
        debtPaybackDao.moveMultipleToRecycleBin(ids)
        processDueRecurringDebts()
        triggerAutoBackup()
    }

    suspend fun moveMultiplePersonsToRecycleBin(ids: List<Long>) = withContext(Dispatchers.IO) {
        personDao.moveMultipleToRecycleBin(ids)
        debtPaybackDao.moveMultipleByPersonIdsToRecycleBin(ids)
        triggerAutoBackup()
    }

    // Restore from Recycle Bin (safely renames colliding names so global uniqueness is preserved)
    private suspend fun restorePersonsEnsuringUniqueNamesAndVisibleFolders(personIds: List<Long>) {
        db.withTransaction {
            val allPersons = personDao.getAllPersonsIncludingDeletedAndArchived()
            val allFolders = folderDao.getAllFoldersIncludingDeletedAndArchived().associateBy { it.id }
            val takenNormalized = allPersons
                .filter { !it.isDeleted }
                .map { PersonIntegrityHelper.normalizeName(it.name) }
                .toMutableSet()

            val targetPersons = allPersons.filter { it.id in personIds }
            targetPersons.forEach { p ->
                val uniqueName = PersonIntegrityHelper.makeUniqueName(p.name, takenNormalized)
                takenNormalized.add(PersonIntegrityHelper.normalizeName(uniqueName))
                val folder = allFolders[p.folderId]
                val safeFolderId = if (!p.isArchived && p.folderId > 0L && (folder == null || folder.isDeleted || folder.isArchived || folder.personId != 0L)) {
                    0L
                } else p.folderId
                personDao.update(
                    p.copy(
                        name = uniqueName,
                        folderId = safeFolderId,
                        isDeleted = false,
                        deletedTimestamp = 0L
                    )
                )
                debtPaybackDao.restoreByPersonIdFromRecycleBin(p.id)
            }
        }
    }

    suspend fun restorePersonFromRecycleBin(personId: Long) = withContext(Dispatchers.IO) {
        restorePersonsEnsuringUniqueNamesAndVisibleFolders(listOf(personId))
        processDueRecurringDebts()
        triggerAutoBackup()
    }

    suspend fun restoreMultiplePersonsFromRecycleBin(personIds: List<Long>) = withContext(Dispatchers.IO) {
        restorePersonsEnsuringUniqueNamesAndVisibleFolders(personIds)
        processDueRecurringDebts()
        triggerAutoBackup()
    }

    suspend fun restoreDebtFromRecycleBin(debtId: Long) = withContext(Dispatchers.IO) {
        debtPaybackDao.restoreFromRecycleBin(debtId)
        repairDatabaseIntegrity()
        processDueRecurringDebts()
        triggerAutoBackup()
    }

    suspend fun restoreMultipleDebtsFromRecycleBin(debtIds: List<Long>) = withContext(Dispatchers.IO) {
        debtPaybackDao.restoreMultipleFromRecycleBin(debtIds)
        repairDatabaseIntegrity()
        processDueRecurringDebts()
        triggerAutoBackup()
    }

    suspend fun restoreAllFromRecycleBin() = withContext(Dispatchers.IO) {
        val deletedIds = personDao.getAllPersonsIncludingDeletedAndArchived()
            .filter { it.isDeleted }
            .map { it.id }
        if (deletedIds.isNotEmpty()) {
            restorePersonsEnsuringUniqueNamesAndVisibleFolders(deletedIds)
        }
        debtPaybackDao.restoreAll()
        repairDatabaseIntegrity()
        processDueRecurringDebts()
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

    suspend fun setPersonAutoDeleteDays(personId: Long, days: Int): Int = withContext(Dispatchers.IO) {
        val safeDays = days.coerceAtLeast(0)
        personDao.setAutoDeleteDays(personId, safeDays)
        val deletedCount = if (safeDays > 0) {
            applyAutoDeleteForPerson(personId)
        } else {
            0
        }
        if (deletedCount == 0) {
            triggerAutoBackup()
        }
        deletedCount
    }

    suspend fun applyAutoDeleteForPerson(
        personId: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int = withContext(Dispatchers.IO) {
        val person = personDao.getPersonById(personId) ?: return@withContext 0
        if (person.isDeleted || person.autoDeleteDays <= 0) return@withContext 0
        applyAutoDeleteInternal(listOf(person), nowMillis)
    }

    suspend fun applyAutoDeleteForAllPersons(
        nowMillis: Long = System.currentTimeMillis()
    ): Int = withContext(Dispatchers.IO) {
        val persons = personDao.getAllPersonsIncludingDeletedAndArchived()
            .filter { !it.isDeleted && it.autoDeleteDays > 0 }
        if (persons.isEmpty()) return@withContext 0
        applyAutoDeleteInternal(persons, nowMillis)
    }

    private suspend fun applyAutoDeleteInternal(
        persons: List<PersonEntity>,
        nowMillis: Long
    ): Int {
        val defaultCurrencyCode = CurrencyHelper.getSelectedCurrency(context).code
        val allItems = debtPaybackDao.getAllItemsIncludingDeleted()
        val itemsByPerson = allItems.groupBy { it.personId }
        var totalMergedCount = 0
        var touchedRecurring = false

        persons.forEach { person ->
            val personItems = itemsByPerson[person.id].orEmpty()
            if (personItems.isEmpty()) return@forEach

            val snapshots = personItems.map { item ->
                PersonAutoDeleteHelper.MergeItemSnapshot(
                    id = item.id,
                    folderId = item.folderId,
                    dateMillis = item.date,
                    amount = item.amount,
                    currencyCode = item.currencyCode,
                    isDebt = item.isDebt,
                    note = item.note,
                    isDeleted = item.isDeleted,
                    isRecurring = item.isRecurring,
                    isRecurrenceActive = item.isRecurrenceActive,
                    recurrenceSeriesId = item.recurrenceSeriesId
                )
            }
            val plans = PersonAutoDeleteHelper.planOldDebtMerges(
                mergeDays = person.autoDeleteDays,
                personItems = snapshots,
                defaultCurrencyCode = defaultCurrencyCode,
                nowMillis = nowMillis
            )
            if (plans.isEmpty()) return@forEach

            db.withTransaction {
                plans.forEach { plan ->
                    val existing = plan.existingMergedId?.let { debtPaybackDao.getItemById(it) }
                    if (existing != null) {
                        debtPaybackDao.update(
                            existing.copy(
                                amount = plan.netAmount,
                                date = plan.oldestDateMillis,
                                isDebt = 1,
                                note = plan.note,
                                currencyCode = plan.currencyCode
                            )
                        )
                    } else {
                        debtPaybackDao.insert(
                            DebtPaybackEntity(
                                personId = person.id,
                                folderId = plan.folderId,
                                amount = plan.netAmount,
                                date = plan.oldestDateMillis,
                                isDebt = 1,
                                note = plan.note,
                                currencyCode = plan.currencyCode
                            )
                        )
                    }

                    plan.idsToDeletePermanently.chunked(500).forEach { chunk ->
                        debtPaybackDao.deletePermanentlyByIds(chunk)
                    }
                    // Soft-delete active recurring heads only so recurrenceSeriesId stays intact
                    // and future occurrences continue generating normally.
                    if (plan.idsToSoftDeleteForRecurrence.isNotEmpty()) {
                        touchedRecurring = true
                        plan.idsToSoftDeleteForRecurrence.chunked(500).forEach { chunk ->
                            debtPaybackDao.moveMultipleToRecycleBin(chunk, nowMillis)
                        }
                    }
                    totalMergedCount += plan.mergedCount
                }
            }
        }

        if (totalMergedCount > 0) {
            if (touchedRecurring) {
                processDueRecurringDebts(nowMillis = nowMillis)
            }
            triggerAutoBackup()
        }
        return totalMergedCount
    }

    suspend fun purgeExpiredRecycleBinItems() = withContext(Dispatchers.IO) {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000L)
        val allPersons = personDao.getAllPersonsIncludingDeletedAndArchived()
        val autoDeletePersonIds = allPersons
            .filter { !it.isDeleted && it.autoDeleteDays > 0 }
            .map { it.id }
            .toSet()

        personDao.purgeOldDeleted(thirtyDaysAgo)

        if (autoDeletePersonIds.isEmpty()) {
            debtPaybackDao.purgeOldDeleted(thirtyDaysAgo)
            return@withContext
        }

        val allDebts = debtPaybackDao.getAllItemsIncludingDeleted()
        val liveActiveSeriesIds = allDebts
            .filter { !it.isDeleted && it.isRecurring && it.isRecurrenceActive }
            .map { it.recurrenceSeriesId ?: it.id }
            .toSet()

        // Preserve the single newest deleted active recurring head per series for contacts
        // with Auto-Delete enabled when no live head currently exists (e.g., Yearly > 60 days).
        val protectedDebtIds = allDebts
            .filter {
                it.isDeleted &&
                    it.isRecurring &&
                    it.isRecurrenceActive &&
                    it.personId in autoDeletePersonIds &&
                    (it.recurrenceSeriesId ?: it.id) !in liveActiveSeriesIds
            }
            .groupBy { it.recurrenceSeriesId ?: it.id }
            .values
            .mapNotNull { group ->
                group.maxWithOrNull(compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id })?.id
            }
            .toSet()

        val idsToPurge = allDebts
            .filter { it.isDeleted && it.deletedTimestamp < thirtyDaysAgo && it.id !in protectedDebtIds }
            .map { it.id }

        idsToPurge.chunked(500).forEach { chunk ->
            debtPaybackDao.deletePermanentlyByIds(chunk)
        }
    }

    /**
     * Non-destructive database integrity repair:
     * - NEVER deletes any debt or contact, and NEVER merges two contacts.
     * - Creates recovered contacts for any debts whose person is missing.
     * - Moves active contacts out of missing, deleted, archived, or per-contact folders into root.
     * - Ensures every non-deleted contact name is globally unique (even inside subfolders).
     * - Keeps debts belonging to soft-deleted contacts synced in the Recycle Bin.
     */
    suspend fun repairDatabaseIntegrity(): List<String> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                debtPaybackDao.syncDeletedPersonDebts()
                val persons = personDao.getAllPersonsIncludingDeletedAndArchived()
                val folders = folderDao.getAllFoldersIncludingDeletedAndArchived()
                val debts = debtPaybackDao.getAllItemsIncludingDeleted()

                val plan = PersonIntegrityHelper.planRepair(persons, folders, debts)
                plan.updatedPersons.forEach { updated ->
                    personDao.update(updated)
                }
                plan.recoveredGroups.forEach { group ->
                    val newPersonId = personDao.insert(group.personTemplate)
                    debtPaybackDao.reassignPersonId(group.missingPersonId, newPersonId)
                }
                plan.warnings
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun cleanupOrphanedDebts() = repairDatabaseIntegrity()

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
        val instanceDay = if (isRecurring) RecurrenceScheduler.toDayKey(date) else null
        val id = db.withTransaction {
            val owner = personDao.getPersonById(personId)
                ?: throw IllegalStateException("Cannot create a debt without a valid contact")
            if (owner.isDeleted) {
                throw IllegalStateException("Cannot add a debt to a deleted contact")
            }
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
                isRecurrenceActive = isRecurrenceActive,
                recurrenceInstanceDay = instanceDay
            )
            val newId = debtPaybackDao.insert(entry)
            if (isRecurring) {
                debtPaybackDao.stampSeriesIdentity(newId, newId, instanceDay ?: RecurrenceScheduler.toDayKey(date))
            }
            newId
        }
        if (isRecurring) {
            processDueRecurringDebts()
        }
        triggerAutoBackup()
        id
    }

    suspend fun setRecurrenceActive(debtId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        val item = debtPaybackDao.getItemById(debtId)
        val seriesId = item?.recurrenceSeriesId ?: debtId
        debtPaybackDao.setSeriesRecurrenceActive(seriesId, isActive)
        if (isActive) {
            processDueRecurringDebts()
        }
        triggerAutoBackup()
    }

    suspend fun setSeriesRecurrenceActive(seriesId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        debtPaybackDao.setSeriesRecurrenceActive(seriesId, isActive)
        if (isActive) {
            processDueRecurringDebts()
        }
        triggerAutoBackup()
    }

    suspend fun setMultipleRecurrenceActive(debtIds: List<Long>, isActive: Boolean) = withContext(Dispatchers.IO) {
        val seriesIds = debtIds.mapNotNull { id ->
            val item = debtPaybackDao.getItemById(id)
            item?.recurrenceSeriesId ?: id
        }.distinct()
        seriesIds.forEach { seriesId ->
            debtPaybackDao.setSeriesRecurrenceActive(seriesId, isActive)
        }
        if (isActive) {
            processDueRecurringDebts()
        }
        triggerAutoBackup()
    }

    suspend fun processDueRecurringDebts(
        nowMillis: Long = System.currentTimeMillis(),
        backfillGapSeriesIds: Set<Long> = emptySet()
    ): Int = withContext(Dispatchers.IO) {
        recurrenceMutex.withLock {
            val allItems = debtPaybackDao.getAllItemsIncludingDeleted()
            val recurringPool = allItems.filter { it.isRecurring || it.recurrenceSeriesId != null }
            if (recurringPool.isEmpty()) return@withLock 0

            val activePersons = personDao.getAllPersons()
            val activePersonIds = activePersons.map { it.id }.toSet()
            val autoDeletePersonIds = activePersons.filter { it.autoDeleteDays > 0 }.map { it.id }.toSet()
            val timeZone = TimeZone.getDefault()

            data class HeadPromotion(
                val id: Long,
                val seriesId: Long,
                val interval: String?,
                val endType: String?,
                val endDate: Long?,
                val maxCount: Int?,
                val isActive: Boolean
            )

            val toInsert = mutableListOf<DebtPaybackEntity>()
            val seriesToClearRecurring = mutableListOf<Long>()
            val seriesToClearEntirely = mutableListOf<Long>()
            val headsToPromote = mutableListOf<HeadPromotion>()
            val seriesLastGeneratedUpdates = mutableListOf<Pair<Long, Long>>()
            val seriesToDeactivate = mutableListOf<Long>()
            val anchorsToStamp = mutableListOf<Triple<Long, Long, Long>>()

            // Non-destructively reconcile split series (same person, amount, currency, direction,
            // compatible note, identical non-empty interval, and overlapping exact calendar day).
            val mergeMap = mutableMapOf<Long, Long>()
            recurringPool
                .filter { !it.isDeleted }
                .groupBy { it.personId }
                .forEach { (_, personItems) ->
                    val pairs = RecurrenceScheduler.findSplitSeriesIdsToMerge(
                        samePersonSeriesItems = personItems.map { item ->
                            RecurrenceScheduler.SeriesCandidateSnapshot(
                                id = item.id,
                                isDeleted = item.isDeleted,
                                isRecurring = item.isRecurring,
                                isDebt = item.isDebt,
                                amount = item.amount,
                                dateMillis = item.date,
                                currencyCode = item.currencyCode,
                                recurrenceSeriesId = item.recurrenceSeriesId,
                                recurrenceInterval = item.recurrenceInterval,
                                note = item.note
                            )
                        },
                        timeZone = timeZone
                    )
                    pairs.forEach { (sourceId, targetId) ->
                        mergeMap[sourceId] = targetId
                    }
                }

            val mergedPool = if (mergeMap.isEmpty()) {
                recurringPool
            } else {
                recurringPool.map { item ->
                    val origSeries = item.recurrenceSeriesId ?: item.id
                    val targetSeries = mergeMap[origSeries]
                    if (targetSeries != null) {
                        val day = item.recurrenceInstanceDay ?: RecurrenceScheduler.toDayKey(item.date, timeZone)
                        anchorsToStamp.add(Triple(item.id, targetSeries, day))
                        seriesToClearRecurring.add(targetSeries)
                        item.copy(recurrenceSeriesId = targetSeries)
                    } else {
                        item
                    }
                }
            }

            val groupedBySeries = mergedPool.groupBy { it.recurrenceSeriesId ?: it.id }

            for ((seriesId, seriesItems) in groupedBySeries) {
                val nonDeletedInSeries = seriesItems.filter { !it.isDeleted }
                val deletedActiveHead = seriesItems
                    .filter { it.isDeleted && it.isRecurring && it.isRecurrenceActive }
                    .maxWithOrNull(compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id })
                val hasDeletedActiveHead = deletedActiveHead != null
                val seriesOwnerId = nonDeletedInSeries.firstOrNull()?.personId
                    ?: deletedActiveHead?.personId
                    ?: seriesItems.maxWith(compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id }).personId
                val preserveDeletedHead = nonDeletedInSeries.isEmpty() &&
                    hasDeletedActiveHead &&
                    seriesOwnerId in autoDeletePersonIds
                if (nonDeletedInSeries.isEmpty() && !preserveDeletedHead) continue

                val nonDeletedRecurring = nonDeletedInSeries.filter { it.isRecurring }
                val latestNonDeleted = nonDeletedInSeries.maxWithOrNull(
                    compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id }
                )
                val latestTemplate = seriesItems.maxWith(
                    compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id }
                )
                val activeRecurringTemplate = nonDeletedRecurring.maxWithOrNull(
                    compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id }
                )
                val personId = latestNonDeleted?.personId ?: seriesOwnerId
                val personIsActive = personId in activePersonIds

                // If no live row is marked recurring and no active head was just soft-deleted
                // (awaiting promotion), this series was disabled or orphaned — clear its code
                // and stale metadata so "Past repeat" hints never linger.
                if (nonDeletedRecurring.isEmpty() && !hasDeletedActiveHead) {
                    seriesToClearEntirely.add(seriesId)
                    continue
                }

                val headTemplate = activeRecurringTemplate ?: deletedActiveHead ?: latestTemplate
                val seriesIsActive = headTemplate.isRecurrenceActive &&
                    (headTemplate.recurrenceInterval != null || nonDeletedRecurring.isNotEmpty())

                // If series is paused/stopped or person is inactive/archived, still collapse any
                // duplicate recurring labels down to at most the single latest non-deleted entry.
                if (!personIsActive || !seriesIsActive) {
                    if (latestNonDeleted != null && (nonDeletedRecurring.size > 1 ||
                        (nonDeletedRecurring.size == 1 && nonDeletedRecurring.first().id != latestNonDeleted.id))
                    ) {
                        val effectiveTemplate = activeRecurringTemplate ?: deletedActiveHead ?: latestTemplate
                        seriesToClearRecurring.add(seriesId)
                        headsToPromote.add(
                            HeadPromotion(
                                id = latestNonDeleted.id,
                                seriesId = seriesId,
                                interval = effectiveTemplate.recurrenceInterval ?: latestNonDeleted.recurrenceInterval,
                                endType = effectiveTemplate.recurrenceEndType ?: latestNonDeleted.recurrenceEndType,
                                endDate = effectiveTemplate.recurrenceEndDate ?: latestNonDeleted.recurrenceEndDate,
                                maxCount = effectiveTemplate.recurrenceMaxCount ?: latestNonDeleted.recurrenceMaxCount,
                                isActive = false
                            )
                        )
                    }
                    continue
                }

                val template = activeRecurringTemplate
                    ?: if (latestNonDeleted?.isRecurring == true) latestNonDeleted
                    else deletedActiveHead ?: latestTemplate
                val anchorItem = seriesItems.minWith(
                    compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id }
                )
                val existingDays = seriesItems.map { item ->
                    item.recurrenceInstanceDay ?: RecurrenceScheduler.toDayKey(item.date, timeZone)
                }.toSet()
                val maxSavedLastDay = seriesItems.mapNotNull { it.recurrenceLastGeneratedDay }.maxOrNull()

                val plan = RecurrenceScheduler.planSeriesOccurrences(
                    anchorMillis = anchorItem.date,
                    interval = template.recurrenceInterval,
                    endType = template.recurrenceEndType,
                    endDateMillis = template.recurrenceEndDate,
                    maxCount = template.recurrenceMaxCount,
                    existingDays = existingDays,
                    savedLastGeneratedDay = maxSavedLastDay,
                    nowMillis = nowMillis,
                    timeZone = timeZone,
                    allowFillBeforeExistingMax = seriesId in backfillGapSeriesIds
                )

                val targetLastDay = maxOf(plan.newHighWaterDay, maxSavedLastDay ?: plan.newHighWaterDay)
                val itemsMissingIdentity = seriesItems.filter {
                    it.recurrenceSeriesId == null || it.recurrenceInstanceDay == null
                }
                val needsHighWaterUpdate = seriesItems.any {
                    (it.recurrenceLastGeneratedDay ?: -1L) < targetLastDay
                }

                if (plan.occurrencesToCreate.isNotEmpty() || itemsMissingIdentity.isNotEmpty() || needsHighWaterUpdate) {
                    itemsMissingIdentity.forEach { item ->
                        val day = item.recurrenceInstanceDay ?: RecurrenceScheduler.toDayKey(item.date, timeZone)
                        anchorsToStamp.add(Triple(item.id, seriesId, day))
                    }
                    seriesLastGeneratedUpdates.add(seriesId to targetLastDay)
                }

                if (plan.occurrencesToCreate.isNotEmpty()) {
                    // Older entries become regular debts; only the newest occurrence gets isRecurring = true
                    seriesToClearRecurring.add(seriesId)
                    val lastIdx = plan.occurrencesToCreate.lastIndex
                    val newHeadIsAfterExisting = latestNonDeleted == null ||
                        plan.occurrencesToCreate.last().dayKey >= RecurrenceScheduler.toDayKey(latestNonDeleted.date, timeZone)

                    plan.occurrencesToCreate.forEachIndexed { idx, occ ->
                        val isNewestRow = (idx == lastIdx) && newHeadIsAfterExisting
                        toInsert.add(
                            template.copy(
                                id = 0L,
                                date = occ.timestampMillis,
                                isPinned = false,
                                isPinnedBottom = false,
                                isDeleted = false,
                                deletedTimestamp = 0L,
                                isRecurring = isNewestRow,
                                isRecurrenceActive = !plan.reachedEnd,
                                recurrenceSeriesId = seriesId,
                                recurrenceInstanceDay = occ.dayKey,
                                recurrenceLastGeneratedDay = targetLastDay
                            )
                        )
                    }

                    if (!newHeadIsAfterExisting && latestNonDeleted != null) {
                        headsToPromote.add(
                            HeadPromotion(
                                id = latestNonDeleted.id,
                                seriesId = seriesId,
                                interval = template.recurrenceInterval,
                                endType = template.recurrenceEndType,
                                endDate = template.recurrenceEndDate,
                                maxCount = template.recurrenceMaxCount,
                                isActive = !plan.reachedEnd
                            )
                        )
                    }
                } else if (latestNonDeleted != null) {
                    // No new occurrences generated today: ensure strictly the single latest non-deleted row
                    // carries isRecurring = true (fixes legacy multi-badged series & post-delete promotion).
                    // When latestNonDeleted == null (auto-deleted sole head waiting for next due date),
                    // preserve isRecurring = true on the deleted head so the series stays alive.
                    val needsSingleHeadFix = nonDeletedRecurring.size != 1 ||
                        nonDeletedRecurring.first().id != latestNonDeleted.id ||
                        latestNonDeleted.recurrenceInterval != template.recurrenceInterval ||
                        latestNonDeleted.recurrenceEndType != template.recurrenceEndType ||
                        latestNonDeleted.recurrenceEndDate != template.recurrenceEndDate ||
                        latestNonDeleted.recurrenceMaxCount != template.recurrenceMaxCount
                    if (needsSingleHeadFix) {
                        seriesToClearRecurring.add(seriesId)
                        headsToPromote.add(
                            HeadPromotion(
                                id = latestNonDeleted.id,
                                seriesId = seriesId,
                                interval = template.recurrenceInterval,
                                endType = template.recurrenceEndType,
                                endDate = template.recurrenceEndDate,
                                maxCount = template.recurrenceMaxCount,
                                isActive = !plan.reachedEnd
                            )
                        )
                    }
                }

                if (plan.reachedEnd) {
                    seriesToDeactivate.add(seriesId)
                }
            }

            val hasChanges = toInsert.isNotEmpty() ||
                anchorsToStamp.isNotEmpty() ||
                seriesToClearRecurring.isNotEmpty() ||
                seriesToClearEntirely.isNotEmpty() ||
                headsToPromote.isNotEmpty() ||
                seriesLastGeneratedUpdates.isNotEmpty() ||
                seriesToDeactivate.isNotEmpty()

            if (hasChanges) {
                db.withTransaction {
                    anchorsToStamp.forEach { (itemId, seriesId, day) ->
                        debtPaybackDao.stampSeriesIdentity(itemId, seriesId, day)
                    }
                    seriesToClearRecurring.distinct().forEach { seriesId ->
                        debtPaybackDao.clearSeriesRecurringFlag(seriesId)
                    }
                    if (toInsert.isNotEmpty()) {
                        debtPaybackDao.insertAll(toInsert)
                    }
                    headsToPromote.forEach { head ->
                        debtPaybackDao.promoteAsSeriesHead(
                            id = head.id,
                            interval = head.interval,
                            endType = head.endType,
                            endDate = head.endDate,
                            maxCount = head.maxCount,
                            isActive = head.isActive
                        )
                    }
                    seriesLastGeneratedUpdates.forEach { (seriesId, lastDay) ->
                        debtPaybackDao.setSeriesRecurrenceLastGeneratedDay(seriesId, lastDay)
                    }
                    seriesToDeactivate.forEach { seriesId ->
                        debtPaybackDao.setSeriesRecurrenceActive(seriesId, false)
                    }
                    seriesToClearEntirely.distinct().forEach { seriesId ->
                        debtPaybackDao.clearEntireSeriesRecurrence(seriesId)
                    }
                }
                if (toInsert.isNotEmpty()) {
                    triggerAutoBackup()
                }
            }
            toInsert.size
        }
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

    suspend fun updateDebt(
        item: DebtPaybackEntity,
        clearRecurrenceSeries: Boolean = false,
        preservePastEntrySeries: Boolean = false
    ): UpdateDebtResult = withContext(Dispatchers.IO) {
        val existing = debtPaybackDao.getItemById(item.id)
        val tz = TimeZone.getDefault()

        // Explicit removal of recurring from ANY entry in a series dissolves the entire series:
        // removes the unique series code, badge, schedule, and all "Past repeat" hints from every row.
        val existingSeriesId = existing?.recurrenceSeriesId
            ?: if (existing?.isRecurring == true) existing.id else null
        if (clearRecurrenceSeries || (existing != null && !item.isRecurring && existing.isRecurring)) {
            val plainItem = item.copy(
                isRecurring = false,
                recurrenceInterval = null,
                recurrenceEndType = null,
                recurrenceEndDate = null,
                recurrenceMaxCount = null,
                isRecurrenceActive = false,
                recurrenceSeriesId = null,
                recurrenceInstanceDay = null,
                recurrenceLastGeneratedDay = null
            )
            db.withTransaction {
                if (existingSeriesId != null) {
                    debtPaybackDao.clearEntireSeriesRecurrence(existingSeriesId)
                }
                debtPaybackDao.update(plainItem)
            }
            processDueRecurringDebts()
            triggerAutoBackup()
            return@withContext UpdateDebtResult(recurrenceCleared = existingSeriesId != null)
        }

        // Editing amount/note/date on a past entry WITHOUT turning off recurring or changing schedule
        // preserves its link to the series and leaves the latest entry's schedule untouched.
        if (existing != null && !existing.isRecurring && existing.recurrenceSeriesId != null &&
            (preservePastEntrySeries || !item.isRecurring)
        ) {
            val preserved = item.copy(
                isRecurring = false,
                recurrenceInterval = existing.recurrenceInterval,
                recurrenceEndType = existing.recurrenceEndType,
                recurrenceEndDate = existing.recurrenceEndDate,
                recurrenceMaxCount = existing.recurrenceMaxCount,
                isRecurrenceActive = existing.isRecurrenceActive,
                recurrenceSeriesId = existing.recurrenceSeriesId,
                recurrenceInstanceDay = existing.recurrenceInstanceDay,
                recurrenceLastGeneratedDay = existing.recurrenceLastGeneratedDay
            )
            debtPaybackDao.update(preserved)
            triggerAutoBackup()
            return@withContext UpdateDebtResult()
        }

        // Keep an existing series unified if the user turns recurring ON on an older demoted member
        // (never split off a competing series head on a middle entry!).
        val seriesId = when {
            !item.isRecurring -> existing?.recurrenceSeriesId
            else -> existing?.recurrenceSeriesId ?: item.recurrenceSeriesId ?: item.id
        }
        val newInstanceDay = if (item.isRecurring) RecurrenceScheduler.toDayKey(item.date, tz) else existing?.recurrenceInstanceDay

        val scheduleChanged = existing == null ||
            existing.isRecurring != item.isRecurring ||
            RecurrenceScheduler.toDayKey(existing.date, tz) != RecurrenceScheduler.toDayKey(item.date, tz) ||
            existing.recurrenceInterval != item.recurrenceInterval ||
            existing.recurrenceEndType != item.recurrenceEndType ||
            existing.recurrenceEndDate != item.recurrenceEndDate ||
            existing.recurrenceMaxCount != item.recurrenceMaxCount ||
            (!existing.isRecurrenceActive && item.isRecurrenceActive)

        val normalizedItem = if (item.isRecurring) {
            item.copy(
                recurrenceSeriesId = seriesId,
                recurrenceInstanceDay = newInstanceDay,
                recurrenceLastGeneratedDay = if (scheduleChanged) null else item.recurrenceLastGeneratedDay
            )
        } else {
            item.copy(
                isRecurring = false,
                recurrenceInterval = null,
                recurrenceEndType = null,
                recurrenceEndDate = null,
                recurrenceMaxCount = null,
                isRecurrenceActive = false,
                recurrenceSeriesId = null,
                recurrenceInstanceDay = null,
                recurrenceLastGeneratedDay = null
            )
        }

        db.withTransaction {
            if (seriesId != null && item.isRecurring) {
                val candidatesToAdopt = if (existing == null || !existing.isRecurring || scheduleChanged) {
                    val allForPerson = debtPaybackDao.getItemsForPerson(item.personId)
                    RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
                        editedId = item.id,
                        editedIsDebt = item.isDebt,
                        editedAmount = item.amount,
                        originalAmount = existing?.amount,
                        editedCurrencyCode = item.currencyCode,
                        editedDateMillis = item.date,
                        originalDateMillis = existing?.date,
                        existingSeriesId = existing?.recurrenceSeriesId,
                        interval = item.recurrenceInterval,
                        endType = item.recurrenceEndType,
                        endDateMillis = item.recurrenceEndDate,
                        maxCount = item.recurrenceMaxCount,
                        samePersonItems = allForPerson.map { other ->
                            RecurrenceScheduler.SeriesCandidateSnapshot(
                                id = other.id,
                                isDeleted = other.isDeleted,
                                isRecurring = other.isRecurring,
                                isDebt = other.isDebt,
                                amount = other.amount,
                                dateMillis = other.date,
                                currencyCode = other.currencyCode,
                                recurrenceSeriesId = other.recurrenceSeriesId,
                                recurrenceInterval = other.recurrenceInterval,
                                note = other.note
                            )
                        },
                        nowMillis = System.currentTimeMillis(),
                        timeZone = tz,
                        editedNote = item.note
                    )
                } else {
                    emptyMap()
                }

                // 1. Stamp adopted/merged rows into seriesId FIRST so clearSeriesRecurringFlag
                //    catches every member including any previously active split-series head.
                candidatesToAdopt.forEach { (candidateId, candidateDay) ->
                    debtPaybackDao.stampSeriesIdentity(candidateId, seriesId, candidateDay)
                }

                // 2. Clear recurring flags across the unified series BEFORE updating this item
                //    so this item's freshly edited schedule is unambiguously the sole template.
                if (existing == null || !existing.isRecurring || scheduleChanged || candidatesToAdopt.isNotEmpty()) {
                    debtPaybackDao.clearSeriesRecurringFlag(seriesId)
                }
            }

            // 3. Persist the edited row
            debtPaybackDao.update(normalizedItem)

            if (seriesId != null && item.isRecurring) {
                if (scheduleChanged) {
                    debtPaybackDao.setSeriesRecurrenceLastGeneratedDay(seriesId, null)
                }
                if (existing == null || existing.isRecurrenceActive != item.isRecurrenceActive || existing.isRecurring != item.isRecurring) {
                    debtPaybackDao.setSeriesRecurrenceActive(seriesId, item.isRecurrenceActive)
                }
            }
        }

        var result = UpdateDebtResult()
        if (item.isRecurring && seriesId != null) {
            // Always run head-resolution (even if paused) so strictly the latest non-deleted row
            // in the series holds isRecurring = true.
            processDueRecurringDebts(
                backfillGapSeriesIds = if (scheduleChanged) setOf(seriesId) else emptySet()
            )
            val promotedHead = debtPaybackDao.getItemsForPerson(item.personId)
                .filter { !it.isDeleted && it.isRecurring && (it.recurrenceSeriesId == seriesId || it.id == seriesId) }
                .maxWithOrNull(compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id })
            if (promotedHead != null && promotedHead.id != item.id) {
                result = UpdateDebtResult(
                    recurringMovedToLatest = true,
                    latestEntryId = promotedHead.id,
                    latestEntryDateMillis = promotedHead.date
                )
            }
        }
        triggerAutoBackup()
        result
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
        SqliteBackupHelper.scheduleLiveDatabaseSave(context)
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
        val id = db.withTransaction {
            val owner = personDao.getPersonById(item.personId)
                ?: throw IllegalStateException("Cannot insert a debt without a valid contact")
            if (owner.isDeleted) {
                throw IllegalStateException("Cannot insert a debt for a deleted contact")
            }
            debtPaybackDao.insert(item)
        }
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
        db.withTransaction {
            folderDao.setArchived(id, isArchived)
            if (isArchived) {
                // Keep active contacts visible in People tab instead of hiding them inside an archived folder
                personDao.getAllPersons()
                    .filter { it.folderId == id }
                    .forEach { personDao.updatePersonFolder(it.id, 0L) }
            }
        }
        triggerAutoBackup()
    }

    suspend fun setPersonArchived(id: Long, isArchived: Boolean) = withContext(Dispatchers.IO) {
        personDao.setArchived(id, isArchived)
        if (!isArchived) {
            processDueRecurringDebts()
        }
        triggerAutoBackup()
    }

    suspend fun setMultiplePersonsArchived(ids: List<Long>, isArchived: Boolean) = withContext(Dispatchers.IO) {
        personDao.setMultipleArchived(ids, isArchived)
        if (!isArchived) {
            processDueRecurringDebts()
        }
        triggerAutoBackup()
    }

    suspend fun deleteFolder(id: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            folderDao.deleteById(id)
            personDao.getAllPersonsIncludingDeletedAndArchived()
                .filter { it.folderId == id }
                .forEach { personDao.updatePersonFolder(it.id, 0L) }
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
