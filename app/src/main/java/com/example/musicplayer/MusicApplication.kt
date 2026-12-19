package com.example.musicplayer

import android.app.Application
import com.example.musicplayer.data.MusicDatabase
import com.example.musicplayer.data.PreferencesManager

class MusicApplication : Application() {
    val database by lazy { MusicDatabase.getDatabase(this) }
    val preferences by lazy { PreferencesManager(this) }
}
