package me.hrant.data.autosync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import me.hrant.domain.usecase.GetNewSongUseCase

@HiltWorker
internal class AutoSyncSongsWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val getNewSongUseCase: GetNewSongUseCase,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return getNewSongUseCase(
            force = true,
            filesDirPath = applicationContext.filesDir.path
        ).fold(
            onSuccess = { Result.success() },
            onFailure = { Result.failure() },
        )
    }
}