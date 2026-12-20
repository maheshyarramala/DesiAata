package com.example.data.competitive.di

import com.example.data.challenge.OfflineChallengeRepository
import com.example.data.competitive.OfflineCompetitiveRepository
import com.example.data.tournament.OfflineTournamentRepository
import com.example.domain.challenge.ChallengeRepository
import com.example.domain.competitive.CompetitiveRepository
import com.example.domain.tournament.TournamentRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CompetitiveDataModule {

    @Binds
    @Singleton
    abstract fun bindTournamentRepository(
        impl: OfflineTournamentRepository
    ): TournamentRepository

    @Binds
    @Singleton
    abstract fun bindChallengeRepository(
        impl: OfflineChallengeRepository
    ): ChallengeRepository

    @Binds
    @Singleton
    abstract fun bindCompetitiveRepository(
        impl: OfflineCompetitiveRepository
    ): CompetitiveRepository
}
