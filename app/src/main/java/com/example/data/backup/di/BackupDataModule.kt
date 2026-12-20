package com.example.data.backup.di

import android.content.Context
import com.example.data.backup.BackupReminderScheduler
import com.example.data.backup.OfflineBackupRepository
import com.example.domain.backup.BackupRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BackupDataModule {

    @Binds
    @Singleton
    abstract fun bindBackupRepository(
        impl: OfflineBackupRepository
    ): BackupRepository

    companion object {
        @Provides
        @Singleton
        fun provideBackupReminderScheduler(
            @ApplicationContext context: Context
        ): BackupReminderScheduler = BackupReminderScheduler(context)
    }
}
