package com.example.tobax.core.util

import java.text.NumberFormat
import java.util.Locale

object FormatUtils {

    /** 8500000 ← "8,500,000" */
    fun formatAmount(value: Long): String =
        NumberFormat.getIntegerInstance(Locale.US).format(value)

    fun toPersianDigits(input: String): String = buildString {
        for (ch in input) {
            append(if (ch in '0'..'9') '۰' + (ch - '0') else ch)
        }
    }

    /** ارقام فارسی و عربی را به انگلیسی تبدیل می‌کند. */
    fun normalizeDigits(input: String): String = PhoneUtils.normalizeDigits(input)

    /** فقط ارقام را نگه می‌دارد (ارقام فارسی هم پذیرفته و تبدیل می‌شوند). */
    fun digitsOnly(input: String, maxLength: Int): String =
        normalizeDigits(input).filter { it.isDigit() }.take(maxLength)
}