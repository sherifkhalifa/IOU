package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM iou_folder WHERE is_deleted = 0 AND is_archived = 0 AND (person_id = 0 OR person_id IS NULL) ORDER BY is_pinned_bottom ASC, is_pinned DESC, name ASC")
    fun getAllFoldersFlow(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM iou_folder WHERE is_deleted = 0 AND is_archived = 0 AND (person_id = 0 OR person_id IS NULL) ORDER BY is_pinned_bottom ASC, is_pinned DESC, name ASC")
    suspend fun getAllFolders(): List<FolderEntity>

    @Query("SELECT * FROM iou_folder WHERE is_deleted = 0 AND is_archived = 0 AND person_id = :personId ORDER BY is_pinned_bottom ASC, is_pinned DESC, name ASC")
    fun getFoldersForPersonFlow(personId: Long): Flow<List<FolderEntity>>

    @Query("SELECT * FROM iou_folder WHERE is_deleted = 0 AND is_archived = 0 AND person_id = :personId ORDER BY is_pinned_bottom ASC, is_pinned DESC, name ASC")
    suspend fun getFoldersForPerson(personId: Long): List<FolderEntity>

    @Query("SELECT * FROM iou_folder WHERE is_deleted = 0 AND is_archived = 1 ORDER BY name ASC")
    fun getArchivedFoldersFlow(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM iou_folder ORDER BY id ASC")
    suspend fun getAllFoldersIncludingDeletedAndArchived(): List<FolderEntity>

    @Query("SELECT * FROM iou_folder WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: Long): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(folders: List<FolderEntity>)

    @Update
    suspend fun update(folder: FolderEntity)

    @Query("UPDATE iou_folder SET is_pinned = :isPinned, is_pinned_bottom = CASE WHEN :isPinned = 1 THEN 0 ELSE is_pinned_bottom END WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("UPDATE iou_folder SET is_pinned_bottom = :isPinnedBottom, is_pinned = CASE WHEN :isPinnedBottom = 1 THEN 0 ELSE is_pinned END WHERE id = :id")
    suspend fun setPinnedBottom(id: Long, isPinnedBottom: Boolean)

    @Query("UPDATE iou_folder SET is_pinned = 0, is_pinned_bottom = 0 WHERE id = :id")
    suspend fun unpin(id: Long)

    @Query("UPDATE iou_folder SET is_archived = :isArchived WHERE id = :id")
    suspend fun setArchived(id: Long, isArchived: Boolean)

    @Query("UPDATE iou_folder SET name = :name, icon_index = :iconIndex, color_index = :colorIndex WHERE id = :id")
    suspend fun updateFolderDetails(id: Long, name: String, iconIndex: Int, colorIndex: Int)

    @Query("UPDATE iou_folder SET is_deleted = 1, deleted_timestamp = :timestamp WHERE id = :id")
    suspend fun moveToRecycleBin(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE iou_folder SET is_deleted = 0, deleted_timestamp = 0 WHERE id = :id")
    suspend fun restoreFromRecycleBin(id: Long)

    @Query("SELECT * FROM iou_folder WHERE is_deleted = 1 ORDER BY deleted_timestamp DESC")
    fun getRecycleBinFoldersFlow(): Flow<List<FolderEntity>>

    @Delete
    suspend fun delete(folder: FolderEntity)

    @Query("DELETE FROM iou_folder WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM iou_folder")
    suspend fun clearAll()
}
