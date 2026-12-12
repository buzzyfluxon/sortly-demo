package com.sortly.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(onStart: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val soft = c.primary.copy(alpha = 0.12f)
            drawCircle(soft, size.width * 0.32f, Offset(0f, 0f))
            drawCircle(soft, size.width * 0.42f, Offset(size.width * 1.08f, size.height))
        }
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(28.dp), verticalArrangement = Arrangement.Center) {
            StepDots(0)
            Spacer(Modifier.height(24.dp))
            Canvas(Modifier.fillMaxWidth().height(220.dp)) { art(c.primary, c.surfaceVariant, c.background) }
            Spacer(Modifier.height(32.dp))
            Text(
                buildAnnotatedString {
                    append("Sor")
                    withStyle(SpanStyle(color = c.primary)) { append("tly") }
                },
                color = c.onBackground, fontSize = 56.sp, lineHeight = 64.sp, maxLines = 1, softWrap = false, fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(12.dp))
            Text("To sort your messages, Sortly needs to be your default SMS app and read your texts. " +
                "Everything stays on this phone.", style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            Button(onClick = onStart, modifier = Modifier.height(60.dp).pressScale(), contentPadding = PaddingValues(start = 32.dp, end = 24.dp)) {
                Text("Set as default", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }
    }
}

private fun DrawScope.art(accent: androidx.compose.ui.graphics.Color, soft: androidx.compose.ui.graphics.Color,
                          base: androidx.compose.ui.graphics.Color) {
    val u = size.height / 220f
    fun at(x: Float, y: Float) = Offset(center.x + x * u, y * u)
    drawOval(soft.copy(alpha = 0.6f), at(-145f, 20f), Size(290 * u, 190 * u))
    rotate(10f, at(0f, 110f)) {
        drawRoundRect(base, at(-60f, 20f), Size(120 * u, 180 * u), CornerRadius(18 * u))
        drawRoundRect(accent, at(-60f, 20f), Size(120 * u, 180 * u), CornerRadius(18 * u), style = Stroke(4 * u))
        listOf(Triple(48f, 84f, 18f), Triple(74f, 54f, 18f), Triple(116f, 84f, 28f)).forEach { (y, w, h) ->
            drawRoundRect(accent, at(-44f, y), Size(w * u, h * u), CornerRadius(6 * u))
        }
    }
    drawCircle(accent, 32 * u, at(62f, 160f))
    drawLine(base, at(49f, 160f), at(58f, 170f), 6 * u, StrokeCap.Round)
    drawLine(base, at(58f, 170f), at(76f, 151f), 6 * u, StrokeCap.Round)
    drawLine(accent, at(-112f, 50f), at(-90f, 58f), 5 * u, StrokeCap.Round)
    drawLine(accent, at(-90f, 24f), at(-78f, 42f), 5 * u, StrokeCap.Round)
}
