package com.example.tobax.ui.suppliers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.data.local.db.dao.SupplierRow
import com.example.tobax.data.repository.SupplierRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SupplierListViewModel @Inject constructor(
    private val repository: SupplierRepository
) : ViewModel() {

    /** null یعنی هنوز بارگذاری نشده */
    val suppliers: StateFlow<List<SupplierRow>?> = repository.suppliers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    /** [onResult] با null یعنی موفق، در غیر این صورت متن خطا */
    fun addSupplier(name: String, phone: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.addSupplier(name, phone)
            onResult(if (result.isSuccess) null else (result.exceptionOrNull()?.message ?: "خطا در ثبت تأمین‌کننده"))
        }
    }

    fun pay(supplierId: String, amount: Long, note: String = "", onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.payCash(supplierId, amount, note)
            onResult(if (result.isSuccess) null else (result.exceptionOrNull()?.message ?: "خطا در ثبت پرداخت"))
        }
    }
}