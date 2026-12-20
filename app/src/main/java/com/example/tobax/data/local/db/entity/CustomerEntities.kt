package com.example.tobax.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.CustomerInvoice
import com.example.tobax.domain.model.CustomerSummary

@Entity(
    tableName = "customers",
    indices = [
        // شماره یکتاست؛ چند مشتری بدون شماره (null) مجاز است
        Index(value = ["phone"], unique = true),
        Index(value = ["name"])
    ]
)
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String?,
    val createdAt: Long,
    val updatedAt: Long,
    /** false یعنی مشتری آرشیو شده: در لیست‌ها دیده نمی‌شود ولی فاکتورهایش سالم می‌مانند */
    @ColumnInfo(defaultValue = "1") val isActive: Boolean = true
)

data class CustomerWithLastPurchase(
    @Embedded val customer: CustomerEntity,
    val lastPurchaseAt: Long?
)

/** ستون‌های لازم از جدول فروش برای تاریخچه‌ی مشتری */
data class SaleSummaryRow(
    val id: String,
    val invoiceNumber: Int,
    val createdAt: Long,
    val totalAmount: Long
)

fun CustomerEntity.toDomain() = Customer(
    id = id,
    name = name,
    phone = phone,
    createdAtMillis = createdAt
)

fun CustomerWithLastPurchase.toDomain() = CustomerSummary(
    customer = customer.toDomain(),
    lastPurchaseAtMillis = lastPurchaseAt
)

fun SaleSummaryRow.toDomain() = CustomerInvoice(
    saleId = id,
    invoiceNumber = invoiceNumber,
    createdAtMillis = createdAt,
    totalAmount = totalAmount
)
