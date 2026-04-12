package me.hrant.musicplayer.ui.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import me.hrant.domain.usecase.CancelSongAutoSyncUseCase
import me.hrant.domain.usecase.GetNewSongUseCase
import me.hrant.domain.usecase.IsSongAutoSyncEnabledUseCase
import me.hrant.domain.usecase.ScheduleSongAutoSyncUseCase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var getNewSongUseCase: FakeGetNewSongUseCase
    private lateinit var scheduleSongAutoSyncUseCase: FakeScheduleSongAutoSyncUseCase
    private lateinit var cancelSongAutoSyncUseCase: FakeCancelSongAutoSyncUseCase
    private lateinit var isSongAutoSyncEnabledUseCase: FakeIsSongAutoSyncEnabledUseCase
    private lateinit var viewModel: PlayerViewModel

    private val filesDirPath = "/data/user/0/me.hrant.musicplayer/files"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        getNewSongUseCase = FakeGetNewSongUseCase()
        scheduleSongAutoSyncUseCase = FakeScheduleSongAutoSyncUseCase()
        cancelSongAutoSyncUseCase = FakeCancelSongAutoSyncUseCase()
        isSongAutoSyncEnabledUseCase = FakeIsSongAutoSyncEnabledUseCase()
        viewModel = PlayerViewModel(
            getNewSongUseCase = getNewSongUseCase,
            scheduleSongAutoSyncUseCase = scheduleSongAutoSyncUseCase,
            cancelSongAutoSyncUseCase = cancelSongAutoSyncUseCase,
            isSongAutoSyncEnabledUseCase = isSongAutoSyncEnabledUseCase,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Idle with auto sync disabled`() {
        assertEquals(PlayerUiState.Idle(isAutoSyncEnabled = false), viewModel.uiState.value)
    }

    @Test
    fun `init updates auto sync from use case`() = runTest {
        isSongAutoSyncEnabledUseCase.result = true

        viewModel = PlayerViewModel(
            getNewSongUseCase = getNewSongUseCase,
            scheduleSongAutoSyncUseCase = scheduleSongAutoSyncUseCase,
            cancelSongAutoSyncUseCase = cancelSongAutoSyncUseCase,
            isSongAutoSyncEnabledUseCase = isSongAutoSyncEnabledUseCase,
        )
        advanceUntilIdle()

        assertEquals(PlayerUiState.Idle(isAutoSyncEnabled = true), viewModel.uiState.value)
    }

    @Test
    fun `LoadNewSong transitions to Success on success`() = runTest {
        getNewSongUseCase.result = Result.success("/files/song_1.mp3")

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = filesDirPath))
        advanceUntilIdle()

        assertEquals(
            PlayerUiState.Success("/files/song_1.mp3", isAutoSyncEnabled = false),
            viewModel.uiState.value
        )
    }

    @Test
    fun `LoadNewSong transitions to Error on failure`() = runTest {
        getNewSongUseCase.result = Result.failure(RuntimeException("Network error"))

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = filesDirPath))
        advanceUntilIdle()

        assertEquals(
            PlayerUiState.Error("Network error", isAutoSyncEnabled = false),
            viewModel.uiState.value
        )
    }

    @Test
    fun `state remains Idle until coroutine work is advanced`() = runTest {
        getNewSongUseCase.result = Result.success("/files/song_1.mp3")

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = filesDirPath))

        assertEquals(PlayerUiState.Idle(isAutoSyncEnabled = false), viewModel.uiState.value)
    }

    @Test
    fun `progress updates are emitted as Loading states during download`() = runTest {
        getNewSongUseCase.result = Result.success("/files/song_1.mp3")
        getNewSongUseCase.progressToEmit = listOf(25, 50, 75, 100)

        val collectedStates = mutableListOf<PlayerUiState>()
        backgroundScope.launch { viewModel.uiState.collect { collectedStates.add(it) } }

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = filesDirPath))
        advanceUntilIdle()

        assertTrue(
            collectedStates.contains(
                PlayerUiState.Loading(
                    progress = 25,
                    isAutoSyncEnabled = false
                )
            )
        )
        assertTrue(
            collectedStates.contains(
                PlayerUiState.Loading(
                    progress = 50,
                    isAutoSyncEnabled = false
                )
            )
        )
        assertTrue(
            collectedStates.contains(
                PlayerUiState.Loading(
                    progress = 75,
                    isAutoSyncEnabled = false
                )
            )
        )
        assertTrue(
            collectedStates.contains(
                PlayerUiState.Loading(
                    progress = 100,
                    isAutoSyncEnabled = false
                )
            )
        )
    }

    @Test
    fun `error message defaults to Unknown error when exception has no message`() = runTest {
        getNewSongUseCase.result = Result.failure(RuntimeException())

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath = filesDirPath))
        advanceUntilIdle()

        assertEquals(
            PlayerUiState.Error("Unknown error", isAutoSyncEnabled = false),
            viewModel.uiState.value
        )
    }

    @Test
    fun `toggle sync schedules work when disabled`() = runTest {
        isSongAutoSyncEnabledUseCase.result = false

        viewModel.onIntent(PlayerIntent.ToggleSync)
        advanceUntilIdle()

        assertTrue(scheduleSongAutoSyncUseCase.invoked)
        assertEquals(PlayerUiState.Idle(isAutoSyncEnabled = true), viewModel.uiState.value)
    }

    @Test
    fun `toggle sync cancels work when enabled`() = runTest {
        isSongAutoSyncEnabledUseCase.result = true
        viewModel = PlayerViewModel(
            getNewSongUseCase = getNewSongUseCase,
            scheduleSongAutoSyncUseCase = scheduleSongAutoSyncUseCase,
            cancelSongAutoSyncUseCase = cancelSongAutoSyncUseCase,
            isSongAutoSyncEnabledUseCase = isSongAutoSyncEnabledUseCase,
        )
        advanceUntilIdle()

        viewModel.onIntent(PlayerIntent.ToggleSync)
        advanceUntilIdle()

        assertTrue(cancelSongAutoSyncUseCase.invoked)
        assertEquals(PlayerUiState.Idle(isAutoSyncEnabled = false), viewModel.uiState.value)
    }

    private class FakeGetNewSongUseCase : GetNewSongUseCase {
        var result: Result<String>? = null
        var progressToEmit: List<Int> = emptyList()

        override suspend fun invoke(
            filesDirPath: String,
            force: Boolean,
            onProgress: ((Int) -> Unit)?,
        ): Result<String> {
            progressToEmit.forEach { progress ->
                onProgress?.invoke(progress)
                yield()
            }
            return result
                ?: throw AssertionError("FakeGetNewSongUseCase.result was not set")
        }
    }

    private class FakeScheduleSongAutoSyncUseCase : ScheduleSongAutoSyncUseCase {
        var invoked = false

        override fun invoke() {
            invoked = true
        }
    }

    private class FakeCancelSongAutoSyncUseCase : CancelSongAutoSyncUseCase {
        var invoked = false

        override fun invoke() {
            invoked = true
        }
    }

    private class FakeIsSongAutoSyncEnabledUseCase : IsSongAutoSyncEnabledUseCase {
        var result = false

        override suspend fun invoke(): Boolean = result
    }
}
