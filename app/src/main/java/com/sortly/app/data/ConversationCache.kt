package com.sortly.app.data

import android.content.Context
import com.sortly.app.core.Category
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

class ConversationCache(ctx: Context) {
    private val file = File(ctx.filesDir, "conversations.json")

    fun load(): List<Conversation> = runCatching {
        val rows = JSONArray(file.readText())
        List(rows.length()) { i ->
            val o = rows.getJSONObject(i)
            Conversation(o.getLong("t"), o.getString("a"), o.getString("n"), o.getString("s"),
                o.getLong("d"), o.getInt("u"), Category.valueOf(o.getString("c")))
        }
    }.getOrDefault(emptyList())

    fun save(list: List<Conversation>) {
        runCatching {
            val rows = JSONArray()
            list.forEach {
                rows.put(JSONObject().put("t", it.threadId).put("a", it.address).put("n", it.name)
                    .put("s", it.snippet).put("d", it.date).put("u", it.unread).put("c", it.category.name))
            }
            file.writeText(rows.toString())
        }
    }
}
