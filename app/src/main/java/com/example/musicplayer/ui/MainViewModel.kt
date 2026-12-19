package com.example.musicplayer.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import com.example.musicplayer.MusicApplication
import com.example.musicplayer.data.*
import com.example.musicplayer.player.MusicController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MusicApplication
    private val dao = app.database.musicDao()
    val prefs = app.preferences
    val musicController = MusicController(application)

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TITLE)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.SONGS)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _isShuffle = MutableStateFlow(prefs.isShuffle)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(prefs.repeatMode)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(prefs.playbackSpeed)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _accentColor = MutableStateFlow(Color(prefs.accentColorHex))
    val accentColor: StateFlow<Color> = _accentColor.asStateFlow()

    private val _dominantColor = MutableStateFlow(Color(0xFF4DA3FF))
    val dominantColor: StateFlow<Color> = _dominantColor.asStateFlow()

    private val _sleepTimerOption = MutableStateFlow(SleepTimerOption.OFF)
    val sleepTimerOption: StateFlow<SleepTimerOption> = _sleepTimerOption.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var progressJob: Job? = null

    val playlists: StateFlow<List<PlaylistEntity>> = dao.getAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val playlistSongRefs: StateFlow<List<PlaylistSongCrossRef>> = dao.getAllPlaylistSongRefs()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val favoriteIds: StateFlow<Set<Long>> = dao.getFavoriteIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptySet())

    val filteredSongs: StateFlow<List<Song>> = combine(
        _allSongs, _searchQuery, _sortOption, _sortAscending
    ) { songs, query, sort, asc ->
        val filtered = if (query.isBlank()) songs else {
            songs.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
            }
        }
        val sorted = when (sort) {
            SortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortOption.ALBUM -> filtered.sortedBy { it.album.lowercase() }
            SortOption.DATE_ADDED -> filtered.sortedBy { it.dateAdded }
            SortOption.DURATION -> filtered.sortedBy { it.duration }
        }
        if (asc) sorted else sorted.reversed()
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        connectController()
    }

    private fun connectController() {
        viewModelScope.launch {
            musicController.connect { player ->
                musicController.setRepeatMode(_repeatMode.value)
                musicController.setShuffle(_isShuffle.value)
                musicController.setPlaybackSpeed(_playbackSpeed.value)

                player.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        _isPlaying.value = playing
                        if (playing) startProgressUpdater() else stopProgressUpdater()
                        saveState()
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val id = mediaItem?.mediaId?.toLongOrNull()
                        val song = _allSongs.value.find { it.id == id }
                        _currentSong.value = song
                        _duration.value = song?.duration ?: player.duration.coerceAtLeast(0L)
                        song?.let { extractDominantColor(it.albumArtUri) }
                        if (_sleepTimerOption.value == SleepTimerOption.END_OF_TRACK && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                            player.pause()
                            _sleepTimerOption.value = SleepTimerOption.OFF
                        }
                        saveState()
                    }
                })
                if (_allSongs.value.isNotEmpty()) restoreLastState()
            }
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            val scanned = MediaStoreScanner.scanAudioFiles(app)
            _allSongs.value = scanned
            restoreLastState()
        }
    }

    private fun restoreLastState() {
        val songs = _allSongs.value
        if (songs.isEmpty() || _currentSong.value != null) return
        val savedQueueIds = prefs.queueIds
        val restoredQueue = savedQueueIds.mapNotNull { id -> songs.find { it.id == id } }
        val activeQueue = if (restoredQueue.isNotEmpty()) restoredQueue else songs
        _queue.value = activeQueue

        val lastId = prefs.lastSongId
        val index = activeQueue.indexOfFirst { it.id == lastId }.takeIf { it >= 0 } ?: 0
        val song = activeQueue.getOrNull(index) ?: return
        _currentSong.value = song
        _duration.value = song.duration
        _currentPosition.value = prefs.lastPosition
        extractDominantColor(song.albumArtUri)
        musicController.setQueueAndPlay(activeQueue, index, prefs.lastPosition, playWhenReady = false)
    }

    private fun saveState() {
        prefs.lastSongId = _currentSong.value?.id ?: -1L
        prefs.lastPosition = _currentPosition.value
        prefs.queueIds = _queue.value.map { it.id }
        prefs.isShuffle = _isShuffle.value
        prefs.repeatMode = _repeatMode.value
    }

    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                musicController.controller?.let {
                    _currentPosition.value = it.currentPosition.coerceAtLeast(0L)
                    if (it.duration > 0) _duration.value = it.duration
                }
                delay(250)
            }
        }
    }

    private fun stopProgressUpdater() {
        progressJob?.cancel()
    }

    fun playSong(song: Song, songList: List<Song> = filteredSongs.value) {
        val list = if (songList.isEmpty()) listOf(song) else songList
        val index = list.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: 0
        _queue.value = list
        _currentSong.value = song
        _duration.value = song.duration
        extractDominantColor(song.albumArtUri)
        musicController.setQueueAndPlay(list, index, 0L, playWhenReady = true)
        saveState()
    }

    fun togglePlayPause() {
        val ctrl = musicController.controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun seekTo(positionMs: Long) {
        musicController.controller?.seekTo(positionMs)
        _currentPosition.value = positionMs
        saveState()
    }

    fun skipNext() {
        musicController.controller?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val ctrl = musicController.controller ?: return
        if (ctrl.currentPosition > 3000) ctrl.seekTo(0) else ctrl.seekToPreviousMediaItem()
    }

    fun toggleShuffle() {
        val next = !_isShuffle.value
        _isShuffle.value = next
        musicController.setShuffle(next)
        saveState()
    }

    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _repeatMode.value = next
        musicController.setRepeatMode(next)
        saveState()
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        prefs.playbackSpeed = speed
        musicController.setPlaybackSpeed(speed)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        _sleepTimerOption.value = option
        val minutes = option.minutes
        if (minutes != null && minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                delay(minutes * 60_000L)
                musicController.controller?.pause()
                _sleepTimerOption.value = SleepTimerOption.OFF
            }
        }
    }

    fun playNextInQueue(song: Song) {
        val ctrl = musicController.controller ?: return
        val currentList = _queue.value.toMutableList()
        val insertIndex = (ctrl.currentMediaItemIndex + 1).coerceIn(0, currentList.size)
        currentList.add(insertIndex, song)
        _queue.value = currentList
        ctrl.addMediaItem(insertIndex, musicController.songToMediaItem(song))
        saveState()
    }

    fun addToQueue(song: Song) {
        val ctrl = musicController.controller ?: return
        val currentList = _queue.value.toMutableList()
        currentList.add(song)
        _queue.value = currentList
        ctrl.addMediaItem(musicController.songToMediaItem(song))
        saveState()
    }

    fun removeFromQueue(index: Int) {
        val ctrl = musicController.controller ?: return
        val currentList = _queue.value.toMutableList()
        if (index in currentList.indices) {
            currentList.removeAt(index)
            _queue.value = currentList
            ctrl.removeMediaItem(index)
            saveState()
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val ctrl = musicController.controller ?: return
        val currentList = _queue.value.toMutableList()
        if (from in currentList.indices && to in currentList.indices) {
            val item = currentList.removeAt(from)
            currentList.add(to, item)
            _queue.value = currentList
            ctrl.moveMediaItem(from, to)
            saveState()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSortOption(option: SortOption) {
        if (_sortOption.value == option) {
            _sortAscending.value = !_sortAscending.value
        } else {
            _sortOption.value = option
            _sortAscending.value = true
        }
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            if (favoriteIds.value.contains(songId)) {
                dao.removeFavorite(songId)
            } else {
                dao.addFavorite(FavoriteEntity(songId))
            }
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertPlaylist(PlaylistEntity(name = name.trim()))
        }
    }

    fun renamePlaylist(playlist: PlaylistEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            dao.updatePlaylist(playlist.copy(name = newName.trim()))
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            dao.clearPlaylistSongs(playlist.id)
            dao.deletePlaylist(playlist)
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, songId))
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            dao.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun deleteSongFromDevice(song: Song, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = try {
                app.contentResolver.delete(song.contentUri, null, null) > 0
            } catch (_: SecurityException) {
                false
            }
            if (deleted) {
                _allSongs.value = _allSongs.value.filterNot { it.id == song.id }
                _queue.value = _queue.value.filterNot { it.id == song.id }
            }
            withContext(Dispatchers.Main) { onResult(deleted) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.themeMode = mode
    }

    fun setAccentColor(color: Color) {
        _accentColor.value = color
        prefs.accentColorHex = color.value.toLong()
    }

    private fun extractDominantColor(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val loader = ImageLoader(app)
                val request = ImageRequest.Builder(app)
                    .data(uri)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap: Bitmap? = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = Palette.from(bitmap).generate()
                    val colorInt = palette.getVibrantColor(
                        palette.getDominantColor(0xFF4DA3FF.toInt())
                    )
                    _dominantColor.value = Color(colorInt)
                } else {
                    _dominantColor.value = _accentColor.value
                }
            } catch (_: Exception) {
                _dominantColor.value = _accentColor.value
            }
        }
    }

    override fun onCleared() {
        saveState()
        musicController.disconnect()
        super.onCleared()
    }
}
