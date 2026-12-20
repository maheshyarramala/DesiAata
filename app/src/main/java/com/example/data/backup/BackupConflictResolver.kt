package com.example.data.backup

import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ChallengeInstanceEntity
import com.example.core.database.entity.ChallengeRewardEntity
import com.example.core.database.entity.CompetitiveMatchLinkEntity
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
import com.example.domain.backup.BackupSnapshot
import javax.inject.Inject
import javax.inject.Singleton

data class ExistingDatabaseIds(
    val playerIds: Set<String>,
    val userSettingsPlayerIds: Set<String>,
    val puliMekaRulesetIds: Set<String>,
    val puliMekaMatchIds: Set<String>,
    val traditionalMatchIds: Set<String>,
    val matchHistoryIds: Set<String>,
    val matchParticipantKeys: Set<Pair<String, Int>>,
    val playerStatsIds: Set<String>,
    val playerGameStatsKeys: Set<Pair<String, String>>,
    val achievementIds: Set<String>,
    val achievementPlayerCodeKeys: Set<Pair<String, String>>,
    val tournamentIds: Set<String>,
    val tournamentParticipantKeys: Set<Pair<String, String>>,
    val tournamentRoundKeys: Set<Triple<String, String, Int>>,
    val tournamentMatchIds: Set<String>,
    val tournamentMatchKeys: Set<Pair<String, String>>,
    val tournamentStandingKeys: Set<Pair<String, String>>,
    val challengeIds: Set<String>,
    val challengeUniqueKeys: Set<Triple<String, String, String>>,
    val challengeRewardIds: Set<String>,
    val challengeRewardUniqueKeys: Set<Pair<String, String>>,
    val seriesIds: Set<String>,
    val seriesMatchIds: Set<String>,
    val seriesMatchUniqueKeys: Set<Pair<String, String>>,
    val competitiveLinkIds: Set<String>
)

data class MergePlan(
    val playersToInsert: List<PlayerEntity>,
    val userSettingsToInsert: List<UserSettingsEntity>,
    val puliMekaRulesetsToInsert: List<PuliMekaRulesetEntity>,
    val puliMekaMatchesToInsert: List<PuliMekaMatchEntity>,
    val puliMekaMovesToInsert: List<PuliMekaMoveEntity>,
    val traditionalMatchesToInsert: List<TraditionalMatchEntity>,
    val traditionalMovesToInsert: List<TraditionalMoveEntity>,
    val matchHistoryToInsert: List<MatchHistoryEntity>,
    val matchParticipantsToInsert: List<MatchParticipantEntity>,
    val playerStatsToInsert: List<PlayerStatisticsEntity>,
    val playerGameStatsToInsert: List<PlayerGameStatisticsEntity>,
    val achievementsToInsert: List<AchievementEntity>,
    val tournamentsToInsert: List<TournamentEntity>,
    val tournamentParticipantsToInsert: List<TournamentParticipantEntity>,
    val tournamentRoundsToInsert: List<TournamentRoundEntity>,
    val tournamentMatchesToInsert: List<TournamentMatchEntity>,
    val tournamentStandingsToInsert: List<TournamentStandingEntity>,
    val challengesToInsert: List<ChallengeInstanceEntity>,
    val challengeRewardsToInsert: List<ChallengeRewardEntity>,
    val seriesToInsert: List<SeriesEntity>,
    val seriesMatchesToInsert: List<SeriesMatchEntity>,
    val competitiveLinksToInsert: List<CompetitiveMatchLinkEntity>,
    val skippedDuplicates: Int,
    val notes: List<String>
)

/**
 * Pure non-destructive conflict resolver for Merge Import.
 * Never overwrites existing profiles, matches, achievements, tournament brackets,
 * challenge rewards, or series records; strictly enforces unique constraints and FK integrity.
 */
@Singleton
class BackupConflictResolver @Inject constructor() {

    fun buildMergePlan(
        incoming: BackupSnapshot,
        existing: ExistingDatabaseIds
    ): MergePlan {
        var skipped = 0
        val notes = mutableListOf<String>()

        val playersToInsert = incoming.profiles.players.filter {
            if (it.playerId in existing.playerIds) { skipped++; false } else true
        }.map { it.toEntity() }
        val allPlayerIdsAfter = existing.playerIds + playersToInsert.map { it.playerId }

        val userSettingsToInsert = incoming.settings.userSettings.filter {
            if (it.playerId in existing.userSettingsPlayerIds || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val rulesetsToInsert = incoming.gameProgress.puliMekaRulesets.filter {
            if (it.rulesetId in existing.puliMekaRulesetIds) { skipped++; false } else true
        }.map { it.toEntity() }

        val puliMatchesToInsert = incoming.gameProgress.puliMekaMatches.filter {
            if (it.matchId in existing.puliMekaMatchIds) { skipped++; false } else true
        }.map { it.toEntity() }
        val newPuliMatchIds = puliMatchesToInsert.map { it.matchId }.toSet()
        // Only insert moves for newly imported matches to guarantee zero duplicate move numbers
        val puliMovesToInsert = incoming.gameProgress.puliMekaMoves.filter {
            it.matchId in newPuliMatchIds
        }.map { it.toEntity() }

        val tradMatchesToInsert = incoming.gameProgress.traditionalMatches.filter {
            if (it.matchId in existing.traditionalMatchIds) { skipped++; false } else true
        }.map { it.toEntity() }
        val newTradMatchIds = tradMatchesToInsert.map { it.matchId }.toSet()
        val tradMovesToInsert = incoming.gameProgress.traditionalMoves.filter {
            it.matchId in newTradMatchIds
        }.map { it.toEntity() }

        val matchHistoryToInsert = incoming.matchHistory.matchHistory.filter {
            if (it.matchId in existing.matchHistoryIds || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val matchParticipantsToInsert = incoming.matchHistory.matchParticipants.filter {
            val key = it.matchId to it.seatIndex
            if (key in existing.matchParticipantKeys) { skipped++; false } else true
        }.map { p ->
            val safePlayerId = if (p.playerId != null && p.playerId in allPlayerIdsAfter) p.playerId else null
            p.copy(playerId = safePlayerId).toEntity()
        }

        val playerStatsToInsert = incoming.statistics.playerStatistics.filter {
            if (it.playerId in existing.playerStatsIds || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val playerGameStatsToInsert = incoming.statistics.playerGameStatistics.filter {
            val key = it.playerId to it.gameId
            if (key in existing.playerGameStatsKeys || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val achievementsToInsert = incoming.achievements.achievements.filter {
            val uniqueKey = it.playerId to it.code
            if (it.achievementId in existing.achievementIds || uniqueKey in existing.achievementPlayerCodeKeys || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val tournamentsToInsert = incoming.tournaments.tournaments.filter {
            if (it.tournamentId in existing.tournamentIds) { skipped++; false } else true
        }.map { it.toEntity() }
        val newTournamentIds = tournamentsToInsert.map { it.tournamentId }.toSet()

        val tournamentParticipantsToInsert = incoming.tournaments.participants.filter {
            it.tournamentId in newTournamentIds && (it.tournamentId to it.participantId) !in existing.tournamentParticipantKeys
        }.map { p ->
            val safePlayerId = if (p.playerId != null && p.playerId in allPlayerIdsAfter) p.playerId else null
            p.copy(playerId = safePlayerId).toEntity()
        }

        val tournamentRoundsToInsert = incoming.tournaments.rounds.filter {
            it.tournamentId in newTournamentIds && Triple(it.tournamentId, it.bracketType, it.roundNumber) !in existing.tournamentRoundKeys
        }.map { it.toEntity() }

        val tournamentMatchesToInsert = incoming.tournaments.matches.filter {
            it.tournamentId in newTournamentIds &&
                it.tournamentMatchId !in existing.tournamentMatchIds &&
                (it.tournamentId to it.matchKey) !in existing.tournamentMatchKeys
        }.map { it.toEntity() }

        val tournamentStandingsToInsert = incoming.tournaments.standings.filter {
            it.tournamentId in newTournamentIds && (it.tournamentId to it.participantId) !in existing.tournamentStandingKeys
        }.map { it.toEntity() }

        val challengesToInsert = incoming.challenges.instances.filter {
            val uKey = Triple(it.playerId, it.periodKey, it.definitionId)
            if (it.challengeId in existing.challengeIds || uKey in existing.challengeUniqueKeys || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val challengeRewardsToInsert = incoming.challenges.rewards.filter {
            val uKey = it.playerId to it.challengeId
            if (it.rewardId in existing.challengeRewardIds || uKey in existing.challengeRewardUniqueKeys || it.playerId !in allPlayerIdsAfter) {
                skipped++; false
            } else true
        }.map { it.toEntity() }

        val seriesToInsert = incoming.competitive.series.filter {
            if (it.seriesId in existing.seriesIds) { skipped++; false } else true
        }.map { it.toEntity() }
        val newSeriesIds = seriesToInsert.map { it.seriesId }.toSet()

        val seriesMatchesToInsert = incoming.competitive.seriesMatches.filter {
            it.seriesId in newSeriesIds &&
                it.seriesMatchId !in existing.seriesMatchIds &&
                (it.seriesId to it.linkedGameMatchId) !in existing.seriesMatchUniqueKeys
        }.map { it.toEntity() }

        val competitiveLinksToInsert = incoming.competitive.matchLinks.filter {
            if (it.gameMatchId in existing.competitiveLinkIds) { skipped++; false } else true
        }.map { it.toEntity() }

        notes += "Global theme, audio, and tutorial settings on this device were kept unchanged during Merge Import."
        if (skipped > 0) {
            notes += "$skipped existing or conflicting record(s) were preserved without overwriting."
        }
        if (tournamentsToInsert.size < incoming.tournaments.tournaments.size) {
            notes += "Existing tournaments with matching IDs were skipped intact to protect bracket integrity."
        }

        return MergePlan(
            playersToInsert = playersToInsert,
            userSettingsToInsert = userSettingsToInsert,
            puliMekaRulesetsToInsert = rulesetsToInsert,
            puliMekaMatchesToInsert = puliMatchesToInsert,
            puliMekaMovesToInsert = puliMovesToInsert,
            traditionalMatchesToInsert = tradMatchesToInsert,
            traditionalMovesToInsert = tradMovesToInsert,
            matchHistoryToInsert = matchHistoryToInsert,
            matchParticipantsToInsert = matchParticipantsToInsert,
            playerStatsToInsert = playerStatsToInsert,
            playerGameStatsToInsert = playerGameStatsToInsert,
            achievementsToInsert = achievementsToInsert,
            tournamentsToInsert = tournamentsToInsert,
            tournamentParticipantsToInsert = tournamentParticipantsToInsert,
            tournamentRoundsToInsert = tournamentRoundsToInsert,
            tournamentMatchesToInsert = tournamentMatchesToInsert,
            tournamentStandingsToInsert = tournamentStandingsToInsert,
            challengesToInsert = challengesToInsert,
            challengeRewardsToInsert = challengeRewardsToInsert,
            seriesToInsert = seriesToInsert,
            seriesMatchesToInsert = seriesMatchesToInsert,
            competitiveLinksToInsert = competitiveLinksToInsert,
            skippedDuplicates = skipped,
            notes = notes
        )
    }
}
