package com.example.tobax.domain.repository

import com.example.tobax.domain.model.Product
import com.example.tobax.domain.model.ProductDraft
import com.example.tobax.domain.model.ProductUpdate
import com.example.tobax.domain.model.RemovalOutcome
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun observeProducts(query: String): Flow<List<Product>>
    fun observeQuickProducts(limit: Int): Flow<List<Product>>
    val lowStockCount: Flow<Int>
    suspend fun findByBarcode(barcode: String): Product?
    suspend fun getProduct(id: String): Product?
    suspend fun addProduct(draft: ProductDraft): Result<Unit>

    /** ویرایش همیشه مجاز است؛ فاکتورهای قبلی قیمت و نام خودشان را نگه می‌دارند. */
    suspend fun updateProduct(id: String, update: ProductUpdate): Result<Unit>

    /** کالای بدون سابقه‌ی فروش حذف می‌شود؛ کالای دارای سابقه آرشیو می‌شود. */
    suspend fun removeProduct(id: String): Result<RemovalOutcome>
}
