package com.example.tobax.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tobax.ui.theme.TobaxTheme

/** Finance colors (names kept compatible with the old FC object) */
internal object FC {
    val Bg = Color(0xFF0E1A1D)
    val Bg0 = Bg
    val Bg1 = Color(0xFF142226)
    val CardBg = Color(0x1AFFFFFF)
    val Line = Color(0x33FFFFFF)
    val Ink = Color(0xFFF1F5F9)
    val Text = Ink
    val Muted = Color(0xFF9FB0C8)
    val Teal = Color(0xFF2DD4BF)
    val Mint = Teal
    val Violet = Color(0xFF8B5CF6)
    val Red = Color(0xFFFB7185)
    val Green = Color(0xFF34D399)
}

internal val FShape = RoundedCornerShape(20.dp)

private val Accent = Brush.horizontalGradient(listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8)))

/** Glass surface: translucent gradient + light border */
internal fun Modifier.glass(shape: RoundedCornerShape = FShape): Modifier =
    this
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color(0x2EFFFFFF), Color(0x0DFFFFFF))))
        .border(
            1.dp,
            Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x14FFFFFF))),
            shape
        )

/**
 * Right: menu button (only if onMenu != null). Left: back button (only if onBack != null).
 * action: optional extra buttons placed next to the back button.
 */
@Composable
internal fun FinanceFrame(
    title: String,
    onBack: (() -> Unit)? = null,
    action: @Composable RowScope.() -> Unit = {},
    onMenu: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        TobaxTheme {
            CompositionLocalProvider(LocalContentColor provides FC.Ink) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(FC.Bg)
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onMenu != null) {
                                GlassIconButton(Icons.Default.Menu, "منو", onMenu)
                            } else {
                                Spacer(Modifier.size(44.dp))
                            }
                            Text(
                                title,
                                Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            action()
                            if (onBack != null) {
                                GlassIconButton(Icons.Default.KeyboardArrowLeft, "بازگشت", onBack)
                            } else {
                                Spacer(Modifier.size(44.dp))
                            }
                        }

                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlassIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .glass(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = FC.Ink)
    }
}

@Composable
internal fun Panel(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .then(
                if (color == Color.Unspecified) Modifier.glass()
                else Modifier
                    .clip(FShape)
                    .background(color)
                    .border(1.dp, FC.Line, FShape)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
internal fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(Accent)
                else Modifier
                    .background(FC.CardBg)
                    .border(1.dp, FC.Line, shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) FC.Bg else FC.Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

/** Glass segmented control */
@Composable
internal fun Segmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val outer = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .glass(outer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (sel) Modifier.background(Accent) else Modifier)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (sel) FC.Bg else FC.Muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
internal fun MainButton(
    text: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    outlined: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val base = modifier
        .height(52.dp)
        .clip(shape)
    val styled = when {
        danger -> base
            .background(FC.Red.copy(alpha = 0.15f))
            .border(1.dp, FC.Red.copy(alpha = 0.6f), shape)
        outlined -> base
            .background(FC.CardBg)
            .border(1.dp, FC.Line, shape)
        else -> base.background(Accent)
    }
    Box(styled.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(
            text,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = when {
                danger -> FC.Red
                outlined -> FC.Ink
                else -> FC.Bg
            }
        )
    }
}

@Composable
internal fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    number: Boolean = false,
    singleLine: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (number) KeyboardType.Number else KeyboardType.Text
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = FC.Ink,
            unfocusedTextColor = FC.Ink,
            focusedBorderColor = FC.Teal,
            unfocusedBorderColor = FC.Line,
            focusedLabelColor = FC.Teal,
            unfocusedLabelColor = FC.Muted,
            cursorColor = FC.Teal,
            focusedContainerColor = Color(0x14FFFFFF),
            unfocusedContainerColor = Color(0x0DFFFFFF)
        )
    )
}

/** Dark glass-style dialog */
@Composable
internal fun FDialog(
    title: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    danger: Boolean = false,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF142226),
        shape = RoundedCornerShape(24.dp),
        titleContentColor = FC.Ink,
        textContentColor = FC.Ink,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = content,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmText,
                    color = if (danger) FC.Red else FC.Teal,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = FC.Muted) }
        }
    )
}

/** Round avatar with category initial */
@Composable
internal fun InitialBadge(text: String, color: Color, size: Int = 44) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text.trim().take(1),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}