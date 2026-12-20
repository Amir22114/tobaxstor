package com.example.tobax.ui.account

import com.example.tobax.domain.model.SubUser
import com.example.tobax.domain.model.SubscriptionStatus

data class SubscriptionUi(
    val planName: String,
    val status: SubscriptionStatus,
    val remainingDays: Int,
    val progress: Float,
    val endDateText: String
)

data class AccountUiState(
    val hasData: Boolean = false,
    val userName: String = "",
    val phone: String = "",
    val subscription: SubscriptionUi? = null,
    val subUsers: List<SubUser> = emptyList(),
    val isStale: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)