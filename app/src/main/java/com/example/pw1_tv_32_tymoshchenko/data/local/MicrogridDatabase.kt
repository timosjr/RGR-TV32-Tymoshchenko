package com.example.pw1_tv_32_tymoshchenko.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MicrogridEntity::class,
        UserAccountEntity::class,
        MicrogridSiteEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MicrogridDatabase : RoomDatabase() {
    abstract fun microgridDao(): MicrogridDao

    companion object {
        @Volatile
        private var INSTANCE: MicrogridDatabase? = null

        fun getDatabase(context: Context): MicrogridDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MicrogridDatabase::class.java,
                    "microgrid_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}