package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.tobax.data.local.db.entity.ProductStockRow
import com.example.tobax.data.local.db.entity.ReturnedQtyRow
import com.example.tobax.data.local.db.entity.SaleEntity
import com.example.tobax.data.local.db.entity.SaleItemEntity
import com.example.tobax.data.local.db.entity.SalePaymentEntity
import com.example.tobax.data.local.db.entity.SaleReturnEntity
import com.example.tobax.data.local.db.entity.SaleReturnItemEntity
import com.example.tobax.data.local.db.entity.SaleSummaryRow
import com.example.tobax.data.local.db.entity.SaleTotalRow
import com.example.tobax.data.local.db.entity.SaleWithDetails
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.domain.model.ReturnLineRequest
import com.example.tobax.domain.model.ReturnResult
import com.example.tobax.domain.model.StockShortage
import com.example.tobax.domain.rules.ReturnPolicy
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** جمع مرجوعی‌های هر فاکتور، برای صفحه فاکتورها و جزئیات فاکتور */
data class SaleReturnSummaryRow(
    val saleId: String,
    val returnedAmount: Long,
    val debtReduction: Long,
    /** جمع مبلغ نقدی که بابت مرجوعی به مشتری برگشته است */
    val cashRefund: Long
)

@Dao
abstract class SaleDao {

    // ───────────── ثبت فروش ─────────────

    @Query("SELECT COALESCE(MAX(invoiceNumber), 1000) FROM sales")
    abstract suspend fun lastInvoiceNumber(): Int

    @Insert
    abstract suspend fun insertSale(sale: SaleEntity)

    @Insert
    abstract suspend fun insertItems(items: List<SaleItemEntity>)

    @Insert
    abstract suspend fun insertPayments(payments: List<SalePaymentEntity>)

    @Query("SELECT id, name, stockQuantity, isActive FROM products WHERE id IN (:ids)")
    abstract suspend fun getStockRows(ids: List<String>): List<ProductStockRow>

    /** فقط اگر موجودی کافی باشد کم می‌کند؛ تعداد ردیف تغییرکرده را برمی‌گرداند (۰ یعنی موجودی کم بود). */
    @Query(
        """
        UPDATE products
        SET stockQuantity = stockQuantity - :quantity, updatedAt = :now
        WHERE id = :productId AND isActive = 1 AND stockQuantity >= :quantity
        """
    )
    abstract suspend fun decreaseStock(productId: String, quantity: Int, now: Long): Int

    @Query("UPDATE products SET stockQuantity = stockQuantity + :quantity, updatedAt = :now WHERE id = :productId")
    abstract suspend fun increaseStock(productId: String, quantity: Int, now: Long)

    /**
     * همه‌ی مراحل ثبت فروش یا کامل انجام می‌شود یا هیچ‌کدام.
     * اگر موجودی کافی نباشد BusinessException.InsufficientStock پرتاب می‌شود و چیزی ثبت نمی‌شود.
     * شماره‌ی فاکتور را برمی‌گرداند.
     */
    @Transaction
    open suspend fun createSale(
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        payments: List<SalePaymentEntity>
    ): Int = insertSaleWithStock(sale, items, payments)

    private suspend fun insertSaleWithStock(
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        payments: List<SalePaymentEntity>
    ): Int {
        assertStockAvailable(items)
        val number = lastInvoiceNumber() + 1
        insertSale(sale.copy(invoiceNumber = number))
        insertItems(items)
        insertPayments(payments)
        items.forEach { item ->
            val changed = decreaseStock(item.productId, item.quantity, sale.createdAt)
            if (changed == 0) {
                // شبکه‌ی اطمینان: حتی در شرایط رقابتی موجودی هیچ‌وقت منفی نمی‌شود
                throw BusinessException.InsufficientStock(
                    listOf(StockShortage(item.productId, item.productName, item.quantity, 0))
                )
            }
        }
        return number
    }

    private suspend fun assertStockAvailable(items: List<SaleItemEntity>) {
        if (items.isEmpty()) {
            throw BusinessException.InvalidInput("فاکتور باید حداقل یک کالا داشته باشد")
        }
        if (items.any { it.quantity <= 0 }) {
            throw BusinessException.InvalidInput("تعداد کالا باید بیشتر از صفر باشد")
        }
        val requested = items.groupBy { it.productId }
            .mapValues { (_, list) -> list.sumOf { it.quantity } }
        val rows = getStockRows(requested.keys.toList()).associateBy { it.id }
        val shortages = requested.mapNotNull { (productId, quantity) ->
            val row = rows[productId]
            val available = if (row != null && row.isActive) row.stockQuantity else 0
            if (available < quantity) {
                val name = row?.name ?: items.first { it.productId == productId }.productName
                StockShortage(productId, name, quantity, available)
            } else {
                null
            }
        }
        if (shortages.isNotEmpty()) throw BusinessException.InsufficientStock(shortages)
    }

    // ───────────── خواندن فاکتور ─────────────

    @Transaction
    @Query("SELECT * FROM sales WHERE id = :saleId")
    abstract suspend fun getSale(saleId: String): SaleWithDetails?

    /** یک فاکتور به‌صورت زنده؛ برای صفحه‌ی جزئیات که بعد از تعویض و مرجوعی خودش به‌روز شود */
    @Transaction
    @Query("SELECT * FROM sales WHERE id = :saleId")
    abstract fun observeSale(saleId: String): Flow<SaleWithDetails?>

    /** همه‌ی فاکتورها از جدید به قدیم */
    @Transaction
    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    abstract fun observeAllSales(): Flow<List<SaleWithDetails>>

    @Query(
        """
        SELECT saleId,
               SUM(totalAmount) AS returnedAmount,
               SUM(debtReduction) AS debtReduction,
               SUM(cashRefund) AS cashRefund
        FROM sale_returns
        GROUP BY saleId
        """
    )
    abstract fun observeReturnSummaries(): Flow<List<SaleReturnSummaryRow>>

    /** جمع مرجوعی‌های یک فاکتور؛ اگر مرجوعی نداشته باشد null است */
    @Query(
        """
        SELECT saleId,
               SUM(totalAmount) AS returnedAmount,
               SUM(debtReduction) AS debtReduction,
               SUM(cashRefund) AS cashRefund
        FROM sale_returns
        WHERE saleId = :saleId
        GROUP BY saleId
        """
    )
    abstract fun observeReturnSummary(saleId: String): Flow<SaleReturnSummaryRow?>

    @Query("SELECT * FROM sales WHERE id = :saleId")
    abstract suspend fun findSale(saleId: String): SaleEntity?

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    abstract suspend fun getItems(saleId: String): List<SaleItemEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM sale_payments WHERE saleId = :saleId")
    abstract suspend fun paidAmount(saleId: String): Long

    @Query("SELECT COALESCE(SUM(debtReduction), 0) FROM sale_returns WHERE saleId = :saleId")
    abstract suspend fun debtReductions(saleId: String): Long

    @Query("SELECT COUNT(*) FROM sale_returns WHERE saleId = :saleId")
    abstract suspend fun returnCount(saleId: String): Int

    @Query(
        """
        SELECT ri.productId AS productId, SUM(ri.quantity) AS quantity
        FROM sale_return_items ri
        JOIN sale_returns r ON r.id = ri.returnId
        WHERE r.saleId = :saleId
        GROUP BY ri.productId
        """
    )
    abstract suspend fun returnedQuantities(saleId: String): List<ReturnedQtyRow>

    /** مبلغ خالص فروش (بعد از کسر مرجوعی) برای آمار؛ فاکتور ابطال‌شده حساب نمی‌شود. */
    @Query(
        """
        SELECT createdAt,
               totalAmount - COALESCE(
                   (SELECT SUM(r.totalAmount) FROM sale_returns r WHERE r.saleId = sales.id), 0
               ) AS totalAmount
        FROM sales
        WHERE createdAt >= :fromMillis AND isCancelled = 0
        """
    )
    abstract fun observeSalesSince(fromMillis: Long): Flow<List<SaleTotalRow>>

    @Query(
        """
        SELECT COALESCE(SUM(
            totalAmount - COALESCE(
                (SELECT SUM(r.totalAmount) FROM sale_returns r WHERE r.saleId = sales.id), 0
            )
        ), 0)
        FROM sales
        WHERE createdAt >= :from AND createdAt <= :to AND isCancelled = 0
        """
    )
    abstract suspend fun salesTotal(from: Long, to: Long): Long

    @Query(
        """
        SELECT COUNT(*)
        FROM sales
        WHERE createdAt >= :from AND createdAt <= :to AND isCancelled = 0
        """
    )
    abstract suspend fun salesCount(from: Long, to: Long): Int

    @Query(
        """
        SELECT id, invoiceNumber, createdAt, totalAmount
        FROM sales
        WHERE customerId = :customerId AND isCancelled = 0
        ORDER BY createdAt DESC
        """
    )
    abstract fun observeCustomerSales(customerId: String): Flow<List<SaleSummaryRow>>

    // ───────────── مرجوعی ─────────────

    @Insert
    abstract suspend fun insertReturn(saleReturn: SaleReturnEntity)

    @Insert
    abstract suspend fun insertReturnItems(items: List<SaleReturnItemEntity>)

    @Query("UPDATE sales SET isCancelled = 1 WHERE id = :saleId")
    abstract suspend fun markCancelled(saleId: String)

    /** مرجوعی کامل یا جزئی در یک تراکنش. */
    @Transaction
    open suspend fun processReturn(
        saleId: String,
        requests: List<ReturnLineRequest>,
        now: Long
    ): ReturnResult = performReturn(saleId, requests, now, newSaleTotal = 0L)

    /**
     * تعویض: مرجوعی + فاکتور جدید در یک تراکنش.
     * اگر بعد از کسر نسیه مبلغی برای مشتری بماند، اول به‌عنوان اعتبار در فاکتور جدید می‌نشیند
     * و فقط اضافه‌ی آن نقداً برمی‌گردد.
     * خروجی: نتیجه‌ی مرجوعی و شماره‌ی فاکتور جدید.
     */
    @Transaction
    open suspend fun processExchange(
        saleId: String,
        returnRequests: List<ReturnLineRequest>,
        now: Long,
        newSale: SaleEntity,
        newItems: List<SaleItemEntity>,
        newPayments: List<SalePaymentEntity>
    ): Pair<ReturnResult, Int> {
        if (newItems.isEmpty()) {
            throw BusinessException.InvalidInput("برای تعویض باید حداقل یک کالای جدید انتخاب شود")
        }
        val result = performReturn(saleId, returnRequests, now, newSaleTotal = newSale.totalAmount)
        val payments = if (result.creditApplied > 0) {
            newPayments + SalePaymentEntity(
                saleId = newSale.id,
                method = PaymentMethod.Cash.name,
                amount = result.creditApplied
            )
        } else {
            newPayments
        }
        val number = insertSaleWithStock(newSale, newItems, payments)
        return result to number
    }

    private suspend fun performReturn(
        saleId: String,
        requests: List<ReturnLineRequest>,
        now: Long,
        newSaleTotal: Long
    ): ReturnResult {
        if (requests.isEmpty() || requests.any { it.quantity <= 0 }) {
            throw BusinessException.InvalidInput("تعداد کالای مرجوعی باید بیشتر از صفر باشد")
        }
        val sale = findSale(saleId) ?: throw BusinessException.NotFound("فاکتور")
        if (sale.isCancelled) throw BusinessException.SaleCancelled()

        val soldByProduct = getItems(saleId).groupBy { it.productId }
        val alreadyReturned = returnedQuantities(saleId).associate { it.productId to it.quantity }
        val wanted = requests.groupBy { it.productId }
            .mapValues { (_, list) -> list.sumOf { it.quantity } }

        val returnId = UUID.randomUUID().toString()
        val returnItems = mutableListOf<SaleReturnItemEntity>()
        var total = 0L

        for ((productId, quantity) in wanted) {
            val soldLines = soldByProduct[productId]
                ?: throw BusinessException.NotFound("کالا در این فاکتور")
            val soldQuantity = soldLines.sumOf { it.quantity }
            val previously = alreadyReturned[productId] ?: 0
            val maxReturnable = soldQuantity - previously
            if (quantity > maxReturnable) {
                throw BusinessException.ReturnExceedsSold(soldLines.first().productName, maxReturnable)
            }

            // قیمت هر واحد همان قیمت لحظه‌ی فروش است
            var toSkip = previously
            var left = quantity
            for (line in soldLines) {
                val skipped = minOf(toSkip, line.quantity)
                toSkip -= skipped
                val take = minOf(left, line.quantity - skipped)
                if (take > 0) {
                    returnItems += SaleReturnItemEntity(
                        returnId = returnId,
                        productId = productId,
                        productName = line.productName,
                        unitPrice = line.unitPrice,
                        purchasePrice = line.purchasePrice,
                        quantity = take
                    )
                    total += take.toLong() * line.unitPrice
                    left -= take
                }
                if (left == 0) break
            }
        }

        val remainingDebt = ReturnPolicy.remainingDebt(
            totalAmount = sale.totalAmount,
            debtReductions = debtReductions(saleId),
            paidAmount = paidAmount(saleId)
        )
        val split = ReturnPolicy.split(returnAmount = total, remainingDebt = remainingDebt)
        val credit = minOf(split.refundDue, newSaleTotal)
        val cashRefund = split.refundDue - credit

        insertReturn(
            SaleReturnEntity(
                id = returnId,
                saleId = saleId,
                createdAt = now,
                totalAmount = total,
                debtReduction = split.debtReduction,
                cashRefund = cashRefund
            )
        )
        insertReturnItems(returnItems)
        returnItems.forEach { increaseStock(it.productId, it.quantity, now) }

        return ReturnResult(
            returnId = returnId,
            totalAmount = total,
            debtReduction = split.debtReduction,
            cashRefund = cashRefund,
            creditApplied = credit
        )
    }

    /**
     * ابطال فاکتور فقط وقتی مرجوعی ندارد. موجودی برمی‌گردد.
     * مبلغی که تا الان پرداخت شده و باید به مشتری برگردد را برمی‌گرداند.
     */
    @Transaction
    open suspend fun cancelSale(saleId: String, now: Long): Long {
        val sale = findSale(saleId) ?: throw BusinessException.NotFound("فاکتور")
        if (sale.isCancelled) throw BusinessException.SaleCancelled()
        if (returnCount(saleId) > 0) throw BusinessException.SaleHasReturns()
        val paid = paidAmount(saleId)
        markCancelled(saleId)
        getItems(saleId).forEach { increaseStock(it.productId, it.quantity, now) }
        return paid
    }
}