package com.example.tobax.domain.model

data class Product(
    val id: String,
    val name: String,
    val barcode: String?,
    val purchasePrice: Long,
    val salePrice: Long,
    val unit: String,
    val lowStockThreshold: Int,
    val stockQuantity: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val imageUri: String? = null
) {
    /** موجودی به حد هشدار رسیده یا کمتر از آن است. */
    val isLowStock: Boolean get() = stockQuantity <= lowStockThreshold
}

/** اطلاعاتی که کاربر در فرم کالای جدید وارد می‌کند. */
data class ProductDraft(
    val name: String,
    val barcode: String?,
    val purchasePrice: Long,
    val salePrice: Long,
    val unit: String,
    val lowStockThreshold: Int,
    val initialStock: Int,
    val imageUri: String? = null
)