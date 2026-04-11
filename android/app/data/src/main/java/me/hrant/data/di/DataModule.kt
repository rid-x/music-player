package me.hrant.data.di

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import me.hrant.data.remote.FileApi
import me.hrant.data.remote.MusicApiService
import me.hrant.data.repository.DownloadRepositoryImpl
import me.hrant.data.repository.MusicRepositoryImpl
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
    }
}

