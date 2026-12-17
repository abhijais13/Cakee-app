package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.CakeOrderDao
import com.example.data.local.dao.ExpenseDao
import com.example.data.local.entity.CakeOrderEntity
import com.example.data.local.entity.ExpenseEntity

@Database(
    entities = [CakeOrderEntity::class, ExpenseEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PoonamCakeDatabase : RoomDatabase() {
    abstract fun cakeOrderDao(): CakeOrderDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: PoonamCakeDatabase? = null

        fun getInstance(context: Context): PoonamCakeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PoonamCakeDatabase::class.java,
                    "poonam_cake.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
