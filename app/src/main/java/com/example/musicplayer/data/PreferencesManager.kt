package com.example.musicplayer.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("music_player_prefs", Context.MODE_PRIVATE)

    var lastSongId: Long
        get() = prefs.getLong("last_song_id", -1L)
        set(value) = prefs.edit().putLong("last_song_id", value).apply()

    var lastPosition: Long
        get() = prefs.getLong("last_position", 0L)
        set(value) = prefs.edit().putLong("last_position", value).apply()

    var queueIds: List<Long>
        get() {
            val raw = prefs.getString("queue_ids", "") ?: ""
            if (raw.isBlank()) return emptyList()
            return raw.split(",").mapNotNull { it.toLongOrNull() }
        }
        set(value) {
            prefs.edit().putString("queue_ids", value.joinToString(",")).apply()
        }

    var isShuffle: Boolean
        get() = prefs.getBoolean("is_shuffle", false)
        set(value) = prefs.edit().putBoolean("is_shuffle", value).apply()

    var repeatMode: RepeatMode
        get() {
            val name = prefs.getString("repeat_mode", RepeatMode.OFF.name) ?: RepeatMode.OFF.name
            return runCatching { RepeatMode.valueOf(name) }.getOrDefault(RepeatMode.OFF)
        }
        set(value) = prefs.edit().putString("repeat_mode", value.name).apply()

    var themeMode: ThemeMode
        get() {
            val name = prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name
            return runCatching { ThemeMode.valueOf(name) }.getOrDefault(ThemeMode.DARK)
        }
        set(value) = prefs.edit().putString("theme_mode", value.name).apply()

    var accentColorHex: Long
        get() = prefs.getLong("accent_color_hex", 0xFF4DA3FF)
        set(value) = prefs.edit().putLong("accent_color_hex", value).apply()

    var playbackSpeed: Float
        get() = prefs.getFloat("playback_speed", 1.0f)
        set(value) = prefs.edit().putFloat("playback_speed", value).apply()
}
