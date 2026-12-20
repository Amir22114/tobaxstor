package com.example.tobax.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.domain.model.Sale
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.model.SalePayment

@Entity(
    tableName = "sales",
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["createdAt"]),
        Index(value = ["customerId"])
    ]
)
data class SaleEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: Int,
    val createdAt: Long,
    val totalAmount: Long,
    /** null یعنی مشتری عمومی */
    val customerId: String?,
    /** فاکتور ابطال‌شده حذف نمی‌شود، فقط از آمار و بدهی کنار می‌رود */
    @ColumnInfo(defaultValue = "0") val isCancelled: Boolean = false
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"]
        )
    ],
    indices = [Index(value = ["saleId"]), Index(value = ["productId"])]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: String,
    val productId: String,
    /** نام و قیمت‌ها در لحظه‌ی فروش ذخیره می‌شوند تا تغییر بعدی کالا فاکتور قدیمی را عوض نکند */
    val productName: String,
    val unitPrice: Long,
    val purchasePrice: Long,
    val quantity: Int
)

@Entity(
    tableName = "sale_payments",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["saleId"])]
)
data class SalePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: String,
    val method: String,
    val amount: Long
)

data class SaleWithDetails(
    @Embedded val sale: SaleEntity,
    @Relation(parentColumn = "id", entityColumn = "saleId")
    val items: List<SaleItemEntity>,
    @Relation(parentColumn = "id", entityColumn = "saleId")
    val payments: List<SalePaymentEntity>,
    @Relation(parentColumn = "customerId", entityColumn = "id")
    val customer: CustomerEntity?
)

/** فقط زمان و مبلغ فروش؛ برای محاسبه‌ی آمار داشبورد (مبلغ خالص بعد از مرجوعی). */
data class SaleTotalRow(
    val createdAt: Long,
    val totalAmount: Long
)

fun SaleWithDetails.toDomain() = Sale(
    id = sale.id,
    invoiceNumber = sale.invoiceNumber,
    createdAtMillis = sale.createdAt,
    customerName = customer?.name,
    lines = items.map {
        SaleLine(
            productId = it.productId,
            productName = it.productName,
            unitPrice = it.unitPrice,
            purchasePrice = it.purchasePrice,
            quantity = it.quantity
        )
    },
    payments = payments.map { payment ->
        SalePayment(
            method = PaymentMethod.entries.firstOrNull { it.name == payment.method }
                ?: PaymentMethod.Cash,
            amount = payment.amount
        )
    }
)
