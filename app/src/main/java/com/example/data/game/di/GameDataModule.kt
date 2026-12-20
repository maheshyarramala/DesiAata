package com.example.data.game.di

import com.example.data.game.LocalGameRepository
import com.example.data.game.OfflineTraditionalMatchRepository
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalMatchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class GameDataModule {

    @Binds
    @Singleton
    abstract fun bindGameRepository(impl: LocalGameRepository): GameRepository

    @Binds
    @Singleton
    abstract fun bindTraditionalMatchRepository(
        impl: OfflineTraditionalMatchRepository
    ): TraditionalMatchRepository
}
