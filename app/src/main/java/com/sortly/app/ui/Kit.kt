package com.sortly.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.*

val Flower = GenericShape { size, _ ->
    for (i in 0..64) {
        val a = i * 2 * PI / 64
        val r = 0.46 + 0.04 * cos(8 * a)
        val x = (size.width * (0.5 + r * cos(a))).toFloat()
        val y = (size.height * (0.5 + r * sin(a))).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
fun FlowerBadge(icon: ImageVector, color: Color = MaterialTheme.colorScheme.primary, size: Dp = 56.dp,
          tint: Color = MaterialTheme.colorScheme.onPrimary) {
    Box(Modifier.size(size).background(color, Flower), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size / 2), tint = tint)
    }
}

@Composable
fun Title(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.headlineLarge.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize * 0.8f))
}

@Composable
fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (selected) c.primary else c.surfaceVariant, label = "pill")
    Surface(onClick = onClick, modifier = Modifier.pressScale(), shape = CircleShape, color = fill) {
        Text(label, Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
            color = if (selected) c.onPrimary else c.onSurface, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowerBadge(icon, size = 104.dp)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(detail, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FloatingBar(items: List<Pair<ImageVector, String>>, selected: Int, onSelect: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
        .shadow(12.dp, RoundedCornerShape(32.dp)).background(c.surface).padding(8.dp)) {
        items.forEachIndexed { i, (icon, label) ->
            val on = i == selected
            val fill by animateColorAsState(if (on) c.surfaceVariant else Color.Transparent, label = "tab")
            val pad by animateDpAsState(if (on) 18.dp else 8.dp, spring(dampingRatio = 0.55f), label = "width")
            val lift by animateFloatAsState(if (on) 1.15f else 1f, spring(dampingRatio = 0.4f), label = "icon")
            Column(Modifier.weight(1f).pressScale().clip(RoundedCornerShape(24.dp)).clickable { onSelect(i) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.clip(CircleShape).background(fill)
                    .padding(horizontal = pad, vertical = 4.dp)) {
                    Icon(icon, null, Modifier.graphicsLayer { scaleX = lift; scaleY = lift }, tint = if (on) c.primary else c.onSurfaceVariant)
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = if (on) c.primary else c.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun BackHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun WideButton(label: String, icon: ImageVector, onClick: () -> Unit, enabled: Boolean, filled: Boolean = false) {
    val body: @Composable RowScope.() -> Unit = {
        Icon(icon, null)
        Text(label, Modifier.padding(start = 12.dp))
    }
    val m = Modifier.fillMaxWidth().height(56.dp).pressScale()
    if (filled) Button(onClick, m, enabled, content = body) else OutlinedButton(onClick, m, enabled, content = body)
}
