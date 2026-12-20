package com.example.tobax.ui.sales.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.model.ProductDraft
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

enum class ScanSound { Success, Error }

/** مکث بین دو اسکن، تا یک بارکد پشت‌سرهم چندبار ثبت نشود. */
private const val SCAN_COOLDOWN_MS = 1000L

/** حد هشدار کمبود برای کالاهایی که از اسکنر ثبت می‌شوند (هم‌مقدار پیش‌فرض فرم کالا). */
private const val DEFAULT_LOW_STOCK_THRESHOLD = 5

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    private val _sounds = MutableSharedFlow<ScanSound>(extraBufferCapacity = 4)
    val sounds: SharedFlow<ScanSound> = _sounds.asSharedFlow()

    // دوربین روی thread جدا کار می‌کند، پس این قفل باید thread-safe باشد
    private val busy = AtomicBoolean(false)

    init {
        // تعداد اقلام همیشه با سبد واقعی هماهنگ است (حتی اگر قبل از ورود به اسکنر پر بوده)
        viewModelScope.launch {
            cartRepository.items.collect { items ->
                _state.update { it.copy(itemCount = items.size) }
            }
        }
    }

    // ---- مجوز و دوربین ----

    fun onPermissionStatusChanged(status: CameraPermissionStatus) {
        _state.update {
            it.copy(
                permission = status,
                isScanning = it.isScanning && status == CameraPermissionStatus.Granted
            )
        }
    }

    fun onCameraError() {
        _state.update { it.copy(isCameraFailed = true, isScanning = false) }
    }

    /** دکمه‌ی «نگه دارید»: فقط تا وقتی پایین است بارکدها خوانده می‌شوند. */
    fun onScanHoldChanged(holding: Boolean) {
        _state.update { it.copy(isScanning = holding && it.canScan) }
    }

    // ---- اسکن ----

    fun onBarcodeDetected(barcode: String) {
        if (!_state.value.isScanning) return
        if (!busy.compareAndSet(false, true)) return

        viewModelScope.launch {
            // true یعنی پاپ‌آپ ثبت کالا باز می‌شود و اسکن تا بستن آن قفل می‌ماند
            var keepBusy = false
            try {
                val product = productRepository.findByBarcode(barcode)
                if (product != null) {
                    addToCart(product)
                    delay(SCAN_COOLDOWN_MS)
                } else {
                    keepBusy = true
                    _sounds.tryEmit(ScanSound.Error)
                    _state.update {
                        it.copy(
                            isScanning = false,
                            lastScan = ScanResult.NotFound(barcode),
                            newProduct = NewProductForm(barcode = barcode)
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sounds.tryEmit(ScanSound.Error)
            } finally {
                if (!keepBusy) busy.set(false)
            }
        }
    }

    // ---- ثبت سریع کالای جدید ----

    fun onNewProductNameChanged(value: String) =
        updateForm { it.copy(name = value.take(80), error = null) }

    fun onNewProductPriceChanged(value: String) =
        updateForm { it.copy(salePrice = FormatUtils.digitsOnly(value, 12).trimStart('0'), error = null) }

    fun onNewProductStockChanged(value: String) =
        updateForm { it.copy(stock = FormatUtils.digitsOnly(value, 7), error = null) }

    fun onNewProductUnitChanged(value: String) =
        updateForm { it.copy(unit = value.take(20), error = null) }

    fun onNewProductDismissed() {
        _state.update { it.copy(newProduct = null) }
        // مکث، تا دوربین همان بارکد را فوراً دوباره نخواند و پاپ‌آپ دوباره باز نشود
        viewModelScope.launch {
            delay(SCAN_COOLDOWN_MS)
            busy.set(false)
        }
    }

    fun onNewProductSaved() {
        val form = _state.value.newProduct ?: return
        if (form.isSaving) return

        val name = form.name.trim()
        val price = form.salePrice.toLongOrNull()
        val stock = form.stock.ifBlank { "0" }.toIntOrNull()

        if (name.isEmpty()) return showFormError("نام کالا را وارد کنید.")
        if (price == null || price <= 0) return showFormError("قیمت فروش را وارد کنید.")
        if (stock == null) return showFormError("موجودی را درست وارد کنید.")

        updateForm { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            val draft = ProductDraft(
                name = name,
                barcode = form.barcode,
                purchasePrice = 0L,
                salePrice = price,
                unit = form.unit.trim().ifBlank { "عدد" },
                lowStockThreshold = DEFAULT_LOW_STOCK_THRESHOLD,
                initialStock = stock
            )

            val result = productRepository.addProduct(draft)
            val saved = if (result.isSuccess) productRepository.findByBarcode(form.barcode) else null

            if (saved == null) {
                updateForm {
                    it.copy(
                        isSaving = false,
                        error = result.exceptionOrNull()?.message ?: "ذخیره‌ی کالا انجام نشد."
                    )
                }
                return@launch
            }

            // کالا ثبت شد: مثل یک اسکن موفق، یک عدد به سبد اضافه می‌شود
            _state.update { it.copy(newProduct = null) }
            addToCart(saved)
            delay(SCAN_COOLDOWN_MS)
            busy.set(false)
        }
    }

    // ---- ابزار داخلی ----

    private fun updateForm(transform: (NewProductForm) -> NewProductForm) {
        _state.update { state ->
            val form = state.newProduct
            if (form == null) state else state.copy(newProduct = transform(form))
        }
    }

    private fun showFormError(message: String) {
        updateForm { it.copy(error = message) }
    }

    private fun addToCart(product: Product) {
        val shortage = cartRepository.add(product)
        if (shortage != null) {
            _sounds.tryEmit(ScanSound.Error)
            _state.update { it.copy(lastScan = ScanResult.Shortage(shortage)) }
        } else {
            val quantity = cartRepository.items.value
                .firstOrNull { it.product.id == product.id }
                ?.quantity ?: 1
            _state.update { it.copy(lastScan = ScanResult.Added(product, quantity)) }
            _sounds.tryEmit(ScanSound.Success)
        }
    }
}
