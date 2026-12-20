package com.example.tobax.ui.products.form

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.ui.components.BarcodeScannerDialog
import com.example.tobax.ui.components.ThousandsSeparatorTransformation
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxSquareIconButton
import com.example.tobax.ui.components.TobaxTextField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

private class ProductFormActions(
    val onNameChange: (String) -> Unit,
    val onBarcodeChange: (String) -> Unit,
    val onPurchasePriceChange: (String) -> Unit,
    val onSalePriceChange: (String) -> Unit,
    val onUnitChange: (String) -> Unit,
    val onLowStockThresholdChange: (String) -> Unit,
    val onInitialStockChange: (String) -> Unit,
    val onImagePicked: (Uri?) -> Unit,
    val onImageRemoved: () -> Unit,
    val onSave: () -> Unit
)

@Composable
fun ProductFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ProductFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ProductFormEvent.Saved -> onSaved()
            }
        }
    }

    ProductFormContent(
        state = state,
        isEditing = viewModel.isEditing,
        onBack = onBack,
        actions = ProductFormActions(
            onNameChange = viewModel::onNameChange,
            onBarcodeChange = viewModel::onBarcodeChange,
            onPurchasePriceChange = viewModel::onPurchasePriceChange,
            onSalePriceChange = viewModel::onSalePriceChange,
            onUnitChange = viewModel::onUnitChange,
            onLowStockThresholdChange = viewModel::onLowStockThresholdChange,
            onInitialStockChange = viewModel::onInitialStockChange,
            onImagePicked = viewModel::onImagePicked,
            onImageRemoved = viewModel::onImageRemoved,
            onSave = viewModel::onSave
        )
    )
}

@Composable
private fun ProductFormContent(
    state: ProductFormUiState,
    isEditing: Boolean,
    onBack: () -> Unit,
    actions: ProductFormActions
) {
    val c = Tobax.colors
    val thousands = ThousandsSeparatorTransformation()
    val next = KeyboardOptions(imeAction = ImeAction.Next)
    val numberNext = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)

    var showScanner by remember { mutableStateOf(false) }

    // دیالوگ اسکن بارکد: بعد از اولین بارکد، مقدار در فیلد قرار می‌گیرد
    if (showScanner) {
        BarcodeScannerDialog(
            onScanned = { code ->
                actions.onBarcodeChange(code)
                showScanner = false
            },
            onDismiss = { showScanner = false }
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
        TobaxTopBar(
            title = if (isEditing) "ویرایش کالا" else "کالای جدید",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // عکس اختیاری کالا
            ProductImagePicker(
                imageUri = state.imageUri,
                onImagePicked = actions.onImagePicked,
                onImageRemoved = actions.onImageRemoved,
                enabled = !state.isSaving
            )

            TobaxTextField(
                value = state.name,
                onValueChange = actions.onNameChange,
                label = "نام کالا",
                placeholder = "مثلاً برنج طارم درجه یک",
                error = state.nameError,
                enabled = !state.isSaving,
                keyboardOptions = next
            )

            // بارکد: ردیف فقط فیلد و دکمه را دارد، پس با آمدن خطا ارتفاعش ثابت می‌ماند
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    TobaxTextField(
                        value = state.barcode,
                        onValueChange = actions.onBarcodeChange,
                        label = "بارکد (اختیاری)",
                        placeholder = "6260001234567",
                        enabled = !state.isSaving,
                        keyboardOptions = next,
                        modifier = Modifier.weight(1f)
                    )
                    TobaxSquareIconButton(
                        icon = Icons.Outlined.QrCodeScanner,
                        contentDescription = "اسکن بارکد",
                        onClick = { if (!state.isSaving) showScanner = true }
                    )
                }
                // خطای بارکد (مثلاً: قبلاً برای کالای دیگری ثبت شده) زیر ردیف نمایش داده می‌شود
                if (state.barcodeError != null) {
                    Text(
                        text = state.barcodeError,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TobaxTextField(
                    value = state.purchasePrice,
                    onValueChange = actions.onPurchasePriceChange,
                    label = "قیمت خرید (تومان)",
                    placeholder = "700,000",
                    enabled = !state.isSaving,
                    keyboardOptions = numberNext,
                    visualTransformation = thousands,
                    modifier = Modifier.weight(1f)
                )
                TobaxTextField(
                    value = state.salePrice,
                    onValueChange = actions.onSalePriceChange,
                    label = "قیمت فروش (تومان)",
                    placeholder = "850,000",
                    error = state.salePriceError,
                    enabled = !state.isSaving,
                    keyboardOptions = numberNext,
                    visualTransformation = thousands,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TobaxTextField(
                    value = state.unit,
                    onValueChange = actions.onUnitChange,
                    label = "واحد",
                    placeholder = "کیسه",
                    enabled = !state.isSaving,
                    keyboardOptions = next,
                    modifier = Modifier.weight(1f)
                )
                TobaxTextField(
                    value = state.lowStockThreshold,
                    onValueChange = actions.onLowStockThresholdChange,
                    label = "هشدار کمبود",
                    placeholder = "5",
                    enabled = !state.isSaving,
                    keyboardOptions = numberNext,
                    modifier = Modifier.weight(1f)
                )
            }

            TobaxTextField(
                value = state.initialStock,
                onValueChange = actions.onInitialStockChange,
                label = if (isEditing) "موجودی فعلی" else "موجودی اولیه",
                placeholder = "0",
                enabled = !state.isSaving,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { actions.onSave() })
            )

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.error
                )
            }
        }

        TobaxButton(
            text = if (isEditing) "ویرایش کالا" else "ذخیره کالا",
            onClick = actions.onSave,
            loading = state.isSaving
        )
    }
}