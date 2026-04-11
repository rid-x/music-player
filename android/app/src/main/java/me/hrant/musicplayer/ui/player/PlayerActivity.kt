package me.hrant.musicplayer.ui.player

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.hrant.musicplayer.ui.theme.MusicPlayerTheme

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    private var playerService by mutableStateOf<PlayerService?>(null)
    private var isBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(componentName: ComponentName?, binder: IBinder?) {
            val playerBinder = binder as PlayerService.PlayerBinder
            playerService = playerBinder.getService()
            isBound = true
        }

        override fun onServiceDisconnected(componentName: ComponentName?) {
            playerService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            RequestNotificationPermission()

            MusicPlayerTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    val service = playerService
                    val playbackState = service?.playerState?.collectAsStateWithLifecycle()?.value

                    MainScreen(
                        modifier = Modifier.padding(innerPadding),
                        playbackState = playbackState,
                        onLoadSong = { filePath ->
                            startPlayerService(filePath)
                            playerService?.load(filePath)
                        },
                        onPlayPause = {
                            playerService?.togglePlayPause()
                        },
                        onSeek = { position ->
                            playerService?.seekTo(position)
                        },
                        onRestart = {
                            playerService?.restart()
                        },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        bindService(
            Intent(this, PlayerService::class.java),
            serviceConnection,
            BIND_AUTO_CREATE
        )
    }

    override fun onStop() {
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        playerService = null
        super.onStop()
    }

    private fun startPlayerService(filePath: String) {
        val intent = Intent(this, PlayerService::class.java).apply {
            putExtra(PARAM_AUDIO_PATH, filePath)
        }
        ContextCompat.startForegroundService(this, intent)
    }
}

@Composable
private fun PlayerActivity.RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

        LaunchedEffect(Unit) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun MainScreen(
    modifier: Modifier = Modifier,
    playbackState: PlayerState?,
    onLoadSong: (String) -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onRestart: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState = viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (val state = uiState.value) {
            PlayerUiState.Idle -> {
                Text("Click the button to load a new song.")
                LoadNewSongButton {
                    viewModel.onIntent(
                        PlayerIntent.LoadNewSong(
                            filesDirPath = context.filesDir.path
                        )
                    )
                }
            }

            is PlayerUiState.Loading -> {
                LoadNewSongButton {
                    viewModel.onIntent(
                        PlayerIntent.LoadNewSong(
                            filesDirPath = context.filesDir.path
                        )
                    )
                }
                Text("Loading... ${state.progress ?: ""}")
            }

            is PlayerUiState.Success -> {
                LaunchedEffect(state.filePath) {
                    onLoadSong(state.filePath)
                }

                LoadNewSongButton {
                    viewModel.onIntent(
                        PlayerIntent.LoadNewSong(
                            filesDirPath = context.filesDir.path
                        )
                    )
                }

                Text("Loaded: ${state.filePath}")

                MusicPlayerComposable(
                    isPlaying = playbackState?.isPlaying ?: false,
                    currentPosition = playbackState?.currentPosition ?: 0L,
                    duration = playbackState?.duration ?: 0L,
                    onPlayPause = onPlayPause,
                    onSeek = onSeek,
                    onRestart = onRestart,
                )

                if (playbackState != null) {
                    Text("Is playing: ${playbackState.isPlaying}")
                    Text("Current position: ${playbackState.currentPosition}")
                    Text("Duration: ${playbackState.duration}")
                } else {
                    Text("Player service is not connected")
                }
            }

            is PlayerUiState.Error -> {
                LoadNewSongButton {
                    viewModel.onIntent(
                        PlayerIntent.LoadNewSong(
                            filesDirPath = context.filesDir.path
                        )
                    )
                }
                Text("Error: ${state.message}")
            }
        }
    }
}

@Composable
private fun LoadNewSongButton(
    onClick: () -> Unit,
) {
    Button(onClick = onClick) {
        Text("Load New Song")
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MusicPlayerTheme {
        MainScreen(
            playbackState = null,
            onLoadSong = {},
            onPlayPause = {},
            onSeek = {},
            onRestart = {},
        )
    }
}
