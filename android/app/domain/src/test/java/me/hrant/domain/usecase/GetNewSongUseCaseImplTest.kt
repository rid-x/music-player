package me.hrant.domain.usecase

import kotlinx.coroutines.test.runTest
import me.hrant.domain.repository.MusicRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetNewSongUseCaseImplTest {

    private lateinit var musicRepository: FakeMusicRepository
    private lateinit var useCase: GetNewSongUseCaseImpl

    private val filesDirPath = "/data/files"

    @Before
    fun setUp() {
        musicRepository = FakeMusicRepository()
        useCase = GetNewSongUseCaseImpl(musicRepository)
    }

    @Test
    fun `delegates to repository and returns its result`() = runTest {
        musicRepository.result = Result.success("/data/files/song_1.mp3")

        val result = useCase(filesDirPath)

        assertTrue(result.isSuccess)
        assertEquals("/data/files/song_1.mp3", result.getOrThrow())
    }

    @Test
    fun `passes filesDirPath to repository`() = runTest {
        musicRepository.result = Result.success("/data/files/song_1.mp3")

        useCase(filesDirPath)

        assertEquals(filesDirPath, musicRepository.lastFilesDirPath)
    }

    @Test
    fun `passes progress callback to repository`() = runTest {
        val onProgress: (Int) -> Unit = {}
        musicRepository.result = Result.success("/data/files/song_1.mp3")

        useCase(filesDirPath, false, onProgress)

        assertEquals(onProgress, musicRepository.lastOnProgress)
    }

    @Test
    fun `returns failure when repository fails`() = runTest {
        musicRepository.result = Result.failure(RuntimeException("network error"))

        val result = useCase(filesDirPath)

        assertTrue(result.isFailure)
        assertEquals("network error", result.exceptionOrNull()?.message)
    }

    private class FakeMusicRepository : MusicRepository {
        var result: Result<String>? = null
        var lastFilesDirPath: String? = null
        var lastOnProgress: ((Int) -> Unit)? = null

        override suspend fun getNewSong(
            filesDirPath: String,
            force: Boolean,
            onProgress: ((Int) -> Unit)?,
        ): Result<String> {
            lastFilesDirPath = filesDirPath
            lastOnProgress = onProgress
            return result ?: throw AssertionError("FakeMusicRepository.result was not set")
        }
    }
}
