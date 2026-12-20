package com.example.tobax.ui.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.PhoneUtils
import com.example.tobax.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LoginEvent {
    data class NavigateToOtp(val phone: String) : LoginEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onNameChange(value: String) {
        _state.update {
            it.copy(name = value.take(40), nameError = null, errorMessage = null)
        }
    }

    fun onPhoneChange(value: String) {
        val digits = PhoneUtils.normalizeDigits(value)
            .filter { it.isDigit() }
            .take(11)
        _state.update {
            it.copy(phone = digits, phoneError = null, errorMessage = null)
        }
    }

    fun onSubmit() {
        val current = _state.value
        if (current.isLoading) return

        val name = current.name.trim()
        val nameError = if (name.length < 2) "نام خود را وارد کنید." else null
        val phoneError = if (!PhoneUtils.isValidIranMobile(current.phone)) {
            "شماره موبایل معتبر نیست (مثال: 09123456789)"
        } else null

        if (nameError != null || phoneError != null) {
            _state.update { it.copy(nameError = nameError, phoneError = phoneError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.requestOtp(name, current.phone)
                .onSuccess { _events.send(LoginEvent.NavigateToOtp(current.phone)) }
                .onFailure { e ->
                    _state.update { it.copy(errorMessage = e.message ?: "خطای نامشخص رخ داد.") }
                }
            _state.update { it.copy(isLoading = false) }
        }
    }
}