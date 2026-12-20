package com.example.tobax.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.tobax.domain.model.Product

@Entity(
    tableName = "products",
    indices = [
        // بارکد یکتاست؛ چند کالا بدون بارکد (null) مجاز است
        Index(value = ["barcode"], unique = true),
        Index(value = ["createdAt"])
    ]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val barcode: String?,
    val purchasePrice: Long,
    val salePrice: Long,
    val unit: String,
    val lowStockThreshold: Int,
    val stockQuantity: Int,
    val createdAt: Long,
    val updatedAt: Long,
    /** false یعنی کالا آرشیو شده: در فروش و لیست‌ها دیده نمی‌شود ولی فاکتورهای قبلی سالم می‌مانند */
    @ColumnInfo(defaultValue = "1") val isActive: Boolean = true,
    /** مسیر عکس اختیاری کالا در حافظه‌ی داخلی برنامه */
    val imageUri: String? = null
)

/** فقط ستون‌های لازم برای کنترل موجودی هنگام ثبت فروش */
data class ProductStockRow(
    val id: String,
    val name: String,
    val stockQuantity: Int,
    val isActive: Boolean
)

fun ProductEntity.toDomain() = Product(
    id = id,
    name = name,
    barcode = barcode,
    purchasePrice = purchasePrice,
    salePrice = salePrice,
    unit = unit,
    lowStockThreshold = lowStockThreshold,
    stockQuantity = stockQuantity,
    createdAtMillis = createdAt,
    updatedAtMillis = updatedAt,
    imageUri = imageUri
)