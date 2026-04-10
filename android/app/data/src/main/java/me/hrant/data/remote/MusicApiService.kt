package me.hrant.data.remote

import me.hrant.data.remote.model.SongDto
import retrofit2.http.GET

internal interface MusicApiService {

    @GET("songs/new")
    suspend fun getNewSong(): SongDto
}
