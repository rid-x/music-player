package me.hrant.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.work.WorkManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import me.hrant.data.autosync.SongAutoSyncSchedulerImpl
import me.hrant.data.local.LocalSongCache
import me.hrant.data.local.LocalSongCacheImpl
import me.hrant.data.remote.FileApi
import me.hrant.data.remote.MusicApiService
import me.hrant.data.repository.DownloadRepositoryImpl
import me.hrant.data.repository.MusicRepositoryImpl
import me.hrant.domain.autosync.SongAutoSyncScheduler
import me.hrant.domain.repository.DownloadRepository
import me.hrant.domain.repository.MusicRepository
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    internal abstract fun bindMusicRepository(impl: MusicRepositoryImpl): MusicRepository

    @Binds
    internal abstract fun bindDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository

    @Binds
    internal abstract fun bindSongAutoSyncScheduler(impl: SongAutoSyncSchedulerImpl): SongAutoSyncScheduler

    @Binds
    internal abstract fun bindLocalSongCache(impl: LocalSongCacheImpl): LocalSongCache

    companion object {

        private const val BASE_URL = "https://music-player-6odl.onrender.com/"

        @Provides
        @Singleton
        internal fun provideMoshi(): Moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        @Provides
        @Singleton
        internal fun provideRetrofit(moshi: Moshi): Retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        @Provides
        @Singleton
        internal fun provideMusicApiService(retrofit: Retrofit): MusicApiService =
            retrofit.create(MusicApiService::class.java)

        @Provides
        @Singleton
        internal fun provideFileApi(retrofit: Retrofit): FileApi {
            return retrofit.create(FileApi::class.java)
        }

        @Provides
        @Singleton
        fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
            return WorkManager.getInstance(context)
        }

        @Provides
        @Singleton
        internal fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
            return PreferenceDataStoreFactory.create(
                produceFile = { context.preferencesDataStoreFile("song_cache") }
            )
        }
    }
}

