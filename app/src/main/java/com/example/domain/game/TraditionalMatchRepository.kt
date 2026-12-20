package com.example.domain.game

import com.example.core.model.GameId
import kotlinx.coroutines.flow.Flow

interface TraditionalMatchRepository {
    fun observeLatestActiveMatch(): Flow<TraditionalSavedMatch?>
    fun observeActiveMatchForGame(gameId: GameId): Flow<TraditionalSavedMatch?>
    suspend fun getActiveMatchForGame(gameId: GameId): TraditionalSavedMatch?
    suspend fun getMatchById(matchId: String): TraditionalSavedMatch?
    fun observeMatchById(matchId: String): Flow<TraditionalSavedMatch?>
    fun observeGameStatistics(gameId: GameId): Flow<TraditionalGameStatsSummary>
    suspend fun saveMatchSnapshot(savedMatch: TraditionalSavedMatch)
    suspend fun recordCompletedMatch(savedMatch: TraditionalSavedMatch)
    suspend fun deleteMatch(matchId: String)
}
