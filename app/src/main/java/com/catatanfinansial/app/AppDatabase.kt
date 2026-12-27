package com.catatanfinansial.app

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
entities = [
Transaction::class
],
version = 1,
exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

abstract fun transactionDao(): TransactionDao

companion object {

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {

        return INSTANCE ?: synchronized(this) {

            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "finance_database"
            )
                .build()

            INSTANCE = instance

            instance
        }
    }
}

}
