package com.example.tobax.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TobaxColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val text: Color,
    val muted: Color,
    val outline: Color,
    val primaryContainer: Color,
    val primary: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val isDark: Boolean
)

val LightTobaxColors = TobaxColors(
    background = Color(0xFFEEF4F3),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF3F8F7),
    text = Color(0xFF16262D),
    muted = Color(0xFF5E7377),
    outline = Color(0xFFDCE7E6),
    primaryContainer = Color(0xFFDDF5F0),
    primary = Color(0xFF0F9D8F),
    primaryButton = Color(0xFF85CED1),
    onPrimaryButton = Color(0xFF0A3035),
    success = Color(0xFF168653),
    successContainer = Color(0xFFDDF3E7),
    warning = Color(0xFFB8680A),
    warningContainer = Color(0xFFFDEFD9),
    error = Color(0xFFD74747),
    errorContainer = Color(0xFFFBE3E3),
    info = Color(0xFF2878C8),
    infoContainer = Color(0xFFE0EEFA),
    isDark = false
)

val DarkTobaxColors = TobaxColors(
    background = Color(0xFF0E1A1F),
    surface = Color(0xFF16262D),
    surfaceVariant = Color(0xFF1E333B),
    text = Color(0xFFE8F1F0),
    muted = Color(0xFF97ACAC),
    outline = Color(0xFF2A424B),
    primaryContainer = Color(0xFF0F3A36),
    primary = Color(0xFF2CC4B3),
    primaryButton = Color(0xFF85CED1),
    onPrimaryButton = Color(0xFF0A3035),
    success = Color(0xFF3DBE80),
    successContainer = Color(0xFF12382A),
    warning = Color(0xFFF0A23C),
    warningContainer = Color(0xFF3F2E12),
    error = Color(0xFFF26B6B),
    errorContainer = Color(0xFF411C1C),
    info = Color(0xFF5AA6EE),
    infoContainer = Color(0xFF15304A),
    isDark = true
)

// گرادیان صفحه اسپلش
val HeroStart = Color(0xFF126B65)
val HeroEnd = Color(0xFF0A3035)
val HeroSubtitle = Color(0xFFDDF5F0)

val LocalTobaxColors = staticCompositionLocalOf { LightTobaxColors }