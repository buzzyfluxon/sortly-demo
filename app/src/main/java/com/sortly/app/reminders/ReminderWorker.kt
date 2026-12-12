package com.sortly.app.reminders

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.sortly.app.Notifier
import com.sortly.app.core.DeliveryStage
import com.sortly.app.core.ReminderPhase
import com.sortly.app.core.ReminderText
import com.sortly.app.data.SortlyDatabase
import com.sortly.app.data.dueDate
import com.sortly.app.data.kindValue
import java.time.LocalDate

class ReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val id = inputData.getLong(KEY_ID, -1L)
        val phase = ReminderPhase.entries.firstOrNull { it.name == inputData.getString(KEY_PHASE) } ?: return Result.success()
        val item = SortlyDatabase.get(applicationContext).reminders().byId(id) ?: return Result.success()
        val due = item.dueDate ?: return Result.success()
        if (item.stage == DeliveryStage.DELIVERED.name) return Result.success()
        val today = LocalDate.now()
        val expectedDue = if (phase == ReminderPhase.DAY_BEFORE) today.plusDays(1) else today
        if (due != expectedDue) return Result.success()
        val message = ReminderText.compose(item.kindValue, item.title, item.amount, phase)
        Notifier.showReminder(applicationContext, id, message.title, message.body)
        return Result.success()
    }

    companion object {
        const val KEY_ID = "id"
        const val KEY_PHASE = "phase"
    }
}
