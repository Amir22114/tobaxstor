package com.example.tobax.ui.suppliers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.ui.theme.Tobax

internal fun String.toFa(): String = FormatUtils.toPersianDigits(this)
internal fun Int.toFa(): String = toString().toFa()
internal fun Long.toMoney(): String = FormatUtils.formatAmount(this)

internal val GlassGreen = Color(0xFF27AE6E)
internal val GlassAmber = Color(0xFFD98E1F)

/** پس‌زمینه یکدست استاندارد برنامه‌ */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = Tobax.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
        content = content
    )
}

/** سطح شیشه‌ای: رنگ نیمه‌شفاف + براق‌شدگی + لبه‌ی روشن */
@Composable
internal fun glassModifier(shape: Shape, opaque: Boolean = false): Modifier {
    val c = Tobax.colors
    val dark = c.background.luminance() < 0.5f
    val fillAlpha = if (opaque) 0.92f else 0.55f
    val sheen = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.12f else 0.55f),
            Color.White.copy(alpha = if (dark) 0.03f else 0.10f)
        )
    )
    val edge = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.40f else 0.95f),
            Color.White.copy(alpha = if (dark) 0.06f else 0.30f)
        )
    )
    return Modifier
        .clip(shape)
        .background(c.surface.copy(alpha = fillAlpha))
        .background(sheen)
        .border(1.dp, edge, shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    opaque: Boolean = false,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .then(glassModifier(shape, opaque))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Tobax.colors.text
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(48.dp)
            .then(glassModifier(shape))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint)
    }
}

enum class GlassButtonStyle { Primary, Soft, Danger }

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)
    val surface = when (style) {
        GlassButtonStyle.Primary -> Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(c.primary, c.primary.copy(alpha = 0.78f))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))),
                shape
            )
        else -> glassModifier(shape)
    }
    val textColor = when (style) {
        GlassButtonStyle.Primary -> Color.White
        GlassButtonStyle.Soft -> c.primary
        GlassButtonStyle.Danger -> c.error
    }
    Row(
        modifier = modifier
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .then(surface)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(20.dp))
            Box(Modifier.size(8.dp))
        }
        Text(text, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    val c = Tobax.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label, fontSize = 13.sp) },
        placeholder = placeholder?.let { hint -> { Text(hint, fontSize = 13.sp) } },
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedContainerColor = c.surface.copy(alpha = 0.45f),
            unfocusedContainerColor = c.surface.copy(alpha = 0.30f),
            focusedBorderColor = c.primary,
            unfocusedBorderColor = c.outline.copy(alpha = 0.55f),
            focusedLabelColor = c.primary,
            unfocusedLabelColor = c.muted,
            cursorColor = c.primary,
            focusedPlaceholderColor = c.muted,
            unfocusedPlaceholderColor = c.muted
        )
    )
}

/** انتخاب یک گزینه از فهرست؛ options جفت‌های (شناسه، عنوان) هستند */
@Composable
fun GlassPicker(
    label: String,
    valueText: String?,
    hint: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)
    var expanded by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = c.muted, fontSize = 12.sp)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(glassModifier(shape))
                    .clickable { expanded = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    valueText ?: hint,
                    color = if (valueText != null) c.text else c.muted,
                    fontSize = 15.sp,
                    fontWeight = if (valueText != null) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (id, title) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = {
                            onSelect(id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun GlassChip(text: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Text(
        text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun SectionTitle(text: String, icon: ImageVector? = null) {
    val c = Tobax.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
            Box(Modifier.size(8.dp))
        }
        Text(text, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SummaryRow(
    label: String,
    value: String,
    color: Color = Tobax.colors.text,
    bold: Boolean = false
) {
    val c = Tobax.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = c.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            color = color,
            fontSize = if (bold) 15.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/** دیالوگ شیشه‌ای راست‌به‌چپ با محتوای قابل اسکرول */
@Composable
fun GlassDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Tobax.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .heightIn(max = 620.dp)
                        .then(glassModifier(RoundedCornerShape(26.dp), opaque = true))
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        content()
                    }
                }
            }
        }
    }
}
