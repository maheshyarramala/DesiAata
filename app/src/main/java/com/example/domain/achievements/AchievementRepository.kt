package com.example.domain.achievements

import kotlinx.coroutines.flow.Flow

interface AchievementRepository {
    fun observeAchievementsForPlayer(playerId: String): Flow<List<PlayerAchievement>>
    suspend fun evaluateAndPersist(context: MatchCompletionContext): List<UnlockedAchievementBanner>
    suspend fun reconcilePlayerAchievements(playerId: String, playerName: String)
    suspend fun unlockAchievementByCode(
        playerId: String,
        playerName: String,
        code: String,
        unlockedAtEpochMs: Long = System.currentTimeMillis()
    ): List<UnlockedAchievementBanner>
}
