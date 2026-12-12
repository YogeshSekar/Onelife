package com.onelife.tasks.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.onelife.tasks.core.database.dao.ImportStateDao
import com.onelife.tasks.core.database.dao.TaskDao
import com.onelife.tasks.core.database.entity.ImportStateEntity
import com.onelife.tasks.core.database.entity.TaskEntity

@Database(entities = [TaskEntity::class, ImportStateEntity::class], version = 1, exportSchema = true)
abstract class OneLifeDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun importStateDao(): ImportStateDao

    companion object {
        @Volatile private var instance: OneLifeDatabase? = null

        fun get(context: Context): OneLifeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                OneLifeDatabase::class.java,
                "onelife.db"
            ).build().also { instance = it }
        }
    }
}
