package com.example.tobax.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String?,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "1") val isActive: Boolean = true
)

/** فاکتور خرید؛ بدهی = totalAmount منهای paidAmount (نقد هنگام خرید) و منهای پرداخت‌های ثبت‌شده */
@Entity(
    tableName = "purchases",
    foreignKeys = [
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplierId"]
        )
    ],
    indices = [Index(value = ["supplierId"]), Index(value = ["createdAt"])]
)
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val supplierId: String,
    val createdAt: Long,
    val totalAmount: Long,
    /** مبلغ نقدی که همان لحظه‌ی خرید پرداخت شد */
    val paidAmount: Long,
    /** شماره‌ی روی فاکتور کاغذی تأمین‌کننده */
    @ColumnInfo(defaultValue = "''") val invoiceNumber: String = "",
    /** مسیر عکس فاکتور در حافظه‌ی داخلی برنامه */
    val imagePath: String? = null,
    @ColumnInfo(defaultValue = "''") val note: String = ""
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["purchaseId"]), Index(value = ["productId"])]
)
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseId: String,
    val productId: String,
    /** نام و قیمت در لحظه‌ی خرید ذخیره می‌شود */
    val productName: String,
    val unitPrice: Long,
    val quantity: Int
)

/**
 * پرداخت به تأمین‌کننده: نقدی یا با چک.
 * برای چک، chequeId همان ردیف جدول cheques (نوع GIVEN) است؛ اگر چک برگشتی یا باطل شود،
 * این پرداخت دیگر از بدهی کم نمی‌کند. purchaseId فقط برای چک‌هایی است که همراه فاکتور ثبت شده‌اند.
 */
@Entity(
    tableName = "supplier_payments",
    foreignKeys = [
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplierId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["supplierId"])]
)
data class SupplierPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supplierId: String,
    val amount: Long,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "'CASH'") val method: String = "CASH",
    val chequeId: Long? = null,
    val purchaseId: String? = null,
    @ColumnInfo(defaultValue = "''") val note: String = ""
)