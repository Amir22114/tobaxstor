package com.example.tobax.ui.sales.invoice

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.ui.theme.Tobax
import java.util.Date

private val PdfColor = Color(0xFFE5484D)
private val ExcelColor = Color(0xFF2E9E5B)
private val WhatsAppColor = Color(0xFF25D366)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProformaScreen(
    onBack: () -> Unit,
    onOpenInvoice: (saleId: String) -> Unit,
    onDeleted: () -> Unit,
    viewModel: ProformaViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val working by viewModel.working.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val exporting by viewModel.exporting.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val c = Tobax.colors

    var showConvertSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProformaEvent.Converted -> onOpenInvoice(event.saleId)
                ProformaEvent.Deleted -> onDeleted()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.exportEvents.collect { event ->
            InvoiceShare.launch(context, event)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.background)
                .statusBarsPadding()
        ) {
            ProformaTopBar(
                title = if (state.number > 0) {
                    "پیش‌فاکتور ${FormatUtils.toPersianDigits(state.number.toString())}"
                } else {
                    "پیش‌فاکتور"
                },
                onBack = onBack
            )

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary)
                }

                state.notFound -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("این پیش‌فاکتور پیدا نشد.", color = c.muted)
                }

                else -> Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProformaHeaderCard(state)
                    ProformaItemsCard(state)
                    ProformaTotalCard(state)

                    // منوی خروجی و اشتراک‌گذاری پیش‌فاکتور
                    ProformaSection(title = "خروجی و اشتراک‌گذاری") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExportTile(
                                badge = "PDF",
                                title = "فایل PDF",
                                subtitle = "آماده‌ی چاپ",
                                accent = PdfColor,
                                loading = exporting == ExportKind.PDF,
                                enabled = exporting == null,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.export(ExportKind.PDF) }
                            )
                            ExportTile(
                                badge = "XLS",
                                title = "فایل اکسل",
                                subtitle = "قابل ویرایش",
                                accent = ExcelColor,
                                loading = exporting == ExportKind.EXCEL,
                                enabled = exporting == null,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.export(ExportKind.EXCEL) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExportTile(
                                badge = "WA",
                                title = "واتساپ",
                                subtitle = "ارسال به مشتری",
                                accent = WhatsAppColor,
                                loading = exporting == ExportKind.WHATSAPP,
                                enabled = exporting == null,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.export(ExportKind.WHATSAPP) }
                            )
                            ExportTile(
                                badge = "↗",
                                title = "اشتراک‌گذاری",
                                subtitle = "سایر برنامه‌ها",
                                accent = c.primary,
                                loading = exporting == ExportKind.SHARE,
                                enabled = exporting == null,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.export(ExportKind.SHARE) }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    if (state.isConverted) {
                        Text(
                            text = "این پیش‌فاکتور به فاکتور تبدیل شده و فروش آن ثبت شده است.",
                            color = c.muted,
                            fontSize = 12.sp
                        )
                        state.convertedSaleId?.let { saleId ->
                            ProformaPrimaryButton(
                                text = "مشاهده فاکتور",
                                loading = false,
                                onClick = { onOpenInvoice(saleId) }
                            )
                        }
                    } else {
                        ProformaPrimaryButton(
                            text = "تبدیل به فاکتور",
                            loading = working,
                            onClick = { showConvertSheet = true }
                        )
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !working,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("حذف پیش‌فاکتور", color = c.error, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        }

        if (showConvertSheet) {
            ModalBottomSheet(
                onDismissRequest = { showConvertSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = c.surface
            ) {
                ConvertSheetContent(
                    total = state.total,
                    onConfirm = { method, paid ->
                        showConvertSheet = false
                        viewModel.convert(method, paid)
                    }
                )
            }
        }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = c.surface,
                title = { Text("حذف پیش‌فاکتور", color = c.text) },
                text = {
                    Text(
                        text = "این پیش‌فاکتور برای همیشه حذف می‌شود. این کار قابل بازگشت نیست.",
                        color = c.muted
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirm = false
                            viewModel.delete()
                        }
                    ) {
                        Text("حذف", color = c.error, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("انصراف", color = c.muted)
                    }
                }
            )
        }

        notice?.let { message ->
            AlertDialog(
                onDismissRequest = viewModel::dismissNotice,
                containerColor = c.surface,
                text = { Text(message, color = c.text) },
                confirmButton = {
                    TextButton(onClick = viewModel::dismissNotice) {
                        Text("باشه", color = c.primary)
                    }
                }
            )
        }
    }
}

/** هدر صفحه: دکمه‌ی بازگشت در سمت راست (RTL) به‌همراه عنوان و زیرعنوان */
@Composable
private fun ProformaTopBar(
    title: String,
    onBack: () -> Unit
) {
    val c = Tobax.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(1.dp, c.outline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = c.text,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = c.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "جزئیات، خروجی و تبدیل به فاکتور",
                    color = c.muted,
                    fontSize = 11.sp
                )
            }
        }
        HorizontalDivider(color = c.outline.copy(alpha = 0.6f))
    }
}

/** کاشی منوی خروجی: نشان‌واره‌ی رنگی، عنوان و توضیح؛ هنگام ساخت خروجی اسپینر نشان می‌دهد */
@Composable
private fun ExportTile(
    badge: String,
    title: String,
    subtitle: String,
    accent: Color,
    loading: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .alpha(if (enabled || loading) 1f else 0.5f)
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = accent,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = badge,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = c.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = if (loading) "در حال ساخت..." else subtitle,
                color = c.muted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

/** انتخاب روش و مبلغ دریافتی هنگام تبدیل به فاکتور؛ مبلغ کمتر از جمع، باقی‌مانده را نسیه می‌کند */
@Composable
private fun ConvertSheetContent(
    total: Long,
    onConfirm: (PaymentMethod, Long) -> Unit
) {
    val c = Tobax.colors
    var method by remember { mutableStateOf(PaymentMethod.Cash) }
    var amountText by remember { mutableStateOf(if (total > 0) total.toString() else "") }

    val paid = (amountText.toLongOrNull() ?: 0L).coerceIn(0L, total)
    val remaining = (total - paid).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "تبدیل به فاکتور",
            color = c.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "فروش با همان قیمت‌های پیش‌فاکتور ثبت می‌شود و موجودی کالاها از انبار کم می‌شود. " +
                    "اگر موجودی کافی نباشد، فاکتور ثبت نمی‌شود.",
            color = c.muted,
            fontSize = 12.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("جمع فاکتور", color = c.text, fontSize = 14.sp)
            Text(
                text = "${FormatUtils.formatAmount(total)} تومان",
                color = c.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MethodChoice("نقد", method == PaymentMethod.Cash, Modifier.weight(1f)) {
                method = PaymentMethod.Cash
            }
            MethodChoice("کارت", method == PaymentMethod.Card, Modifier.weight(1f)) {
                method = PaymentMethod.Card
            }
            MethodChoice("انتقال", method == PaymentMethod.Transfer, Modifier.weight(1f)) {
                method = PaymentMethod.Transfer
            }
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = FormatUtils.digitsOnly(it, 12).trimStart('0') },
            label = { Text("مبلغ دریافتی (تومان)", color = c.muted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = c.text,
                unfocusedTextColor = c.text,
                focusedBorderColor = c.primary,
                unfocusedBorderColor = c.outline,
                cursorColor = c.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (remaining > 0) {
            Text(
                text = "مانده‌ی نسیه: ${FormatUtils.formatAmount(remaining)} تومان",
                color = c.error,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        ProformaPrimaryButton(
            text = "تبدیل و ثبت فروش",
            loading = false,
            onClick = { onConfirm(method, paid) }
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun MethodChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.primary.copy(alpha = 0.16f) else c.background)
            .border(1.dp, if (selected) c.primary else c.outline, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) c.primary else c.muted,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ProformaPrimaryButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit
) {
    val c = Tobax.colors

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.primary)
            .clickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = c.background,
                strokeWidth = 2.dp
            )
        } else {
            Text(text, color = c.background, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProformaHeaderCard(state: ProformaDetailState) {
    val c = Tobax.colors
    val date = remember(state.createdAt) {
        SimpleDateFormat("d MMMM yyyy، HH:mm", ULocale("fa_IR@calendar=persian"))
            .format(Date(state.createdAt))
    }

    ProformaSection(title = null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(state.customer, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (state.isConverted) {
                ProformaBadge("تبدیل‌شده", c.primary)
            } else {
                ProformaBadge("پیش‌فاکتور", c.warning)
            }
        }
        Text(date, color = c.muted, fontSize = 12.sp)
    }
}

@Composable
private fun ProformaItemsCard(state: ProformaDetailState) {
    val c = Tobax.colors

    ProformaSection(title = "کالاها") {
        state.items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = c.outline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(item.name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${FormatUtils.toPersianDigits(item.quantity.toString())} × " +
                                "${FormatUtils.formatAmount(item.unitPrice)} تومان",
                        color = c.muted,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "${FormatUtils.formatAmount(item.lineTotal)} تومان",
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProformaTotalCard(state: ProformaDetailState) {
    val c = Tobax.colors

    ProformaSection(title = null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("جمع کل", color = c.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "${FormatUtils.formatAmount(state.total)} تومان",
                color = c.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (!state.isConverted) {
            Text(
                text = "پیش‌فاکتور روی موجودی انبار و آمار فروش اثری ندارد. بعد از تبدیل به فاکتور، فروش ثبت و موجودی کم می‌شود.",
                color = c.muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ProformaSection(
    title: String?,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title != null) {
            Text(title, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
private fun ProformaBadge(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}