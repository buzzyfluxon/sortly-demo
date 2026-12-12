package com.sortly.app.data

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Trashed(val key: String, val address: String, val body: String, val date: Long, val type: Int, val deletedAt: Long)

object Trash {
    private const val KEEP_MS = 30L * 24 * 60 * 60 * 1000
    val lastDeleted = MutableStateFlow<List<String>>(emptyList())

    private fun file(ctx: Context) = File(ctx.filesDir, "trash.json")

    @Synchronized
    fun all(ctx: Context): List<Trashed> {
        val text = runCatching { file(ctx).readText() }.getOrDefault("[]")
        val array = runCatching { JSONArray(text) }.getOrDefault(JSONArray())
        val cutoff = System.currentTimeMillis() - KEEP_MS
        return (0 until array.length()).map { array.getJSONObject(it) }.map {
            Trashed(it.getString("key"), it.getString("address"), it.getString("body"),
                it.getLong("date"), it.getInt("type"), it.getLong("deletedAt"))
        }.filter { it.deletedAt > cutoff }
    }

    private fun save(ctx: Context, items: List<Trashed>) {
        val array = JSONArray()
        items.forEach {
            array.put(JSONObject().put("key", it.key).put("address", it.address).put("body", it.body)
                .put("date", it.date).put("type", it.type).put("deletedAt", it.deletedAt))
        }
        val temp = File(ctx.filesDir, "trash.tmp")
        temp.writeText(array.toString())
        check(temp.renameTo(file(ctx))) { "Could not save recycle bin" }
    }

    @Synchronized
    fun move(ctx: Context, selection: String, args: Array<String>?, undoable: Boolean = true) {
        val now = System.currentTimeMillis()
        val ids = ArrayList<Long>()
        val items = ArrayList<Trashed>()
        val columns = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE)
        ctx.contentResolver.query(Telephony.Sms.CONTENT_URI, columns, selection, args, null)?.use { c ->
            while (c.moveToNext()) {
                ids += c.getLong(0)
                items += Trashed("${c.getLong(0)}-$now", c.getString(1).orEmpty(), c.getString(2).orEmpty(),
                    c.getLong(3), c.getInt(4), now)
            }
        }
        if (items.isEmpty()) return
        save(ctx, items + all(ctx))
        ids.forEach { ctx.contentResolver.delete(Telephony.Sms.CONTENT_URI, "_id = ?", arrayOf(it.toString())) }
        if (undoable) lastDeleted.value = items.map { it.key }
    }

    @Synchronized
    fun restore(ctx: Context, keys: List<String>) {
        val (back, rest) = all(ctx).partition { it.key in keys }
        val failed = back.filter {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, it.address); put(Telephony.Sms.BODY, it.body)
                put(Telephony.Sms.DATE, it.date); put(Telephony.Sms.TYPE, it.type); put(Telephony.Sms.READ, 1)
            }
            ctx.contentResolver.insert(Telephony.Sms.CONTENT_URI, values) == null
        }
        save(ctx, rest + failed)
    }

    @Synchronized
    fun remove(ctx: Context, keys: List<String>) = save(ctx, all(ctx).filterNot { it.key in keys })
}
