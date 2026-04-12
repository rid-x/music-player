package me.hrant.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.firstOrNull
import me.hrant.domain.model.Song
import javax.inject.Inject

internal class LocalSongCacheImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : LocalSongCache {

    override suspend fun getSong(): Song? {
        val prefs = dataStore.data.firstOrNull() ?: return null
        val id = prefs[KEY_ID] ?: return null
        val title = prefs[KEY_TITLE] ?: return null
        val artist = prefs[KEY_ARTIST] ?: return null
        val audioUrl = prefs[KEY_AUDIO_URL] ?: return null
        return Song(id = id, title = title, artist = artist, audioUrl = audioUrl)
    }

    override suspend fun saveSong(song: Song) {
        dataStore.edit { prefs ->
            prefs[KEY_ID] = song.id
            prefs[KEY_TITLE] = song.title
            prefs[KEY_ARTIST] = song.artist
            prefs[KEY_AUDIO_URL] = song.audioUrl
        }
    }

    private companion object {
        val KEY_ID = stringPreferencesKey("song_id")
        val KEY_TITLE = stringPreferencesKey("song_title")
        val KEY_ARTIST = stringPreferencesKey("song_artist")
        val KEY_AUDIO_URL = stringPreferencesKey("song_audio_url")
    }
}
