package me.hrant.data.repository

import kotlinx.coroutines.CancellationException
import me.hrant.data.local.LocalSongCache
import me.hrant.data.remote.MusicApiService
import me.hrant.data.remote.mapper.toDomain
import me.hrant.domain.repository.DownloadRepository
import me.hrant.domain.repository.MusicRepository
import javax.inject.Inject

internal class MusicRepositoryImpl @Inject constructor(
    private val apiService: MusicApiService,
    private val downloadRepository: DownloadRepository,
    private val localSongCache: LocalSongCache,
) : MusicRepository {

    override suspend fun getNewSong(
        filesDirPath: String,
        force: Boolean,
        onProgress: ((Int) -> Unit)?,
    ): Result<String> = try {
        if (!force) {
            val cachedSong = localSongCache.getSong()
            if (cachedSong != null) {
                val existingFile = downloadRepository.getDownloadedSong(cachedSong, filesDirPath)
                if (existingFile != null) {
                    return Result.success(existingFile.path)
                }
            }
        }

        val song = apiService.getNewSong().toDomain()

        val existingFile = downloadRepository.getDownloadedSong(song, filesDirPath)
        if (existingFile != null) {
            localSongCache.saveSong(song)
            return Result.success(existingFile.path)
        }

        downloadRepository.downloadSong(song, filesDirPath, onProgress).map { file ->
            localSongCache.saveSong(song)
            file.path
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
