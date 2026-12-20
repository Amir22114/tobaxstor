package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.FinanceDao
import com.example.tobax.data.local.db.dao.SaleProfitRow
import com.example.tobax.data.local.db.entity.FinanceEntryEntity
import com.example.tobax.domain.repository.FinanceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/** سود و زیان یک روز */
data class DailyProfit(
    val dayStartMillis: Long,
    val sales: Long = 0,
    val cost: Long = 0,
    val expense: Long = 0,
    val otherIncome: Long = 0
) {
    val netProfit: Long get() = sales - cost - expense + otherIncome
}

@Singleton
class ProfitRepository @Inject constructor(
    private val financeDao: FinanceDao
) {
    /** از جدید به قدیم؛ اولین مورد همیشه امروز است */
    val dailyProfits: Flow<List<DailyProfit>> = combine(
        financeDao.observeSaleProfits(),
        financeDao.observeAllEntries(),
        ::build
    )

    private fun build(
        sales: List<SaleProfitRow>,
        entries: List<FinanceEntryEntity>
    ): List<DailyProfit> {
        val today = startOfDay(System.currentTimeMillis())
        val days = mutableMapOf(today to DailyProfit(today))

        sales.forEach { row ->
            val key = startOfDay(row.createdAt)
            val day = days[key] ?: DailyProfit(key)
            days[key] = day.copy(sales = day.sales + row.revenue, cost = day.cost + row.cost)
        }

        entries.forEach { entry ->
            val key = startOfDay(entry.dateMillis)
            if (key > today) return@forEach // ثبت‌های تاریخ آینده هنوز حساب نمی‌شوند
            val day = days[key] ?: DailyProfit(key)
            days[key] = when (entry.type) {
                FinanceType.EXPENSE.name -> day.copy(expense = day.expense + entry.amount)
                FinanceType.INCOME.name -> day.copy(otherIncome = day.otherIncome + entry.amount)
                else -> day
            }
        }

        return days.values.sortedByDescending { it.dayStartMillis }
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().run {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }
}
