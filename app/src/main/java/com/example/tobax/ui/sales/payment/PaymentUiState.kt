package com.example.tobax.ui.sales.payment

import com.example.tobax.domain.model.PaymentMethod

data class PaymentUiState(
    val total: Long = 0L,
    val selected: Set<PaymentMethod> = setOf(PaymentMethod.Cash),
    /** مبلغ هر روش به‌صورت رشته‌ی رقم‌ها (بدون ویرگول) */
    val amounts: Map<PaymentMethod, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
) {
    val paid: Long get() = selected.sumOf { amounts[it]?.toLongOrNull() ?: 0L }
    val remaining: Long get() = total - paid
    val canSubmit: Boolean get() = total > 0 && paid > 0 && remaining == 0L && !isSubmitting
}