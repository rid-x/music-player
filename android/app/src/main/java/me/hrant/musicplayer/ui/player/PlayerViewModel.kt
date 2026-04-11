package me.hrant.musicplayer.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.hrant.domain.usecase.GetNewSongUseCase
import javax.inject.Inject

@HiltViewModel
internal class PlayerViewModel @Inject constructor(
    private val getNewSongUseCase: GetNewSongUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<PlayerUiState>(PlayerUiState.Idle)
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    fun onIntent(intent: PlayerIntent) {
        when (intent) {
            is PlayerIntent.LoadNewSong -> loadNewSong(intent.filesDirPath)
        }
    }

    private fun loadNewSong(filesDirPath: String) {
        viewModelScope.launch {
            _uiState.value = PlayerUiState.Loading()

            val result = getNewSongUseCase(
                filesDirPath = filesDirPath,
                onProgress = { progress ->
                    _uiState.value = PlayerUiState.Loading(progress = progress)
                },
            )

            _uiState.value = result.fold(
                onSuccess = { filePath -> PlayerUiState.Success(filePath) },
                onFailure = { error -> PlayerUiState.Error(error.message ?: "Unknown error") },
            )
        }
    }
}

internal sealed class PlayerUiState {
    data object Idle : PlayerUiState()
    data class Loading(val progress: Int? = null) : PlayerUiState()
    data class Success(val filePath: String) : PlayerUiState()
    data class Error(val message: String) : PlayerUiState()
}

internal sealed class PlayerIntent {
    data class LoadNewSong(val filesDirPath: String) : PlayerIntent()
}
