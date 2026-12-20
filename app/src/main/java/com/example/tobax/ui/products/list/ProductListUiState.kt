package com.example.tobax.ui.products.list

import com.example.tobax.domain.model.Product

enum class ProductFilter {
    ALL,
    LOW_STOCK
}

data class ProductListUiState(
    val query: String = "",
    val products: List<Product> = emptyList(),
    val filter: ProductFilter = ProductFilter.ALL,
    val totalCount: Int = 0,
    val lowStockCount: Int = 0,
    val isLoading: Boolean = true
)
