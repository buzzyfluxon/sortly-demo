package com.sortly.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ItemUpdateDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun add(update: ItemUpdateEntity)

    @Query("SELECT * FROM item_updates WHERE itemKey = :key ORDER BY at ASC")
    fun forItem(key: String): List<ItemUpdateEntity>
}
