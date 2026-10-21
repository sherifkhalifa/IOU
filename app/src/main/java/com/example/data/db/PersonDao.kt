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
    @Query("SELECT * FROM person ORDER BY name COLLATE NOCASE ASC")
    fun getAllPersonsFlow(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM person ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllPersons(): List<PersonEntity>

    @Query("SELECT * FROM person WHERE id = :id LIMIT 1")
    suspend fun getPersonById(id: Long): PersonEntity?

    @Query("SELECT * FROM person WHERE id = :id LIMIT 1")
    fun getPersonByIdFlow(id: Long): Flow<PersonEntity?>

    @Query("SELECT * FROM person WHERE name = :name LIMIT 1")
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

    @Delete
    suspend fun delete(person: PersonEntity)

    @Query("DELETE FROM person WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM person WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM person")
    suspend fun clearAll()
}
