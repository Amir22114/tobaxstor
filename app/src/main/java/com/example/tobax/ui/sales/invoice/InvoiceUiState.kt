package com.example.tobax.ui.sales.invoice

import com.example.tobax.domain.model.Sale
import com.example.tobax.domain.model.SaleBalance

data class InvoiceUiState(
    val isLoading: Boolean = true,
    val sale: Sale? = null,
    val balance: SaleBalance? = null,
    val hasReturns: Boolean = false,
    val shopName: String = "",
    val cancelError: String? = null,
    val cancelRefundMessage: String? = null
)
