package me.hrant.domain.usecase

import me.hrant.domain.repository.MusicRepository
import javax.inject.Inject

interface GetNewSongUseCase {
    suspend operator fun invoke(
        filesDirPath: String,
        force: Boolean = false,
        onProgress: ((Int) -> Unit)? = null,
    ): Result<String>
}

internal class GetNewSongUseCaseImpl @Inject constructor(
    private val musicRepository: MusicRepository,
) : GetNewSongUseCase {

    override suspend operator fun invoke(
        filesDirPath: String,
        force: Boolean,
        onProgress: ((Int) -> Unit)?,
    ): Result<String> = musicRepository.getNewSong(
        filesDirPath = filesDirPath,
        force = force,
        onProgress = onProgress
    )
}
