package me.hrant.domain.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import me.hrant.domain.usecase.GetNewSongUseCase
import me.hrant.domain.usecase.GetNewSongUseCaseImpl

@Module
@InstallIn(SingletonComponent::class)
abstract class DomainModule {

    @Binds
    internal abstract fun bindGetNewSongUseCase(impl: GetNewSongUseCaseImpl): GetNewSongUseCase
}
