package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.DocumentEntity

@Database(entities = [DocumentEntity::class], version = 1, exportSchema = false)
@TypeConverters(VectorConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "docuassist_database"
                )
                .fallbackToDestructiveMigration() // Simple migration for app updates
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
