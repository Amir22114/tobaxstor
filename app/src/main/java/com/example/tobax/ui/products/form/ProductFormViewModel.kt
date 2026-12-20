package com.example.tobax.ui.products.form

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.ProductDraft
import com.example.tobax.domain.model.ProductException
import com.example.tobax.domain.model.ProductUpdate
import com.example.tobax.domain.repository.ProductRepository
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

sealed interface ProductFormEvent {
    data object Saved : ProductFormEvent
}

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val productId: String? = savedStateHandle.get<String>(Routes.ARG_PRODUCT_ID)
    private val initialBarcode: String = savedStateHandle.get<String>(Routes.ARG_BARCODE).orEmpty()

    private val _state = MutableStateFlow(ProductFormUiState(barcode = initialBarcode))
    val state: StateFlow<ProductFormUiState> = _state.asStateFlow()

    private val _events = Channel<ProductFormEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val isEditing: Boolean get() = productId != null

    // مسیر عکسی که در همین جلسه کپی شده ولی هنوز ذخیره نشده (برای پاکسازی فایل‌های اضافی)
    private var pendingImagePath: String? = null

    init {
        if (productId != null) {
            viewModelScope.launch {
                val product = productRepository.getProduct(productId)
                if (product != null) {
                    _state.update {
                        it.copy(
                            name = product.name,
                            barcode = product.barcode.orEmpty(),
                            purchasePrice = if (product.purchasePrice > 0) product.purchasePrice.toString() else "",
                            salePrice = product.salePrice.toString(),
                            unit = product.unit,
                            lowStockThreshold = product.lowStockThreshold.toString(),
                            initialStock = product.stockQuantity.toString(),
                            imageUri = product.imageUri
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) = _state.update {
        it.copy(name = value.take(80), nameError = null, errorMessage = null)
    }

    fun onBarcodeChange(value: String) = _state.update {
        val cleaned = FormatUtils.normalizeDigits(value).filter { ch -> !ch.isWhitespace() }.take(32)
        it.copy(barcode = cleaned, barcodeError = null, errorMessage = null)
    }

    fun onPurchasePriceChange(value: String) = _state.update {
        it.copy(purchasePrice = FormatUtils.digitsOnly(value, 12).trimStart('0'))
    }

    fun onSalePriceChange(value: String) = _state.update {
        it.copy(
            salePrice = FormatUtils.digitsOnly(value, 12).trimStart('0'),
            salePriceError = null,
            errorMessage = null
        )
    }

    fun onUnitChange(value: String) = _state.update { it.copy(unit = value.take(20)) }

    fun onLowStockThresholdChange(value: String) = _state.update {
        it.copy(lowStockThreshold = FormatUtils.digitsOnly(value, 6))
    }

    fun onInitialStockChange(value: String) = _state.update {
        it.copy(initialStock = FormatUtils.digitsOnly(value, 7))
    }

    /** بعد از انتخاب عکس از گالری یا دوربین صدا زده می‌شود. */
    fun onImagePicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val copiedPath = withContext(Dispatchers.IO) { copyToInternalStorage(uri) }
            if (copiedPath == null) {
                _state.update { it.copy(errorMessage = "ذخیره‌ی عکس انجام نشد. دوباره تلاش کنید.") }
                return@launch
            }
            deletePendingImage()
            pendingImagePath = copiedPath
            _state.update { it.copy(imageUri = copiedPath, errorMessage = null) }
        }
    }

    /** حذف عکس از فرم (با ذخیره، عکس از کالا برداشته می‌شود). */
    fun onImageRemoved() {
        deletePendingImage()
        _state.update { it.copy(imageUri = null) }
    }

    fun onSave() {
        val current = _state.value
        if (current.isSaving) return

        val name = current.name.trim()
        val salePrice = current.salePrice.toLongOrNull()

        val nameError = if (name.isEmpty()) "نام کالا را وارد کنید." else null
        val salePriceError = if (salePrice == null || salePrice <= 0) "قیمت فروش را وارد کنید." else null

        if (nameError != null || salePriceError != null) {
            _state.update { it.copy(nameError = nameError, salePriceError = salePriceError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }

            val result = if (productId != null) {
                val update = ProductUpdate(
                    name = name,
                    barcode = current.barcode.ifBlank { null },
                    purchasePrice = current.purchasePrice.toLongOrNull() ?: 0L,
                    salePrice = salePrice ?: 0L,
                    unit = current.unit.trim().ifEmpty { "عدد" },
                    lowStockThreshold = current.lowStockThreshold.toIntOrNull() ?: 0,
                    stockQuantity = current.initialStock.toIntOrNull() ?: 0,
                    imageUri = current.imageUri
                )
                productRepository.updateProduct(productId, update)
            } else {
                val draft = ProductDraft(
                    name = name,
                    barcode = current.barcode.ifBlank { null },
                    purchasePrice = current.purchasePrice.toLongOrNull() ?: 0L,
                    salePrice = salePrice ?: 0L,
                    unit = current.unit.trim().ifEmpty { "عدد" },
                    lowStockThreshold = current.lowStockThreshold.toIntOrNull() ?: 0,
                    initialStock = current.initialStock.toIntOrNull() ?: 0,
                    imageUri = current.imageUri
                )
                productRepository.addProduct(draft)
            }

            result.onSuccess {
                // عکس ذخیره شد؛ دیگر نباید پاک شود
                pendingImagePath = null
                _events.send(ProductFormEvent.Saved)
            }.onFailure { e ->
                if (e is ProductException.DuplicateBarcode) {
                    val owner = current.barcode.ifBlank { null }?.let { productRepository.findByBarcode(it) }
                    val message = if (owner != null && owner.id != productId) {
                        "این بارکد قبلاً برای «${owner.name}» ثبت شده است."
                    } else {
                        e.message ?: "این بارکد قبلاً ثبت شده است."
                    }
                    _state.update { it.copy(barcodeError = message) }
                } else {
                    _state.update {
                        it.copy(errorMessage = e.message ?: "خطای نامشخص رخ داد.")
                    }
                }
            }

            _state.update { it.copy(isSaving = false) }
        }
    }

    override fun onCleared() {
        // اگر کاربر عکس انتخاب کرده ولی ذخیره نکرده، فایل کپی‌شده را پاک می‌کنیم
        deletePendingImage()
        super.onCleared()
    }

    private fun copyToInternalStorage(uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "product_images").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                file.outputStream().use { target -> source.copyTo(target) }
            }
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            null
        }
    }

    private fun deletePendingImage() {
        val path = pendingImagePath ?: return
        runCatching { File(Uri.parse(path).path.orEmpty()).delete() }
        pendingImagePath = null
    }
}