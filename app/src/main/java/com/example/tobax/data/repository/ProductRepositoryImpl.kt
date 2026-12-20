package com.example.tobax.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.net.Uri
import com.example.tobax.data.local.db.dao.ProductDao
import com.example.tobax.data.local.db.entity.ProductEntity
import com.example.tobax.data.local.db.entity.toDomain
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.model.ProductDraft
import com.example.tobax.domain.model.ProductException
import com.example.tobax.domain.model.ProductUpdate
import com.example.tobax.domain.model.RemovalOutcome
import com.example.tobax.domain.repository.ProductRepository
import com.example.tobax.domain.rules.ProductRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val dao: ProductDao
) : ProductRepository {

    override fun observeProducts(query: String): Flow<List<Product>> =
        dao.observeProducts(query).map { list -> list.map(ProductEntity::toDomain) }

    override fun observeQuickProducts(limit: Int): Flow<List<Product>> =
        dao.observeQuickProducts(limit).map { list -> list.map(ProductEntity::toDomain) }

    override val lowStockCount: Flow<Int> = dao.observeLowStockCount()

    override suspend fun findByBarcode(barcode: String): Product? =
        dao.findByBarcode(barcode)?.toDomain()

    override suspend fun getProduct(id: String): Product? =
        dao.findById(id)?.toDomain()

    override suspend fun addProduct(draft: ProductDraft): Result<Unit> {
        val now = System.currentTimeMillis()
        val entity = ProductEntity(
            id = UUID.randomUUID().toString(),
            name = draft.name,
            barcode = draft.barcode,
            purchasePrice = draft.purchasePrice,
            salePrice = draft.salePrice,
            unit = draft.unit,
            lowStockThreshold = draft.lowStockThreshold,
            stockQuantity = draft.initialStock,
            createdAt = now,
            updatedAt = now,
            imageUri = draft.imageUri
        )
        return try {
            dao.insert(entity)
            Result.success(Unit)
        } catch (e: SQLiteConstraintException) {
            Result.failure(ProductException.DuplicateBarcode())
        } catch (e: SQLiteException) {
            Result.failure(ProductException.Storage())
        }
    }

    override suspend fun updateProduct(id: String, update: ProductUpdate): Result<Unit> {
        ProductRules.validate(update)?.let {
            return Result.failure(BusinessException.InvalidInput(it))
        }
        val existing = dao.findById(id)
        if (existing == null || !existing.isActive) {
            return Result.failure(BusinessException.NotFound("کالا"))
        }
        val updated = existing.copy(
            name = update.name.trim(),
            barcode = update.barcode?.trim()?.takeIf { it.isNotEmpty() },
            purchasePrice = update.purchasePrice,
            salePrice = update.salePrice,
            unit = update.unit,
            lowStockThreshold = update.lowStockThreshold,
            stockQuantity = update.stockQuantity,
            imageUri = update.imageUri,
            updatedAt = System.currentTimeMillis()
        )
        return try {
            dao.update(updated)
            // بعد از ذخیره‌ی موفق، عکس قدیمی اگر عوض یا حذف شده پاک می‌شود
            if (existing.imageUri != update.imageUri) {
                deleteImageFile(existing.imageUri)
            }
            Result.success(Unit)
        } catch (e: SQLiteConstraintException) {
            Result.failure(ProductException.DuplicateBarcode())
        } catch (e: SQLiteException) {
            Result.failure(ProductException.Storage())
        }
    }

    override suspend fun removeProduct(id: String): Result<RemovalOutcome> {
        val oldImage = dao.findById(id)?.imageUri
        return try {
            val outcome = dao.remove(id, System.currentTimeMillis())
            // اگر کالا کامل حذف شد عکسش هم پاک می‌شود؛ اگر آرشیو شد عکس می‌ماند
            if (outcome == RemovalOutcome.Deleted) {
                deleteImageFile(oldImage)
            }
            Result.success(outcome)
        } catch (e: BusinessException) {
            Result.failure(e)
        } catch (e: SQLiteException) {
            Result.failure(ProductException.Storage())
        }
    }

    private fun deleteImageFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(Uri.parse(path).path.orEmpty()).delete() }
    }
}