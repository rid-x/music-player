package me.hrant.musicplayer.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.hrant.domain.usecase.CancelSongAutoSyncUseCase
import me.hrant.domain.usecase.GetNewSongUseCase
import me.hrant.domain.usecase.IsSongAutoSyncEnabledUseCase
import me.hrant.domain.usecase.ScheduleSongAutoSyncUseCase
import javax.inject.Inject

@HiltViewModel
internal class PlayerViewModel @Inject constructor(
    private val getNewSongUseCase: GetNewSongUseCase,
    private val scheduleSongAutoSyncUseCase: ScheduleSongAutoSyncUseCase,
    private val cancelSongAutoSyncUseCase: CancelSongAutoSyncUseCase,
    private val isSongAutoSyncEnabledUseCase: IsSongAutoSyncEnabledUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<PlayerUiState>(
        PlayerUiState.Idle(isAutoSyncEnabled = false)
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.update { it.withAutoSync(isSongAutoSyncEnabledUseCase()) }
        }
    }

    fun onIntent(intent: PlayerIntent) {
        when (intent) {
            is PlayerIntent.LoadNewSong -> loadNewSong(
                force = intent.force,
                filesDirPath = intent.filesDirPath
            )

            PlayerIntent.ToggleSync -> toggleSync()
        }
    }

    private fun toggleSync() {
        viewModelScope.launch {
            val syncEnabled = isSongAutoSyncEnabledUseCase()
            if (syncEnabled) {
                cancelSongAutoSyncUseCase()
            } else {
                scheduleSongAutoSyncUseCase()
            }
            _uiState.update { it.withAutoSync(!syncEnabled) }
        }
    }

    private fun loadNewSong(
        force: Boolean = false,
        filesDirPath: String,
    ) {
        viewModelScope.launch {
            _uiState.update { PlayerUiState.Loading(isAutoSyncEnabled = it.isAutoSyncEnabled) }

            val result = getNewSongUseCase(
                filesDirPath = filesDirPath,
                force = force,
                onProgress = { progress ->
                    _uiState.update {
                        PlayerUiState.Loading(
                            progress = progress,
                            isAutoSyncEnabled = it.isAutoSyncEnabled
                        )
                    }
                },
            )

            _uiState.update { current ->
                result.fold(
                    onSuccess = { filePath ->
                        PlayerUiState.Success(
                            filePath,
                            isAutoSyncEnabled = current.isAutoSyncEnabled
                        )
                    },
                    onFailure = { error ->
                        PlayerUiState.Error(
                            error.message ?: "Unknown error",
                            isAutoSyncEnabled = current.isAutoSyncEnabled
                        )
                    },
                )
            }
        }
    }
}

internal sealed class PlayerUiState {
    abstract val isAutoSyncEnabled: Boolean

    data class Idle(override val isAutoSyncEnabled: Boolean) : PlayerUiState()
    data class Loading(
        val progress: Int? = null,
        override val isAutoSyncEnabled: Boolean = false
    ) : PlayerUiState()

    data class Success(
        val filePath: String,
        override val isAutoSyncEnabled: Boolean = false
    ) : PlayerUiState()

    data class Error(
        val message: String,
        override val isAutoSyncEnabled: Boolean = false
    ) : PlayerUiState()

    fun withAutoSync(enabled: Boolean): PlayerUiState = when (this) {
        is Idle -> copy(isAutoSyncEnabled = enabled)
        is Loading -> copy(isAutoSyncEnabled = enabled)
        is Success -> copy(isAutoSyncEnabled = enabled)
        is Error -> copy(isAutoSyncEnabled = enabled)
    }
}

internal sealed class PlayerIntent {
    data object ToggleSync : PlayerIntent()
    data class LoadNewSong(val force: Boolean = false, val filesDirPath: String) : PlayerIntent()
}
