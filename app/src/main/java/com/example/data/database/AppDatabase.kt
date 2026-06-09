package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.Boleto
import com.example.data.model.Client
import com.example.data.model.DamageEntry
import com.example.data.model.Order
import com.example.data.model.StockEntry
import com.example.data.model.User

@Database(
    entities = [
        User::class,
        Client::class,
        StockEntry::class,
        Order::class,
        Boleto::class,
        DamageEntry::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun clientDao(): ClientDao
    abstract fun stockDao(): StockDao
    abstract fun orderDao(): OrderDao
    abstract fun boletoDao(): BoletoDao
    abstract fun damageEntryDao(): DamageEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bigpao_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
