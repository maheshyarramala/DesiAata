package com.example.domain.game.games.pulimeka

import kotlinx.coroutines.flow.Flow

data class PuliMekaSavedMatch(
    val state: PuliMekaGameState,
    val assignment: PuliMekaPlayerAssignment,
    val ruleset: PuliMekaRuleset,
    val moves: List<PuliMekaMove>
)

data class PuliMekaStatsSummary(
    val matchesPlayed: Int = 0,
    val humanVsHumanMatches: Int = 0,
    val humanVsAiMatches: Int = 0,
    val humanAiWins: Int = 0,
    val humanAiLosses: Int = 0,
    val tigerVictories: Int = 0,
    val goatVictories: Int = 0,
    val draws: Int = 0,
    val tigerWinPercentage: Float = 0f,
    val goatWinPercentage: Float = 0f,
    val totalCaptures: Int = 0,
    val averageDurationMs: Long = 0L,
    val averageMovesPerMatch: Float = 0f,
    val recentCompletedMatches: List<PuliMekaSavedMatch> = emptyList()
)

interface PuliMekaMatchRepository {
    suspend fun ensureRulesetsSeeded()
    fun observeRulesets(): Flow<List<PuliMekaRuleset>>
    suspend fun getRuleset(rulesetId: String): PuliMekaRuleset
    fun observeActiveMatch(): Flow<PuliMekaSavedMatch?>
    suspend fun getActiveMatch(): PuliMekaSavedMatch?
    suspend fun getMatchById(matchId: String): PuliMekaSavedMatch?
    fun observeMatchById(matchId: String): Flow<PuliMekaSavedMatch?>
    fun observePuliMekaStatistics(): Flow<PuliMekaStatsSummary>
    suspend fun saveMatchSnapshot(
        state: PuliMekaGameState,
        assignment: PuliMekaPlayerAssignment
    )
    suspend fun recordCompletedMatch(
        state: PuliMekaGameState,
        assignment: PuliMekaPlayerAssignment
    )
    suspend fun deleteMatch(matchId: String)
}
