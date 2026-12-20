package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.entity.SaleTotalRow
import com.example.tobax.domain.model.DashboardSummary
import com.example.tobax.domain.repository.DashboardRepository
import com.example.tobax.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * فروش امروز، تغییر نسبت به دیروز و نمودار هفته از فروش‌های واقعی محاسبه می‌شوند.
 * طلب و بدهی تا ساخت بخش اشخاص و نسیه صفر است.
 */
@Singleton
class DashboardRepositoryImpl @Inject constructor(
    private val saleDao: SaleDao,
    private val productRepository: ProductRepository
) : DashboardRepository {

    override val summary: Flow<DashboardSummary> = combine(
        // بلوک flow در هر بار جمع‌آوری اجرا می‌شود، پس مرز هفته همیشه تازه است
        flow { emitAll(saleDao.observeSalesSince(startOfDay(daysAgo = 6))) },
        productRepository.lowStockCount
    ) { sales, lowStock -> buildSummary(sales, lowStock) }

    private fun buildSummary(sales: List<SaleTotalRow>, lowStock: Int): DashboardSummary {
        val todayStart = startOfDay(0)
        val yesterdayStart = startOfDay(1)

        val today = sales.filter { it.createdAt >= todayStart }.sumOf { it.totalAmount }
        val yesterday = sales
            .filter { it.createdAt in yesterdayStart until todayStart }
            .sumOf { it.totalAmount }

        val change = if (yesterday > 0) ((today - yesterday) * 100 / yesterday).toInt() else null

        val week = (6 downTo 0).map { daysAgo ->
            val from = startOfDay(daysAgo)
            val to = if (daysAgo == 0) Long.MAX_VALUE else startOfDay(daysAgo - 1)
            sales.filter { it.createdAt in from until to }.sumOf { it.totalAmount }
        }

        return DashboardSummary(
            todaySales = today,
            changePercent = change,
            receivable = 0,
            payable = 0,
            weekSales = week,
            lowStockCount = lowStock
        )
    }

    private fun startOfDay(daysAgo: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}