package com.example.data.statistics.di

import com.example.data.achievements.OfflineAchievementRepository
import com.example.data.statistics.OfflineStatisticsRepository
import com.example.domain.achievements.AchievementRepository
import com.example.domain.statistics.StatisticsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StatisticsDataModule {

    @Binds
    @Singleton
    abstract fun bindStatisticsRepository(
        impl: OfflineStatisticsRepository
    ): StatisticsRepository

    @Binds
    @Singleton
    abstract fun bindAchievementRepository(
        impl: OfflineAchievementRepository
    ): AchievementRepository
}
