package com.sortly.app.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.sortly.app.core.ReminderPhase
import com.sortly.app.core.ReminderSchedule
import com.sortly.app.data.ReminderEntity
import com.sortly.app.data.dueDate
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    fun schedule(ctx: Context, item: ReminderEntity) {
        val due = item.dueDate ?: return
        val work = WorkManager.getInstance(ctx.applicationContext)
        val now = LocalDateTime.now()
        for (phase in ReminderPhase.entries) {
            val name = "reminder-${item.id}-${phase.name}"
            val trigger = ReminderSchedule.triggerAt(due, phase, now)
            if (trigger == null) {
                work.cancelUniqueWork(name)
                continue
            }
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(Duration.between(now, trigger).toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(ReminderWorker.KEY_ID to item.id, ReminderWorker.KEY_PHASE to phase.name))
                .build()
            work.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
