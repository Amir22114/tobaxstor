package com.example.tobax.ui.sales.exchange

import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.ExchangeResult
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.domain.model.SaleBalance
import com.example.tobax.domain.rules.ReturnPolicy

data class ExchangeUiState(
    val isLoading: Boolean = true,
    val balance: SaleBalance? = null,
    val returnableLines: List<ReturnableLine> = emptyList(),
    val returnedQuantities: Map<String, Int> = emptyMap(),
    // انتخاب کالاهای جدید
    val query: String = "",
    val searchResults: List<Product> = emptyList(),
    val quickProducts: List<Product> = emptyList(),
    val newCart: List<CartItem> = emptyList(),
    // روش‌های پرداخت برای مبلغ اضافه
    val selectedMethods: Set<PaymentMethod> = setOf(PaymentMethod.Cash),
    val methodAmounts: Map<PaymentMethod, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val result: ExchangeResult? = null,
    val errorMessage: String? = null,
    val shortageMessage: String? = null
) {
    val returnedTotal: Long
        get() = returnableLines.sumOf { line ->
            val qty = returnedQuantities[line.productId] ?: 0
            qty.toLong() * line.unitPrice
        }

    val split: ReturnPolicy.Split
        get() = ReturnPolicy.split(returnedTotal, balance?.remainingDebt ?: 0L)

    val newTotal: Long
        get() = newCart.sumOf { it.lineTotal }

    val creditApplied: Long
        get() = minOf(split.refundDue, newTotal)

    val extraPayable: Long
        get() = maxOf(0L, newTotal - creditApplied)

    val cashRefundDue: Long
        get() = if (split.refundDue > newTotal) split.refundDue - newTotal else 0L

    val isSearching: Boolean get() = query.isNotBlank()

    val canSubmit: Boolean
        get() = returnedTotal > 0 && newCart.isNotEmpty() && !isSubmitting
}
