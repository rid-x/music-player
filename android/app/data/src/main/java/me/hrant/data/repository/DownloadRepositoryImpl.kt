package me.hrant.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.hrant.data.remote.FileApi
import me.hrant.domain.model.Song
import me.hrant.domain.repository.DownloadRepository
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

internal class DownloadRepositoryImpl @Inject constructor(
    private val fileApi: FileApi,
) : DownloadRepository {

    override suspend fun downloadSong(
        song: Song,
        filesDirPath: String,
        onProgress: ((Int) -> Unit)?,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val response = fileApi.downloadFile(song.audioUrl)

            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("Download failed: ${response.code()}")
                )
            }

            val body = response.body()
                ?: return@withContext Result.failure(
                    IllegalStateException("Empty response body")
                )

            val outputFile = File(filesDirPath, song.fileName)
            writeResponseBodyToFile(body, outputFile, onProgress)

            Result.success(outputFile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getDownloadedSong(song: Song, filesDirPath: String): File? {
        val file = File(filesDirPath, song.fileName)
        return if (file.exists()) file else null
    }

    private fun writeResponseBodyToFile(
        body: ResponseBody,
        outputFile: File,
        onProgress: ((Int) -> Unit)?,
    ) {
        val totalBytes = body.contentLength()
        var downloadedBytes = 0L

        body.byteStream().use { input ->
            FileOutputStream(outputFile).use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)

                while (true) {
                    val bytesRead = input.read(buffer)
                    if (bytesRead == -1) break

                    output.write(buffer, 0, bytesRead)
                    downloadedBytes += bytesRead

                    if (totalBytes > 0) {
                        val progress = ((downloadedBytes * 100) / totalBytes).toInt()
                        onProgress?.invoke(progress)
                    }
                }

                output.flush()
            }
        }
    }
}

private val Song.fileName: String get() = "song_${id}.mp3"
