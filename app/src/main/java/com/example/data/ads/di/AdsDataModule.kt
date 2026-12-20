package com.example.data.ads.di

import com.example.domain.ads.AdConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AdsDataModule {

    @Provides
    @Singleton
    fun provideAdConfig(): AdConfig = AdConfig.fromBuildConfig()
}
