package com.onelife.tasks.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "import_state")
data class ImportStateEntity(
    @PrimaryKey val source: String,
    val importedAt: Long,
    val legacyChecksum: String?,
    val legacyCount: Int
)
