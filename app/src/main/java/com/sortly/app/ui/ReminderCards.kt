package com.sortly.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sortly.app.core.AmountFormat
import com.sortly.app.core.DeliveryStage
import com.sortly.app.core.ReminderFormat
import com.sortly.app.core.ReminderKind
import com.sortly.app.core.ReminderRules
import com.sortly.app.data.ReminderEntity
import com.sortly.app.data.departureTime
import com.sortly.app.data.dueDate
import com.sortly.app.data.kindValue
import com.sortly.app.data.stageValue
import com.sortly.app.ui.theme.BillAmber
import com.sortly.app.ui.theme.DeliveryLavender
import com.sortly.app.ui.theme.Ink
import com.sortly.app.ui.theme.TravelPink
import java.time.LocalDate

private const val SEPARATOR = " \u00B7 "

@Composable
fun ReminderCard(item: ReminderEntity, today: LocalDate, onOpenTrip: (Long) -> Unit) {
    when (item.kindValue) {
        ReminderKind.BILL, ReminderKind.RECHARGE -> BillCard(item, today)
        ReminderKind.DELIVERY -> DeliveryCard(item)
        ReminderKind.TRAIN, ReminderKind.FLIGHT -> TripCard(item, onOpenTrip)
    }
}

@Composable
private fun CardShell(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
    ) {
        val tap = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        Column(tap.padding(16.dp), content = content)
    }
}

@Composable
private fun IconBadge(icon: ImageVector, color: Color) {
    FlowerBadge(icon, color, 48.dp, Ink)
}

@Composable
private fun DueBadge(text: String) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(BillAmber).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BillCard(item: ReminderEntity, today: LocalDate) {
    val recharge = item.kindValue == ReminderKind.RECHARGE
    val due = item.dueDate
    val amount = item.amount?.let { AmountFormat.rupees(it) }
    val title = if (recharge) "${item.title} ends" else listOfNotNull(item.title, amount).joinToString(SEPARATOR)
    val parts = if (recharge) {
        listOfNotNull(due?.let { "Ends ${ReminderFormat.day(it)}" }, amount?.let { "last plan $it" })
    } else {
        listOfNotNull(due?.let { "Due ${ReminderFormat.day(it)}" }, item.lastFour?.let { "Card ending $it" })
    }
    val line = parts.joinToString(SEPARATOR)
    CardShell {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(if (recharge) Icons.Rounded.PhoneAndroid else Icons.Rounded.CurrencyRupee, BillAmber)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (due != null) {
                Spacer(Modifier.width(8.dp))
                DueBadge(ReminderRules.badge(ReminderRules.daysUntil(due, today)))
            }
        }
    }
}

@Composable
private fun DeliveryCard(item: ReminderEntity) {
    val stage = item.stageValue ?: DeliveryStage.ORDERED
    val due = item.dueDate
    val note = item.status?.let { "by $it" }
        ?: due?.takeIf { stage != DeliveryStage.DELIVERED }?.let { "expected ${ReminderFormat.day(it)}" }
    CardShell {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.LocalShipping, DeliveryLavender)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    listOfNotNull(item.subtitle, note).joinToString(SEPARATOR),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        StageProgress(stage)
    }
}

@Composable
private fun StageProgress(stage: DeliveryStage) {
    LinearProgressIndicator(
        progress = { (stage.ordinal + 1) / DeliveryStage.entries.size.toFloat() },
        modifier = Modifier.fillMaxWidth(),
    )
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        DeliveryStage.entries.forEach { s ->
            Text(
                s.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (s == stage) FontWeight.Bold else FontWeight.Normal,
                color = if (s == stage) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TripCard(item: ReminderEntity, onOpenTrip: (Long) -> Unit) {
    val flight = item.kindValue == ReminderKind.FLIGHT
    val seatText = if (flight) item.seat else listOfNotNull(item.coach?.let { "Coach $it" }, item.seat?.let { "Seat $it" })
        .joinToString(SEPARATOR).ifEmpty { null }
    val line = listOfNotNull(
        item.departureTime?.let { ReminderFormat.dayTime(it) },
        seatText,
        item.gate?.let { "Gate $it" },
    ).joinToString(SEPARATOR)
    CardShell(onClick = { onOpenTrip(item.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(if (flight) Icons.Rounded.Flight else Icons.Rounded.Train, TravelPink)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(item.title, item.route).joinToString(SEPARATOR),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("\u203A", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
