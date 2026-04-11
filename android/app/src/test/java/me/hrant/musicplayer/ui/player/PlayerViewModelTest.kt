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
import me.hrant.domain.usecase.GetNewSongUseCase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var useCase: FakeGetNewSongUseCase
    private lateinit var viewModel: PlayerViewModel

    private val filesDirPath = "/data/user/0/me.hrant.musicplayer/files"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = FakeGetNewSongUseCase()
        viewModel = PlayerViewModel(useCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Loading`() {
        assertEquals(PlayerUiState.Loading(), viewModel.uiState.value)
    }

    @Test
    fun `LoadNewSong transitions to Success on success`() = runTest {
        useCase.result = Result.success("/files/song_1.mp3")

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath))
        advanceUntilIdle()

        assertEquals(PlayerUiState.Success("/files/song_1.mp3"), viewModel.uiState.value)
    }

    @Test
    fun `LoadNewSong transitions to Error on failure`() = runTest {
        useCase.result = Result.failure(RuntimeException("Network error"))

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath))
        advanceUntilIdle()

        assertEquals(PlayerUiState.Error("Network error"), viewModel.uiState.value)
    }

    @Test
    fun `state is Loading immediately after intent is dispatched`() = runTest {
        useCase.result = Result.success("/files/song_1.mp3")

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath))

        // Coroutine is pending — not yet advanced
        assertEquals(PlayerUiState.Loading(), viewModel.uiState.value)
    }

    @Test
    fun `progress updates are emitted as Loading states during download`() = runTest {
        useCase.result = Result.success("/files/song_1.mp3")
        useCase.progressToEmit = listOf(25, 50, 75, 100)

        val collectedStates = mutableListOf<PlayerUiState>()
        backgroundScope.launch { viewModel.uiState.collect { collectedStates.add(it) } }

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath))
        advanceUntilIdle()

        assertTrue(collectedStates.contains(PlayerUiState.Loading(progress = 25)))
        assertTrue(collectedStates.contains(PlayerUiState.Loading(progress = 50)))
        assertTrue(collectedStates.contains(PlayerUiState.Loading(progress = 75)))
        assertTrue(collectedStates.contains(PlayerUiState.Loading(progress = 100)))
    }

    @Test
    fun `error message defaults to Unknown error when exception has no message`() = runTest {
        useCase.result = Result.failure(RuntimeException())

        viewModel.onIntent(PlayerIntent.LoadNewSong(filesDirPath))
        advanceUntilIdle()

        assertEquals(PlayerUiState.Error("Unknown error"), viewModel.uiState.value)
    }

    private class FakeGetNewSongUseCase : GetNewSongUseCase {
        var result: Result<String>? = null
        var progressToEmit: List<Int> = emptyList()

        override suspend fun invoke(
            filesDirPath: String,
            onProgress: ((Int) -> Unit)?,
        ): Result<String> {
            progressToEmit.forEach { progress ->
                onProgress?.invoke(progress)
                yield() // let the StateFlow collector process each value
            }
            return result
                ?: throw AssertionError("FakeGetNewSongUseCase.result was not set")
        }
    }
}
