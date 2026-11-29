package com.expensetracker.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: Transaction): Long

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC")
    fun getAll(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE source IN (:sources) AND timestampMillis >= :start AND timestampMillis < :end ORDER BY timestampMillis ASC")
    suspend fun getInRangeForSources(start: Long, end: Long, sources: List<String>): List<Transaction>

    @Query("SELECT * FROM transactions WHERE rawMessage = :raw LIMIT 1")
    suspend fun findByRaw(raw: String): Transaction?

    @Query("SELECT * FROM transactions WHERE category = 'OTHER'")
    suspend fun getOther(): List<Transaction>

    @Query("UPDATE transactions SET category = :category WHERE id = :id")
    suspend fun updateCategory(id: Long, category: String)

    @Query("UPDATE transactions SET category = :category WHERE merchant = :merchant COLLATE NOCASE AND isTransfer = 0")
    suspend fun updateMerchantCategory(merchant: String, category: String)

    @Insert suspend fun insertRule(rule: CategoryRule): Long
    @Query("SELECT * FROM category_rules ORDER BY name") fun getRules(): Flow<List<CategoryRule>>
    @Query("SELECT * FROM category_rules") suspend fun getRulesOnce(): List<CategoryRule>
    @Query("DELETE FROM category_rules WHERE id = :id") suspend fun deleteRule(id: Long)
}
