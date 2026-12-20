package com.example.core.model

enum class MatchOutcome {
    WIN,
    LOSS,
    DRAW,
    ABANDONED
}

enum class MatchMode(val displayLabel: String) {
    HUMAN_VS_HUMAN("Local 2-Player"),
    HUMAN_VS_AI("vs AI")
}

data class MatchRecord(
    val matchId: String,
    val gameId: GameId,
    val playerId: String,
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val durationMs: Long,
    val playerCount: Int,
    val outcome: MatchOutcome,
    val winnerId: String?,
    val moveCount: Int,
    val gameEngineVersion: String,
    val matchMode: MatchMode = MatchMode.HUMAN_VS_HUMAN,
    val aiDifficulty: String? = null
)

data class PlayerStatistics(
    val totalMatches: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val winPercentage: Float = 0f,
    val mostPlayedGameId: GameId? = null,
    val bestWinStreak: Int = 0,
    val currentWinStreak: Int = 0,
    val recentMatches: List<MatchRecord> = emptyList()
)

enum class MembershipTier(
    val id: String,
    val title: String,
    val priceDisplay: String,
    val billingPeriodLabel: String,
    val highlights: List<String>
) {
    FREE(
        id = "free",
        title = "Free Heritage",
        priceDisplay = "₹0",
        billingPeriodLabel = "Always Free",
        highlights = listOf(
            "All traditional games unlocked as released",
            "Basic offline AI opponents",
            "Ad-supported in future online/update releases"
        )
    ),
    PREMIUM_MONTHLY(
        id = "premium_monthly",
        title = "Royal Monthly",
        priceDisplay = "₹49",
        billingPeriodLabel = "per month",
        highlights = listOf(
            "Completely ad-free experience",
            "Premium teak & brass board themes",
            "Advanced tactical AI opponents",
            "Deep match analytics & opening stats"
        )
    ),
    PREMIUM_YEARLY(
        id = "premium_yearly",
        title = "Maharaja Yearly",
        priceDisplay = "₹399",
        billingPeriodLabel = "per year",
        highlights = listOf(
            "All Royal Monthly benefits included",
            "Exclusive heritage yearly board themes",
            "Curated seasonal & puzzle challenges"
        )
    )
}
