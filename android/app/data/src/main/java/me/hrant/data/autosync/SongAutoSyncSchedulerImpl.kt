package me.hrant.data.autosync

import androidx.concurrent.futures.await
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import me.hrant.domain.autosync.SongAutoSyncScheduler
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val AUTO_SYNC_WORK_NAME = "AutoSyncSongsWork"
private const val AUTO_SYNC_WORK_REPEAT_INTERVAL = 15L
private const val AUTO_SYNC_WORK_BACKOFF_DELAY = 1L

@Singleton
internal class SongAutoSyncSchedulerImpl @Inject constructor(
    private val workManager: WorkManager,
) : SongAutoSyncScheduler {

    override fun schedule() {
        val request = PeriodicWorkRequestBuilder<AutoSyncSongsWorker>(
            repeatInterval = AUTO_SYNC_WORK_REPEAT_INTERVAL,
            repeatIntervalTimeUnit = TimeUnit.MINUTES
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(
                backoffPolicy = BackoffPolicy.LINEAR,
                backoffDelay = AUTO_SYNC_WORK_BACKOFF_DELAY,
                timeUnit = TimeUnit.MINUTES
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            AUTO_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    override fun cancel() {
        workManager.cancelUniqueWork(AUTO_SYNC_WORK_NAME)
    }

    override suspend fun isScheduled(): Boolean {
        val workInfos = workManager.getWorkInfosForUniqueWork(AUTO_SYNC_WORK_NAME).await()

        return workInfos.any { workInfo ->
            workInfo.state == WorkInfo.State.ENQUEUED ||
                    workInfo.state == WorkInfo.State.RUNNING
        }
    }
}