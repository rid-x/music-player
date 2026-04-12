package me.hrant.domain.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import me.hrant.domain.usecase.CancelSongAutoSyncUseCase
import me.hrant.domain.usecase.CancelSongAutoSyncUseCaseImpl
import me.hrant.domain.usecase.GetNewSongUseCase
import me.hrant.domain.usecase.GetNewSongUseCaseImpl
import me.hrant.domain.usecase.IsSongAutoSyncEnabledUseCase
import me.hrant.domain.usecase.IsSongAutoSyncEnabledUseCaseImpl
import me.hrant.domain.usecase.ScheduleSongAutoSyncUseCase
import me.hrant.domain.usecase.ScheduleSongAutoSyncUseCaseImpl

@Module
@InstallIn(SingletonComponent::class)
abstract class DomainModule {

    @Binds
    internal abstract fun bindGetNewSongUseCase(impl: GetNewSongUseCaseImpl): GetNewSongUseCase

    @Binds
    internal abstract fun bindScheduleSongAutoSyncUseCase(impl: ScheduleSongAutoSyncUseCaseImpl): ScheduleSongAutoSyncUseCase

    @Binds
    internal abstract fun bindIsSongAutoSyncEnabledUseCase(impl: IsSongAutoSyncEnabledUseCaseImpl): IsSongAutoSyncEnabledUseCase

    @Binds
    internal abstract fun bindCancelSongAutoSyncUseCase(impl: CancelSongAutoSyncUseCaseImpl): CancelSongAutoSyncUseCase
}
