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
    @ColumnInfo(defaultValue = "0") val upiAmount: String = "0",
    @ColumnInfo(defaultValue = "0") val cardAmount: String = "0",
    @ColumnInfo(defaultValue = "0") val bankAmount: String = "0",
    @ColumnInfo(defaultValue = "Main Counter") val drawerName: String = "Main Counter",
    @ColumnInfo(defaultValue = "") val expectedAmount: String = "",
)
