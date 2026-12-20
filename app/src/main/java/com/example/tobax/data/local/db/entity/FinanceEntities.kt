package com.example.tobax.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "finance_categories")
data class FinanceCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val isDefault: Boolean
)

@Entity(
    tableName = "finance_entries",
    indices = [Index("dateMillis"), Index("categoryId")]
)
data class FinanceEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val type: String,
    val amount: Long,
    val dateMillis: Long,
    val note: String,
    val paymentMethod: String
)