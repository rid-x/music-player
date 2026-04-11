package me.hrant.domain.usecase

import me.hrant.domain.repository.DownloadRepository
import me.hrant.domain.repository.MusicRepository
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

interface GetNewSongUseCase {
    suspend operator fun invoke(
        filesDirPath: String,
        onProgress: ((Int) -> Unit)? = null,
    ): Result<String>
}

internal class GetNewSongUseCaseImpl @Inject constructor(
    private val musicRepository: MusicRepository,
    private val downloadRepository: DownloadRepository,
) : GetNewSongUseCase {

    override suspend operator fun invoke(
        filesDirPath: String,
        onProgress: ((Int) -> Unit)?,
    ): Result<String> = try {
        val song = musicRepository.getNewSong()

        val cached = downloadRepository.getDownloadedSong(song, filesDirPath)
        if (cached != null) {
            Result.success(cached.path)
        } else {
            downloadRepository
                .downloadSong(song, filesDirPath, onProgress)
                .map { it.path }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
