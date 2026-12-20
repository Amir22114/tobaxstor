package com.example.tobax.ui.customers.detail

import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.CustomerInvoice
import com.example.tobax.domain.model.InstallmentPlan

enum class CustomerSection(val title: String) {
    OVERVIEW("پروفایل و خلاصه"),
    INVOICES("فاکتورها"),
    TRANSACTIONS("تراکنش‌های مشتری"),
    CHEQUES("چک‌ها"),
    INSTALLMENTS("اقساط"),
    SMS("پیامک‌های ارسال‌شده"),
    CALLS("تماس‌های گرفته‌شده")
}

data class CustomerDetailUiState(
    val isLoading: Boolean = true,
    val customer: Customer? = null,
    val invoices: List<CustomerInvoice> = emptyList(),
    val cheques: List<Cheque> = emptyList(),
    val installmentPlans: List<InstallmentPlan> = emptyList(),
    val currentSection: CustomerSection = CustomerSection.OVERVIEW,
    val debt: Long = 0L,
    val userName: String = "",
    val isEditing: Boolean = false,
    val editName: String = "",
    val editPhone: String = "",
    val editError: String? = null,
    val actionMessage: String? = null
) {
    val purchaseCount: Int get() = invoices.size
    val totalPurchases: Long get() = invoices.sumOf { it.totalAmount }
}
