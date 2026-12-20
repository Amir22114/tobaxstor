package com.example.tobax.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * پیش‌فاکتور؛ هیچ اثری روی موجودی انبار، آمار فروش و بدهی مشتری ندارد.
 * شماره‌ی پیش‌فاکتور جدا از شماره‌ی فاکتور است و از ۱۰۱ شروع می‌شود.
 */
@Entity(
    tableName = "proformas",
    indices = [
        Index(value = ["number"], unique = true),
        Index(value = ["createdAt"])
    ]
)
data class ProformaEntity(
    @PrimaryKey val id: String,
    val number: Int,
    val createdAt: Long,
    val totalAmount: Long,
    /** null یعنی مشتری عمومی */
    val customerId: String?,
    /** نام مشتری در لحظه‌ی ساخت پیش‌فاکتور */
    val customerName: String?,
    @ColumnInfo(defaultValue = "0") val isConverted: Boolean = false,
    /** شناسه‌ی فاکتوری که از این پیش‌فاکتور ساخته شده */
    val convertedSaleId: String? = null
)

@Entity(
    tableName = "proforma_items",
    foreignKeys = [
        ForeignKey(
            entity = ProformaEntity::class,
            parentColumns = ["id"],
            childColumns = ["proformaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["proformaId"])]
)
data class ProformaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val proformaId: String,
    val productId: String,
    /** نام و قیمت‌ها در لحظه‌ی ساخت پیش‌فاکتور ذخیره می‌شوند */
    val productName: String,
    val unitPrice: Long,
    val purchasePrice: Long,
    val quantity: Int
)

data class ProformaWithItems(
    @Embedded val proforma: ProformaEntity,
    @Relation(parentColumn = "id", entityColumn = "proformaId")
    val items: List<ProformaItemEntity>
)
