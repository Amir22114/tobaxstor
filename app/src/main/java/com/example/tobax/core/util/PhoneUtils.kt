package com.example.tobax.core.util

object PhoneUtils {

    /** ارقام فارسی و عربی را به انگلیسی تبدیل می‌کند. */
    fun normalizeDigits(input: String): String = buildString {
        for (ch in input) {
            append(
                when (ch) {
                    in '۰'..'۹' -> '0' + (ch - '۰')
                    in '٠'..'٩' -> '0' + (ch - '٠')
                    else -> ch
                }
            )
        }
    }

    /** شماره موبایل ایران: ۱۱ رقم و شروع با 09 */
    fun isValidIranMobile(phone: String): Boolean =
        Regex("^09\\d{9}$").matches(phone)
}