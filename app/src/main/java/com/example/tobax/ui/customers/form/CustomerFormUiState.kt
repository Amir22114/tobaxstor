package com.example.tobax.ui.customers.form

data class CustomerFormUiState(
    val name: String = "",
    val phone: String = "",
    val nameError: String? = null,
    val phoneError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)