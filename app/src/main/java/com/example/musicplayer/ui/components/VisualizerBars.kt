package com.example.musicplayer.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VisualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 5
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForeground by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isAppForeground = event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shouldAnimate = isPlaying && isAppForeground
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastTime = withFrameMillis { it }
        while (shouldAnimate) {
            withFrameMillis { frameTime ->
                val delta = (frameTime - lastTime).coerceAtLeast(0L)
                lastTime = frameTime
                phase += delta * 0.006f
            }
        }
    }

    val totalWidth = (barCount * 8).dp
    Spacer(
        modifier = modifier
            .width(totalWidth)
            .height(28.dp)
            .drawBehind {
                val barWidth = 4.dp.toPx()
                val gap = 4.dp.toPx()
                val maxH = size.height
                for (i in 0 until barCount) {
                    val fraction = if (shouldAnimate) {
                        0.22f + 0.78f * abs(sin(phase + i * 0.9f))
                    } else {
                        0.18f
                    }
                    val h = maxH * fraction
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(i * (barWidth + gap), maxH - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
    )
}
