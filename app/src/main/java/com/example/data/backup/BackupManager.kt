package com.example.data.backup

import androidx.room.withTransaction
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.BackupDao
import com.example.core.datastore.PreferencesDataSource
import com.example.domain.backup.BackupAchievementsPayload
import com.example.domain.backup.BackupChallengesPayload
import com.example.domain.backup.BackupCompetitivePayload
import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupGameProgressPayload
import com.example.domain.backup.BackupMatchHistoryPayload
import com.example.domain.backup.BackupMetadata
import com.example.domain.backup.BackupProfilesPayload
import com.example.domain.backup.BackupRecordCounts
import com.example.domain.backup.BackupSettingsPayload
import com.example.domain.backup.BackupSnapshot
import com.example.domain.backup.BackupStatisticsPayload
import com.example.domain.backup.BackupTournamentsPayload
import com.example.domain.backup.BackupTutorialsPayload
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Captures a consistent, point-in-time snapshot of all 23 Room tables
 * (inside a Room transaction) plus all DataStore preferences, Quick Match settings,
 * and tutorial completion states for all 8 games.
 */
@Singleton
class BackupManager @Inject constructor(
    private val database: DesiAataDatabase,
    private val backupDao: BackupDao,
    private val preferencesDataSource: PreferencesDataSource
) {
    suspend fun captureConsistentSnapshot(
        appVersionName: String,
        createdAtEpochMs: Long = System.currentTimeMillis()
    ): BackupSnapshot {
        val globalPrefs = preferencesDataSource.userPreferences.first()
        val quickMatchPrefs = preferencesDataSource.getQuickMatchPreferences()
        val tutorialRaw = preferencesDataSource.observeTutorialProgressRaw().first()

        return database.withTransaction {
            val games = backupDao.getAllGames()
            val rulesets = backupDao.getAllPuliMekaRulesets()
            val players = backupDao.getAllPlayers()
            val userSettings = backupDao.getAllUserSettings()
            val puliMatches = backupDao.getAllPuliMekaMatches()
            val puliMoves = backupDao.getAllPuliMekaMoves()
            val tradMatches = backupDao.getAllTraditionalMatches()
            val tradMoves = backupDao.getAllTraditionalMoves()
            val history = backupDao.getAllMatchHistory()
            val participants = backupDao.getAllMatchParticipants()
            val stats = backupDao.getAllPlayerStatistics()
            val gameStats = backupDao.getAllPlayerGameStatistics()
            val achievements = backupDao.getAllAchievements()
            val tournaments = backupDao.getAllTournaments()
            val tParticipants = backupDao.getAllTournamentParticipants()
            val tRounds = backupDao.getAllTournamentRounds()
            val tMatches = backupDao.getAllTournamentMatches()
            val tStandings = backupDao.getAllTournamentStandings()
            val challenges = backupDao.getAllChallengeInstances()
            val cRewards = backupDao.getAllChallengeRewards()
            val series = backupDao.getAllSeries()
            val sMatches = backupDao.getAllSeriesMatches()
            val links = backupDao.getAllCompetitiveMatchLinks()

            BackupSnapshot(
                metadata = BackupMetadata(
                    createdAtEpochMs = createdAtEpochMs,
                    appVersionName = appVersionName,
                    databaseSchemaVersion = BackupConstants.DATABASE_SCHEMA_VERSION,
                    backupFormatVersion = BackupConstants.BACKUP_FORMAT_VERSION,
                    gamesIncluded = games.map { it.toBackupDto() }
                ),
                profiles = BackupProfilesPayload(players = players.map { it.toBackupDto() }),
                settings = BackupSettingsPayload(
                    userSettings = userSettings.map { it.toBackupDto() },
                    globalPreferences = globalPrefs.toGlobalBackupDto(quickMatchPrefs)
                ),
                gameProgress = BackupGameProgressPayload(
                    puliMekaRulesets = rulesets.map { it.toBackupDto() },
                    puliMekaMatches = puliMatches.map { it.toBackupDto() },
                    puliMekaMoves = puliMoves.map { it.toBackupDto() },
                    traditionalMatches = tradMatches.map { it.toBackupDto() },
                    traditionalMoves = tradMoves.map { it.toBackupDto() }
                ),
                matchHistory = BackupMatchHistoryPayload(
                    matchHistory = history.map { it.toBackupDto() },
                    matchParticipants = participants.map { it.toBackupDto() }
                ),
                statistics = BackupStatisticsPayload(
                    playerStatistics = stats.map { it.toBackupDto() },
                    playerGameStatistics = gameStats.map { it.toBackupDto() }
                ),
                achievements = BackupAchievementsPayload(
                    achievements = achievements.map { it.toBackupDto() }
                ),
                tournaments = BackupTournamentsPayload(
                    tournaments = tournaments.map { it.toBackupDto() },
                    participants = tParticipants.map { it.toBackupDto() },
                    rounds = tRounds.map { it.toBackupDto() },
                    matches = tMatches.map { it.toBackupDto() },
                    standings = tStandings.map { it.toBackupDto() }
                ),
                challenges = BackupChallengesPayload(
                    instances = challenges.map { it.toBackupDto() },
                    rewards = cRewards.map { it.toBackupDto() }
                ),
                tutorials = BackupTutorialsPayload(
                    tutorialProgressByGame = tutorialRaw
                ),
                competitive = BackupCompetitivePayload(
                    series = series.map { it.toBackupDto() },
                    seriesMatches = sMatches.map { it.toBackupDto() },
                    matchLinks = links.map { it.toBackupDto() }
                )
            )
        }
    }

    suspend fun readCurrentCounts(): BackupRecordCounts {
        return database.withTransaction {
            val puli = backupDao.getAllPuliMekaMatches()
            val trad = backupDao.getAllTraditionalMatches()
            val active = puli.count { it.matchStatus == "IN_PROGRESS" || it.matchStatus == "PAUSED" } +
                trad.count { it.matchStatus == "IN_PROGRESS" || it.matchStatus == "PAUSED" }
            val completed = maxOf(
                backupDao.getAllMatchHistory().size,
                puli.count { it.matchStatus == "COMPLETED" } + trad.count { it.matchStatus == "COMPLETED" }
            )
            BackupRecordCounts(
                profiles = backupDao.getAllPlayers().size,
                userSettings = backupDao.getAllUserSettings().size,
                puliMekaRulesets = backupDao.getAllPuliMekaRulesets().size,
                puliMekaMatches = puli.size,
                puliMekaMoves = backupDao.getAllPuliMekaMoves().size,
                traditionalMatches = trad.size,
                traditionalMoves = backupDao.getAllTraditionalMoves().size,
                activeMatches = active,
                completedMatches = completed,
                matchHistory = backupDao.getAllMatchHistory().size,
                matchParticipants = backupDao.getAllMatchParticipants().size,
                playerStatistics = backupDao.getAllPlayerStatistics().size,
                playerGameStatistics = backupDao.getAllPlayerGameStatistics().size,
                achievements = backupDao.getAllAchievements().size,
                tournaments = backupDao.getAllTournaments().size,
                tournamentParticipants = backupDao.getAllTournamentParticipants().size,
                tournamentRounds = backupDao.getAllTournamentRounds().size,
                tournamentMatches = backupDao.getAllTournamentMatches().size,
                tournamentStandings = backupDao.getAllTournamentStandings().size,
                challenges = backupDao.getAllChallengeInstances().size,
                challengeRewards = backupDao.getAllChallengeRewards().size,
                series = backupDao.getAllSeries().size,
                seriesMatches = backupDao.getAllSeriesMatches().size,
                competitiveLinks = backupDao.getAllCompetitiveMatchLinks().size
            )
        }
    }

    suspend fun collectExistingIds(): ExistingDatabaseIds {
        return database.withTransaction {
            val players = backupDao.getAllPlayers()
            val settings = backupDao.getAllUserSettings()
            val rulesets = backupDao.getAllPuliMekaRulesets()
            val puliMatches = backupDao.getAllPuliMekaMatches()
            val tradMatches = backupDao.getAllTraditionalMatches()
            val history = backupDao.getAllMatchHistory()
            val participants = backupDao.getAllMatchParticipants()
            val stats = backupDao.getAllPlayerStatistics()
            val gameStats = backupDao.getAllPlayerGameStatistics()
            val achievements = backupDao.getAllAchievements()
            val tournaments = backupDao.getAllTournaments()
            val tParticipants = backupDao.getAllTournamentParticipants()
            val tRounds = backupDao.getAllTournamentRounds()
            val tMatches = backupDao.getAllTournamentMatches()
            val tStandings = backupDao.getAllTournamentStandings()
            val challenges = backupDao.getAllChallengeInstances()
            val rewards = backupDao.getAllChallengeRewards()
            val series = backupDao.getAllSeries()
            val sMatches = backupDao.getAllSeriesMatches()
            val links = backupDao.getAllCompetitiveMatchLinks()

            ExistingDatabaseIds(
                playerIds = players.mapTo(HashSet()) { it.playerId },
                userSettingsPlayerIds = settings.mapTo(HashSet()) { it.playerId },
                puliMekaRulesetIds = rulesets.mapTo(HashSet()) { it.rulesetId },
                puliMekaMatchIds = puliMatches.mapTo(HashSet()) { it.matchId },
                traditionalMatchIds = tradMatches.mapTo(HashSet()) { it.matchId },
                matchHistoryIds = history.mapTo(HashSet()) { it.matchId },
                matchParticipantKeys = participants.mapTo(HashSet()) { it.matchId to it.seatIndex },
                playerStatsIds = stats.mapTo(HashSet()) { it.playerId },
                playerGameStatsKeys = gameStats.mapTo(HashSet()) { it.playerId to it.gameId },
                achievementIds = achievements.mapTo(HashSet()) { it.achievementId },
                achievementPlayerCodeKeys = achievements.mapTo(HashSet()) { it.playerId to it.code },
                tournamentIds = tournaments.mapTo(HashSet()) { it.tournamentId },
                tournamentParticipantKeys = tParticipants.mapTo(HashSet()) { it.tournamentId to it.participantId },
                tournamentRoundKeys = tRounds.mapTo(HashSet()) { Triple(it.tournamentId, it.bracketType, it.roundNumber) },
                tournamentMatchIds = tMatches.mapTo(HashSet()) { it.tournamentMatchId },
                tournamentMatchKeys = tMatches.mapTo(HashSet()) { it.tournamentId to it.matchKey },
                tournamentStandingKeys = tStandings.mapTo(HashSet()) { it.tournamentId to it.participantId },
                challengeIds = challenges.mapTo(HashSet()) { it.challengeId },
                challengeUniqueKeys = challenges.mapTo(HashSet()) { Triple(it.playerId, it.periodKey, it.definitionId) },
                challengeRewardIds = rewards.mapTo(HashSet()) { it.rewardId },
                challengeRewardUniqueKeys = rewards.mapTo(HashSet()) { it.playerId to it.challengeId },
                seriesIds = series.mapTo(HashSet()) { it.seriesId },
                seriesMatchIds = sMatches.mapTo(HashSet()) { it.seriesMatchId },
                seriesMatchUniqueKeys = sMatches.mapTo(HashSet()) { it.seriesId to it.linkedGameMatchId },
                competitiveLinkIds = links.mapTo(HashSet()) { it.gameMatchId }
            )
        }
    }
}
