package com.example.domain.game

import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    suspend fun ensureCatalogSeeded()
    fun observeAllGames(): Flow<List<GameDefinition>>
    fun observeFeaturedGame(): Flow<GameDefinition>
    fun observeGame(gameId: GameId): Flow<GameDefinition?>
    fun filterGames(query: String, category: GameCategory?): Flow<List<GameDefinition>>
}
