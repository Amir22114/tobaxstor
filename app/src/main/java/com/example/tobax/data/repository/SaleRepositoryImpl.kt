package com.example.tobax.data.repository

import android.database.sqlite.SQLiteException
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.entity.SaleEntity
import com.example.tobax.data.local.db.entity.SaleItemEntity
import com.example.tobax.data.local.db.entity.SalePaymentEntity
import com.example.tobax.data.local.db.entity.toDomain
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.Sale
import com.example.tobax.domain.model.SaleDraft
import com.example.tobax.domain.model.SaleException
import com.example.tobax.domain.repository.SaleRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaleRepositoryImpl @Inject constructor(
    private val dao: SaleDao
) : SaleRepository {

    override suspend fun createSale(draft: SaleDraft): Result<String> {
        val saleId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val sale = SaleEntity(
            id = saleId,
            invoiceNumber = 0, // شماره‌ی واقعی داخل تراکنش تعیین می‌شود
            createdAt = now,
            totalAmount = draft.total,
            customerId = draft.customerId
        )
        val items = draft.lines.map {
            SaleItemEntity(
                saleId = saleId,
                productId = it.productId,
                productName = it.productName,
                unitPrice = it.unitPrice,
                purchasePrice = it.purchasePrice,
                quantity = it.quantity
            )
        }
        val payments = draft.payments.map {
            SalePaymentEntity(saleId = saleId, method = it.method.name, amount = it.amount)
        }

        return try {
            dao.createSale(sale, items, payments)
            Result.success(saleId)
        } catch (e: BusinessException) {
            Result.failure(e)
        } catch (e: SQLiteException) {
            Result.failure(SaleException.Storage())
        }
    }

    override suspend fun getSale(id: String): Sale? = dao.getSale(id)?.toDomain()
}
