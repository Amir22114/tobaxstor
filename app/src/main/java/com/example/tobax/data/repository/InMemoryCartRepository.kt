package com.example.tobax.data.repository

import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.rules.StockRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** سبد خرید و مشتری فاکتور فقط در حافظه نگه داشته می‌شوند و بین صفحه‌های فروش مشترک‌اند. */
@Singleton
class InMemoryCartRepository @Inject constructor() : CartRepository {

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    override val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _customer = MutableStateFlow<Customer?>(null)
    override val customer: StateFlow<Customer?> = _customer.asStateFlow()

    override fun add(product: Product): String? {
        val currentQty = _items.value.firstOrNull { it.product.id == product.id }?.quantity ?: 0
        val requestedQty = currentQty + 1
        val shortage = StockRules.shortageMessage(product.name, requestedQty, product.stockQuantity)
        if (shortage != null) return shortage

        _items.update { list ->
            if (list.any { it.product.id == product.id }) {
                list.map {
                    if (it.product.id == product.id) {
                        it.copy(quantity = (it.quantity + 1).coerceAtMost(MAX_QUANTITY))
                    } else it
                }
            } else {
                // کالای جدید بالای سبد قرار می‌گیرد
                listOf(CartItem(product, 1)) + list
            }
        }
        return null
    }

    override fun setQuantity(productId: String, quantity: Int): String? {
        if (quantity <= 0) {
            _items.update { list -> list.filterNot { it.product.id == productId } }
            return null
        }
        val existingItem = _items.value.firstOrNull { it.product.id == productId } ?: return null
        val shortage = StockRules.shortageMessage(existingItem.product.name, quantity, existingItem.product.stockQuantity)
        if (shortage != null) return shortage

        _items.update { list ->
            list.map {
                if (it.product.id == productId) {
                    it.copy(quantity = quantity.coerceAtMost(MAX_QUANTITY))
                } else it
            }
        }
        return null
    }

    override fun remove(productId: String) {
        _items.update { list -> list.filterNot { it.product.id == productId } }
    }

    override fun setCustomer(customer: Customer?) {
        _customer.value = customer
    }

    override fun clear() {
        _items.value = emptyList()
        _customer.value = null
    }

    private companion object {
        const val MAX_QUANTITY = 9_999
    }
}
