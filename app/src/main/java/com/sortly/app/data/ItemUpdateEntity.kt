package com.sortly.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "item_updates", indices = [Index(value = ["itemKey", "label"], unique = true)])
data class ItemUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemKey: String,
    val label: String,
    val at: Long,
    val messageId: Long,
)
