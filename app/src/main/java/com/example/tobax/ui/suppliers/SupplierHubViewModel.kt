package com.example.tobax.ui.suppliers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.data.files.InvoiceImageStore
import com.example.tobax.data.local.db.dao.PaymentRow
import com.example.tobax.data.local.db.dao.PurchaseRow
import com.example.tobax.data.local.db.dao.SupplierRow
import com.example.tobax.data.local.db.entity.PurchaseItemEntity
import com.example.tobax.data.repository.ChequeDraft
import com.example.tobax.data.repository.SupplierRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SupplierHubViewModel @Inject constructor(
    private val repository: SupplierRepository,
    val images: InvoiceImageStore
) : ViewModel() {

    val suppliers: StateFlow<List<SupplierRow>> = repository.suppliers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val purchases: StateFlow<List<PurchaseRow>> = repository.purchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val payments: StateFlow<List<PaymentRow>> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    /** onResult: null یعنی موفق، وگرنه متن خطا برای نمایش داخل دیالوگ */
    fun addSupplier(name: String, phone: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            repository.addSupplier(name, phone)
                .onSuccess {
                    _message.value = "تأمین‌کننده اضافه شد."
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "خطا در ثبت تأمین‌کننده.") }
        }
    }

    fun payCash(supplierId: String, amount: Long, note: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            repository.payCash(supplierId, amount, note)
                .onSuccess {
                    _message.value = "پرداخت نقدی ثبت شد."
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "خطا در ثبت پرداخت.") }
        }
    }

    fun payCheque(supplierId: String, cheque: ChequeDraft, note: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            repository.payCheque(supplierId, cheque, note)
                .onSuccess {
                    _message.value = "چک ثبت شد و در «چک و اقساط» هم آمد."
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "خطا در ثبت چک.") }
        }
    }

    suspend fun items(purchaseId: String): List<PurchaseItemEntity> = repository.getItems(purchaseId)

    /** عکس فاکتور یک خرید قدیمی را اضافه یا عوض می‌کند و فایل قبلی را پاک می‌کند */
    fun setPurchaseImage(purchaseId: String, oldPath: String?, newPath: String) {
        viewModelScope.launch {
            repository.setImage(purchaseId, newPath)
                .onSuccess {
                    if (oldPath != newPath) images.delete(oldPath)
                    _message.value = "عکس فاکتور ذخیره شد."
                }
                .onFailure {
                    images.delete(newPath)
                    _message.value = it.message ?: "خطا در ذخیره‌ی عکس."
                }
        }
    }
}
