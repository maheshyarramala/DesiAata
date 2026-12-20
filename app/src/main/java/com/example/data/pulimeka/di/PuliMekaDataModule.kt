package com.example.data.pulimeka.di

import com.example.data.pulimeka.OfflinePuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.ai.PuliMekaAI
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PuliMekaDataModule {

    @Binds
    @Singleton
    abstract fun bindPuliMekaMatchRepository(
        impl: OfflinePuliMekaMatchRepository
    ): PuliMekaMatchRepository

    @Binds
    @Singleton
    abstract fun bindPuliMekaAI(
        impl: PuliMekaAIEngine
    ): PuliMekaAI
}
