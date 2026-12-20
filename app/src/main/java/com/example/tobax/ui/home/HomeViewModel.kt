package com.example.tobax.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.data.repository.DailyProfit
import com.example.tobax.data.repository.ProfitRepository
import com.example.tobax.domain.repository.DashboardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    dashboardRepository: DashboardRepository,
    profitRepository: ProfitRepository
) : ViewModel() {

    private val shopName: String = "فروشگاه من"

    val state: StateFlow<HomeUiState> = dashboardRepository.summary
        .map { summary -> HomeUiState(shopName = shopName, summary = summary) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(shopName = shopName)
        )

    val profits: StateFlow<List<DailyProfit>> = profitRepository.dailyProfits
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )
}