package com.example.tobax.ui.sales.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.domain.model.SalePayment
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.usecase.CreateSaleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PaymentEvent {
    data class SaleCreated(val saleId: String) : PaymentEvent
}

@HiltViewModel
class PaymentViewModel @Inject constructor(
    cartRepository: CartRepository,
    private val createSale: CreateSaleUseCase
) : ViewModel() {

    private val _state: MutableStateFlow<PaymentUiState>
    val state: StateFlow<PaymentUiState>

    private val _events = Channel<PaymentEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // سبد در این صفحه تغییر نمی‌کند؛ جمع کل یک بار خوانده می‌شود
        val total = cartRepository.items.value.sumOf { it.lineTotal }
        _state = MutableStateFlow(
            PaymentUiState(
                total = total,
                selected = setOf(PaymentMethod.Cash),
                amounts = mapOf(PaymentMethod.Cash to if (total > 0) total.toString() else "")
            )
        )
        state = _state.asStateFlow()
    }

    fun onToggleMethod(method: PaymentMethod) {
        _state.update { s ->
            when {
                method in s.selected && s.selected.size == 1 -> s // حداقل یک روش باید انتخاب باشد
                method in s.selected -> s.copy(
                    selected = s.selected - method,
                    amounts = s.amounts - method,
                    errorMessage = null
                )
                else -> {
                    // روش جدید با مبلغ باقی‌مانده پر می‌شود
                    val fill = s.remaining.coerceAtLeast(0L)
                    s.copy(
                        selected = s.selected + method,
                        amounts = s.amounts + (method to if (fill > 0) fill.toString() else ""),
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onAmountChange(method: PaymentMethod, value: String) {
        val digits = FormatUtils.digitsOnly(value, 12).trimStart('0')
        _state.update { it.copy(amounts = it.amounts + (method to digits), errorMessage = null) }
    }

    fun onDismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun onConfirm() {
        val current = _state.value
        if (!current.canSubmit) return

        val payments = current.selected.mapNotNull { method ->
            val amount = current.amounts[method]?.toLongOrNull() ?: 0L
            if (amount > 0) SalePayment(method, amount) else null
        }

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            createSale(payments)
                .onSuccess { saleId -> _events.send(PaymentEvent.SaleCreated(saleId)) }
                .onFailure { e ->
                    _state.update { it.copy(errorMessage = e.message ?: "خطای نامشخص رخ داد.") }
                }
            _state.update { it.copy(isSubmitting = false) }
        }
    }
}
