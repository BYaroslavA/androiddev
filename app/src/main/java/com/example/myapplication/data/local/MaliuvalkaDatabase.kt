package com.example.myapplication.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [BoardEntity::class, ShapeEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(DrawingConverters::class)
abstract class MaliuvalkaDatabase : RoomDatabase() {

    abstract fun drawingDao(): DrawingDao

    companion object {
        @Volatile
        private var instance: MaliuvalkaDatabase? = null

        fun getInstance(context: Context): MaliuvalkaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaliuvalkaDatabase::class.java,
                    "maliuvalka_db"
                ).build().also { instance = it }
            }
        }
    }
}
