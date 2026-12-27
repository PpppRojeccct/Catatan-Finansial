package com.catatanfinansial.app

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val title: String,
    val category: String,
    val amount: Long,
    val income: Boolean,

    val timestamp: Long = System.currentTimeMillis()
)
