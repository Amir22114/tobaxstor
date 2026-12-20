package com.example.tobax.data.local.db.dao

/**
 * نتیجه کوئری سود فروش.
 * نام فیلدها باید دقیقاً با alias ستون‌های کوئری در FinanceDao یکی باشد:
 * createdAt = زمان ثبت فروش (میلی‌ثانیه)
 * revenue   = مبلغ فروش
 * cost      = بهای تمام‌شده کالاهای فروخته‌شده
 */
data class SaleProfitRow(
    val createdAt: Long,
    val revenue: Long,
    val cost: Long
)