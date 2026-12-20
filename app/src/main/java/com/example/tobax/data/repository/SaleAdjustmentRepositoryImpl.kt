package com.example.tobax.data.repository

import android.database.sqlite.SQLiteException
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.entity.SaleEntity
import com.example.tobax.data.local.db.entity.SaleItemEntity
import com.example.tobax.data.local.db.entity.SalePaymentEntity
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.ExchangeResult
import com.example.tobax.domain.model.ReturnLineRequest
import com.example.tobax.domain.model.ReturnResult
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.domain.model.SaleBalance
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.model.SalePayment
import com.example.tobax.domain.repository.SaleAdjustmentRepository
import com.example.tobax.domain.rules.ReturnPolicy
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaleAdjustmentRepositoryImpl @Inject constructor(
    private val dao: SaleDao
) : SaleAdjustmentRepository {

    override suspend fun getBalance(saleId: String): SaleBalance? {
        val sale = dao.findSale(saleId) ?: return null
        val paid = dao.paidAmount(saleId)
        val reductions = dao.debtReductions(saleId)
        return SaleBalance(
            totalAmount = sale.totalAmount,
            paidAmount = paid,
            debtReduction = reductions,
            remainingDebt = ReturnPolicy.remainingDebt(sale.totalAmount, reductions, paid),
            isCancelled = sale.isCancelled
        )
    }

    override suspend fun getReturnableLines(saleId: String): List<ReturnableLine> {
        val returned = dao.returnedQuantities(saleId).associate { it.productId to it.quantity }
        return dao.getItems(saleId)
            .groupBy { it.productId }
            .map { (productId, lines) ->
                ReturnableLine(
                    productId = productId,
                    productName = lines.first().productName,
                    unitPrice = lines.first().unitPrice,
                    soldQuantity = lines.sumOf { it.quantity },
                    returnedQuantity = returned[productId] ?: 0
                )
            }
    }

    override suspend fun returnItems(
        saleId: String,
        lines: List<ReturnLineRequest>
    ): Result<ReturnResult> = guarded {
        dao.processReturn(saleId, lines, System.currentTimeMillis())
    }

    override suspend fun exchange(
        saleId: String,
        returned: List<ReturnLineRequest>,
        newLines: List<SaleLine>,
        newPayments: List<SalePayment>
    ): Result<ExchangeResult> = guarded {
        if (newLines.isEmpty() || newLines.any { it.quantity <= 0 }) {
            throw BusinessException.InvalidInput("کالاهای جدید تعویض نامعتبر است")
        }
        val original = dao.findSale(saleId) ?: throw BusinessException.NotFound("فاکتور")
        val now = System.currentTimeMillis()
        val newSaleId = UUID.randomUUID().toString()

        val sale = SaleEntity(
            id = newSaleId,
            invoiceNumber = 0, // داخل DAO شماره‌ی واقعی گذاشته می‌شود
            createdAt = now,
            totalAmount = newLines.sumOf { it.unitPrice * it.quantity },
            customerId = original.customerId
        )
        val items = newLines.map {
            SaleItemEntity(
                saleId = newSaleId,
                productId = it.productId,
                productName = it.productName,
                unitPrice = it.unitPrice,
                purchasePrice = it.purchasePrice,
                quantity = it.quantity
            )
        }
        val payments = newPayments
            .filter { it.amount > 0 }
            .map { SalePaymentEntity(saleId = newSaleId, method = it.method.name, amount = it.amount) }

        val (result, number) = dao.processExchange(saleId, returned, now, sale, items, payments)
        ExchangeResult(returnResult = result, newSaleId = newSaleId, newInvoiceNumber = number)
    }

    override suspend fun cancelSale(saleId: String): Result<Long> = guarded {
        dao.cancelSale(saleId, System.currentTimeMillis())
    }

    private suspend fun <T> guarded(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: BusinessException) {
            Result.failure(e)
        } catch (e: SQLiteException) {
            Result.failure(BusinessException.Storage())
        }
}
