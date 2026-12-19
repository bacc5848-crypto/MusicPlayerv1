package com.example.musicplayer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.musicplayer.ui.MainViewModel
import com.example.musicplayer.ui.components.MiniPlayer
import com.example.musicplayer.ui.screens.*
import com.example.musicplayer.ui.theme.MusicPlayerTheme

private enum class AppRoute {
    LIBRARY, SETTINGS, EQUALIZER, ABOUT, QUEUE
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val accentColor by viewModel.accentColor.collectAsState()

            MusicPlayerTheme(themeMode = themeMode, accentColor = accentColor) {
                var showSplash by remember { mutableStateOf(true) }
                var hasPermission by remember { mutableStateOf(checkAudioPermission()) }
                var route by remember { mutableStateOf(AppRoute.LIBRARY) }
                var showNowPlaying by remember { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    val audioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        results[Manifest.permission.READ_MEDIA_AUDIO] == true
                    } else {
                        results[Manifest.permission.READ_EXTERNAL_STORAGE] == true
                    }
                    hasPermission = audioGranted || checkAudioPermission()
                    if (hasPermission) viewModel.scanLibrary()
                }

                LaunchedEffect(hasPermission, showSplash) {
                    if (!showSplash && hasPermission) {
                        viewModel.scanLibrary()
                    }
                }

                if (showSplash) {
                    SplashScreen(onFinished = { showSplash = false })
                } else if (!hasPermission) {
                    PermissionScreen(
                        onRequestPermissions = {
                            val perms = mutableListOf<String>()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                perms.add(Manifest.permission.READ_MEDIA_AUDIO)
                                perms.add(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                            permissionLauncher.launch(perms.toTypedArray())
                        }
                    )
                } else {
                    val currentSong by viewModel.currentSong.collectAsState()
                    val isPlaying by viewModel.isPlaying.collectAsState()
                    val position by viewModel.currentPosition.collectAsState()
                    val duration by viewModel.duration.collectAsState()
                    val dominantColor by viewModel.dominantColor.collectAsState()

                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                                when (route) {
                                    AppRoute.LIBRARY -> LibraryScreen(
                                        viewModel = viewModel,
                                        onOpenSettings = { route = AppRoute.SETTINGS },
                                        onOpenEqualizer = { route = AppRoute.EQUALIZER },
                                        onOpenAbout = { route = AppRoute.ABOUT }
                                    )
                                    AppRoute.SETTINGS -> SettingsScreen(viewModel) { route = AppRoute.LIBRARY }
                                    AppRoute.EQUALIZER -> EqualizerScreen(viewModel) { route = AppRoute.LIBRARY }
                                    AppRoute.ABOUT -> AboutScreen { route = AppRoute.LIBRARY }
                                    AppRoute.QUEUE -> QueueScreen(viewModel) { route = AppRoute.LIBRARY }
                                }
                            }
                        }

                        currentSong?.let { song ->
                            if (!showNowPlaying) {
                                val progress = if (duration > 0) position.toFloat() / duration.toFloat() else 0f
                                MiniPlayer(
                                    song = song,
                                    isPlaying = isPlaying,
                                    dominantColor = dominantColor,
                                    progress = progress,
                                    onTogglePlay = { viewModel.togglePlayPause() },
                                    onNext = { viewModel.skipNext() },
                                    onClick = { showNowPlaying = true },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showNowPlaying && currentSong != null,
                            enter = slideInVertically { it },
                            exit = slideOutVertically { it }
                        ) {
                            currentSong?.let { song ->
                                NowPlayingScreen(
                                    song = song,
                                    viewModel = viewModel,
                                    onDismiss = { showNowPlaying = false },
                                    onOpenQueue = {
                                        showNowPlaying = false
                                        route = AppRoute.QUEUE
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun checkAudioPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }
}
