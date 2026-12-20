package com.example.tobax.data.proforma

import androidx.room.withTransaction
import com.example.tobax.data.local.db.TobaxDatabase
import com.example.tobax.data.local.db.entity.ProformaEntity
import com.example.tobax.data.local.db.entity.ProformaItemEntity
import com.example.tobax.data.local.db.entity.ProformaWithItems
import com.example.tobax.data.local.db.entity.SaleEntity
import com.example.tobax.data.local.db.entity.SaleItemEntity
import com.example.tobax.data.local.db.entity.SalePaymentEntity
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.PaymentMethod
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProformaRepository @Inject constructor(
    private val db: TobaxDatabase
) {

    fun observeAll(): Flow<List<ProformaWithItems>> = db.proformaDao().observeAll()

    fun observe(id: String): Flow<ProformaWithItems?> = db.proformaDao().observe(id)

    /** پیش‌فاکتور از سبد خرید؛ موجودی انبار تغییری نمی‌کند. شناسه‌ی پیش‌فاکتور را برمی‌گرداند. */
    suspend fun createFromCart(
        cart: List<CartItem>,
        customerId: String?,
        customerName: String?
    ): String {
        if (cart.isEmpty()) {
            throw BusinessException.InvalidInput("برای پیش‌فاکتور باید حداقل یک کالا انتخاب شود")
        }
        val id = UUID.randomUUID().toString()
        val proforma = ProformaEntity(
            id = id,
            number = 0, // شماره داخل DAO تعیین می‌شود
            createdAt = System.currentTimeMillis(),
            totalAmount = cart.sumOf { it.lineTotal },
            customerId = customerId,
            customerName = customerName
        )
        val items = cart.map {
            ProformaItemEntity(
                proformaId = id,
                productId = it.product.id,
                productName = it.product.name,
                unitPrice = it.product.salePrice,
                purchasePrice = it.product.purchasePrice,
                quantity = it.quantity
            )
        }
        db.proformaDao().create(proforma, items)
        return id
    }

    /**
     * تبدیل پیش‌فاکتور به فاکتور اصلی در یک تراکنش:
     * فروش با همان قیمت‌های پیش‌فاکتور ثبت می‌شود، موجودی کم می‌شود و پیش‌فاکتور «تبدیل‌شده» می‌شود.
     * اگر موجودی کافی نباشد BusinessException.InsufficientStock پرتاب می‌شود و هیچ چیز ثبت نمی‌شود.
     * مبلغ دریافتی کمتر از جمع، باقی‌مانده را نسیه می‌کند.
     * شناسه‌ی فاکتور جدید را برمی‌گرداند.
     */
    suspend fun convertToSale(
        proformaId: String,
        method: PaymentMethod,
        paidAmount: Long
    ): String = db.withTransaction {
        val proformaDao = db.proformaDao()
        val details = proformaDao.get(proformaId)
            ?: throw BusinessException.NotFound("پیش‌فاکتور")
        if (details.proforma.isConverted) {
            throw BusinessException.InvalidInput("این پیش‌فاکتور قبلاً به فاکتور تبدیل شده است")
        }

        val now = System.currentTimeMillis()
        val saleId = UUID.randomUUID().toString()
        val items = details.items.sortedBy { it.id }
        val total = items.sumOf { it.unitPrice * it.quantity }
        val paid = paidAmount.coerceIn(0L, total)

        val sale = SaleEntity(
            id = saleId,
            invoiceNumber = 0, // شماره داخل SaleDao تعیین می‌شود
            createdAt = now,
            totalAmount = total,
            customerId = details.proforma.customerId
        )
        val saleItems = items.map {
            SaleItemEntity(
                saleId = saleId,
                productId = it.productId,
                productName = it.productName,
                unitPrice = it.unitPrice,
                purchasePrice = it.purchasePrice,
                quantity = it.quantity
            )
        }
        val payments = if (paid > 0) {
            listOf(SalePaymentEntity(saleId = saleId, method = method.name, amount = paid))
        } else {
            emptyList()
        }

        db.saleDao().createSale(sale, saleItems, payments)
        proformaDao.markConverted(proformaId, saleId)
        saleId
    }

    /** فقط پیش‌فاکتور تبدیل‌نشده حذف می‌شود */
    suspend fun delete(proformaId: String) {
        val removed = db.proformaDao().deleteIfNotConverted(proformaId)
        if (removed == 0) {
            throw BusinessException.InvalidInput("پیش‌فاکتورِ تبدیل‌شده حذف نمی‌شود")
        }
    }
}
