package me.hrant.domain.autosync

interface SongAutoSyncScheduler {
    fun schedule()
    fun cancel()
    suspend fun isScheduled(): Boolean
}