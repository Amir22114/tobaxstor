package com.example.tobax.domain.model

enum class PaymentMethod { Cash, Card, Transfer }

data class SaleLine(
    val productId: String,
    val productName: String,
    val unitPrice: Long,
    val purchasePrice: Long,
    val quantity: Int
) {
    val total: Long get() = unitPrice * quantity
}

data class SalePayment(
    val method: PaymentMethod,
    val amount: Long
)

/** فروشی که هنوز ثبت نشده است. customerId برابر null یعنی مشتری عمومی. */
data class SaleDraft(
    val lines: List<SaleLine>,
    val payments: List<SalePayment>,
    val customerId: String? = null
) {
    val total: Long get() = lines.sumOf { it.total }
}

data class Sale(
    val id: String,
    val invoiceNumber: Int,
    val createdAtMillis: Long,
    val customerName: String?,
    val lines: List<SaleLine>,
    val payments: List<SalePayment>
) {
    val total: Long get() = lines.sumOf { it.total }
}