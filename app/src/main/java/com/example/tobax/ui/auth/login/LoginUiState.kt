package com.example.tobax.ui.auth.login

data class LoginUiState(
    val name: String = "",
    val phone: String = "",
    val nameError: String? = null,
    val phoneError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)