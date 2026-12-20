package com.example.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.database.DatabaseMigrations
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.AchievementDao
import com.example.core.database.dao.GameDao
import com.example.core.database.dao.MatchHistoryDao
import com.example.core.database.dao.PlayerDao
import com.example.core.database.dao.PlayerStatisticsDao
import com.example.core.database.dao.UserSettingsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDesiAataDatabase(
        @ApplicationContext context: Context
    ): DesiAataDatabase =
        Room.databaseBuilder(
            context,
            DesiAataDatabase::class.java,
            DesiAataDatabase.DATABASE_NAME
        )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys=ON;")
                    }
                }
            )
            .build()

    @Provides
    fun providePlayerDao(database: DesiAataDatabase): PlayerDao = database.playerDao()

    @Provides
    fun provideGameDao(database: DesiAataDatabase): GameDao = database.gameDao()

    @Provides
    fun provideMatchHistoryDao(database: DesiAataDatabase): MatchHistoryDao =
        database.matchHistoryDao()

    @Provides
    fun providePlayerStatisticsDao(database: DesiAataDatabase): PlayerStatisticsDao =
        database.playerStatisticsDao()

    @Provides
    fun provideAchievementDao(database: DesiAataDatabase): AchievementDao =
        database.achievementDao()

    @Provides
    fun provideUserSettingsDao(database: DesiAataDatabase): UserSettingsDao =
        database.userSettingsDao()

    @Provides
    fun providePuliMekaDao(database: DesiAataDatabase): com.example.core.database.dao.PuliMekaDao =
        database.puliMekaDao()

    @Provides
    fun provideTraditionalMatchDao(database: DesiAataDatabase): com.example.core.database.dao.TraditionalMatchDao =
        database.traditionalMatchDao()

    @Provides
    fun provideMatchParticipantDao(database: DesiAataDatabase): com.example.core.database.dao.MatchParticipantDao =
        database.matchParticipantDao()

    @Provides
    fun providePlayerGameStatisticsDao(database: DesiAataDatabase): com.example.core.database.dao.PlayerGameStatisticsDao =
        database.playerGameStatisticsDao()

    @Provides
    fun provideTournamentDao(database: DesiAataDatabase): com.example.core.database.dao.TournamentDao =
        database.tournamentDao()

    @Provides
    fun provideChallengeDao(database: DesiAataDatabase): com.example.core.database.dao.ChallengeDao =
        database.challengeDao()

    @Provides
    fun provideCompetitiveDao(database: DesiAataDatabase): com.example.core.database.dao.CompetitiveDao =
        database.competitiveDao()

    @Provides
    fun provideBackupDao(database: DesiAataDatabase): com.example.core.database.dao.BackupDao =
        database.backupDao()
}
