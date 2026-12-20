package com.example.tobax.domain.repository

import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.Product
import kotlinx.coroutines.flow.StateFlow

interface CartRepository {
    val items: StateFlow<List<CartItem>>

    /** مشتری فاکتور جاری؛ null یعنی مشتری عمومی */
    val customer: StateFlow<Customer?>

    /** در صورت کمبود موجودی، پیام خطا را برمی‌گرداند و سبد تغییر نمی‌کند */
    fun add(product: Product): String?
    fun setQuantity(productId: String, quantity: Int): String?
    fun remove(productId: String)
    fun setCustomer(customer: Customer?)

    /** سبد و مشتری هر دو پاک می‌شوند */
    fun clear()
}
