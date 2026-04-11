package me.hrant.domain.repository

import me.hrant.domain.model.Song
import java.io.File

interface DownloadRepository {
    suspend fun downloadSong(
        song: Song,
        filesDirPath: String,
        onProgress: ((Int) -> Unit)? = null
    ): Result<File>

    fun getDownloadedSong(song: Song, filesDirPath: String): File?
}
