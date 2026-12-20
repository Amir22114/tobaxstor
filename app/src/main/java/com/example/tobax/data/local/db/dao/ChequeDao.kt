package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.tobax.data.local.db.entity.ChequeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChequeDao {

    @Query("SELECT * FROM cheques WHERE type = :type ORDER BY dueDateMillis ASC")
    fun observeCheques(type: String): Flow<List<ChequeEntity>>

    @Query("SELECT * FROM cheques WHERE id = :id")
    suspend fun getCheque(id: Long): ChequeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheque(cheque: ChequeEntity): Long

    @Query("DELETE FROM cheques WHERE id = :id")
    suspend fun deleteCheque(id: Long)

    @Query("UPDATE cheques SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)
}
