package com.example.tobax.ui.sales.invoice

data class InvoiceSummaryUi(
    val id: String,
    val invoiceNumber: Int,
    val createdAt: Long,
    val totalAmount: Long,
    val customerName: String,
    val isCancelled: Boolean,
    val hasReturns: Boolean
)

data class InvoicesUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val invoices: List<InvoiceSummaryUi> = emptyList()
)
