package com.example.tobax.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "installment_plans",
    indices = [Index("startDateMillis")]
)
data class InstallmentPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String, // نام مشتری یا بابت قسط
    val totalAmount: Long,
    val numberOfInstallments: Int,
    val startDateMillis: Long,
    val note: String,
    val type: String = "CUSTOMER" // "CUSTOMER" or "STORE"
)

@Entity(
    tableName = "installment_items",
    indices = [Index("planId"), Index("dueDateMillis"), Index("isPaid")],
    foreignKeys = [
        ForeignKey(
            entity = InstallmentPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class InstallmentItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val installmentNumber: Int,
    val amount: Long,
    val dueDateMillis: Long,
    val isPaid: Boolean,
    val paidDateMillis: Long?
)
