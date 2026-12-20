package com.example.domain.challenge

import kotlinx.coroutines.flow.Flow

interface ChallengeRepository {
    fun observeChallengesForPlayer(playerId: String): Flow<List<ChallengeInstance>>
    fun observeRewardsForPlayer(playerId: String): Flow<List<ChallengeReward>>
    suspend fun ensureAndRefreshChallenges(playerId: String, nowEpochMs: Long = System.currentTimeMillis())
    suspend fun claimReward(playerId: String, challengeId: String): Result<ChallengeReward>
}
