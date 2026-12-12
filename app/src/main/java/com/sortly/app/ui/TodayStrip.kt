package com.sortly.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortly.app.data.TodayItem
import com.sortly.app.data.TodayKind
import com.sortly.app.ui.theme.BillAmber
import com.sortly.app.ui.theme.DeliveryLavender
import com.sortly.app.ui.theme.Ink
import com.sortly.app.ui.theme.TravelPink

private fun cardColor(kind: TodayKind): Color = when (kind) {
    TodayKind.BILL -> BillAmber
    TodayKind.DELIVERY -> DeliveryLavender
    TodayKind.TRAVEL -> TravelPink
}

@Composable
fun TodayStrip(entries: List<TodayItem>) {
    if (entries.isEmpty()) return
    Column(Modifier.padding(top = 4.dp, bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(if (entries.size == 1) "1 thing needs you" else "${entries.size} things need you",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries, key = { it.id }) { item ->
                Column(Modifier.width(220.dp).clip(RoundedCornerShape(24.dp)).background(cardColor(item.kind)).padding(16.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    Text(item.headline, style = MaterialTheme.typography.headlineLarge, color = Ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = Ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
