package com.example.tobax.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.example.tobax.data.local.db.TobaxDatabase
import com.example.tobax.data.local.db.dao.ChequeDao
import com.example.tobax.data.local.db.dao.PaymentRow
import com.example.tobax.data.local.db.dao.ProductDao
import com.example.tobax.data.local.db.dao.PurchaseRow
import com.example.tobax.data.local.db.dao.SupplierDao
import com.example.tobax.data.local.db.dao.SupplierRow
import com.example.tobax.data.local.db.entity.ChequeEntity
import com.example.tobax.data.local.db.entity.PurchaseEntity
import com.example.tobax.data.local.db.entity.PurchaseItemEntity
import com.example.tobax.data.local.db.entity.SupplierEntity
import com.example.tobax.data.local.db.entity.SupplierPaymentEntity
import com.example.tobax.domain.model.BusinessException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** یک قلم از فاکتور خرید */
data class PurchaseLine(
    val productId: String,
    val productName: String,
    val unitPrice: Long,
    val quantity: Int
)

/** کالایی که می‌شود به فاکتور خرید اضافه کرد؛ purchasePrice آخرین قیمت خرید است */
data class ProductPick(
    val id: String,
    val name: String,
    val purchasePrice: Long,
    val stockQuantity: Int
)

/** مشخصات چکی که به تأمین‌کننده داده می‌شود */
data class ChequeDraft(
    val amount: Long,
    val number: String,
    val bank: String,
    val branch: String,
    val account: String,
    val issueMillis: Long,
    val dueMillis: Long
)

data class PurchaseRequest(
    val supplierId: String,
    val invoiceNumber: String,
    val note: String,
    val imagePath: String?,
    val lines: List<PurchaseLine>,
    val cashPaid: Long,
    val cheques: List<ChequeDraft>
)

@Singleton
class SupplierRepository @Inject constructor(
    private val database: TobaxDatabase,
    private val dao: SupplierDao,
    private val chequeDao: ChequeDao,
    private val productDao: ProductDao
) {
    val suppliers: Flow<List<SupplierRow>> = dao.observeSuppliers()
    val purchases: Flow<List<PurchaseRow>> = dao.observePurchases()
    val payments: Flow<List<PaymentRow>> = dao.observePayments()

    suspend fun addSupplier(name: String, phone: String?): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(BusinessException.InvalidInput("نام تأمین‌کننده را وارد کنید"))
        }
        return guard {
            dao.insertSupplier(
                SupplierEntity(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    phone = phone?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    /** فاکتور، موجودی، قیمت خرید و چک‌ها در یک تراکنش؛ چک‌ها همزمان در «چک و اقساط» ثبت می‌شوند */
    suspend fun createPurchase(request: PurchaseRequest): Result<Unit> = guard {
        database.withTransaction {
            val supplier = dao.findSupplier(request.supplierId)
                ?: throw BusinessException.NotFound("تأمین‌کننده")
            val now = System.currentTimeMillis()
            val purchaseId = UUID.randomUUID().toString()
            val invoice = request.invoiceNumber.trim()

            val chequeNote = if (invoice.isEmpty()) "بابت خرید از تأمین‌کننده"
            else "بابت فاکتور خرید شماره $invoice"
            val payments = request.cheques.map { draft ->
                val chequeId = saveCheque(draft, supplier.name, chequeNote)
                SupplierPaymentEntity(
                    supplierId = supplier.id,
                    amount = draft.amount,
                    createdAt = now,
                    method = METHOD_CHEQUE,
                    chequeId = chequeId,
                    purchaseId = purchaseId
                )
            }

            val purchase = PurchaseEntity(
                id = purchaseId,
                supplierId = supplier.id,
                createdAt = now,
                totalAmount = request.lines.sumOf { it.unitPrice * it.quantity },
                paidAmount = request.cashPaid,
                invoiceNumber = invoice,
                imagePath = request.imagePath,
                note = request.note.trim()
            )
            val items = request.lines.map {
                PurchaseItemEntity(
                    purchaseId = purchaseId,
                    productId = it.productId,
                    productName = it.productName,
                    unitPrice = it.unitPrice,
                    quantity = it.quantity
                )
            }
            dao.createPurchase(purchase, items, payments)
        }
    }

    /** پرداخت نقدی بعدی به حساب تأمین‌کننده */
    suspend fun payCash(supplierId: String, amount: Long, note: String): Result<Unit> = guard {
        dao.addPayment(
            SupplierPaymentEntity(
                supplierId = supplierId,
                amount = amount,
                createdAt = System.currentTimeMillis(),
                note = note.trim()
            )
        )
    }

    /** پرداخت بعدی با چک؛ چک در دفتر چک‌ها (نوع پرداختی) هم ثبت می‌شود */
    suspend fun payCheque(supplierId: String, cheque: ChequeDraft, note: String): Result<Unit> = guard {
        database.withTransaction {
            val supplier = dao.findSupplier(supplierId) ?: throw BusinessException.NotFound("تأمین‌کننده")
            val chequeId = saveCheque(cheque, supplier.name, note.trim().ifEmpty { "پرداخت به تأمین‌کننده" })
            dao.addPayment(
                SupplierPaymentEntity(
                    supplierId = supplierId,
                    amount = cheque.amount,
                    createdAt = System.currentTimeMillis(),
                    method = METHOD_CHEQUE,
                    chequeId = chequeId,
                    note = note.trim()
                )
            )
        }
    }

    suspend fun getItems(purchaseId: String): List<PurchaseItemEntity> = dao.getItems(purchaseId)

    suspend fun setImage(purchaseId: String, path: String?): Result<Unit> =
        guard { dao.updateImage(purchaseId, path) }

    suspend fun findProduct(barcode: String): ProductPick? =
        productDao.findByBarcode(barcode)?.let {
            ProductPick(it.id, it.name, it.purchasePrice, it.stockQuantity)
        }

    fun searchProducts(query: String): Flow<List<ProductPick>> =
        productDao.observeProducts(query.trim()).map { list ->
            list.take(40).map { ProductPick(it.id, it.name, it.purchasePrice, it.stockQuantity) }
        }

    private suspend fun saveCheque(draft: ChequeDraft, supplierName: String, note: String): Long {
        if (draft.amount <= 0) throw BusinessException.InvalidInput("مبلغ چک باید بیشتر از صفر باشد")
        return chequeDao.upsertCheque(
            ChequeEntity(
                type = "GIVEN",
                amount = draft.amount,
                chequeNumber = draft.number.trim(),
                bankName = draft.bank.trim(),
                branch = draft.branch.trim(),
                accountNumber = draft.account.trim(),
                issueDateMillis = draft.issueMillis,
                dueDateMillis = draft.dueMillis,
                personName = supplierName,
                status = "PENDING",
                note = note
            )
        )
    }

    private suspend fun guard(block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: BusinessException) {
            Result.failure(e)
        } catch (e: SQLiteException) {
            Result.failure(BusinessException.Storage())
        }

    companion object {
        const val METHOD_CASH = "CASH"
        const val METHOD_CHEQUE = "CHEQUE"
    }
}