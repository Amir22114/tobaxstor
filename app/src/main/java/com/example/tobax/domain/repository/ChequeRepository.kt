package com.example.tobax.domain.repository

import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeStatus
import com.example.tobax.domain.model.ChequeType
import kotlinx.coroutines.flow.Flow

interface ChequeRepository {
    fun observeCheques(type: ChequeType): Flow<List<Cheque>>
    suspend fun getCheque(id: Long): Cheque?
    suspend fun saveCheque(cheque: Cheque): Result<Unit>
    suspend fun deleteCheque(id: Long)
    suspend fun updateStatus(id: Long, status: ChequeStatus)
}
