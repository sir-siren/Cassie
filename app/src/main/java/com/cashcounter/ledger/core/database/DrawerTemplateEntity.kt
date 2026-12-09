package com.cashcounter.ledger.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "drawer_templates",
    indices = [
        Index(value = ["updatedAtMillis"]),
    ],
)
data class DrawerTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val drawerName: String,
    val countsSerialized: String,
    val totalAmount: String,
    val updatedAtMillis: Long,
)
