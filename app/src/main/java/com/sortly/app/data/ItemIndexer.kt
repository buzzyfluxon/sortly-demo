package com.sortly.app.data

import android.content.Context
import com.sortly.app.core.Category
import com.sortly.app.core.Classifier
import com.sortly.app.core.ItemExtractor
import com.sortly.app.core.ReminderKind
import com.sortly.app.reminders.ReminderScheduler
import java.time.Instant
import java.time.ZoneId

class ItemIndexer(private val ctx: Context) {
    private val db = SortlyDatabase.get(ctx)
    private val prefs = ctx.getSharedPreferences("indexing", Context.MODE_PRIVATE)

    fun indexMessage(messageId: Long, address: String, body: String, dateMillis: Long) {
        if (Classifier.classify(address, body) == Category.SPAM) return
        val received = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val parsed = ItemExtractor.extract(address, body, received) ?: return
        val existing = db.reminders().find(parsed.key)
        val isTrip = parsed.kind == ReminderKind.TRAIN || parsed.kind == ReminderKind.FLIGHT
        if (existing == null && isTrip && parsed.dueDay == null) return
        val saved = parsed.toEntity(existing, messageId, address, dateMillis)
        val id = db.reminders().upsert(saved)
        parsed.updateLabel?.let { db.itemUpdates().add(ItemUpdateEntity(itemKey = parsed.key, label = it, at = dateMillis, messageId = messageId)) }
        ReminderScheduler.schedule(ctx, saved.copy(id = id))
    }

    fun resetIndexing() = prefs.edit().putBoolean(INDEXED, false).apply()

    fun indexExistingOnce(repo: SmsRepository) {
        if (prefs.getBoolean(INDEXED, false)) return
        for (m in repo.inbox()) indexMessage(m.id, m.address, m.body, m.date)
        prefs.edit().putBoolean(INDEXED, true).apply()
    }

    private companion object {
        const val INDEXED = "existing_indexed"
    }
}
