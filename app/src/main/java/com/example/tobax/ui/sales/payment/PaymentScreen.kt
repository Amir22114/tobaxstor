package com.example.tobax.ui.sales.payment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.ThousandsSeparatorTransformation
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxCard
import com.example.tobax.ui.components.TobaxChoiceChip
import com.example.tobax.ui.components.TobaxTextField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun PaymentScreen(
    onBack: () -> Unit,
    onSaleCreated: (saleId: String) -> Unit,
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PaymentEvent.SaleCreated -> onSaleCreated(event.saleId)
            }
        }
    }

    state.errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissError,
            title = { Text("خطا در ثبت فاکتور", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::onDismissError) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    PaymentContent(
        state = state,
        onBack = onBack,
        onToggleMethod = viewModel::onToggleMethod,
        onAmountChange = viewModel::onAmountChange,
        onConfirm = viewModel::onConfirm
    )
}

@Composable
private fun PaymentContent(
    state: PaymentUiState,
    onBack: () -> Unit,
    onToggleMethod: (PaymentMethod) -> Unit,
    onAmountChange: (PaymentMethod, String) -> Unit,
    onConfirm: () -> Unit
) {
    val c = Tobax.colors
    val thousands = ThousandsSeparatorTransformation()
    val remaining = state.remaining
    val remainingColor = when {
        remaining == 0L -> c.success
        remaining > 0 -> c.warning
        else -> c.error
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
        TobaxTopBar(title = "پرداخت", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TobaxCard {
                Text(
                    text = "مبلغ قابل پرداخت",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = FormatUtils.formatAmount(state.total),
                        style = MaterialTheme.typography.headlineLarge,
                        color = c.primary
                    )
                    Text(
                        text = "تومان",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    TobaxChoiceChip(
                        text = methodChipLabel(method),
                        tone = if (method in state.selected) ChipTone.Success else ChipTone.Neutral,
                        onClick = { onToggleMethod(method) }
                    )
                }
            }
            // نسیه به مشتری نیاز دارد و بعد از ساخت بخش اشخاص فعال می‌شود
            TobaxChoiceChip(text = "نسیه (به‌زودی)", tone = ChipTone.Neutral, onClick = null)

            PaymentMethod.entries.filter { it in state.selected }.forEach { method ->
                TobaxTextField(
                    value = state.amounts[method].orEmpty(),
                    onValueChange = { onAmountChange(method, it) },
                    label = methodFieldLabel(method),
                    placeholder = "0",
                    enabled = !state.isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    visualTransformation = thousands
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "باقی‌مانده",
                    style = MaterialTheme.typography.titleMedium,
                    color = remainingColor
                )
                Text(
                    text = "${FormatUtils.formatAmount(remaining)} تومان",
                    style = MaterialTheme.typography.titleMedium,
                    color = remainingColor
                )
            }

            if (remaining < 0) {
                Text(
                    text = "مبلغ پرداختی بیشتر از جمع کل است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.error
                )
            }
        }

        TobaxButton(
            text = "تأیید و صدور فاکتور",
            onClick = onConfirm,
            enabled = state.canSubmit || state.isSubmitting,
            loading = state.isSubmitting
        )
    }
}

private fun methodChipLabel(method: PaymentMethod) = when (method) {
    PaymentMethod.Cash -> "نقد"
    PaymentMethod.Card -> "کارت‌خوان"
    PaymentMethod.Transfer -> "کارت‌به‌کارت"
}

private fun methodFieldLabel(method: PaymentMethod) = when (method) {
    PaymentMethod.Cash -> "دریافت نقدی"
    PaymentMethod.Card -> "کارت‌خوان"
    PaymentMethod.Transfer -> "کارت‌به‌کارت"
}
