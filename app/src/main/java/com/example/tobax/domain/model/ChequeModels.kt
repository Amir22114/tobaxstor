package com.example.tobax.domain.model

enum class ChequeType { RECEIVED, GIVEN }

enum class InstallmentType { CUSTOMER, STORE }

enum class ChequeStatus(val label: String) {
    PENDING("در جریان"),
    CLEARED("پاس شده"),
    RETURNED("برگشتی"),
    TRANSFERRED("انتقال یافته"),
    CANCELLED("باطل شده")
}

data class Cheque(
    val id: Long = 0,
    val type: ChequeType,
    val amount: Long,
    val chequeNumber: String,
    val bankName: String,
    val branch: String = "",
    val accountNumber: String = "",
    val issueDateMillis: Long,
    val dueDateMillis: Long,
    val personName: String,
    val status: ChequeStatus = ChequeStatus.PENDING,
    val note: String = ""
)

data class InstallmentPlan(
    val id: Long = 0,
    val title: String,
    val totalAmount: Long,
    val numberOfInstallments: Int,
    val startDateMillis: Long,
    val note: String = "",
    val type: InstallmentType = InstallmentType.CUSTOMER,
    val items: List<InstallmentItem> = emptyList()
)

data class InstallmentItem(
    val id: Long = 0,
    val planId: Long = 0,
    val installmentNumber: Int,
    val amount: Long,
    val dueDateMillis: Long,
    val isPaid: Boolean = false,
    val paidDateMillis: Long? = null
)
