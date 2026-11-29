package com.expensetracker.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Transaction::class, CategoryRule::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "expense_tracker.db")
                    .addMigrations(object : androidx.room.migration.Migration(2, 3) {
                        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                            db.execSQL("ALTER TABLE category_rules ADD COLUMN logo TEXT NOT NULL DEFAULT '🏷️'")
                            db.execSQL("ALTER TABLE category_rules ADD COLUMN exact INTEGER NOT NULL DEFAULT 0")
                        }
                    })
                    .build().also { INSTANCE = it }
            }
    }
}
