package com.example.data.player.di

import com.example.data.player.OfflinePlayerRepository
import com.example.domain.player.PlayerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlayerDataModule {

    @Binds
    @Singleton
    abstract fun bindPlayerRepository(impl: OfflinePlayerRepository): PlayerRepository
}
