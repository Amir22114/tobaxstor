package com.example.tobax.ui.customers.list

import com.example.tobax.domain.model.CustomerSummary

data class CustomerListUiState(
    val query: String = "",
    val customers: List<CustomerSummary> = emptyList(),
    val isLoading: Boolean = true
)