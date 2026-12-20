package com.example.tobax.ui.sales.returns

import com.example.tobax.domain.model.ReturnResult
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.domain.model.SaleBalance
import com.example.tobax.domain.rules.ReturnPolicy

data class ReturnUiState(
    val isLoading: Boolean = true,
    val balance: SaleBalance? = null,
    val returnableLines: List<ReturnableLine> = emptyList(),
    /** نقشه از productId به تعداد انتخاب‌شده برای مرجوعی */
    val selectedQuantities: Map<String, Int> = emptyMap(),
    val isSubmitting: Boolean = false,
    val result: ReturnResult? = null,
    val errorMessage: String? = null
) {
    val returnTotal: Long
        get() = returnableLines.sumOf { line ->
            val qty = selectedQuantities[line.productId] ?: 0
            qty.toLong() * line.unitPrice
        }

    val split: ReturnPolicy.Split
        get() = ReturnPolicy.split(returnTotal, balance?.remainingDebt ?: 0L)

    val canSubmit: Boolean
        get() = returnTotal > 0 && !isSubmitting
}
