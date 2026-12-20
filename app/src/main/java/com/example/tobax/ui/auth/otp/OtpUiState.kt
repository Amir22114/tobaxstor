package com.example.tobax.ui.auth.otp

internal const val OTP_LENGTH = 4
internal const val RESEND_SECONDS = 60

data class OtpUiState(
    val phone: String,
    val code: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val secondsLeft: Int = RESEND_SECONDS
) {
    val canResend: Boolean get() = secondsLeft == 0 && !isLoading
    val canSubmit: Boolean get() = code.length == OTP_LENGTH && !isLoading
}