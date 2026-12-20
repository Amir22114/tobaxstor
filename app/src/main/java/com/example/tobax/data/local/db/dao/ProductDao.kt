package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.tobax.data.local.db.entity.ProductEntity
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.domain.model.RemovalOutcome
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProductDao {

    @Query(
        """
        SELECT * FROM products
        WHERE isActive = 1
          AND (:query = ''
               OR name LIKE '%' || :query || '%'
               OR barcode LIKE '%' || :query || '%')
        ORDER BY createdAt DESC
        """
    )
    abstract fun observeProducts(query: String): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT p.* FROM products p
        LEFT JOIN (
            SELECT productId, SUM(quantity) AS sold FROM sale_items GROUP BY productId
        ) s ON s.productId = p.id
        WHERE p.isActive = 1
        ORDER BY COALESCE(s.sold, 0) DESC, p.createdAt DESC
        LIMIT :limit
        """
    )
    abstract fun observeQuickProducts(limit: Int): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products WHERE isActive = 1 AND stockQuantity <= lowStockThreshold")
    abstract fun observeLowStockCount(): Flow<Int>

    @Query("SELECT * FROM products WHERE barcode = :barcode AND isActive = 1 LIMIT 1")
    abstract suspend fun findByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id")
    abstract suspend fun findById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insert(product: ProductEntity)

    @Update(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun update(product: ProductEntity)

    @Query("UPDATE products SET stockQuantity = :newStock, updatedAt = :now WHERE id = :id")
    abstract suspend fun updateStock(id: String, newStock: Int, now: Long)

    @Query("SELECT COUNT(*) FROM sale_items WHERE productId = :id")
    abstract suspend fun saleItemCount(id: String): Int

    @Query("DELETE FROM products WHERE id = :id")
    abstract suspend fun deleteById(id: String)

    /** بارکد آزاد می‌شود تا بتوان کالای جدید با همان بارکد ثبت کرد. */
    @Query("UPDATE products SET isActive = 0, barcode = NULL, updatedAt = :now WHERE id = :id")
    abstract suspend fun archive(id: String, now: Long)

    /** بدون سابقه‌ی فروش: حذف واقعی. با سابقه‌ی فروش: آرشیو تا فاکتورهای قدیمی خراب نشوند. */
    @Transaction
    open suspend fun remove(id: String, now: Long): RemovalOutcome {
        findById(id) ?: throw BusinessException.NotFound("کالا")
        return if (saleItemCount(id) > 0) {
            archive(id, now)
            RemovalOutcome.Archived
        } else {
            deleteById(id)
            RemovalOutcome.Deleted
        }
    }
}
