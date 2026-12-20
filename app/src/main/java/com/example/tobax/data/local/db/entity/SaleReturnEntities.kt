package com.example.tobax.data.local.db.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** سند مرجوعی؛ فاکتور اصلی هیچ‌وقت تغییر نمی‌کند و مرجوعی به‌صورت سند جدا ثبت می‌شود. */
@Entity(
    tableName = "sale_returns",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["saleId"]), Index(value = ["createdAt"])]
)
data class SaleReturnEntity(
    @PrimaryKey val id: String,
    val saleId: String,
    val createdAt: Long,
    /** ارزش کالاهای برگشتی به قیمت لحظه‌ی فروش */
    val totalAmount: Long,
    /** مقداری که از نسیه‌ی فاکتور کم شد */
    val debtReduction: Long,
    /** مقداری که نقداً به مشتری برگشت (یا باید برگردد) */
    val cashRefund: Long
)

@Entity(
    tableName = "sale_return_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleReturnEntity::class,
            parentColumns = ["id"],
            childColumns = ["returnId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"]
        )
    ],
    indices = [Index(value = ["returnId"]), Index(value = ["productId"])]
)
data class SaleReturnItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val returnId: String,
    val productId: String,
    val productName: String,
    val unitPrice: Long,
    val purchasePrice: Long,
    val quantity: Int
)

data class SaleReturnWithItems(
    @Embedded val saleReturn: SaleReturnEntity,
    @Relation(parentColumn = "id", entityColumn = "returnId")
    val items: List<SaleReturnItemEntity>
)

/** جمع تعداد قبلاً برگشت‌خورده‌ی هر کالا در یک فاکتور */
data class ReturnedQtyRow(
    val productId: String,
    val quantity: Int
)
