package com.example.tobax.ui.customers.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.core.util.PhoneUtils
import com.example.tobax.domain.model.CustomerDraft
import com.example.tobax.domain.model.CustomerException
import com.example.tobax.domain.repository.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CustomerFormEvent {
    data object Saved : CustomerFormEvent
}

@HiltViewModel
class CustomerFormViewModel @Inject constructor(
    private val customerRepository: CustomerRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CustomerFormUiState())
    val state: StateFlow<CustomerFormUiState> = _state.asStateFlow()

    private val _events = Channel<CustomerFormEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onNameChange(value: String) = _state.update {
        it.copy(name = value.take(60), nameError = null, errorMessage = null)
    }

    fun onPhoneChange(value: String) = _state.update {
        it.copy(phone = FormatUtils.digitsOnly(value, 11), phoneError = null, errorMessage = null)
    }

    fun onSave() {
        val current = _state.value
        if (current.isSaving) return

        val name = current.name.trim()
        val nameError = if (name.isEmpty()) "نام مشتری را وارد کنید." else null
        val phoneError = if (current.phone.isNotEmpty() && !PhoneUtils.isValidIranMobile(current.phone)) {
            "شماره موبایل معتبر نیست (مثال: 09123456789)"
        } else null

        if (nameError != null || phoneError != null) {
            _state.update { it.copy(nameError = nameError, phoneError = phoneError) }
            return
        }

        val draft = CustomerDraft(
            name = name,
            phone = current.phone.ifEmpty { null }
        )

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            customerRepository.addCustomer(draft)
                .onSuccess { _events.send(CustomerFormEvent.Saved) }
                .onFailure { e ->
                    _state.update {
                        if (e is CustomerException.DuplicatePhone) {
                            it.copy(phoneError = e.message)
                        } else {
                            it.copy(errorMessage = e.message ?: "خطای نامشخص رخ داد.")
                        }
                    }
                }
            _state.update { it.copy(isSaving = false) }
        }
    }
}