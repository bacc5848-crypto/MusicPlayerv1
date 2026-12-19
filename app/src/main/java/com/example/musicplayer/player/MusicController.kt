package com.example.musicplayer.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicplayer.data.RepeatMode
import com.example.musicplayer.data.Song
import kotlinx.coroutines.guava.await

class MusicController(context: Context) {
    private val appContext = context.applicationContext
    var controller: MediaController? = null
        private set

    val audioEffects = AudioEffectsManager()

    suspend fun connect(onListenerReady: (Player) -> Unit) {
        if (controller != null) return
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, MusicService::class.java)
        )
        val mediaController = MediaController.Builder(appContext, sessionToken)
            .buildAsync()
            .await()
        controller = mediaController
        onListenerReady(mediaController)
    }

    fun disconnect() {
        audioEffects.release()
        controller?.release()
        controller = null
    }

    fun songToMediaItem(song: Song): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setArtworkUri(song.albumArtUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun setQueueAndPlay(songs: List<Song>, startIndex: Int, startPositionMs: Long = 0L, playWhenReady: Boolean = true) {
        val ctrl = controller ?: return
        val items = songs.map { songToMediaItem(it) }
        ctrl.setMediaItems(items, startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)), startPositionMs)
        ctrl.prepare()
        ctrl.playWhenReady = playWhenReady
    }

    fun setRepeatMode(mode: RepeatMode) {
        controller?.repeatMode = when (mode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setShuffle(enabled: Boolean) {
        controller?.shuffleModeEnabled = enabled
    }

    fun setPlaybackSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed.coerceIn(0.5f, 2.0f))
    }
}
