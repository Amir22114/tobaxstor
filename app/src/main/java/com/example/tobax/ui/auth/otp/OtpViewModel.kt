package com.example.tobax.ui.auth.otp

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.repository.AuthRepository
import com.example.tobax.domain.repository.SessionRepository
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface OtpEvent {
    data object Verified : OtpEvent
}

@HiltViewModel
class OtpViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val phone: String = checkNotNull(savedStateHandle[Routes.ARG_PHONE])

    private val _state = MutableStateFlow(OtpUiState(phone = phone))
    val state: StateFlow<OtpUiState> = _state.asStateFlow()

    private val _events = Channel<OtpEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var countdownJob: Job? = null

    init {
        startCountdown()
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (second in RESEND_SECONDS downTo 0) {
                _state.update { it.copy(secondsLeft = second) }
                if (second > 0) delay(1000)
            }
        }
    }

    fun onCodeChange(value: String) {
        _state.update { it.copy(code = value, errorMessage = null) }
    }

    fun onSubmit() {
        val current = _state.value
        if (!current.canSubmit) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.verifyOtp(phone, current.code)
                .onSuccess { session ->
                    sessionRepository.saveSession(session)
                    _events.send(OtpEvent.Verified)
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            code = "",
                            errorMessage = e.message ?: "خطای نامشخص رخ داد."
                        )
                    }
                }
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun onResend() {
        if (!_state.value.canResend) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null, code = "") }
            authRepository.resendOtp(phone)
                .onSuccess { startCountdown() }
                .onFailure { e ->
                    _state.update { it.copy(errorMessage = e.message ?: "خطای نامشخص رخ داد.") }
                }
            _state.update { it.copy(isLoading = false) }
        }
    }
}