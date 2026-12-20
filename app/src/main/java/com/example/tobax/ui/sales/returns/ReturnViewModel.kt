package com.example.tobax.ui.sales.returns

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.model.ReturnLineRequest
import com.example.tobax.domain.repository.SaleAdjustmentRepository
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReturnViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val saleAdjustmentRepository: SaleAdjustmentRepository
) : ViewModel() {

    private val saleId: String = checkNotNull(savedStateHandle[Routes.ARG_SALE_ID])

    private val _state = MutableStateFlow(ReturnUiState())
    val state: StateFlow<ReturnUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val balance = saleAdjustmentRepository.getBalance(saleId)
            val lines = saleAdjustmentRepository.getReturnableLines(saleId)
            _state.update {
                it.copy(
                    isLoading = false,
                    balance = balance,
                    returnableLines = lines
                )
            }
        }
    }

    fun onQuantityChange(productId: String, quantity: Int) {
        val line = state.value.returnableLines.firstOrNull { it.productId == productId } ?: return
        val clamped = quantity.coerceIn(0, line.returnableQuantity)
        _state.update { s ->
            val updatedMap = if (clamped == 0) {
                s.selectedQuantities - productId
            } else {
                s.selectedQuantities + (productId to clamped)
            }
            s.copy(selectedQuantities = updatedMap, errorMessage = null)
        }
    }

    fun onConfirmReturn() {
        val current = _state.value
        if (!current.canSubmit) return

        val requests = current.selectedQuantities.mapNotNull { (productId, qty) ->
            if (qty > 0) ReturnLineRequest(productId, qty) else null
        }

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            saleAdjustmentRepository.returnItems(saleId, requests)
                .onSuccess { res ->
                    _state.update { it.copy(result = res) }
                }
                .onFailure { e ->
                    _state.update { it.copy(errorMessage = e.message ?: "خطا در ثبت مرجوعی") }
                }
            _state.update { it.copy(isSubmitting = false) }
        }
    }

    fun onDismissError() {
        _state.update { it.copy(errorMessage = null) }
    }
}
