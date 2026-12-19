package com.example.musicplayer.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

class AudioEffectsManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    var isAvailable: Boolean = false
        private set

    fun attachToSession(audioSessionId: Int) {
        release()
        if (audioSessionId == 0) return
        try {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            isAvailable = true
        } catch (_: Exception) {
            isAvailable = false
        }
    }

    fun getNumberOfBands(): Short = equalizer?.numberOfBands ?: 0

    fun getBandLevelRange(): Pair<Short, Short> {
        val range = equalizer?.bandLevelRange
        return if (range != null && range.size >= 2) Pair(range[0], range[1]) else Pair(-1500, 1500)
    }

    fun getCenterFreq(band: Short): Int = (equalizer?.getCenterFreq(band) ?: 0) / 1000

    fun getBandLevel(band: Short): Short = equalizer?.getBandLevel(band) ?: 0

    fun setBandLevel(band: Short, level: Short) {
        runCatching { equalizer?.setBandLevel(band, level) }
    }

    fun getPresets(): List<String> {
        val eq = equalizer ?: return emptyList()
        val count = eq.numberOfPresets.toInt()
        return (0 until count).map { eq.getPresetName(it.toShort()) }
    }

    fun usePreset(presetIndex: Short) {
        runCatching { equalizer?.usePreset(presetIndex) }
    }

    fun getBassBoostStrength(): Short = bassBoost?.roundedStrength ?: 0

    fun setBassBoostStrength(strength: Short) {
        runCatching { bassBoost?.setStrength(strength.coerceIn(0, 1000)) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        isAvailable = false
    }
}
