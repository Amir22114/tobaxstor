package com.example.tobax.ui.sales.customer

import com.example.tobax.domain.model.CustomerSummary

data class CustomerPickerUiState(
    val query: String = "",
    val customers: List<CustomerSummary> = emptyList(),
    /** null یعنی «مشتری عمومی» انتخاب شده است */
    val selectedCustomerId: String? = null,
    val isLoading: Boolean = true
)