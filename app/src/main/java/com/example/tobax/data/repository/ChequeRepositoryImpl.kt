package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.ChequeDao
import com.example.tobax.data.local.db.entity.ChequeEntity
import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeStatus
import com.example.tobax.domain.model.ChequeType
import com.example.tobax.domain.repository.ChequeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ChequeRepositoryImpl @Inject constructor(
    private val chequeDao: ChequeDao
) : ChequeRepository {

    override fun observeCheques(type: ChequeType): Flow<List<Cheque>> {
        val typeStr = if (type == ChequeType.RECEIVED) "RECEIVED" else "GIVEN"
        return chequeDao.observeCheques(typeStr).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getCheque(id: Long): Cheque? {
        return chequeDao.getCheque(id)?.toDomain()
    }

    override suspend fun saveCheque(cheque: Cheque): Result<Unit> = runCatching {
        chequeDao.upsertCheque(cheque.toEntity())
    }

    override suspend fun deleteCheque(id: Long) {
        chequeDao.deleteCheque(id)
    }

    override suspend fun updateStatus(id: Long, status: ChequeStatus) {
        chequeDao.updateStatus(id, status.name)
    }

    private fun ChequeEntity.toDomain() = Cheque(
        id = id,
        type = if (type == "RECEIVED") ChequeType.RECEIVED else ChequeType.GIVEN,
        amount = amount,
        chequeNumber = chequeNumber,
        bankName = bankName,
        branch = branch,
        accountNumber = accountNumber,
        issueDateMillis = issueDateMillis,
        dueDateMillis = dueDateMillis,
        personName = personName,
        status = runCatching { ChequeStatus.valueOf(status) }.getOrDefault(ChequeStatus.PENDING),
        note = note
    )

    private fun Cheque.toEntity() = ChequeEntity(
        id = id,
        type = if (type == ChequeType.RECEIVED) "RECEIVED" else "GIVEN",
        amount = amount,
        chequeNumber = chequeNumber,
        bankName = bankName,
        branch = branch,
        accountNumber = accountNumber,
        issueDateMillis = issueDateMillis,
        dueDateMillis = dueDateMillis,
        personName = personName,
        status = status.name,
        note = note
    )
}
