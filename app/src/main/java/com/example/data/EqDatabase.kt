package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [EqPresetEntity::class], version = 1, exportSchema = false)
abstract class EqDatabase : RoomDatabase() {
    abstract fun eqPresetDao(): EqPresetDao

    companion object {
        @Volatile
        private var instance: EqDatabase? = null

        fun getInstance(context: Context): EqDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EqDatabase::class.java,
                    "sonic31_presets.db"
                ).build().also { instance = it }
            }
    }
}
