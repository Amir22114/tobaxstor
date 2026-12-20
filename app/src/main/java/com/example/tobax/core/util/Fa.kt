package com.example.tobax.util

import java.util.Locale

fun String.fa(): String = map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

fun String.en(): String = map {
    when (it) {
        in '۰'..'۹' -> '0' + (it - '۰')
        in '٠'..'٩' -> '0' + (it - '٠')
        else -> it
    }
}.joinToString("")

fun Int.fa(): String = toString().fa()

fun Long.money(): String = "%,d".format(Locale.US, this).fa()