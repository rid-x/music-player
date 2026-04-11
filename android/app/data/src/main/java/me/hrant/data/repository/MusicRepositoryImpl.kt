package me.hrant.data.repository

import me.hrant.data.remote.MusicApiService
import me.hrant.data.remote.mapper.toDomain
import me.hrant.domain.model.Song
import me.hrant.domain.repository.MusicRepository
import javax.inject.Inject

internal class MusicRepositoryImpl @Inject constructor(
    private val apiService: MusicApiService,
) : MusicRepository {

    override suspend fun getNewSong(): Song = apiService.getNewSong().toDomain()
}
