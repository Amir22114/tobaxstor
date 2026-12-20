package com.example.tobax.ui.sales.pos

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.Product
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxChoiceChip
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.components.TobaxSearchField
import com.example.tobax.ui.components.TobaxSquareIconButton
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.sales.pos.components.CartLine
import com.example.tobax.ui.sales.pos.components.QuantityDialog
import com.example.tobax.ui.theme.Tobax

private class PosActions(
    val onQueryChange: (String) -> Unit,
    val onSearchResultSelected: (Product) -> Unit,
    val onQuickProductClick: (Product) -> Unit,
    val onIncrease: (CartItem) -> Unit,
    val onDecrease: (CartItem) -> Unit,
    val onQuantityChange: (CartItem, Int) -> Unit,
    val onSelectCustomer: () -> Unit,
    val onCreateProforma: () -> Unit,
    val onOpenProformas: () -> Unit,
    val onScan: () -> Unit,
    val onCheckout: () -> Unit,
    val onDismissShortageMessage: () -> Unit,
    val onDismissProformaError: () -> Unit
)

@Composable
fun PosScreen(
    onCheckout: () -> Unit,
    onScan: () -> Unit,
    onSelectCustomer: () -> Unit,
    onProformaCreated: () -> Unit,
    onOpenProformas: () -> Unit = onProformaCreated,
    viewModel: PosViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val proformaError by viewModel.proformaError.collectAsStateWithLifecycle()

    PosContent(
        state = state,
        proformaError = proformaError,
        actions = PosActions(
            onQueryChange = viewModel::onQueryChange,
            onSearchResultSelected = viewModel::onSearchResultSelected,
            onQuickProductClick = viewModel::onQuickProductClick,
            onIncrease = viewModel::onIncrease,
            onDecrease = viewModel::onDecrease,
            onQuantityChange = viewModel::onQuantityChange,
            onSelectCustomer = onSelectCustomer,
            onCreateProforma = { viewModel.onCreateProforma(onProformaCreated) },
            onOpenProformas = onOpenProformas,
            onScan = onScan,
            onCheckout = onCheckout,
            onDismissShortageMessage = viewModel::onDismissShortageMessage,
            onDismissProformaError = viewModel::onDismissProformaError
        )
    )
}

@Composable
private fun PosContent(
    state: PosUiState,
    proformaError: String?,
    actions: PosActions
) {
    val c = Tobax.colors
    var editingItem by remember { mutableStateOf<CartItem?>(null) }

    state.shortageMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = actions.onDismissShortageMessage,
            title = { Text("کمبود موجودی", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = actions.onDismissShortageMessage) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    proformaError?.let { msg ->
        AlertDialog(
            onDismissRequest = actions.onDismissProformaError,
            title = { Text("پیش‌فاکتور", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = actions.onDismissProformaError) {
                    Text("باشه")
                }
            }
        )
    }

    editingItem?.let { item ->
        QuantityDialog(
            productName = item.product.name,
            initialQuantity = item.quantity,
            onConfirm = { quantity ->
                actions.onQuantityChange(item, quantity)
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(
            title = "فروش جدید",
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // گزینه‌ی پیش‌فاکتور همواره بالا سمت چپ نمایش داده می‌شود
                    TobaxChoiceChip(
                        text = "پیش‌فاکتور",
                        tone = if (state.cart.isNotEmpty()) ChipTone.Info else ChipTone.Neutral,
                        onClick = {
                            if (state.cart.isNotEmpty()) {
                                actions.onCreateProforma()
                            } else {
                                actions.onOpenProformas()
                            }
                        }
                    )
                    TobaxChoiceChip(
                        text = "مشتری: ${state.customer?.name?.take(8) ?: "عمومی"}",
                        tone = if (state.customer != null) ChipTone.Success else ChipTone.Neutral,
                        onClick = actions.onSelectCustomer
                    )
                }
            }
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TobaxSearchField(
                value = state.query,
                onValueChange = actions.onQueryChange,
                placeholder = "جستجوی کالا",
                modifier = Modifier.weight(1f)
            )
            TobaxSquareIconButton(
                icon = Icons.Outlined.QrCodeScanner,
                contentDescription = "اسکن بارکد",
                onClick = actions.onScan
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isSearching) {
                SearchResults(
                    results = state.searchResults,
                    onSelect = actions.onSearchResultSelected,
                    modifier = Modifier.weight(1f)
                )
            } else {
                if (state.quickProducts.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items = state.quickProducts, key = { it.id }) { product ->
                            TobaxChoiceChip(
                                text = product.name,
                                tone = ChipTone.Info,
                                onClick = { actions.onQuickProductClick(product) }
                            )
                        }
                    }
                }
                CartList(
                    cart = state.cart,
                    onIncrease = actions.onIncrease,
                    onDecrease = actions.onDecrease,
                    onQuantityClick = { editingItem = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "جمع کل",
                style = MaterialTheme.typography.titleMedium,
                color = c.primary
            )
            Text(
                text = "${FormatUtils.formatAmount(state.total)} تومان",
                style = MaterialTheme.typography.titleMedium,
                color = c.primary
            )
        }

        TobaxButton(
            text = "پرداخت",
            onClick = actions.onCheckout,
            enabled = state.cart.isNotEmpty()
        )
    }
}

@Composable
private fun CartList(
    cart: List<CartItem>,
    onIncrease: (CartItem) -> Unit,
    onDecrease: (CartItem) -> Unit,
    onQuantityClick: (CartItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cart.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = "کالایی به فاکتور اضافه نشده است.\nاز جستجو، اسکن یا کالاهای بالا انتخاب کنید.",
                style = MaterialTheme.typography.bodyMedium,
                color = Tobax.colors.muted,
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = cart, key = { it.product.id }) { item ->
                CartLine(
                    item = item,
                    onIncrease = { onIncrease(item) },
                    onDecrease = { onDecrease(item) },
                    onQuantityClick = { onQuantityClick(item) }
                )
            }
        }
    }
}

@Composable
private fun SearchResults(
    results: List<Product>,
    onSelect: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors

    if (results.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = "کالایی پیدا نشد.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = results, key = { it.id }) { product ->
                TobaxListItem(
                    title = product.name,
                    subtitle = "موجودی: ${product.stockQuantity} ${product.unit}",
                    onClick = { onSelect(product) },
                    trailing = {
                        Text(
                            text = FormatUtils.formatAmount(product.salePrice),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (product.isLowStock) c.error else c.primary
                        )
                    }
                )
            }
        }
    }
}