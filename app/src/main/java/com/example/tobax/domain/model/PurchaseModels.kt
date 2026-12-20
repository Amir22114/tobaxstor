package com.example.tobax.domain.model

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.tobax.data.repository.ChequeDraft
import com.example.tobax.ui.suppliers.toFa
import java.util.Calendar
import java.util.Locale

/** تاریخ شمسی به‌صورت ۸ رقم انگلیسی (مثلاً 14050928) نگه داشته و به میلی‌ثانیه تبدیل می‌شود */
object PurchaseDates {

    fun todayDigits(): String {
        val cal = Calendar.getInstance()
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return String.format(Locale.US, "%04d%02d%02d", jy, jm, jd)
    }

    /** null یعنی تاریخ کامل یا معتبر نیست */
    fun toMillis(digits: String): Long? {
        if (digits.length != 8) return null
        val jy = digits.substring(0, 4).toIntOrNull() ?: return null
        val jm = digits.substring(4, 6).toIntOrNull() ?: return null
        val jd = digits.substring(6, 8).toIntOrNull() ?: return null
        if (jy !in 1300..1600 || jm !in 1..12 || jd !in 1..31) return null
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        // اگر رفت‌وبرگشت همان تاریخ را نداد، روز در آن ماه وجود ندارد
        if (gregorianToJalali(gy, gm, gd) != Triple(jy, jm, jd)) return null
        val cal = Calendar.getInstance().apply {
            clear()
            set(gy, gm - 1, gd, 12, 0, 0)
        }
        return cal.timeInMillis
    }

    /** نمایش تاریخ شمسی با رقم فارسی، مثل ۱۴۰۵/۰۹/۲۸ */
    fun format(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd).toFa()
    }

    private fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val y = jy + 1595
        var days = -355668 + 365 * y + (y / 33) * 8 + ((y % 33) + 3) / 4 + jd +
                if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val monthDays = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > monthDays[gm]) {
            gd -= monthDays[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val offsets = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + offsets[gm - 1]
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

/** ۸ رقم را به شکل ۱۴۰۵/۰۹/۲۸ با رقم فارسی نشان می‌دهد */
class DateDigitsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.take(8)
        val shown = buildString {
            raw.forEachIndexed { index, ch ->
                if (index == 4 || index == 6) append('/')
                append(ch)
            }
        }.toFa()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val mapped = when {
                    offset <= 4 -> offset
                    offset <= 6 -> offset + 1
                    else -> offset + 2
                }
                return mapped.coerceAtMost(shown.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val mapped = when {
                    offset <= 4 -> offset
                    offset <= 7 -> offset - 1
                    else -> offset - 2
                }
                return mapped.coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }
}

/** فرم یک چک پیش از ثبت؛ همه‌ی مقادیر رشته‌اند و تاریخ‌ها ۸ رقم شمسی */
data class ChequeInput(
    val key: Long,
    val amount: String = "",
    val number: String = "",
    val bank: String = "",
    val branch: String = "",
    val account: String = "",
    val issueDate: String = PurchaseDates.todayDigits(),
    val dueDate: String = ""
) {
    val amountValue: Long get() = amount.toLongOrNull() ?: 0L

    /** null یعنی چک درست است؛ وگرنه متن خطا */
    fun validate(): String? {
        if (amountValue <= 0) return "مبلغ چک را وارد کنید."
        if (number.isBlank()) return "شماره‌ی چک را وارد کنید."
        val issue = PurchaseDates.toMillis(issueDate) ?: return "تاریخ صدور معتبر نیست."
        val due = PurchaseDates.toMillis(dueDate) ?: return "تاریخ سررسید را کامل و درست وارد کنید."
        if (due < issue) return "سررسید نمی‌تواند قبل از تاریخ صدور باشد."
        return null
    }

    /** فقط بعد از موفق بودن validate() صدا زده شود */
    fun toDraft(): ChequeDraft = ChequeDraft(
        amount = amountValue,
        number = number,
        bank = bank,
        branch = branch,
        account = account,
        issueMillis = PurchaseDates.toMillis(issueDate) ?: 0L,
        dueMillis = PurchaseDates.toMillis(dueDate) ?: 0L
    )
}

/** عنوان فارسی وضعیت چک در دفتر چک‌ها */
fun chequeStatusLabel(status: String?): String = when (status) {
    "PENDING" -> "در انتظار"
    "RETURNED" -> "برگشتی"
    "CANCELLED" -> "باطل‌شده"
    "PASSED", "CLEARED", "PAID", "CASHED" -> "پاس‌شده"
    null -> ""
    else -> status
}