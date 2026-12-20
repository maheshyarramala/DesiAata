package com.example.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.core.database.dao.AchievementDao
import com.example.core.database.dao.BackupDao
import com.example.core.database.dao.ChallengeDao
import com.example.core.database.dao.CompetitiveDao
import com.example.core.database.dao.GameDao
import com.example.core.database.dao.MatchHistoryDao
import com.example.core.database.dao.MatchParticipantDao
import com.example.core.database.dao.PlayerDao
import com.example.core.database.dao.PlayerGameStatisticsDao
import com.example.core.database.dao.PlayerStatisticsDao
import com.example.core.database.dao.PuliMekaDao
import com.example.core.database.dao.TournamentDao
import com.example.core.database.dao.TraditionalMatchDao
import com.example.core.database.dao.UserSettingsDao
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ChallengeInstanceEntity
import com.example.core.database.entity.ChallengeRewardEntity
import com.example.core.database.entity.CompetitiveMatchLinkEntity
import com.example.core.database.entity.GameEntity
import com.example.core.database.entity.MatchHistoryEntity
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.PlayerEntity
import com.example.core.database.entity.PlayerGameStatisticsEntity
import com.example.core.database.entity.PlayerStatisticsEntity
import com.example.core.database.entity.PuliMekaMatchEntity
import com.example.core.database.entity.PuliMekaMoveEntity
import com.example.core.database.entity.PuliMekaRulesetEntity
import com.example.core.database.entity.SeriesEntity
import com.example.core.database.entity.SeriesMatchEntity
import com.example.core.database.entity.TournamentEntity
import com.example.core.database.entity.TournamentMatchEntity
import com.example.core.database.entity.TournamentParticipantEntity
import com.example.core.database.entity.TournamentRoundEntity
import com.example.core.database.entity.TournamentStandingEntity
import com.example.core.database.entity.TraditionalMatchEntity
import com.example.core.database.entity.TraditionalMoveEntity
import com.example.core.database.entity.UserSettingsEntity

@Database(
    entities = [
        PlayerEntity::class,
        GameEntity::class,
        MatchHistoryEntity::class,
        PlayerStatisticsEntity::class,
        AchievementEntity::class,
        UserSettingsEntity::class,
        PuliMekaRulesetEntity::class,
        PuliMekaMatchEntity::class,
        PuliMekaMoveEntity::class,
        TraditionalMatchEntity::class,
        TraditionalMoveEntity::class,
        MatchParticipantEntity::class,
        PlayerGameStatisticsEntity::class,
        TournamentEntity::class,
        TournamentParticipantEntity::class,
        TournamentRoundEntity::class,
        TournamentMatchEntity::class,
        TournamentStandingEntity::class,
        ChallengeInstanceEntity::class,
        ChallengeRewardEntity::class,
        SeriesEntity::class,
        SeriesMatchEntity::class,
        CompetitiveMatchLinkEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class DesiAataDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun gameDao(): GameDao
    abstract fun matchHistoryDao(): MatchHistoryDao
    abstract fun playerStatisticsDao(): PlayerStatisticsDao
    abstract fun achievementDao(): AchievementDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun puliMekaDao(): PuliMekaDao
    abstract fun traditionalMatchDao(): TraditionalMatchDao
    abstract fun matchParticipantDao(): MatchParticipantDao
    abstract fun playerGameStatisticsDao(): PlayerGameStatisticsDao
    abstract fun tournamentDao(): TournamentDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun competitiveDao(): CompetitiveDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val DATABASE_NAME = "desiaata_local.db"
    }
}
