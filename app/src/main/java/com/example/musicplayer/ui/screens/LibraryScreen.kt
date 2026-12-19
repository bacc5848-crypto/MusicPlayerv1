package com.example.musicplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.musicplayer.R
import com.example.musicplayer.data.*
import com.example.musicplayer.ui.MainViewModel
import com.example.musicplayer.ui.components.*

@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val songs by viewModel.filteredSongs.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val sortAscending by viewModel.sortAscending.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val favorites by viewModel.favoriteIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val playlistRefs by viewModel.playlistSongRefs.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<PlaylistEntity?>(null) }
    var songToAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    var songToDelete by remember { mutableStateOf<Song?>(null) }
    var selectedGroupTitle by remember { mutableStateOf<String?>(null) }
    var selectedGroupSongs by remember { mutableStateOf<List<Song>>(emptyList()) }

    val albums by remember(allSongs) {
        derivedStateOf {
            allSongs.groupBy { it.album }.map { (name, list) ->
                AlbumGroup(name, list.first().artist, list.first().albumArtUri, list)
            }
        }
    }
    val artists by remember(allSongs) {
        derivedStateOf {
            allSongs.groupBy { it.artist }.map { ArtistGroup(it.key, it.value) }
        }
    }
    val folders by remember(allSongs) {
        derivedStateOf {
            allSongs.groupBy { it.folderPath }.map { (path, list) ->
                FolderGroup(path, path.substringAfterLast('/'), list)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Music Player",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenEqualizer) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_equalizer),
                    contentDescription = "Equalizer"
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
            IconButton(onClick = onOpenAbout) {
                Icon(Icons.Rounded.Info, contentDescription = "About")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search songs, artists, albums") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_sort),
                        contentDescription = "Sort"
                    )
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    SortOption.values().forEach { option ->
                        val indicator = if (sortOption == option) (if (sortAscending) " ↑" else " ↓") else ""
                        DropdownMenuItem(
                            text = { Text(option.label + indicator) },
                            onClick = {
                                viewModel.selectSortOption(option)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        ScrollableTabRow(selectedTabIndex = selectedTab.ordinal, edgePadding = 12.dp) {
            LibraryTab.values().forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = {
                        selectedGroupTitle = null
                        viewModel.selectTab(tab)
                    },
                    text = { Text(tab.label) }
                )
            }
        }

        if (selectedGroupTitle != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedGroupTitle = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(selectedGroupTitle ?: "", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                items(
                    items = selectedGroupSongs,
                    key = { it.id },
                    contentType = { "song" }
                ) { song ->
                    SongRow(
                        song = song,
                        isCurrent = song.id == currentSong?.id,
                        isFavorite = favorites.contains(song.id),
                        onClick = { viewModel.playSong(song, selectedGroupSongs) },
                        onPlayNext = { viewModel.playNextInQueue(song) },
                        onAddToQueue = { viewModel.addToQueue(song) },
                        onToggleFavorite = { viewModel.toggleFavorite(song.id) },
                        onAddToPlaylist = { songToAddToPlaylist = song },
                        onDelete = { songToDelete = song }
                    )
                }
            }
        } else {
            when (selectedTab) {
                LibraryTab.SONGS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                        items(
                            items = songs,
                            key = { it.id },
                            contentType = { "song" }
                        ) { song ->
                            SongRow(
                                song = song,
                                isCurrent = song.id == currentSong?.id,
                                isFavorite = favorites.contains(song.id),
                                onClick = { viewModel.playSong(song, songs) },
                                onPlayNext = { viewModel.playNextInQueue(song) },
                                onAddToQueue = { viewModel.addToQueue(song) },
                                onToggleFavorite = { viewModel.toggleFavorite(song.id) },
                                onAddToPlaylist = { songToAddToPlaylist = song },
                                onDelete = { songToDelete = song }
                            )
                        }
                    }
                }
                LibraryTab.ALBUMS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                        items(
                            items = albums,
                            key = { it.name },
                            contentType = { "album" }
                        ) { album ->
                            ListItem(
                                headlineContent = { Text(album.name, fontWeight = FontWeight.Medium) },
                                supportingContent = { Text("${album.artist} • ${album.songs.size} songs") },
                                modifier = Modifier.clickable {
                                    selectedGroupTitle = album.name
                                    selectedGroupSongs = album.songs
                                }
                            )
                        }
                    }
                }
                LibraryTab.ARTISTS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                        items(
                            items = artists,
                            key = { it.name },
                            contentType = { "artist" }
                        ) { artist ->
                            ListItem(
                                headlineContent = { Text(artist.name, fontWeight = FontWeight.Medium) },
                                supportingContent = { Text("${artist.songs.size} songs") },
                                modifier = Modifier.clickable {
                                    selectedGroupTitle = artist.name
                                    selectedGroupSongs = artist.songs
                                }
                            )
                        }
                    }
                }
                LibraryTab.PLAYLISTS -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Button(
                            onClick = { showCreatePlaylist = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Playlist")
                        }
                        LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                            items(
                                items = playlists,
                                key = { it.id },
                                contentType = { "playlist" }
                            ) { pl ->
                                val songIds = remember(playlistRefs, pl.id) {
                                    playlistRefs.filter { it.playlistId == pl.id }.map { it.songId }.toSet()
                                }
                                val plSongs = remember(allSongs, songIds) {
                                    allSongs.filter { songIds.contains(it.id) }
                                }
                                ListItem(
                                    headlineContent = { Text(pl.name, fontWeight = FontWeight.Medium) },
                                    supportingContent = { Text("${plSongs.size} songs") },
                                    trailingContent = {
                                        Row {
                                            IconButton(onClick = { playlistToRename = pl }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Rename")
                                            }
                                            IconButton(onClick = { viewModel.deletePlaylist(pl) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                                            }
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        selectedGroupTitle = pl.name
                                        selectedGroupSongs = plSongs
                                    }
                                )
                            }
                        }
                    }
                }
                LibraryTab.FOLDERS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                        items(
                            items = folders,
                            key = { it.path },
                            contentType = { "folder" }
                        ) { folder ->
                            ListItem(
                                headlineContent = { Text(folder.name, fontWeight = FontWeight.Medium) },
                                supportingContent = { Text("${folder.songs.size} songs") },
                                modifier = Modifier.clickable {
                                    selectedGroupTitle = folder.name
                                    selectedGroupSongs = folder.songs
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { viewModel.createPlaylist(it) }
        )
    }

    playlistToRename?.let { pl ->
        CreatePlaylistDialog(
            initialName = pl.name,
            title = "Rename Playlist",
            onDismiss = { playlistToRename = null },
            onConfirm = { viewModel.renamePlaylist(pl, it) }
        )
    }

    songToAddToPlaylist?.let { song ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { songToAddToPlaylist = null },
            onSelect = { pl -> viewModel.addSongToPlaylist(pl.id, song.id) }
        )
    }

    songToDelete?.let { song ->
        DeleteSongDialog(
            song = song,
            onDismiss = { songToDelete = null },
            onConfirm = { viewModel.deleteSongFromDevice(song) {} }
        )
    }
}
