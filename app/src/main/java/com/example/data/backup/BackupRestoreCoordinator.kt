package com.example.data.backup

import androidx.room.withTransaction
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.BackupDao
import com.example.core.datastore.PreferencesDataSource
import com.example.domain.backup.BackupError
import com.example.domain.backup.BackupResult
import com.example.domain.backup.BackupSnapshot
import com.example.domain.backup.RestoreMode
import com.example.domain.backup.RestoreSummary
import com.example.domain.game.GameRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.player.PlayerRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates atomic, failure-safe Full Restore and Merge Import transactions.
 * Always relies on a pre-created safety backup (managed by OfflineBackupRepository),
 * validates restored counts inside the transaction before committing, and preserves
 * rollback guarantees if any constraint or write error occurs.
 */
@Singleton
class BackupRestoreCoordinator @Inject constructor(
    private val database: DesiAataDatabase,
    private val backupDao: BackupDao,
    private val backupManager: BackupManager,
    private val conflictResolver: BackupConflictResolver,
    private val preferencesDataSource: PreferencesDataSource,
    private val gameRepository: GameRepository,
    private val puliMekaMatchRepository: PuliMekaMatchRepository,
    private val playerRepository: PlayerRepository
) {

    suspend fun applyRestore(
        snapshot: BackupSnapshot,
        mode: RestoreMode,
        safetyBackupFileName: String?,
        migrationNotes: List<String> = emptyList()
    ): BackupResult<RestoreSummary> {
        // Ensure static catalog rows exist before FK-constrained inserts
        gameRepository.ensureCatalogSeeded()
        puliMekaMatchRepository.ensureRulesetsSeeded()

        return when (mode) {
            RestoreMode.FULL_RESTORE -> applyFullRestore(snapshot, safetyBackupFileName, migrationNotes)
            RestoreMode.MERGE_IMPORT -> applyMergeImport(snapshot, safetyBackupFileName, migrationNotes)
        }
    }

    private suspend fun applyFullRestore(
        snapshot: BackupSnapshot,
        safetyBackupFileName: String?,
        migrationNotes: List<String>
    ): BackupResult<RestoreSummary> {
        return try {
            database.withTransaction {
                // Ensure games & rulesets referenced by imported records exist
                if (snapshot.metadata.gamesIncluded.isNotEmpty()) {
                    backupDao.insertGamesIgnore(snapshot.metadata.gamesIncluded.map { it.toEntity() })
                }
                if (snapshot.gameProgress.puliMekaRulesets.isNotEmpty()) {
                    backupDao.insertPuliMekaRulesetsIgnore(snapshot.gameProgress.puliMekaRulesets.map { it.toEntity() })
                }

                // Clear child tables first (FK-safe order)
                backupDao.clearCompetitiveMatchLinks()
                backupDao.clearSeriesMatches()
                backupDao.clearSeries()
                backupDao.clearChallengeRewards()
                backupDao.clearChallengeInstances()
                backupDao.clearTournamentStandings()
                backupDao.clearTournamentMatches()
                backupDao.clearTournamentRounds()
                backupDao.clearTournamentParticipants()
                backupDao.clearTournaments()
                backupDao.clearTraditionalMoves()
                backupDao.clearTraditionalMatches()
                backupDao.clearPuliMekaMoves()
                backupDao.clearPuliMekaMatches()
                backupDao.clearAchievements()
                backupDao.clearPlayerGameStatistics()
                backupDao.clearPlayerStatistics()
                backupDao.clearMatchParticipants()
                backupDao.clearMatchHistory()
                backupDao.clearUserSettings()
                backupDao.clearPlayers()

                // Insert parent tables first (FK-safe order)
                backupDao.insertPlayersReplace(snapshot.profiles.players.map { it.toEntity() })
                backupDao.insertUserSettingsReplace(snapshot.settings.userSettings.map { it.toEntity() })
                backupDao.insertPuliMekaMatchesReplace(snapshot.gameProgress.puliMekaMatches.map { it.toEntity() })
                backupDao.insertPuliMekaMovesReplace(snapshot.gameProgress.puliMekaMoves.map { it.toEntity() })
                backupDao.insertTraditionalMatchesReplace(snapshot.gameProgress.traditionalMatches.map { it.toEntity() })
                backupDao.insertTraditionalMovesReplace(snapshot.gameProgress.traditionalMoves.map { it.toEntity() })
                backupDao.insertMatchHistoryReplace(snapshot.matchHistory.matchHistory.map { it.toEntity() })
                backupDao.insertMatchParticipantsReplace(snapshot.matchHistory.matchParticipants.map { it.toEntity() })
                backupDao.insertPlayerStatisticsReplace(snapshot.statistics.playerStatistics.map { it.toEntity() })
                backupDao.insertPlayerGameStatisticsReplace(snapshot.statistics.playerGameStatistics.map { it.toEntity() })
                backupDao.insertAchievementsReplace(snapshot.achievements.achievements.map { it.toEntity() })
                backupDao.insertTournamentsReplace(snapshot.tournaments.tournaments.map { it.toEntity() })
                backupDao.insertTournamentParticipantsReplace(snapshot.tournaments.participants.map { it.toEntity() })
                backupDao.insertTournamentRoundsReplace(snapshot.tournaments.rounds.map { it.toEntity() })
                backupDao.insertTournamentMatchesReplace(snapshot.tournaments.matches.map { it.toEntity() })
                backupDao.insertTournamentStandingsReplace(snapshot.tournaments.standings.map { it.toEntity() })
                backupDao.insertChallengeInstancesReplace(snapshot.challenges.instances.map { it.toEntity() })
                backupDao.insertChallengeRewardsReplace(snapshot.challenges.rewards.map { it.toEntity() })
                backupDao.insertSeriesReplace(snapshot.competitive.series.map { it.toEntity() })
                backupDao.insertSeriesMatchesReplace(snapshot.competitive.seriesMatches.map { it.toEntity() })
                backupDao.insertCompetitiveMatchLinksReplace(snapshot.competitive.matchLinks.map { it.toEntity() })

                // Verify restored record counts inside the same transaction
                val restoredPlayers = backupDao.getAllPlayers().size
                val restoredPuli = backupDao.getAllPuliMekaMatches().size
                val restoredTrad = backupDao.getAllTraditionalMatches().size
                val restoredTournaments = backupDao.getAllTournaments().size
                val restoredChallenges = backupDao.getAllChallengeInstances().size
                val restoredAchievements = backupDao.getAllAchievements().size

                if (restoredPlayers != snapshot.profiles.players.size ||
                    restoredPuli != snapshot.gameProgress.puliMekaMatches.size ||
                    restoredTrad != snapshot.gameProgress.traditionalMatches.size ||
                    restoredTournaments != snapshot.tournaments.tournaments.size ||
                    restoredChallenges != snapshot.challenges.instances.size ||
                    restoredAchievements != snapshot.achievements.achievements.size
                ) {
                    throw IllegalStateException("Restored database count verification failed. Transaction rolled back.")
                }
            }

            // Guarantee an active default profile if backup was completely empty
            playerRepository.ensureDefaultPlayerExists()

            // Restore DataStore preferences after Room transaction succeeds
            snapshot.settings.globalPreferences?.let { globalDto ->
                preferencesDataSource.restoreGlobalPreferencesFromBackup(
                    userPrefs = globalDto.toUserPreferences(),
                    tutorialRaw = snapshot.tutorials.tutorialProgressByGame,
                    quickMatch = globalDto.toQuickMatchPreferences()
                )
            }

            BackupResult.Success(
                RestoreSummary(
                    mode = RestoreMode.FULL_RESTORE,
                    safetyBackupFileName = safetyBackupFileName,
                    profilesRestored = snapshot.profiles.players.size,
                    matchesRestored = snapshot.gameProgress.puliMekaMatches.size + snapshot.gameProgress.traditionalMatches.size,
                    achievementsRestored = snapshot.achievements.achievements.size,
                    tournamentsRestored = snapshot.tournaments.tournaments.size,
                    challengesRestored = snapshot.challenges.instances.size,
                    skippedDuplicates = 0,
                    notes = migrationNotes + listOf("All local data was verified and restored successfully.")
                )
            )
        } catch (t: Throwable) {
            BackupResult.Failure(
                BackupError.DatabaseFailure(
                    message = t.message ?: "Restore failed and previous data was preserved."
                )
            )
        }
    }

    private suspend fun applyMergeImport(
        snapshot: BackupSnapshot,
        safetyBackupFileName: String?,
        migrationNotes: List<String>
    ): BackupResult<RestoreSummary> {
        return try {
            var summary: RestoreSummary? = null
            database.withTransaction {
                val existingIds = backupManager.collectExistingIds()
                val plan = conflictResolver.buildMergePlan(snapshot, existingIds)

                if (snapshot.metadata.gamesIncluded.isNotEmpty()) {
                    backupDao.insertGamesIgnore(snapshot.metadata.gamesIncluded.map { it.toEntity() })
                }
                if (plan.puliMekaRulesetsToInsert.isNotEmpty()) {
                    backupDao.insertPuliMekaRulesetsIgnore(plan.puliMekaRulesetsToInsert)
                }
                if (plan.playersToInsert.isNotEmpty()) {
                    backupDao.insertPlayersIgnore(plan.playersToInsert)
                }
                if (plan.userSettingsToInsert.isNotEmpty()) {
                    backupDao.insertUserSettingsIgnore(plan.userSettingsToInsert)
                }
                if (plan.puliMekaMatchesToInsert.isNotEmpty()) {
                    backupDao.insertPuliMekaMatchesIgnore(plan.puliMekaMatchesToInsert)
                }
                if (plan.puliMekaMovesToInsert.isNotEmpty()) {
                    backupDao.insertPuliMekaMovesIgnore(plan.puliMekaMovesToInsert)
                }
                if (plan.traditionalMatchesToInsert.isNotEmpty()) {
                    backupDao.insertTraditionalMatchesIgnore(plan.traditionalMatchesToInsert)
                }
                if (plan.traditionalMovesToInsert.isNotEmpty()) {
                    backupDao.insertTraditionalMovesIgnore(plan.traditionalMovesToInsert)
                }
                if (plan.matchHistoryToInsert.isNotEmpty()) {
                    backupDao.insertMatchHistoryIgnore(plan.matchHistoryToInsert)
                }
                if (plan.matchParticipantsToInsert.isNotEmpty()) {
                    backupDao.insertMatchParticipantsIgnore(plan.matchParticipantsToInsert)
                }
                if (plan.playerStatsToInsert.isNotEmpty()) {
                    backupDao.insertPlayerStatisticsIgnore(plan.playerStatsToInsert)
                }
                if (plan.playerGameStatsToInsert.isNotEmpty()) {
                    backupDao.insertPlayerGameStatisticsIgnore(plan.playerGameStatsToInsert)
                }
                if (plan.achievementsToInsert.isNotEmpty()) {
                    backupDao.insertAchievementsIgnore(plan.achievementsToInsert)
                }
                if (plan.tournamentsToInsert.isNotEmpty()) {
                    backupDao.insertTournamentsIgnore(plan.tournamentsToInsert)
                }
                if (plan.tournamentParticipantsToInsert.isNotEmpty()) {
                    backupDao.insertTournamentParticipantsIgnore(plan.tournamentParticipantsToInsert)
                }
                if (plan.tournamentRoundsToInsert.isNotEmpty()) {
                    backupDao.insertTournamentRoundsIgnore(plan.tournamentRoundsToInsert)
                }
                if (plan.tournamentMatchesToInsert.isNotEmpty()) {
                    backupDao.insertTournamentMatchesIgnore(plan.tournamentMatchesToInsert)
                }
                if (plan.tournamentStandingsToInsert.isNotEmpty()) {
                    backupDao.insertTournamentStandingsIgnore(plan.tournamentStandingsToInsert)
                }
                if (plan.challengesToInsert.isNotEmpty()) {
                    backupDao.insertChallengeInstancesIgnore(plan.challengesToInsert)
                }
                if (plan.challengeRewardsToInsert.isNotEmpty()) {
                    backupDao.insertChallengeRewardsIgnore(plan.challengeRewardsToInsert)
                }
                if (plan.seriesToInsert.isNotEmpty()) {
                    backupDao.insertSeriesIgnore(plan.seriesToInsert)
                }
                if (plan.seriesMatchesToInsert.isNotEmpty()) {
                    backupDao.insertSeriesMatchesIgnore(plan.seriesMatchesToInsert)
                }
                if (plan.competitiveLinksToInsert.isNotEmpty()) {
                    backupDao.insertCompetitiveMatchLinksIgnore(plan.competitiveLinksToInsert)
                }

                summary = RestoreSummary(
                    mode = RestoreMode.MERGE_IMPORT,
                    safetyBackupFileName = safetyBackupFileName,
                    profilesRestored = plan.playersToInsert.size,
                    matchesRestored = plan.puliMekaMatchesToInsert.size + plan.traditionalMatchesToInsert.size,
                    achievementsRestored = plan.achievementsToInsert.size,
                    tournamentsRestored = plan.tournamentsToInsert.size,
                    challengesRestored = plan.challengesToInsert.size,
                    skippedDuplicates = plan.skippedDuplicates,
                    notes = migrationNotes + plan.notes
                )
            }
            BackupResult.Success(requireNotNull(summary))
        } catch (t: Throwable) {
            BackupResult.Failure(
                BackupError.DatabaseFailure(
                    message = t.message ?: "Merge import failed and existing data was preserved."
                )
            )
        }
    }
}
