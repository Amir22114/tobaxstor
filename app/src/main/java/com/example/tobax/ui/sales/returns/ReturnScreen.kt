package com.example.tobax.ui.sales.returns

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxCard
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun ReturnScreen(
    onBack: () -> Unit,
    viewModel: ReturnViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = Tobax.colors

    state.result?.let { res ->
        AlertDialog(
            onDismissRequest = onBack,
            title = { Text("مرجوعی با موفقیت ثبت شد", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (res.cashRefund > 0) {
                        Text(
                            text = "مبلغ ${FormatUtils.formatAmount(res.cashRefund)} تومان را نقداً به مشتری بازگردانید.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.primary
                        )
                    }
                    if (res.debtReduction > 0) {
                        Text(
                            text = "مبلغ ${FormatUtils.formatAmount(res.debtReduction)} تومان از نسیه‌ی فاکتور کسر گردید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onBack) {
                    Text("بستن")
                }
            }
        )
    }

    state.errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissError,
            title = { Text("خطا در ثبت مرجوعی", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::onDismissError) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(title = "مرجوعی فاکتور", onBack = onBack)

        if (state.isLoading) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("در حال بارگذاری...", style = MaterialTheme.typography.bodyMedium, color = c.muted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = state.returnableLines, key = { it.productId }) { line ->
                    ReturnableLineRow(
                        line = line,
                        selectedQty = state.selectedQuantities[line.productId] ?: 0,
                        onQtyChange = { qty -> viewModel.onQuantityChange(line.productId, qty) }
                    )
                }
            }

            // باکس محاسبه لحظه‌ای
            TobaxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("جمع کالاهای مرجوعی:", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                    Text("${FormatUtils.formatAmount(state.returnTotal)} تومان", style = MaterialTheme.typography.titleMedium, color = c.primary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("کسر از نسیه فاکتور:", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Text("${FormatUtils.formatAmount(state.split.debtReduction)} تومان", style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("بازپرداخت نقدی به مشتری:", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Text("${FormatUtils.formatAmount(state.split.refundDue)} تومان", style = MaterialTheme.typography.titleMedium, color = c.success)
                }
            }

            TobaxButton(
                text = "تأیید و ثبت مرجوعی",
                onClick = viewModel::onConfirmReturn,
                enabled = state.canSubmit,
                loading = state.isSubmitting
            )
        }
    }
}

@Composable
private fun ReturnableLineRow(
    line: ReturnableLine,
    selectedQty: Int,
    onQtyChange: (Int) -> Unit
) {
    val c = Tobax.colors
    val subtitle = "خریداری‌شده: ${line.soldQuantity} · قبلاً مرجوعی: ${line.returnedQuantity} · قابل مرجوعی: ${line.returnableQuantity}"

    TobaxListItem(
        title = line.productName,
        subtitle = subtitle,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onQtyChange(selectedQty - 1) },
                    enabled = selectedQty > 0
                ) {
                    Icon(imageVector = Icons.Outlined.Remove, contentDescription = "کاهش", tint = if (selectedQty > 0) c.primary else c.muted)
                }
                Text(
                    text = selectedQty.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = c.text,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { onQtyChange(selectedQty + 1) },
                    enabled = selectedQty < line.returnableQuantity
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "افزایش",
                        tint = if (selectedQty < line.returnableQuantity) c.primary else c.muted
                    )
                }
            }
        }
    )
}
