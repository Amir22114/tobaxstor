package com.example.tobax.domain.model

data class Customer(
    val id: String,
    val name: String,
    val phone: String?,
    val createdAtMillis: Long
)

/** مشتری به‌همراه اطلاعات لازم برای نمایش در لیست */
data class CustomerSummary(
    val customer: Customer,
    val lastPurchaseAtMillis: Long?
)

data class CustomerDraft(
    val name: String,
    val phone: String?
)

/** خلاصه‌ی یک فاکتور در تاریخچه‌ی مشتری */
data class CustomerInvoice(
    val saleId: String,
    val invoiceNumber: Int,
    val createdAtMillis: Long,
    val totalAmount: Long
)