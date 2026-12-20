package com.example.tobax.ui.sales.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.RelativeDateUtils
import com.example.tobax.domain.model.CustomerSummary
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxButtonStyle
import com.example.tobax.ui.components.TobaxChip
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.components.TobaxSearchField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun CustomerPickerScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onAddCustomer: () -> Unit,
    viewModel: CustomerPickerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(title = "انتخاب مشتری", onBack = onBack)

        TobaxSearchField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = "جستجوی نام یا شماره موبایل"
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // مشتری عمومی همیشه اولین گزینه است
            item(key = "general") {
                TobaxListItem(
                    title = "مشتری عمومی",
                    subtitle = "بدون ثبت نام مشتری",
                    onClick = {
                        viewModel.onGeneralCustomerSelected()
                        onDone()
                    },
                    trailing = {
                        if (state.selectedCustomerId == null) {
                            TobaxChip(text = "انتخاب‌شده", tone = ChipTone.Success)
                        }
                    }
                )
            }
            items(items = state.customers, key = { it.customer.id }) { summary ->
                TobaxListItem(
                    title = summary.customer.name,
                    subtitle = subtitleOf(summary),
                    onClick = {
                        viewModel.onCustomerSelected(summary.customer)
                        onDone()
                    },
                    trailing = {
                        if (summary.customer.id == state.selectedCustomerId) {
                            TobaxChip(text = "انتخاب‌شده", tone = ChipTone.Success)
                        }
                    }
                )
            }
        }

        TobaxButton(
            text = "+ مشتری جدید",
            onClick = onAddCustomer,
            style = TobaxButtonStyle.Outline
        )
    }
}

private fun subtitleOf(summary: CustomerSummary): String {
    val lastPurchase = summary.lastPurchaseAtMillis
        ?.let { "آخرین خرید: ${RelativeDateUtils.dayLabel(it)}" }
        ?: "هنوز خریدی ثبت نشده"
    return summary.customer.phone?.let { "$it · $lastPurchase" } ?: lastPurchase
}