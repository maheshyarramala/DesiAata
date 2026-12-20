package com.example.domain.statistics

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.PlayerAvatar
import com.example.domain.ai.AIDifficulty

enum class DateRangeFilter(val displayName: String) {
    TODAY("Today"),
    LAST_7_DAYS("7 Days"),
    LAST_30_DAYS("30 Days"),
    ALL_TIME("All Time")
}

enum class OpponentTypeFilter(val displayName: String) {
    ALL("All Modes"),
    HUMAN_VS_AI("vs AI"),
    HUMAN_VS_HUMAN("Local 2P+")
}

enum class OutcomeFilter(val displayName: String) {
    ALL("All Outcomes"),
    WIN("Wins"),
    LOSS("Losses"),
    DRAW("Draws")
}

enum class MatchSourceType {
    PULI_MEKA,
    TRADITIONAL
}

enum class LeaderboardCategory(val displayName: String) {
    MATCH_STANDINGS("Matches"),
    TOURNAMENTS("Tournaments"),
    CHALLENGES("Challenges")
}

enum class LeaderboardSortBy(val displayName: String) {
    WINS("Total Wins"),
    WIN_RATE("Win Rate"),
    MATCHES("Matches Played"),
    BEST_STREAK("Best Streak"),
    AI_WINS("AI Victories"),
    TOURNAMENT_WINS("Tournament Wins"),
    CHALLENGE_POINTS("Challenge Points")
}

data class MatchParticipantSummary(
    val seatIndex: Int,
    val playerId: String?,
    val displayName: String,
    val isAi: Boolean,
    val outcome: MatchOutcome
)

data class EnrichedMatchHistoryItem(
    val matchId: String,
    val gameId: GameId,
    val playerId: String,
    val playerName: String,
    val opponentSummary: String,
    val outcome: MatchOutcome,
    val matchMode: MatchMode,
    val aiDifficulty: AIDifficulty?,
    val sourceType: MatchSourceType,
    val moveCount: Int,
    val captureCount: Int,
    val durationMs: Long,
    val rulesetId: String,
    val rulesetVersion: String,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long,
    val participants: List<MatchParticipantSummary> = emptyList()
)

data class MatchDetailRecord(
    val summary: EnrichedMatchHistoryItem,
    val winnerName: String?,
    val winnerReason: String?,
    val isReplayAvailable: Boolean,
    val recentMovePreviews: List<String> = emptyList()
)

data class GamePerformanceBreakdown(
    val gameId: GameId,
    val totalMatches: Int,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val winPercentage: Float,
    val hvhMatches: Int,
    val hvhWins: Int,
    val hvaiMatches: Int,
    val hvaiWins: Int,
    val totalMoves: Int,
    val totalCaptures: Int,
    val averageDurationMs: Long,
    val bestWinStreak: Int
)

data class DifficultyWinRatePoint(
    val difficulty: AIDifficulty,
    val matches: Int,
    val wins: Int,
    val winPercentage: Float
)

data class TrendPoint(
    val label: String,
    val matches: Int,
    val wins: Int,
    val winPercentage: Float
)

data class StatisticsDashboardData(
    val totalMatches: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val winPercentage: Float = 0f,
    val bestWinStreak: Int = 0,
    val currentWinStreak: Int = 0,
    val favoriteGameId: GameId? = null,
    val totalMoves: Int = 0,
    val totalCaptures: Int = 0,
    val totalDurationMs: Long = 0L,
    val gameBreakdowns: List<GamePerformanceBreakdown> = emptyList(),
    val difficultyBreakdown: List<DifficultyWinRatePoint> = emptyList(),
    val trendPoints: List<TrendPoint> = emptyList()
)

data class LocalLeaderboardEntry(
    val rank: Int,
    val playerId: String,
    val nickname: String,
    val avatar: PlayerAvatar,
    val preferredColorToken: String,
    val isGuest: Boolean,
    val isActive: Boolean,
    val totalMatches: Int,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val winPercentage: Float,
    val bestWinStreak: Int,
    val currentWinStreak: Int,
    val favoriteGameId: GameId?,
    val tournamentWins: Int = 0,
    val challengePoints: Int = 0,
    val aiWins: Int = 0
)
