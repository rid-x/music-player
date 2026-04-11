package me.hrant.domain.usecase

import kotlinx.coroutines.test.runTest
import me.hrant.domain.model.Song
import me.hrant.domain.repository.DownloadRepository
import me.hrant.domain.repository.MusicRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GetNewSongUseCaseImplTest {

    private lateinit var musicRepository: FakeMusicRepository
    private lateinit var downloadRepository: FakeDownloadRepository
    private lateinit var useCase: GetNewSongUseCaseImpl

    private lateinit var tempDir: File

    private val song = Song(
        id = "1",
        title = "Afterglow",
        artist = "North Signal",
        audioUrl = "https://example.com/song.mp3",
    )

    @Before
    fun setUp() {
        musicRepository = FakeMusicRepository()
        downloadRepository = FakeDownloadRepository()
        useCase = GetNewSongUseCaseImpl(musicRepository, downloadRepository)
        tempDir = Files.createTempDirectory("usecase_test").toFile()
    }

    @Test
    fun `returns cached file path without downloading when song already exists`() = runTest {
        val cachedFile = File(tempDir, "song_1.mp3").also { it.createNewFile() }
        musicRepository.songToReturn = song
        downloadRepository.cachedFile = cachedFile

        val result = useCase(tempDir.path)

        assertTrue(result.isSuccess)
        assertEquals(cachedFile.path, result.getOrThrow())
        assertNull(downloadRepository.lastDownloadedSong)
    }

    @Test
    fun `downloads song and returns file path when not cached`() = runTest {
        val downloadedFile = File(tempDir, "song_1.mp3")
        musicRepository.songToReturn = song
        downloadRepository.downloadResult = Result.success(downloadedFile)

        val result = useCase(tempDir.path)

        assertTrue(result.isSuccess)
        assertEquals(downloadedFile.path, result.getOrThrow())
    }

    @Test
    fun `forwards progress callback to downloadSong`() = runTest {
        val downloadedFile = File(tempDir, "song_1.mp3")
        val onProgress: (Int) -> Unit = {}
        musicRepository.songToReturn = song
        downloadRepository.downloadResult = Result.success(downloadedFile)

        useCase(tempDir.path, onProgress)

        assertEquals(onProgress, downloadRepository.lastOnProgress)
    }

    @Test
    fun `returns failure when getNewSong throws`() = runTest {
        musicRepository.exceptionToThrow = RuntimeException("network error")

        val result = useCase(tempDir.path)

        assertTrue(result.isFailure)
        assertEquals("network error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `returns failure when download fails`() = runTest {
        musicRepository.songToReturn = song
        downloadRepository.downloadResult = Result.failure(IllegalStateException("Download failed: 503"))

        val result = useCase(tempDir.path)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("503") == true)
    }

    private class FakeMusicRepository : MusicRepository {
        var songToReturn: Song? = null
        var exceptionToThrow: Exception? = null

        override suspend fun getNewSong(): Song {
            exceptionToThrow?.let { throw it }
            return songToReturn!!
        }
    }

    private class FakeDownloadRepository : DownloadRepository {
        var cachedFile: File? = null
        var downloadResult: Result<File>? = null
        var lastDownloadedSong: Song? = null
        var lastOnProgress: ((Int) -> Unit)? = null

        override suspend fun downloadSong(
            song: Song,
            filesDirPath: String,
            onProgress: ((Int) -> Unit)?,
        ): Result<File> {
            lastDownloadedSong = song
            lastOnProgress = onProgress
            return downloadResult!!
        }

        override fun getDownloadedSong(song: Song, filesDirPath: String): File? = cachedFile
    }
}
