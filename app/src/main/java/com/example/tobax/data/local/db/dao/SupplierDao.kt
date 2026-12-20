package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.tobax.data.local.db.entity.PurchaseEntity
import com.example.tobax.data.local.db.entity.PurchaseItemEntity
import com.example.tobax.data.local.db.entity.SupplierEntity
import com.example.tobax.data.local.db.entity.SupplierPaymentEntity
import com.example.tobax.domain.model.BusinessException
import kotlinx.coroutines.flow.Flow

/** یک ردیف از لیست تأمین‌کنندگان؛ debt مبلغی است که هنوز باید به او پرداخت شود */
data class SupplierRow(
    val id: String,
    val name: String,
    val phone: String?,
    val debt: Long,
    val lastPurchaseAt: Long?
)

/** یک فاکتور خرید؛ نسیه = totalAmount - paidAmount - linkedAmount */
data class PurchaseRow(
    val id: String,
    val supplierId: String,
    val supplierName: String,
    val invoiceNumber: String,
    val createdAt: Long,
    val totalAmount: Long,
    /** نقد هنگام خرید */
    val paidAmount: Long,
    /** چک‌هایی که همراه همین فاکتور داده شده */
    val linkedAmount: Long,
    val imagePath: String?,
    val note: String,
    val itemCount: Int
) {
    val creditAmount: Long get() = totalAmount - paidAmount - linkedAmount
}

/** یک پرداخت (نقد یا چک) با وضعیت فعلی چک در دفتر چک‌ها */
data class PaymentRow(
    val id: Long,
    val supplierId: String,
    val supplierName: String,
    val amount: Long,
    val createdAt: Long,
    val method: String,
    val purchaseId: String?,
    val note: String,
    val chequeId: Long?,
    val chequeNumber: String?,
    val bankName: String?,
    val dueDateMillis: Long?,
    val chequeStatus: String?
)

@Dao
abstract class SupplierDao {

    @Query(
        """
        SELECT s.id AS id, s.name AS name, s.phone AS phone,
               COALESCE((SELECT SUM(p.totalAmount - p.paidAmount) FROM purchases p WHERE p.supplierId = s.id), 0)
               - COALESCE((SELECT SUM(a.amount) FROM supplier_payments a
                           LEFT JOIN cheques ch ON ch.id = a.chequeId
                           WHERE a.supplierId = s.id
                             AND (a.chequeId IS NULL OR (ch.id IS NOT NULL AND ch.status NOT IN ('RETURNED','CANCELLED')))), 0) AS debt,
               (SELECT MAX(p.createdAt) FROM purchases p WHERE p.supplierId = s.id) AS lastPurchaseAt
        FROM suppliers s
        WHERE s.isActive = 1
        ORDER BY COALESCE((SELECT MAX(p.createdAt) FROM purchases p WHERE p.supplierId = s.id), s.createdAt) DESC
        """
    )
    abstract fun observeSuppliers(): Flow<List<SupplierRow>>

    @Query(
        """
        SELECT p.id AS id, p.supplierId AS supplierId, s.name AS supplierName,
               p.invoiceNumber AS invoiceNumber, p.createdAt AS createdAt,
               p.totalAmount AS totalAmount, p.paidAmount AS paidAmount,
               COALESCE((SELECT SUM(a.amount) FROM supplier_payments a WHERE a.purchaseId = p.id), 0) AS linkedAmount,
               p.imagePath AS imagePath, p.note AS note,
               (SELECT COUNT(*) FROM purchase_items i WHERE i.purchaseId = p.id) AS itemCount
        FROM purchases p
        JOIN suppliers s ON s.id = p.supplierId
        ORDER BY p.createdAt DESC
        """
    )
    abstract fun observePurchases(): Flow<List<PurchaseRow>>

    @Query(
        """
        SELECT a.id AS id, a.supplierId AS supplierId, s.name AS supplierName,
               a.amount AS amount, a.createdAt AS createdAt, a.method AS method,
               a.purchaseId AS purchaseId, a.note AS note, a.chequeId AS chequeId,
               ch.chequeNumber AS chequeNumber, ch.bankName AS bankName,
               ch.dueDateMillis AS dueDateMillis, ch.status AS chequeStatus
        FROM supplier_payments a
        JOIN suppliers s ON s.id = a.supplierId
        LEFT JOIN cheques ch ON ch.id = a.chequeId
        ORDER BY a.createdAt DESC, a.id DESC
        """
    )
    abstract fun observePayments(): Flow<List<PaymentRow>>

    /** جمع فاکتورهای خرید در بازه‌ی زمانی (برای گزارش‌ها) */
    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM purchases WHERE createdAt BETWEEN :from AND :to")
    abstract suspend fun purchasesTotal(from: Long, to: Long): Long

    @Query("SELECT COUNT(*) FROM purchases WHERE createdAt BETWEEN :from AND :to")
    abstract suspend fun purchasesCount(from: Long, to: Long): Int

    /**
     * جمع پرداختی به تأمین‌کنندگان در بازه: نقد هنگام خرید + پرداخت‌های بعدی (نقد یا چک).
     * چک برگشتی یا باطل‌شده حساب نمی‌شود.
     */
    @Query(
        """
        SELECT COALESCE((SELECT SUM(p.paidAmount) FROM purchases p WHERE p.createdAt BETWEEN :from AND :to), 0)
             + COALESCE((SELECT SUM(a.amount) FROM supplier_payments a
                         LEFT JOIN cheques ch ON ch.id = a.chequeId
                         WHERE a.createdAt BETWEEN :from AND :to
                           AND (a.chequeId IS NULL OR (ch.id IS NOT NULL AND ch.status NOT IN ('RETURNED','CANCELLED')))), 0)
        """
    )
    abstract suspend fun supplierPaymentsTotal(from: Long, to: Long): Long

    @Query("SELECT * FROM purchase_items WHERE purchaseId = :purchaseId ORDER BY id")
    abstract suspend fun getItems(purchaseId: String): List<PurchaseItemEntity>

    @Query("SELECT * FROM suppliers WHERE id = :id AND isActive = 1")
    abstract suspend fun findSupplier(id: String): SupplierEntity?

    @Query(
        """
        SELECT COALESCE((SELECT SUM(p.totalAmount - p.paidAmount) FROM purchases p WHERE p.supplierId = :id), 0)
               - COALESCE((SELECT SUM(a.amount) FROM supplier_payments a
                           LEFT JOIN cheques ch ON ch.id = a.chequeId
                           WHERE a.supplierId = :id
                             AND (a.chequeId IS NULL OR (ch.id IS NOT NULL AND ch.status NOT IN ('RETURNED','CANCELLED')))), 0)
        """
    )
    abstract suspend fun supplierDebt(id: String): Long

    @Query("UPDATE purchases SET imagePath = :path WHERE id = :purchaseId")
    abstract suspend fun updateImage(purchaseId: String, path: String?)

    @Insert
    abstract suspend fun insertSupplier(supplier: SupplierEntity)

    @Insert
    abstract suspend fun insertPurchase(purchase: PurchaseEntity)

    @Insert
    abstract suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Insert
    abstract suspend fun insertPayment(payment: SupplierPaymentEntity)

    /** موجودی زیاد می‌شود و قیمت خرید کالا به آخرین قیمت خرید به‌روز می‌شود */
    @Query(
        """
        UPDATE products
        SET stockQuantity = stockQuantity + :quantity, purchasePrice = :price, updatedAt = :now
        WHERE id = :productId
        """
    )
    abstract suspend fun receiveStock(productId: String, quantity: Int, price: Long, now: Long): Int

    /**
     * ثبت فاکتور خرید، افزایش موجودی، به‌روز شدن قیمت خرید و ثبت چک‌های همراه فاکتور؛
     * همه با هم یا هیچ‌کدام. payments همان چک‌های همراه فاکتور هستند.
     */
    @Transaction
    open suspend fun createPurchase(
        purchase: PurchaseEntity,
        items: List<PurchaseItemEntity>,
        payments: List<SupplierPaymentEntity>
    ) {
        if (items.isEmpty()) {
            throw BusinessException.InvalidInput("فاکتور خرید باید حداقل یک کالا داشته باشد")
        }
        if (items.any { it.quantity <= 0 || it.unitPrice < 0 }) {
            throw BusinessException.InvalidInput("تعداد و قیمت کالاها را درست وارد کنید")
        }
        if (purchase.paidAmount < 0 || payments.any { it.amount <= 0 }) {
            throw BusinessException.InvalidInput("مبلغ پرداختی باید بیشتر از صفر باشد")
        }
        if (purchase.paidAmount + payments.sumOf { it.amount } > purchase.totalAmount) {
            throw BusinessException.InvalidInput("جمع نقد و چک‌ها نمی‌تواند بیشتر از جمع کل باشد")
        }
        findSupplier(purchase.supplierId) ?: throw BusinessException.NotFound("تأمین‌کننده")

        insertPurchase(purchase)
        insertItems(items)
        items.forEach { item ->
            val changed = receiveStock(item.productId, item.quantity, item.unitPrice, purchase.createdAt)
            if (changed == 0) throw BusinessException.NotFound("کالا")
        }
        payments.forEach { insertPayment(it) }
    }

    /** پرداخت به تأمین‌کننده؛ از بدهی فعلی بیشتر نمی‌شود */
    @Transaction
    open suspend fun addPayment(payment: SupplierPaymentEntity) {
        if (payment.amount <= 0) throw BusinessException.InvalidInput("مبلغ باید بیشتر از صفر باشد")
        findSupplier(payment.supplierId) ?: throw BusinessException.NotFound("تأمین‌کننده")
        if (payment.amount > supplierDebt(payment.supplierId)) {
            throw BusinessException.InvalidInput("مبلغ بیشتر از بدهی فعلی است")
        }
        insertPayment(payment)
    }
}