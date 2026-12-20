package com.example.tobax.ui.sales.pos

import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.Product

data class PosUiState(
    val query: String = "",
    val searchResults: List<Product> = emptyList(),
    val quickProducts: List<Product> = emptyList(),
    val cart: List<CartItem> = emptyList(),
    /** null یعنی مشتری عمومی */
    val customer: Customer? = null,
    val shortageMessage: String? = null
) {
    val isSearching: Boolean get() = query.isNotBlank()
    val total: Long get() = cart.sumOf { it.lineTotal }
}
