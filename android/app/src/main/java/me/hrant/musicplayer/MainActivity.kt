package me.hrant.musicplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.hrant.musicplayer.ui.player.PlayerIntent
import me.hrant.musicplayer.ui.player.PlayerUiState
import me.hrant.musicplayer.ui.player.PlayerViewModel
import me.hrant.musicplayer.ui.theme.MusicPlayerTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MusicPlayerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = spacedBy(8.dp)
    ) {
        val uiState = viewModel.uiState.collectAsStateWithLifecycle()

        when (val state = uiState.value) {
            PlayerUiState.Idle -> {
                Text("Click the button to load a new song.")
                LoadNewSongButton {
                    viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = context.filesDir.path))
                }
            }

            is PlayerUiState.Loading -> {
                LoadNewSongButton {
                    viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = context.filesDir.path))
                }
                Text("Loading... ${state.progress ?: ""}")
            }

            is PlayerUiState.Success -> {
                LoadNewSongButton {
                    viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = context.filesDir.path))
                }
                Text("Loaded: ${state.filePath}")
                MusicPlayerComposable(audioPath = state.filePath)
            }

            is PlayerUiState.Error -> {
                LoadNewSongButton {
                    viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = context.filesDir.path))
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
        MainScreen()
    }
}