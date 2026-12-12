package com.sortly.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sortly.app.core.AmountFormat
import com.sortly.app.core.MonthSummary
import com.sortly.app.core.SpendDirection
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d MMM")

@Composable
fun MoneyScreen(summary: MonthSummary, canGoNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val monthName = summary.month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Title("Money")
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Pill("\u2039 Previous", false, onPrevious)
                Text("$monthName ${summary.month.year}", style = MaterialTheme.typography.titleMedium)
                if (canGoNext) Pill("Next \u203A", false, onNext) else Spacer(Modifier.width(80.dp))
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        Triple(Icons.Rounded.AccountBalanceWallet, "Spent", summary.spent),
                        Triple(Icons.Rounded.CurrencyRupee, "Received", summary.received),
                    ).forEach { (icon, label, value) ->
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            FlowerBadge(icon, size = 52.dp)
                            Column(Modifier.padding(start = 10.dp)) {
                                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(AmountFormat.rupees(value), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (summary.topMerchants.isNotEmpty()) {
            item { Text("Where it went", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            val largest = summary.topMerchants.first().total
            items(summary.topMerchants, key = { it.merchant }) { m ->
                val grow = remember(m.merchant) { Animatable(0f) }
                LaunchedEffect(m.total) { grow.animateTo((m.total / largest).toFloat().coerceIn(0.02f, 1f), tween(600)) }
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.merchant, style = MaterialTheme.typography.bodyLarge)
                        Text(AmountFormat.rupees(m.total), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(8.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxWidth(grow.value).height(8.dp)
                            .clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                }
            }
        }
        item { Text("Recent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (summary.recent.isEmpty()) {
            item { EmptyState(Icons.Rounded.Receipt, "Nothing to show here", "No bank messages found for this month.") }
        }
        items(summary.recent) { t ->
            val sign = if (t.direction == SpendDirection.DEBIT) "-" else "+"
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(t.merchant, style = MaterialTheme.typography.bodyLarge)
                    Text(t.date.format(dayFormat), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("$sign${AmountFormat.rupees(t.amount)}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                    color = if (t.direction == SpendDirection.DEBIT) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary)
            }
        }
    }
}
