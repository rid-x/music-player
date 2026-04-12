package me.hrant.domain.usecase

import me.hrant.domain.autosync.SongAutoSyncScheduler
import javax.inject.Inject

interface IsSongAutoSyncEnabledUseCase {
    suspend operator fun invoke(): Boolean
}

internal class IsSongAutoSyncEnabledUseCaseImpl @Inject constructor(
    private val songAutoSyncScheduler: SongAutoSyncScheduler,
) : IsSongAutoSyncEnabledUseCase {
    override suspend operator fun invoke(): Boolean {
        return songAutoSyncScheduler.isScheduled()
    }
}
