package com.example.tobax.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

object Tobax {
    val colors: TobaxColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTobaxColors.current
}

private fun TobaxColors.toMaterialScheme(): ColorScheme =
    if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimaryButton,
            primaryContainer = primaryContainer,
            onPrimaryContainer = text,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = muted,
            outline = outline,
            error = error,
            errorContainer = errorContainer
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimaryButton,
            primaryContainer = primaryContainer,
            onPrimaryContainer = text,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = muted,
            outline = outline,
            error = error,
            errorContainer = errorContainer
        )
    }

@Composable
fun TobaxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkTobaxColors else LightTobaxColors

    CompositionLocalProvider(
        LocalTobaxColors provides colors,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialScheme(),
            typography = TobaxTypography,
            content = content
        )
    }
}