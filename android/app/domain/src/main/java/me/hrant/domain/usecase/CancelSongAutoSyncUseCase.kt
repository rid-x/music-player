package me.hrant.domain.usecase

import me.hrant.domain.autosync.SongAutoSyncScheduler
import javax.inject.Inject

interface CancelSongAutoSyncUseCase {
    operator fun invoke()
}

internal class CancelSongAutoSyncUseCaseImpl @Inject constructor(
    private val scheduler: SongAutoSyncScheduler,
) : CancelSongAutoSyncUseCase {
    override operator fun invoke() = scheduler.cancel()
}
