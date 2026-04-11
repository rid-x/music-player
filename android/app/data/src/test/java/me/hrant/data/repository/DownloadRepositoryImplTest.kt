package me.hrant.data.repository

import kotlinx.coroutines.test.runTest
import me.hrant.data.remote.FileApi
import me.hrant.domain.model.Song
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import java.io.File
import java.nio.file.Files

class DownloadRepositoryImplTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var repository: DownloadRepositoryImpl
    private lateinit var tempDir: File

    private val song = Song(
        id = "1",
        title = "Afterglow",
        artist = "North Signal",
        audioUrl = "",
    )

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val fileApi = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .build()
            .create(FileApi::class.java)

        repository = DownloadRepositoryImpl(fileApi)
        tempDir = Files.createTempDirectory("download_test").toFile()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
        tempDir.deleteRecursively()
    }

    @Test
    fun `downloadSong returns success and writes file to disk`() = runTest {
        val audioContent = "fake audio bytes"
        mockWebServer.enqueue(MockResponse().setBody(audioContent).setResponseCode(200))
        val songWithUrl = song.copy(audioUrl = mockWebServer.url("/song.mp3").toString())

        val result = repository.downloadSong(songWithUrl, tempDir.path)

        assertTrue(result.isSuccess)
        val file = result.getOrThrow()
        assertTrue(file.exists())
        assertEquals(audioContent, file.readText())
    }

    @Test
    fun `downloadSong reports progress during download`() = runTest {
        mockWebServer.enqueue(MockResponse().setBody("a".repeat(1024)).setResponseCode(200))
        val songWithUrl = song.copy(audioUrl = mockWebServer.url("/song.mp3").toString())
        val progressValues = mutableListOf<Int>()

        repository.downloadSong(songWithUrl, tempDir.path) { progress ->
            progressValues.add(progress)
        }

        assertTrue(progressValues.isNotEmpty())
        assertEquals(100, progressValues.last())
    }

    @Test
    fun `downloadSong returns failure on non-2xx response`() = runTest {
        mockWebServer.enqueue(MockResponse().setResponseCode(404))
        val songWithUrl = song.copy(audioUrl = mockWebServer.url("/song.mp3").toString())

        val result = repository.downloadSong(songWithUrl, tempDir.path)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("404") == true)
    }

    @Test
    fun `downloadSong returns failure on network error`() = runTest {
        mockWebServer.shutdown()
        val songWithUrl = song.copy(audioUrl = "http://localhost:1/song.mp3")

        val result = repository.downloadSong(songWithUrl, tempDir.path)

        assertTrue(result.isFailure)
    }

    @Test
    fun `getDownloadedSong returns file when already downloaded`() {
        val file = File(tempDir, "song_1.mp3").also { it.createNewFile() }

        val result = repository.getDownloadedSong(song, tempDir.path)

        assertNotNull(result)
        assertEquals(file, result)
    }

    @Test
    fun `getDownloadedSong returns null when file does not exist`() {
        val result = repository.getDownloadedSong(song, tempDir.path)

        assertNull(result)
    }
}
