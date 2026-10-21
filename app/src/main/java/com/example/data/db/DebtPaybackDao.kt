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
    @Query("SELECT * FROM debt_payback ORDER BY date DESC")
    fun getAllItemsFlow(): Flow<List<DebtPaybackEntity>>

    @Query("SELECT * FROM debt_payback WHERE person_id = :personId ORDER BY date DESC")
    fun getItemsForPersonFlow(personId: Long): Flow<List<DebtPaybackEntity>>

    @Query("SELECT * FROM debt_payback ORDER BY date DESC")
    suspend fun getAllItems(): List<DebtPaybackEntity>

    @Query("SELECT * FROM debt_payback WHERE person_id = :personId ORDER BY date DESC")
    suspend fun getItemsForPerson(personId: Long): List<DebtPaybackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DebtPaybackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DebtPaybackEntity>)

    @Update
    suspend fun update(item: DebtPaybackEntity)

    @Delete
    suspend fun delete(item: DebtPaybackEntity)

    @Query("DELETE FROM debt_payback WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM debt_payback WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM debt_payback")
    suspend fun clearAll()
}
