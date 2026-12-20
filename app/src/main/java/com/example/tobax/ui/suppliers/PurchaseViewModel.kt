package com.example.tobax.ui.suppliers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.model.ChequeInput
import com.example.tobax.data.files.InvoiceImageStore
import com.example.tobax.data.local.db.dao.SupplierRow
import com.example.tobax.data.repository.ProductPick
import com.example.tobax.data.repository.PurchaseLine
import com.example.tobax.data.repository.PurchaseRequest
import com.example.tobax.data.repository.SupplierRepository
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PurchaseUiState(
    val suppliers: List<SupplierRow> = emptyList(),
    val supplierId: String? = null,
    val invoiceNumber: String = "",
    val note: String = "",
    /** مسیر عکس فاکتور در حافظه‌ی داخلی برنامه */
    val imagePath: String? = null,
    val lines: List<PurchaseLine> = emptyList(),
    /** مبلغ نقد پرداخت‌شده هنگام خرید، فقط رقم‌های انگلیسی؛ خالی یعنی بدون پرداخت نقد */
    val paid: String = "",
    val cheques: List<ChequeInput> = emptyList(),
    val isSaving: Boolean = false,
    val error: String? = null,
    /** نتیجه‌ی آخرین اسکن؛ scanIsError برای رنگ پیام */
    val scanMessage: String? = null,
    val scanIsError: Boolean = false
) {
    val total: Long get() = lines.sumOf { it.unitPrice * it.quantity }
    val paidAmount: Long get() = paid.toLongOrNull() ?: 0L
    val chequesTotal: Long get() = cheques.sumOf { it.amountValue }

    /** مانده‌ی نسیه = جمع کل منهای نقد و چک‌ها */
    val credit: Long get() = total - paidAmount - chequesTotal
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PurchaseViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SupplierRepository,
    val images: InvoiceImageStore
) : ViewModel() {

    private val _state = MutableStateFlow(
        PurchaseUiState(supplierId = savedStateHandle.get<String>(Routes.ARG_SUPPLIER_ID))
    )
    val state: StateFlow<PurchaseUiState> = _state.asStateFlow()

    private val productQuery = MutableStateFlow("")
    val productResults: StateFlow<List<ProductPick>> = productQuery
        .flatMapLatest { repository.searchProducts(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var lastCode: String? = null
    private var lastCodeAt: Long = 0L
    private var nextChequeKey = 1L
    private var saved = false

    init {
        viewModelScope.launch {
            repository.suppliers.collect { list -> _state.update { it.copy(suppliers = list) } }
        }
    }

    override fun onCleared() {
        // اگر فاکتور ذخیره نشده، عکسی که گرفته شده بی‌مصرف است
        if (!saved) images.delete(_state.value.imagePath)
        super.onCleared()
    }

    fun onProductQueryChange(query: String) {
        productQuery.value = query
    }

    fun selectSupplier(id: String) = _state.update { it.copy(supplierId = id, error = null) }

    fun onInvoiceNumberChange(value: String) = _state.update { it.copy(invoiceNumber = value, error = null) }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value) }

    fun onPaidChange(digits: String) = _state.update { it.copy(paid = digits, error = null) }

    /** عکس جدید جایگزین عکس قبلی می‌شود و فایل قبلی پاک می‌شود */
    fun setImage(path: String) {
        val old = _state.value.imagePath
        if (old != null && old != path) images.delete(old)
        _state.update { it.copy(imagePath = path, error = null) }
    }

    fun removeImage() {
        images.delete(_state.value.imagePath)
        _state.update { it.copy(imagePath = null) }
    }

    fun addCheque() = _state.update {
        it.copy(cheques = it.cheques + ChequeInput(key = nextChequeKey++), error = null)
    }

    fun updateCheque(cheque: ChequeInput) = _state.update { current ->
        current.copy(
            cheques = current.cheques.map { if (it.key == cheque.key) cheque else it },
            error = null
        )
    }

    fun removeCheque(key: Long) = _state.update { current ->
        current.copy(cheques = current.cheques.filterNot { it.key == key }, error = null)
    }

    /** کالا را اضافه می‌کند؛ اگر قبلاً در فاکتور بوده، تعدادش یکی زیاد می‌شود */
    fun addProduct(product: ProductPick) {
        _state.update { current ->
            val existing = current.lines.firstOrNull { it.productId == product.id }
            val lines = if (existing != null) {
                current.lines.map {
                    if (it.productId == product.id) it.copy(quantity = it.quantity + 1) else it
                }
            } else {
                current.lines + PurchaseLine(product.id, product.name, product.purchasePrice, 1)
            }
            current.copy(lines = lines, error = null)
        }
    }

    fun updateLine(productId: String, quantity: Int, unitPrice: Long) {
        if (quantity <= 0) return removeLine(productId)
        _state.update { current ->
            current.copy(
                lines = current.lines.map {
                    if (it.productId == productId) it.copy(quantity = quantity, unitPrice = unitPrice) else it
                },
                error = null
            )
        }
    }

    fun removeLine(productId: String) =
        _state.update { it.copy(lines = it.lines.filterNot { line -> line.productId == productId }) }

    /** بارکد خوانده‌شده؛ تکرار همان بارکد در چند ثانیه‌ی اول نادیده گرفته می‌شود */
    fun onBarcode(code: String) {
        val now = System.currentTimeMillis()
        if (code == lastCode && now - lastCodeAt < REPEAT_SCAN_DELAY_MS) return
        lastCode = code
        lastCodeAt = now

        viewModelScope.launch {
            val product = repository.findProduct(code)
            if (product == null) {
                _state.update {
                    it.copy(scanMessage = "کالایی با بارکد $code پیدا نشد.", scanIsError = true)
                }
            } else {
                addProduct(product)
                _state.update {
                    it.copy(scanMessage = "«${product.name}» اضافه شد.", scanIsError = false)
                }
            }
        }
    }

    fun clearScanMessage() = _state.update { it.copy(scanMessage = null) }

    fun save(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return

        val supplierId = current.supplierId ?: return fail("تأمین‌کننده را انتخاب کنید.")
        if (current.lines.isEmpty()) return fail("حداقل یک کالا به فاکتور اضافه کنید.")
        current.cheques.forEachIndexed { index, cheque ->
            val problem = cheque.validate()
            if (problem != null) return fail("چک ${(index + 1).toFa()}: $problem")
        }
        if (current.paidAmount + current.chequesTotal > current.total) {
            return fail("جمع نقد و چک‌ها از جمع کل فاکتور بیشتر است.")
        }

        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val request = PurchaseRequest(
                supplierId = supplierId,
                invoiceNumber = current.invoiceNumber,
                note = current.note,
                imagePath = current.imagePath,
                lines = current.lines,
                cashPaid = current.paidAmount,
                cheques = current.cheques.map { it.toDraft() }
            )
            repository.createPurchase(request)
                .onSuccess {
                    saved = true
                    _state.update { it.copy(isSaving = false) }
                    onSaved()
                }
                .onFailure { e ->
                    _state.update { it.copy(isSaving = false, error = e.message ?: "خطا در ثبت خرید.") }
                }
        }
    }

    private fun fail(message: String) = _state.update { it.copy(error = message) }

    private companion object {
        const val REPEAT_SCAN_DELAY_MS = 2_500L
    }
}