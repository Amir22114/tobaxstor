package com.example.tobax.core.util

import java.util.Calendar
import java.util.Locale

object DateUtils {

    /** تاریخ شمسی به شکل 1405/03/10 (بر اساس منطقه زمانی دستگاه) */
    fun formatJalali(millis: Long): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = millis }
        val (year, month, day) = gregorianToJalali(
            gy = calendar.get(Calendar.YEAR),
            gm = calendar.get(Calendar.MONTH) + 1,
            gd = calendar.get(Calendar.DAY_OF_MONTH)
        )
        return String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
    }

    /** ساعت به شکل 14:30 */
    fun formatTime(millis: Long): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%02d:%02d",
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE)
        )
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val cumulativeDays = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy

        var days = 355666 + 365 * gy +
                (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 +
                gd + cumulativeDays[gm - 1]

        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }

        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }
        return Triple(jy, jm, jd)
    }
}