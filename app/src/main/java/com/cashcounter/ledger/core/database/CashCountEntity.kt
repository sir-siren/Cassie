package com.cashcounter.ledger.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cash_counts",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["flowType"]),
    ],
)
data class CashCountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val currencyCode: String,
    val countsSerialized: String,
    val cashTotal: Long,
    val grandTotal: Long,
    val totalPieces: Int,
    val flowType: String,
    @ColumnInfo(defaultValue = "") val shiftTag: String = "",
    val partyName: String,
    val remark: String,
    val timestamp: Long,
)
