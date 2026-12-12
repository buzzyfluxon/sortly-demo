package com.sortly.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sortly.app.core.DeliveryStage
import com.sortly.app.core.ReminderGroup
import com.sortly.app.core.ReminderRules
import com.sortly.app.data.ReminderEntity
import com.sortly.app.data.dueDate
import com.sortly.app.data.kindValue
import com.sortly.app.data.stageValue
import com.sortly.app.data.updatedDate
import java.time.LocalDate

private enum class ReminderFilter(val label: String, val group: ReminderGroup?) {
    ALL("All", null),
    BILLS("Bills", ReminderGroup.BILLS),
    TRAVEL("Travel", ReminderGroup.TRAVEL),
    DELIVERIES("Deliveries", ReminderGroup.DELIVERIES),
}

private const val WEEK_DAYS = 6L

@Composable
fun RemindersScreen(items: List<ReminderEntity>, onOpenTrip: (Long) -> Unit) {
    val today = remember { LocalDate.now() }
    var filter by remember { mutableStateOf(ReminderFilter.ALL) }
    val visible = remember(items) {
        items.filter { ReminderRules.isVisible(it.kindValue, it.stageValue, it.dueDate, it.updatedDate, today) }
            .sortedBy { (it.dueDate ?: it.updatedDate).toEpochDay() }
    }
    val upcoming = visible.filter { it.stageValue != DeliveryStage.DELIVERED }
    val todayCount = upcoming.count { daysUntil(it, today) == 0L }
    val weekCount = upcoming.count { (daysUntil(it, today) ?: -1L) in 0L..WEEK_DAYS }
    val shown = visible.filter { filter.group == null || it.kindValue.group == filter.group }
    val thisWeek = shown.filter { (daysUntil(it, today) ?: 0L) <= WEEK_DAYS }
    val later = shown.filter { (daysUntil(it, today) ?: 0L) > WEEK_DAYS }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Title("Reminders")
            Text(
                "$todayCount today \u00B7 $weekCount this week, all built from your SMS",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReminderFilter.entries.forEach { f ->
                Pill(f.label, filter == f) { filter = f }
            }
        }
        if (shown.isEmpty()) {
            EmptyState(Icons.Rounded.NotificationsActive, "No reminders yet", "Bills, trips and deliveries show up here as their messages arrive.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                section("This week", thisWeek, today, onOpenTrip)
                section("Later", later, today, onOpenTrip)
            }
        }
    }
}

private fun daysUntil(item: ReminderEntity, today: LocalDate): Long? =
    item.dueDate?.let { ReminderRules.daysUntil(it, today) }

private fun LazyListScope.section(
    title: String,
    list: List<ReminderEntity>,
    today: LocalDate,
    onOpenTrip: (Long) -> Unit,
) {
    if (list.isEmpty()) return
    item(key = "header-$title") {
        Text(
            title,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
    items(list, key = { it.id }) { ReminderCard(it, today, onOpenTrip) }
}
