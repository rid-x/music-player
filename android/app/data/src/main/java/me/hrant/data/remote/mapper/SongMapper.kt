package me.hrant.data.remote.mapper

import me.hrant.data.remote.model.SongDto
import me.hrant.domain.model.Song

internal fun SongDto.toDomain(): Song = Song(
    id = id,
    title = title,
    artist = artist,
    audioUrl = audioUrl,
)
