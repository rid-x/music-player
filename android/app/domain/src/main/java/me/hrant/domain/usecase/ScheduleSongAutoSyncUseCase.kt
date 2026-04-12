package me.hrant.domain.usecase

import me.hrant.domain.autosync.SongAutoSyncScheduler
import javax.inject.Inject

interface ScheduleSongAutoSyncUseCase {
    operator fun invoke()
}

class ScheduleSongAutoSyncUseCaseImpl @Inject constructor(
    private val scheduler: SongAutoSyncScheduler,
) : ScheduleSongAutoSyncUseCase {
    override operator fun invoke() = scheduler.schedule()
}
