package com.sortly.app.ui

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
            Text("Money", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPrevious) { Text("\u2039 Previous") }
                Text("$monthName ${summary.month.year}", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onNext, enabled = canGoNext) { Text("Next \u203A") }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Spent", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(AmountFormat.rupees(summary.spent), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Received", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(AmountFormat.rupees(summary.received), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (summary.topMerchants.isNotEmpty()) {
            item { Text("Where it went", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            val largest = summary.topMerchants.first().total
            items(summary.topMerchants, key = { it.merchant }) { m ->
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.merchant, style = MaterialTheme.typography.bodyLarge)
                        Text(AmountFormat.rupees(m.total), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(8.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxWidth((m.total / largest).toFloat().coerceIn(0.02f, 1f)).height(8.dp)
                            .clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                }
            }
        }
        item { Text("Recent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (summary.recent.isEmpty()) {
            item { Text("No bank messages found for this month.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
