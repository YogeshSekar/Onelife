package com.onelife.tasks.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.onelife.tasks.core.database.entity.ImportStateEntity

@Dao
interface ImportStateDao {
    @Query("SELECT * FROM import_state WHERE source = :source LIMIT 1")
    suspend fun get(source: String): ImportStateEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(state: ImportStateEntity)
}
