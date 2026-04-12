package me.hrant.domain.repository

interface MusicRepository {
    suspend fun getNewSong(
        filesDirPath: String,
        force: Boolean = false,
        onProgress: ((Int) -> Unit)? = null,
    ): Result<String>
}
