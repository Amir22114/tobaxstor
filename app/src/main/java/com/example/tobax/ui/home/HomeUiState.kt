package com.example.tobax.ui.home

import com.example.tobax.domain.model.DashboardSummary

data class HomeUiState(
    val shopName: String = "",
    val summary: DashboardSummary? = null
)