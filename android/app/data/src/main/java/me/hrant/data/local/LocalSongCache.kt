package me.hrant.data.local

import me.hrant.domain.model.Song

internal interface LocalSongCache {
    suspend fun getSong(): Song?
    suspend fun saveSong(song: Song)
}
