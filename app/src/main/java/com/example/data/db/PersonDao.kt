package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PersonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM person WHERE is_deleted = 0 AND is_archived = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, name COLLATE NOCASE ASC")
    fun getAllPersonsFlow(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM person WHERE is_deleted = 0 AND is_archived = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, name COLLATE NOCASE ASC")
    suspend fun getAllPersons(): List<PersonEntity>

    @Query("SELECT * FROM person WHERE is_deleted = 0 AND is_favorite = 1 AND is_archived = 0 ORDER BY is_pinned_bottom ASC, is_pinned DESC, name COLLATE NOCASE ASC")
    fun getFavoritePersonsFlow(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM person WHERE is_deleted = 0 AND is_archived = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getArchivedPersonsFlow(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM person ORDER BY id ASC")
    suspend fun getAllPersonsIncludingDeletedAndArchived(): List<PersonEntity>

    @Query("SELECT * FROM person ORDER BY id ASC")
    fun getAllPersonsIncludingDeletedAndArchivedFlow(): Flow<List<PersonEntity>>

    @Query("UPDATE person SET auto_delete_days = :days WHERE id = :id")
    suspend fun setAutoDeleteDays(id: Long, days: Int)

    @Query("UPDATE person SET is_archived = :isArchived WHERE id = :id")
    suspend fun setArchived(id: Long, isArchived: Boolean)

    @Query("UPDATE person SET is_archived = :isArchived WHERE id IN (:ids)")
    suspend fun setMultipleArchived(ids: List<Long>, isArchived: Boolean)

    @Query("SELECT * FROM person WHERE id = :id LIMIT 1")
    suspend fun getPersonById(id: Long): PersonEntity?

    @Query("SELECT * FROM person WHERE id = :id LIMIT 1")
    fun getPersonByIdFlow(id: Long): Flow<PersonEntity?>

    @Query("SELECT * FROM person WHERE name = :name AND is_deleted = 0 LIMIT 1")
    suspend fun findByName(name: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(person: PersonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(persons: List<PersonEntity>)

    @Update
    suspend fun update(person: PersonEntity)

    @Query("UPDATE person SET profile_img_color_index = :colorIndex, address = :customInitials WHERE id = :id")
    suspend fun updateAvatar(id: Long, colorIndex: Int, customInitials: String?)

    @Query("UPDATE person SET folder_id = :folderId WHERE id = :personId")
    suspend fun updatePersonFolder(personId: Long, folderId: Long)

    @Query("UPDATE person SET is_pinned = :isPinned, is_pinned_bottom = CASE WHEN :isPinned = 1 THEN 0 ELSE is_pinned_bottom END WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("UPDATE person SET is_pinned_bottom = :isPinnedBottom, is_pinned = CASE WHEN :isPinnedBottom = 1 THEN 0 ELSE is_pinned END WHERE id = :id")
    suspend fun setPinnedBottom(id: Long, isPinnedBottom: Boolean)

    @Query("UPDATE person SET is_pinned = 0, is_pinned_bottom = 0 WHERE id = :id")
    suspend fun unpin(id: Long)

    @Query("UPDATE person SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    // Recycle bin queries
    @Query("UPDATE person SET is_deleted = 1, deleted_timestamp = :timestamp WHERE id = :id")
    suspend fun moveToRecycleBin(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE person SET is_deleted = 1, deleted_timestamp = :timestamp WHERE id IN (:ids)")
    suspend fun moveMultipleToRecycleBin(ids: List<Long>, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE person SET is_deleted = 0, deleted_timestamp = 0 WHERE id = :id")
    suspend fun restoreFromRecycleBin(id: Long)

    @Query("UPDATE person SET is_deleted = 0, deleted_timestamp = 0 WHERE id IN (:ids)")
    suspend fun restoreMultipleFromRecycleBin(ids: List<Long>)

    @Query("UPDATE person SET is_deleted = 0, deleted_timestamp = 0 WHERE is_deleted = 1")
    suspend fun restoreAll()

    @Query("SELECT * FROM person WHERE is_deleted = 1 ORDER BY deleted_timestamp DESC")
    fun getRecycleBinPersonsFlow(): Flow<List<PersonEntity>>

    @Query("DELETE FROM person WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM person WHERE id IN (:ids)")
    suspend fun deletePermanentlyByIds(ids: List<Long>)

    @Query("DELETE FROM person WHERE is_deleted = 1")
    suspend fun emptyRecycleBin()

    @Query("DELETE FROM person WHERE is_deleted = 1 AND deleted_timestamp < :cutoffTimestamp")
    suspend fun purgeOldDeleted(cutoffTimestamp: Long)

    @Delete
    suspend fun delete(person: PersonEntity)

    @Query("DELETE FROM person WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM person")
    suspend fun clearAll()
}
