package me.hrant.domain.repository

import me.hrant.domain.model.Song

interface MusicRepository {
    suspend fun getNewSong(): Song
}
