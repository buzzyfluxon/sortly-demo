package com.sortly.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

fun Modifier.enter(key: Any?): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24f * density
    }
}
