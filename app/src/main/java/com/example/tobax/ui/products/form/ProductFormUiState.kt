package com.example.tobax.ui.products.form

data class ProductFormUiState(
    val name: String = "",
    val barcode: String = "",
    val purchasePrice: String = "",
    val salePrice: String = "",
    val unit: String = "عدد",
    val lowStockThreshold: String = "5",
    val initialStock: String = "",
    val imageUri: String? = null,
    val nameError: String? = null,
    val barcodeError: String? = null,
    val salePriceError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)