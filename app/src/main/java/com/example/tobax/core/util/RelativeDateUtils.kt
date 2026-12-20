package com.example.tobax.core.util

import java.util.Calendar
import kotlin.math.roundToLong

object RelativeDateUtils {

    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    /** «امروز»، «دیروز» یا «۱۰ روز پیش» */
    fun dayLabel(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val days = ((startOfDay(nowMillis) - startOfDay(millis)).toDouble() / DAY_MILLIS).roundToLong()
        return when {
            days <= 0L -> "امروز"
            days == 1L -> "دیروز"
            else -> "${FormatUtils.toPersianDigits(days.toString())} روز پیش"
        }
    }

    private fun startOfDay(millis: Long): Long {
        val calendar = Calendar.getInstance().apply { timeInMillis = millis }
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}