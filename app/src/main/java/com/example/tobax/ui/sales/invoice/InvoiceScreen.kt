package com.example.tobax.ui.sales.invoice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.DateUtils
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxCard
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun InvoiceScreen(
    onBack: () -> Unit,
    onNewSale: () -> Unit,
    onReturn: (saleId: String) -> Unit,
    onExchange: (saleId: String) -> Unit,
    viewModel: InvoiceDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val exporting by viewModel.exporting.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCancelConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.exportEvents.collect { event ->
            InvoiceShare.launch(context, event)
        }
    }

    notice?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissNotice,
            title = { Text("توجه") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissNotice) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("ابطال فاکتور") },
            text = { Text("آیا از ابطال این فاکتور اطمینان دارید؟ موجودی کالاها به انبار برمی‌گردد.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        viewModel.cancelInvoice()
                    }
                ) {
                    Text("بله، ابطال شود", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    val c = Tobax.colors

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.background)
                .statusBarsPadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TobaxTopBar(
                title = if (state.number > 0) {
                    "فاکتور ${FormatUtils.toPersianDigits(state.number.toString())}"
                } else {
                    "جزئیات فاکتور"
                },
                onBack = onBack
            )

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = c.primary)
                    }
                }
                state.notFound -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "فاکتور مورد نظر یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.muted
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // اطلاعات کلی فاکتور
                        TobaxCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.customer,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.text
                                    )
                                    val dateStr = DateUtils.formatJalali(state.createdAt)
                                    val timeStr = DateUtils.formatTime(state.createdAt)
                                    Text(
                                        text = "$dateStr - $timeStr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.muted
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (state.isCancelled) {
                                        Badge(text = "ابطال‌شده", color = c.error)
                                    }
                                    if (state.fullyReturned) {
                                        Badge(text = "کاملاً مرجوع‌شده", color = c.warning)
                                    } else if (state.hasReturns) {
                                        Badge(text = "مرجوعی‌دار", color = c.warning)
                                    }
                                }
                            }
                        }

                        // کالاها
                        TobaxCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "کالاهای فاکتور",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.text
                                )
                                HorizontalDivider(color = c.outline)

                                state.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                    color = c.text
                                                )
                                                if (item.returnedQuantity > 0) {
                                                    Badge(
                                                        text = "مرجوعی: ${FormatUtils.toPersianDigits(item.returnedQuantity.toString())}",
                                                        color = c.warning
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${FormatUtils.toPersianDigits(item.quantity.toString())} عدد × ${FormatUtils.formatAmount(item.unitPrice)} تومان",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.muted
                                            )
                                        }
                                        Text(
                                            text = "${FormatUtils.formatAmount(item.lineTotal)} تومان",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.text
                                        )
                                    }
                                }
                            }
                        }

                        // خلاصه حسابداری
                        TobaxCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "خلاصه حساب",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.text
                                )
                                HorizontalDivider(color = c.outline)

                                SummaryRow("مبلغ کل فاکتور", "${FormatUtils.formatAmount(state.accounting.total)} تومان")
                                SummaryRow("پرداختی مشتری", "${FormatUtils.formatAmount(state.accounting.paid)} تومان")

                                if (state.accounting.returnedAmount > 0) {
                                    SummaryRow("ارزش مرجوعی", "${FormatUtils.formatAmount(state.accounting.returnedAmount)} تومان", color = c.warning)
                                }
                                SummaryRow("فروش خالص", "${FormatUtils.formatAmount(state.accounting.netSale)} تومان", isBold = true)

                                if (state.accounting.remainingDebt > 0) {
                                    SummaryRow("مانده بدهی", "${FormatUtils.formatAmount(state.accounting.remainingDebt)} تومان", color = c.error, isBold = true)
                                }
                            }
                        }

                        // دکمه‌های خروجی و اشتراک‌گذاری
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TobaxButton(
                                    text = if (exporting == ExportKind.PDF) "در حال ساخت PDF..." else "خروجی PDF",
                                    onClick = { viewModel.export(ExportKind.PDF) },
                                    enabled = exporting == null,
                                    modifier = Modifier.weight(1f)
                                )
                                TobaxButton(
                                    text = if (exporting == ExportKind.EXCEL) "در حال ساخت اکسل..." else "خروجی اکسل",
                                    onClick = { viewModel.export(ExportKind.EXCEL) },
                                    enabled = exporting == null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TobaxButton(
                                    text = "اشتراک واتساپ",
                                    onClick = { viewModel.export(ExportKind.WHATSAPP) },
                                    enabled = exporting == null,
                                    modifier = Modifier.weight(1f)
                                )
                                TobaxButton(
                                    text = "اشتراک‌گذاری",
                                    onClick = { viewModel.export(ExportKind.SHARE) },
                                    enabled = exporting == null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // عملیات فاکتور (مرجوعی، تعویض، ابطال)
                        if (!state.isCancelled && !state.fullyReturned) {
                            HorizontalDivider(color = c.outline)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TobaxButton(
                                    text = "ثبت مرجوعی",
                                    onClick = { onReturn(state.saleId) },
                                    modifier = Modifier.weight(1f)
                                )
                                TobaxButton(
                                    text = "تعویض کالا",
                                    onClick = { onExchange(state.saleId) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (!state.hasReturns) {
                                TobaxButton(
                                    text = "ابطال کامل فاکتور",
                                    onClick = { showCancelConfirm = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    color: Color = Tobax.colors.text,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            ),
            color = Tobax.colors.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            ),
            color = color
        )
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
