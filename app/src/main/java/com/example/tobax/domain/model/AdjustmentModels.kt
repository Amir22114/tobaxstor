package com.example.tobax.domain.model

/** اطلاعات قابل ویرایش یک کالا؛ stockQuantity موجودی جدید است. */
data class ProductUpdate(
    val name: String,
    val barcode: String?,
    val purchasePrice: Long,
    val salePrice: Long,
    val unit: String,
    val lowStockThreshold: Int,
    val stockQuantity: Int,
    val imageUri: String? = null
)

data class StockShortage(
    val productId: String,
    val productName: String,
    val requested: Int,
    val available: Int
)

data class ReturnLineRequest(
    val productId: String,
    val quantity: Int
)

/** یک کالای فاکتور و مقداری که هنوز می‌شود برگرداند. */
data class ReturnableLine(
    val productId: String,
    val productName: String,
    val unitPrice: Long,
    val soldQuantity: Int,
    val returnedQuantity: Int
) {
    val returnableQuantity: Int get() = soldQuantity - returnedQuantity
}

/** وضعیت مالی یک فاکتور. remainingDebt همان باقی‌مانده‌ی نسیه است. */
data class SaleBalance(
    val totalAmount: Long,
    val paidAmount: Long,
    val debtReduction: Long,
    val remainingDebt: Long,
    val isCancelled: Boolean
)

/**
 * debtReduction: مبلغی که از نسیه‌ی فاکتور کم شد.
 * cashRefund: مبلغی که باید نقداً به مشتری برگردد.
 * creditApplied: مبلغی که در تعویض به فاکتور جدید اعتبار داده شد.
 */
data class ReturnResult(
    val returnId: String,
    val totalAmount: Long,
    val debtReduction: Long,
    val cashRefund: Long,
    val creditApplied: Long = 0
)

data class ExchangeResult(
    val returnResult: ReturnResult,
    val newSaleId: String,
    val newInvoiceNumber: Int
)

enum class RemovalOutcome { Deleted, Archived }