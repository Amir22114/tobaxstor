package com.example.tobax.ui.sales.exchange

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.ThousandsSeparatorTransformation
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxCard
import com.example.tobax.ui.components.TobaxChoiceChip
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.components.TobaxSearchField
import com.example.tobax.ui.components.TobaxTextField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun ExchangeScreen(
    onBack: () -> Unit,
    onSuccess: (newSaleId: String) -> Unit,
    viewModel: ExchangeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = Tobax.colors
    val thousands = ThousandsSeparatorTransformation()

    state.result?.let { res ->
        AlertDialog(
            onDismissRequest = { onSuccess(res.newSaleId) },
            title = { Text("تعویض با موفقیت ثبت شد", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "شماره فاکتور جدید: ${res.newInvoiceNumber}",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.primary
                    )
                    if (res.returnResult.cashRefund > 0) {
                        Text(
                            text = "مبلغ ${FormatUtils.formatAmount(res.returnResult.cashRefund)} تومان نقداً به مشتری بازگردانید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.success
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onSuccess(res.newSaleId) }) {
                    Text("مشاهده فاکتور جدید")
                }
            }
        )
    }

    state.errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissError,
            title = { Text("خطا در ثبت تعویض", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::onDismissError) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    state.shortageMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissShortage,
            title = { Text("کمبود موجودی", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::onDismissShortage) {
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
            .imePadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(title = "تعویض کالا", onBack = onBack)

        if (state.isLoading) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("در حال بارگذاری...", style = MaterialTheme.typography.bodyMedium, color = c.muted)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // بخش ۱: انتخاب کالاهای مرجوعی
                Text("۱. کالاهای مرجوعی", style = MaterialTheme.typography.titleMedium, color = c.text)
                state.returnableLines.forEach { line ->
                    ExchangeReturnLineRow(
                        line = line,
                        qty = state.returnedQuantities[line.productId] ?: 0,
                        onQtyChange = { q -> viewModel.onReturnedQtyChange(line.productId, q) }
                    )
                }

                HorizontalDivider(color = c.outline)

                // بخش ۲: انتخاب کالاهای جدید
                Text("۲. کالاهای جدید تعویض", style = MaterialTheme.typography.titleMedium, color = c.text)
                TobaxSearchField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "جستجوی کالا برای افزودن"
                )

                if (state.isSearching) {
                    state.searchResults.forEach { product ->
                        TobaxListItem(
                            title = product.name,
                            subtitle = "موجودی: ${product.stockQuantity} ${product.unit}",
                            onClick = { viewModel.onAddNewProduct(product) },
                            trailing = {
                                Text(
                                    text = FormatUtils.formatAmount(product.salePrice),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.primary
                                )
                            }
                        )
                    }
                } else if (state.quickProducts.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items = state.quickProducts, key = { it.id }) { product ->
                            TobaxChoiceChip(
                                text = product.name,
                                tone = ChipTone.Info,
                                onClick = { viewModel.onAddNewProduct(product) }
                            )
                        }
                    }
                }

                if (state.newCart.isNotEmpty()) {
                    Text("سبد جدید:", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                    state.newCart.forEach { item ->
                        ExchangeNewCartRow(
                            item = item,
                            onIncrease = { viewModel.onIncreaseNewProduct(item) },
                            onDecrease = { viewModel.onDecreaseNewProduct(item) }
                        )
                    }
                }

                HorizontalDivider(color = c.outline)

                // بخش ۳: خلاصه حساب تعویض
                TobaxCard {
                    SummaryRow("ارزش مرجوعی:", "${FormatUtils.formatAmount(state.returnedTotal)} تومان")
                    if (state.split.debtReduction > 0) {
                        SummaryRow("کسر از نسیه فاکتور قبلی:", "${FormatUtils.formatAmount(state.split.debtReduction)} تومان")
                    }
                    SummaryRow("اعتبار برای فاکتور جدید:", "${FormatUtils.formatAmount(state.creditApplied)} تومان", color = c.success)
                    SummaryRow("جمع کل کالاهای جدید:", "${FormatUtils.formatAmount(state.newTotal)} تومان")

                    if (state.cashRefundDue > 0) {
                        SummaryRow("مبلغ قابل بازپرداخت نقدی:", "${FormatUtils.formatAmount(state.cashRefundDue)} تومان", color = c.success)
                    }
                    if (state.extraPayable > 0) {
                        SummaryRow("مبلغ مابه‌التفاوت قابل پرداخت:", "${FormatUtils.formatAmount(state.extraPayable)} تومان", color = c.error, bold = true)
                    }
                }

                // اگر مابه‌التفاوت پرداخت لازم باشد
                if (state.extraPayable > 0) {
                    Text("روش پرداخت مابه‌التفاوت:", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            TobaxChoiceChip(
                                text = methodLabel(method),
                                tone = if (method in state.selectedMethods) ChipTone.Success else ChipTone.Neutral,
                                onClick = { viewModel.onTogglePaymentMethod(method) }
                            )
                        }
                    }

                    PaymentMethod.entries.filter { it in state.selectedMethods }.forEach { method ->
                        TobaxTextField(
                            value = state.methodAmounts[method].orEmpty(),
                            onValueChange = { viewModel.onMethodAmountChange(method, it) },
                            label = methodLabel(method),
                            placeholder = "0",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = thousands
                        )
                    }
                }
            }

            TobaxButton(
                text = "تأیید و ثبت تعویض",
                onClick = viewModel::onConfirmExchange,
                enabled = state.canSubmit,
                loading = state.isSubmitting
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = Tobax.colors.text,
    bold: Boolean = false
) {
    val style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = style, color = Tobax.colors.muted)
        Text(value, style = style, color = color)
    }
}

@Composable
private fun ExchangeReturnLineRow(
    line: ReturnableLine,
    qty: Int,
    onQtyChange: (Int) -> Unit
) {
    val c = Tobax.colors
    TobaxListItem(
        title = line.productName,
        subtitle = "قابل مرجوعی: ${line.returnableQuantity}",
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onQtyChange(qty - 1) }, enabled = qty > 0) {
                    Icon(Icons.Outlined.Remove, contentDescription = "کاهش", tint = if (qty > 0) c.primary else c.muted)
                }
                Text(qty.toString(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
                IconButton(onClick = { onQtyChange(qty + 1) }, enabled = qty < line.returnableQuantity) {
                    Icon(Icons.Outlined.Add, contentDescription = "افزایش", tint = if (qty < line.returnableQuantity) c.primary else c.muted)
                }
            }
        }
    )
}

@Composable
private fun ExchangeNewCartRow(
    item: CartItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit
) {
    val c = Tobax.colors
    TobaxListItem(
        title = item.product.name,
        subtitle = "${FormatUtils.formatAmount(item.product.salePrice)} تومان",
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrease) {
                    Icon(Icons.Outlined.Remove, contentDescription = "کاهش", tint = c.primary)
                }
                Text(item.quantity.toString(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
                IconButton(onClick = onIncrease) {
                    Icon(Icons.Outlined.Add, contentDescription = "افزایش", tint = c.primary)
                }
            }
        }
    )
}

private fun methodLabel(method: PaymentMethod) = when (method) {
    PaymentMethod.Cash -> "نقدی"
    PaymentMethod.Card -> "کارت‌خوان"
    PaymentMethod.Transfer -> "کارت‌به‌کارت"
}
