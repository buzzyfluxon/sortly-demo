package com.sortly.app.data

import android.content.Context
import com.sortly.app.core.Category

class CategoryOverrides(ctx: Context) {
    private val dao = SortlyDatabase.get(ctx).categoryOverrides()
    private val legacy = ctx.getSharedPreferences("category_overrides", Context.MODE_PRIVATE)

    fun all(): Map<String, Category> {
        migrateLegacy()
        return dao.all().mapNotNull { row ->
            Category.entries.firstOrNull { it.name == row.category }?.let { row.address to it }
        }.toMap()
    }

    fun set(address: String, category: Category) {
        migrateLegacy()
        dao.put(CategoryOverrideEntity(address, category.name))
    }

    fun remove(address: String) {
        migrateLegacy()
        dao.remove(address)
    }

    private fun migrateLegacy() {
        val saved = legacy.all
        if (saved.isEmpty()) return
        for ((address, value) in saved) {
            if (value is String) dao.put(CategoryOverrideEntity(address, value))
        }
        legacy.edit().clear().apply()
    }
}
