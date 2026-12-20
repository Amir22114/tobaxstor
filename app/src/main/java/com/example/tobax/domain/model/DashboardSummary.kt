package com.example.tobax.domain.model

data class DashboardSummary(
    val todaySales: Long,
    /** درصد تغییر نسبت به دیروز؛ null یعنی داده‌ی دیروز نیست. */
    val changePercent: Int?,
    val receivable: Long,
    val payable: Long,
    /** فروش ۷ روز اخیر، از قدیمی‌ترین تا امروز */
    val weekSales: List<Long>,
    val lowStockCount: Int
)