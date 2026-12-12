package com.sortly.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ReminderEntity::class, ItemUpdateEntity::class, CategoryOverrideEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SortlyDatabase : RoomDatabase() {
    abstract fun reminders(): ReminderDao
    abstract fun itemUpdates(): ItemUpdateDao
    abstract fun categoryOverrides(): CategoryOverrideDao

    companion object {
        @Volatile
        private var instance: SortlyDatabase? = null

        fun get(ctx: Context): SortlyDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(ctx.applicationContext, SortlyDatabase::class.java, "sortly.db")
                .build()
                .also { instance = it }
        }
    }
}
