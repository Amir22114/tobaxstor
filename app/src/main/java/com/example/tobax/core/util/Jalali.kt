package com.example.tobax.util

import java.util.Calendar
import java.util.Locale

object Jalali {

    data class Date(val y: Int, val m: Int, val d: Int)

    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    fun monthName(m: Int): String = monthNames.getOrElse(m - 1) { "" }

    private val gDm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    fun fromGregorian(gy: Int, gm: Int, gd: Int): Date {
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + gDm[gm - 1]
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
        return Date(jy, jm, jd)
    }

    fun toGregorian(jy0: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy = jy0 + 1595
        var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4 + jd +
                (if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days -= 1
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days += 1
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val sal = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > sal[gm]) {
            gd -= sal[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun fromMillis(ms: Long): Date {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        return fromGregorian(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun today(): Date = fromMillis(System.currentTimeMillis())

    fun isLeap(y: Int): Boolean {
        val (gy, gm, gd) = toGregorian(y, 12, 30)
        return fromGregorian(gy, gm, gd) == Date(y, 12, 30)
    }

    fun monthLength(y: Int, m: Int): Int = when {
        m <= 6 -> 31
        m <= 11 -> 30
        else -> if (isLeap(y)) 30 else 29
    }

    private fun millis(d: Date, h: Int, mi: Int, s: Int, ms: Int): Long {
        val (gy, gm, gd) = toGregorian(d.y, d.m, d.d)
        val c = Calendar.getInstance()
        c.clear()
        c.set(gy, gm - 1, gd, h, mi, s)
        c.set(Calendar.MILLISECOND, ms)
        return c.timeInMillis
    }

    fun startOf(d: Date): Long = millis(d, 0, 0, 0, 0)
    fun noonOf(d: Date): Long = millis(d, 12, 0, 0, 0)
    fun endOf(d: Date): Long = millis(d, 23, 59, 59, 999)

    fun format(d: Date): String = "%04d/%02d/%02d".format(Locale.US, d.y, d.m, d.d).fa()

    fun parse(text: String): Date? {
        val p = text.en().trim().split('/', '-', '.').map { it.trim() }
        if (p.size != 3) return null
        val y = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].toIntOrNull() ?: return null
        if (y !in 1300..1600 || m !in 1..12) return null
        if (d !in 1..monthLength(y, m)) return null
        return Date(y, m, d)
    }
}

data class DateRange(val from: Long, val to: Long)

enum class RangePreset(val label: String) {
    TODAY("امروز"),
    WEEK("این هفته"),
    MONTH("این ماه"),
    YEAR("امسال"),
    CUSTOM("بازه دلخواه")
}

fun monthRange(y: Int, m: Int): DateRange = DateRange(
    Jalali.startOf(Jalali.Date(y, m, 1)),
    Jalali.endOf(Jalali.Date(y, m, Jalali.monthLength(y, m)))
)

fun presetRange(p: RangePreset): DateRange? {
    val t = Jalali.today()
    return when (p) {
        RangePreset.TODAY -> DateRange(Jalali.startOf(t), Jalali.endOf(t))
        RangePreset.WEEK -> {
            // هفته از شنبه شروع می‌شود
            val c = Calendar.getInstance()
            val offset = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7
            c.add(Calendar.DAY_OF_YEAR, -offset)
            val start = Jalali.fromMillis(c.timeInMillis)
            c.add(Calendar.DAY_OF_YEAR, 6)
            val end = Jalali.fromMillis(c.timeInMillis)
            DateRange(Jalali.startOf(start), Jalali.endOf(end))
        }
        RangePreset.MONTH -> monthRange(t.y, t.m)
        RangePreset.YEAR -> DateRange(
            Jalali.startOf(Jalali.Date(t.y, 1, 1)),
            Jalali.endOf(Jalali.Date(t.y, 12, Jalali.monthLength(t.y, 12)))
        )
        RangePreset.CUSTOM -> null
    }
}