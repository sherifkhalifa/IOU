package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DebtPaybackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtPaybackDao {
    @Query("SELECT * FROM debt_payback WHERE is_deleted = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, date DESC")
    fun getAllItemsFlow(): Flow<List<DebtPaybackEntity>>

    @Query("SELECT * FROM debt_payback WHERE person_id = :personId AND is_deleted = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, date DESC")
    fun getItemsForPersonFlow(personId: Long): Flow<List<DebtPaybackEntity>>

    @Query("SELECT * FROM debt_payback WHERE is_deleted = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, date DESC")
    suspend fun getAllItems(): List<DebtPaybackEntity>

    @Query("SELECT * FROM debt_payback WHERE person_id = :personId AND is_deleted = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, date DESC")
    suspend fun getItemsForPerson(personId: Long): List<DebtPaybackEntity>

    @Query("SELECT * FROM debt_payback WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): DebtPaybackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DebtPaybackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DebtPaybackEntity>)

    @Update
    suspend fun update(item: DebtPaybackEntity)

    @Update
    suspend fun updateAll(items: List<DebtPaybackEntity>)

    @Query("UPDATE debt_payback SET is_pinned = :isPinned, is_pinned_bottom = CASE WHEN :isPinned = 1 THEN 0 ELSE is_pinned_bottom END WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("UPDATE debt_payback SET is_pinned_bottom = :isPinnedBottom, is_pinned = CASE WHEN :isPinnedBottom = 1 THEN 0 ELSE is_pinned END WHERE id = :id")
    suspend fun setPinnedBottom(id: Long, isPinnedBottom: Boolean)

    @Query("UPDATE debt_payback SET is_pinned = 0, is_pinned_bottom = 0 WHERE id = :id")
    suspend fun unpin(id: Long)

    @Query("UPDATE debt_payback SET folder_id = :folderId WHERE id = :id")
    suspend fun updateDebtFolder(id: Long, folderId: Long)

    // Recycle bin
    @Query("UPDATE debt_payback SET is_deleted = 1, deleted_timestamp = :timestamp WHERE id = :id")
    suspend fun moveToRecycleBin(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE debt_payback SET is_deleted = 1, deleted_timestamp = :timestamp WHERE id IN (:ids)")
    suspend fun moveMultipleToRecycleBin(ids: List<Long>, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE debt_payback SET is_deleted = 1, deleted_timestamp = :timestamp WHERE person_id = :personId")
    suspend fun moveByPersonIdToRecycleBin(personId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE debt_payback SET is_deleted = 1, deleted_timestamp = :timestamp WHERE person_id IN (:personIds)")
    suspend fun moveMultipleByPersonIdsToRecycleBin(personIds: List<Long>, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE debt_payback SET is_deleted = 0, deleted_timestamp = 0 WHERE id = :id")
    suspend fun restoreFromRecycleBin(id: Long)

    @Query("UPDATE debt_payback SET is_deleted = 0, deleted_timestamp = 0 WHERE id IN (:ids)")
    suspend fun restoreMultipleFromRecycleBin(ids: List<Long>)

    @Query("UPDATE debt_payback SET is_deleted = 0, deleted_timestamp = 0 WHERE person_id = :personId")
    suspend fun restoreByPersonIdFromRecycleBin(personId: Long)

    @Query("UPDATE debt_payback SET is_deleted = 0, deleted_timestamp = 0 WHERE person_id IN (:personIds)")
    suspend fun restoreMultipleByPersonIdsFromRecycleBin(personIds: List<Long>)

    @Query("UPDATE debt_payback SET is_deleted = 0, deleted_timestamp = 0 WHERE is_deleted = 1")
    suspend fun restoreAll()

    @Query("SELECT * FROM debt_payback WHERE is_deleted = 1 ORDER BY deleted_timestamp DESC")
    fun getRecycleBinDebtsFlow(): Flow<List<DebtPaybackEntity>>

    @Query("DELETE FROM debt_payback WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM debt_payback WHERE id IN (:ids)")
    suspend fun deletePermanentlyByIds(ids: List<Long>)

    @Query("DELETE FROM debt_payback WHERE person_id = :personId")
    suspend fun deletePermanentlyByPersonId(personId: Long)

    @Query("DELETE FROM debt_payback WHERE person_id IN (:personIds)")
    suspend fun deletePermanentlyByPersonIds(personIds: List<Long>)

    @Query("DELETE FROM debt_payback WHERE is_deleted = 1")
    suspend fun emptyRecycleBin()

    @Query("DELETE FROM debt_payback WHERE is_deleted = 1 AND deleted_timestamp < :cutoffTimestamp")
    suspend fun purgeOldDeleted(cutoffTimestamp: Long)

    @Query("UPDATE debt_payback SET is_deleted = 1, deleted_timestamp = :timestamp WHERE is_deleted = 0 AND person_id IN (SELECT id FROM person WHERE is_deleted = 1)")
    suspend fun syncDeletedPersonDebts(timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE debt_payback SET person_id = :newPersonId WHERE person_id = :oldPersonId")
    suspend fun reassignPersonId(oldPersonId: Long, newPersonId: Long)

    @Query("DELETE FROM debt_payback WHERE person_id NOT IN (SELECT id FROM person)")
    suspend fun deleteOrphanedDebts()

    @Delete
    suspend fun delete(item: DebtPaybackEntity)

    @Query("DELETE FROM debt_payback WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM debt_payback WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM debt_payback ORDER BY date ASC, id ASC")
    suspend fun getAllItemsIncludingDeleted(): List<DebtPaybackEntity>

    @Query("UPDATE debt_payback SET is_recurrence_active = :isActive WHERE id = :id")
    suspend fun setRecurrenceActive(id: Long, isActive: Boolean)

    @Query("UPDATE debt_payback SET is_recurrence_active = :isActive WHERE id = :seriesId OR recurrence_series_id = :seriesId")
    suspend fun setSeriesRecurrenceActive(seriesId: Long, isActive: Boolean)

    @Query("UPDATE debt_payback SET recurrence_last_generated_day = :lastDay WHERE id = :id")
    suspend fun setRecurrenceLastGeneratedDay(id: Long, lastDay: Long?)

    @Query("UPDATE debt_payback SET recurrence_last_generated_day = :lastDay WHERE id = :seriesId OR recurrence_series_id = :seriesId")
    suspend fun setSeriesRecurrenceLastGeneratedDay(seriesId: Long, lastDay: Long?)

    @Query("UPDATE debt_payback SET recurrence_series_id = :seriesId, recurrence_instance_day = COALESCE(recurrence_instance_day, :instanceDay) WHERE id = :id")
    suspend fun stampSeriesIdentity(id: Long, seriesId: Long, instanceDay: Long)

    @Query("UPDATE debt_payback SET is_recurring = 0 WHERE id = :seriesId OR recurrence_series_id = :seriesId")
    suspend fun clearSeriesRecurringFlag(seriesId: Long)

    @Query(
        "UPDATE debt_payback SET " +
            "is_recurring = 0, " +
            "recurrence_interval = NULL, " +
            "recurrence_end_type = NULL, " +
            "recurrence_end_date = NULL, " +
            "recurrence_max_count = NULL, " +
            "is_recurrence_active = 0, " +
            "recurrence_series_id = NULL, " +
            "recurrence_instance_day = NULL, " +
            "recurrence_last_generated_day = NULL " +
            "WHERE recurrence_series_id = :seriesId OR (id = :seriesId AND recurrence_series_id IS NULL AND is_recurring = 1)"
    )
    suspend fun clearEntireSeriesRecurrence(seriesId: Long)

    @Query(
        "UPDATE debt_payback SET " +
            "is_recurring = 1, " +
            "recurrence_interval = :interval, " +
            "recurrence_end_type = :endType, " +
            "recurrence_end_date = :endDate, " +
            "recurrence_max_count = :maxCount, " +
            "is_recurrence_active = :isActive " +
            "WHERE id = :id"
    )
    suspend fun promoteAsSeriesHead(
        id: Long,
        interval: String?,
        endType: String?,
        endDate: Long?,
        maxCount: Int?,
        isActive: Boolean
    )

    @Query("UPDATE debt_payback SET is_recurrence_active = :isActive WHERE id IN (:ids)")
    suspend fun setMultipleRecurrenceActive(ids: List<Long>, isActive: Boolean)

    @Query("DELETE FROM debt_payback")
    suspend fun clearAll()
}
