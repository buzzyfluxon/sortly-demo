package com.sortly.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CategoryOverrideDao {
    @Query("SELECT * FROM category_overrides")
    fun all(): List<CategoryOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun put(row: CategoryOverrideEntity)

    @Query("DELETE FROM category_overrides WHERE address = :address")
    fun remove(address: String)
}
