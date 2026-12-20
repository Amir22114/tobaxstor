package com.example.tobax.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cheques",
    indices = [Index("type"), Index("dueDateMillis"), Index("status")]
)
data class ChequeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "RECEIVED" or "GIVEN"
    val amount: Long,
    val chequeNumber: String,
    val bankName: String,
    val branch: String,
    val accountNumber: String,
    val issueDateMillis: Long,
    val dueDateMillis: Long,
    val personName: String, // طرف حساب (صادرکننده / دریافت‌کننده)
    val status: String, // "PENDING", "CLEARED", "RETURNED", "TRANSFERRED", "CANCELLED"
    val note: String
)
