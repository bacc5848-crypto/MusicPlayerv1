package com.example.musicplayer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.musicplayer.ui.MainViewModel

@Composable
fun EqualizerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val effects = viewModel.musicController.audioEffects
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()

    LaunchedEffect(isPlaying, currentSong?.id) {
        if (isPlaying && currentSong != null && !effects.isAvailable) {
            effects.attachToSession(0)
        }
    }

    val bandsCount = effects.getNumberOfBands().toInt()
    val range = effects.getBandLevelRange()
    val presets = remember(effects.isAvailable) { effects.getPresets() }
    var bandLevels by remember(effects.isAvailable) {
        mutableStateOf(List(bandsCount) { effects.getBandLevel(it.toShort()).toFloat() })
    }
    var bassLevel by remember(effects.isAvailable) {
        mutableFloatStateOf(effects.getBassBoostStrength().toFloat())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Equalizer", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        }

        if (!effects.isAvailable) {
            Text(
                "Start playing a song to activate the hardware equalizer.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            if (presets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(
                        items = presets,
                        key = { index, _ -> index },
                        contentType = { _, _ -> "preset" }
                    ) { index, name ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                effects.usePreset(index.toShort())
                                bandLevels = List(bandsCount) { effects.getBandLevel(it.toShort()).toFloat() }
                            },
                            label = { Text(name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            bandLevels.forEachIndexed { index, level ->
                Text("${effects.getCenterFreq(index.toShort())} Hz", fontWeight = FontWeight.Medium)
                Slider(
                    value = level,
                    onValueChange = {
                        val updated = bandLevels.toMutableList()
                        updated[index] = it
                        bandLevels = updated
                        effects.setBandLevel(index.toShort(), it.toInt().toShort())
                    },
                    valueRange = range.first.toFloat()..range.second.toFloat()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Bass Boost (${(bassLevel / 10).toInt()}%)", fontWeight = FontWeight.Medium)
            Slider(
                value = bassLevel,
                onValueChange = {
                    bassLevel = it
                    effects.setBassBoostStrength(it.toInt().toShort())
                },
                valueRange = 0f..1000f
            )
        }
    }
}
