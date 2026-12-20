package com.example.tobax.ui.sales.invoice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.DateUtils
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.TobaxChoiceChip
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.components.TobaxSearchField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun InvoicesScreen(
    onBack: () -> Unit,
    onOpenInvoice: (saleId: String) -> Unit,
    onOpenProforma: (proformaId: String) -> Unit,
    viewModel: InvoicesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val proformaState by viewModel.proformas.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()

    InvoicesContent(
        state = state,
        proformaState = proformaState,
        tab = tab,
        onTabChange = viewModel::onTabChange,
        onQueryChange = viewModel::onQueryChange,
        onBack = onBack,
        onOpenInvoice = onOpenInvoice,
        onOpenProforma = onOpenProforma
    )
}

@Composable
private fun InvoicesContent(
    state: InvoicesUiState,
    proformaState: ProformasUiState,
    tab: InvoicesTab,
    onTabChange: (InvoicesTab) -> Unit,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenInvoice: (String) -> Unit,
    onOpenProforma: (String) -> Unit
) {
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
                title = "فاکتورها",
                onBack = onBack
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TobaxChoiceChip(
                    text = "فاکتورها",
                    tone = if (tab == InvoicesTab.Invoices) ChipTone.Success else ChipTone.Neutral,
                    onClick = { onTabChange(InvoicesTab.Invoices) }
                )
                TobaxChoiceChip(
                    text = "پیش‌فاکتورها",
                    tone = if (tab == InvoicesTab.Proformas) ChipTone.Success else ChipTone.Neutral,
                    onClick = { onTabChange(InvoicesTab.Proformas) }
                )
            }

            TobaxSearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = if (tab == InvoicesTab.Invoices) {
                    "جستجوی شماره فاکتور یا نام مشتری"
                } else {
                    "جستجوی شماره پیش‌فاکتور یا نام مشتری"
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (tab == InvoicesTab.Invoices) {
                    InvoicesList(state = state, onOpenInvoice = onOpenInvoice)
                } else {
                    ProformasList(state = proformaState, onOpenProforma = onOpenProforma)
                }
            }
        }
    }
}

@Composable
private fun InvoicesList(
    state: InvoicesUiState,
    onOpenInvoice: (String) -> Unit
) {
    val c = Tobax.colors

    when {
        state.isLoading -> Unit
        state.invoices.isEmpty() -> {
            Text(
                text = if (state.query.isBlank()) {
                    "هنوز فاکتوری ثبت نشده است."
                } else {
                    "فاکتوری با این مشخصات پیدا نشد."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = state.invoices, key = { it.id }) { invoice ->
                    InvoiceRow(
                        invoice = invoice,
                        onClick = { onOpenInvoice(invoice.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProformasList(
    state: ProformasUiState,
    onOpenProforma: (String) -> Unit
) {
    val c = Tobax.colors

    when {
        state.isLoading -> Unit
        state.proformas.isEmpty() -> {
            Text(
                text = if (state.query.isBlank()) {
                    "هنوز پیش‌فاکتوری ثبت نشده است.\nدر بخش فروش، بعد از انتخاب کالا گزینه‌ی «پیش‌فاکتور» را بزنید."
                } else {
                    "پیش‌فاکتوری با این مشخصات پیدا نشد."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = state.proformas, key = { it.id }) { proforma ->
                    ProformaRow(
                        proforma = proforma,
                        onClick = { onOpenProforma(proforma.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InvoiceRow(
    invoice: InvoiceSummaryUi,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val title = "فاکتور ${FormatUtils.toPersianDigits(invoice.invoiceNumber.toString())}"
    val dateStr = "${DateUtils.formatJalali(invoice.createdAt)} (${DateUtils.formatTime(invoice.createdAt)})"
    val subtitle = "${invoice.customerName} · $dateStr"

    TobaxListItem(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${FormatUtils.formatAmount(invoice.totalAmount)} تومان",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (invoice.isCancelled) c.muted else c.text
                    )
                    when {
                        invoice.isCancelled -> {
                            Badge(text = "ابطال‌شده", color = c.error)
                        }
                        invoice.hasReturns -> {
                            Badge(text = "مرجوعی‌دار", color = c.warning)
                        }
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.muted
                )
            }
        }
    )
}

@Composable
private fun ProformaRow(
    proforma: ProformaSummaryUi,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val title = "پیش‌فاکتور ${FormatUtils.toPersianDigits(proforma.number.toString())}"
    val dateStr = "${DateUtils.formatJalali(proforma.createdAt)} (${DateUtils.formatTime(proforma.createdAt)})"
    val subtitle = "${proforma.customerName} · $dateStr"

    TobaxListItem(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${FormatUtils.formatAmount(proforma.totalAmount)} تومان",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (proforma.isConverted) c.muted else c.text
                    )
                    if (proforma.isConverted) {
                        Badge(text = "تبدیل‌شده", color = c.primary)
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.muted
                )
            }
        }
    )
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