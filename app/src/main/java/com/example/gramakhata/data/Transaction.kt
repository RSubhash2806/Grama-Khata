package com.example.gramakhata.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val amount: Int,
    val type: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)