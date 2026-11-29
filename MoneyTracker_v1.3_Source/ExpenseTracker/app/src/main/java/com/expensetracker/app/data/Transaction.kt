package com.expensetracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: String,
    val amount: Double,        // original currency
    val currency: String,
    val amountBhd: Double,     // normalised to BHD: every total/budget uses this, never mixed currencies
    val merchant: String,
    val category: String,      // Category enum name OR custom category name
    val balanceAfter: Double?,
    val rawMessage: String,
    val timestampMillis: Long,
    val isTransfer: Boolean = false
)

/** User-defined category: any merchant containing [keyword] is filed under [name]. */
@Entity(tableName = "category_rules")
data class CategoryRule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keyword: String,
    @androidx.room.ColumnInfo(defaultValue = "'🏷️'") val logo: String = "🏷️",
    @androidx.room.ColumnInfo(defaultValue = "0") val exact: Boolean = false
)
