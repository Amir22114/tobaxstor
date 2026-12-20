package com.example.tobax.ui.sales.invoice

/** تب‌های صفحه‌ی لیست فاکتورها */
enum class InvoicesTab { Invoices, Proformas }

data class ProformaSummaryUi(
    val id: String,
    val number: Int,
    val createdAt: Long,
    val totalAmount: Long,
    val customerName: String,
    val isConverted: Boolean
)

data class ProformasUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val proformas: List<ProformaSummaryUi> = emptyList()
)
