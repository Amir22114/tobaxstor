package com.example.tobax.domain.model

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val lineTotal: Long get() = product.salePrice * quantity
}