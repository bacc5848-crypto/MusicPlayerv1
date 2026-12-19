package com.example.musicplayer.ui.components

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter

@Composable
fun VinylRecord(
    albumArtUri: Uri?,
    isPlaying: Boolean,
    dominantColor: Color,
    size: Dp,
    showTonearm: Boolean = true,
    modifier: Modifier = Modifier
) {
    var rotationAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastTime = withFrameMillis { it }
        while (isPlaying) {
            withFrameMillis { frameTime ->
                val deltaMs = (frameTime - lastTime).coerceAtLeast(0L)
                lastTime = frameTime
                rotationAngle = (rotationAngle + deltaMs * 0.045f) % 360f
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "tonearm"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.92f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            dominantColor.copy(alpha = 0.45f),
                            dominantColor.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(size * 0.88f)
                .shadow(16.dp, CircleShape, ambientColor = dominantColor, spotColor = dominantColor)
                .graphicsLayer {
                    rotationZ = rotationAngle
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)

                drawCircle(
                    color = Color(0xFF0B0D12),
                    radius = radius,
                    center = center
                )

                for (i in 1..10) {
                    val grooveRadius = radius * (0.44f + i * 0.052f)
                    drawCircle(
                        color = Color(0xFF1F2430),
                        radius = grooveRadius,
                        center = center,
                        style = Stroke(width = 1.2f)
                    )
                }

                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.09f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    radius = radius * 0.98f,
                    center = center
                )
            }

            val labelSize = size * 0.88f * 0.42f
            val painter = rememberAsyncImagePainter(model = albumArtUri)
            Box(
                modifier = Modifier
                    .size(labelSize)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(dominantColor, Color(0xFF1E293B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (albumArtUri != null) {
                    Image(
                        painter = painter,
                        contentDescription = "Album art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (albumArtUri == null || painter.state is AsyncImagePainter.State.Error) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(labelSize * 0.5f)
                    )
                }
            }

            Canvas(modifier = Modifier.size(size * 0.07f)) {
                val r = this.size.minDimension / 2f
                drawCircle(color = Color(0xFFD1D5DB), radius = r)
                drawCircle(color = Color(0xFF0E1320), radius = r * 0.5f)
            }
        }

        if (showTonearm) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.86f, 0.14f)
                        rotationZ = tonearmAngle
                    }
            ) {
                val pivot = Offset(this.size.width * 0.86f, this.size.height * 0.14f)
                val elbow = Offset(this.size.width * 0.78f, this.size.height * 0.38f)
                val head = Offset(this.size.width * 0.67f, this.size.height * 0.46f)

                drawCircle(color = Color(0xFF94A3B8), radius = 14f, center = pivot)
                drawCircle(color = Color(0xFF1E293B), radius = 7f, center = pivot)

                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = pivot,
                    end = elbow,
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = elbow,
                    end = head,
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = dominantColor, radius = 9f, center = head)
            }
        }
    }
}
