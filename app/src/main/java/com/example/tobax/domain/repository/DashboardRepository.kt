package com.example.tobax.domain.repository

import com.example.tobax.domain.model.DashboardSummary
import kotlinx.coroutines.flow.Flow

interface DashboardRepository {
    val summary: Flow<DashboardSummary>
}