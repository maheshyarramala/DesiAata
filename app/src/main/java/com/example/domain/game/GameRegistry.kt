package com.example.domain.game

import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.domain.game.games.alquerque.AlquerqueDescriptor
import com.example.domain.game.games.ashtachamma.AshtaChammaDescriptor
import com.example.domain.game.games.chowkabara.ChowkaBaraDescriptor
import com.example.domain.game.games.navakankari.NavakankariDescriptor
import com.example.domain.game.games.pachisi.PachisiDescriptor
import com.example.domain.game.games.pagade.PagadeDescriptor
import com.example.domain.game.games.pulimeka.PuliMekaDescriptor
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersDescriptor
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized registry of all DesiAata traditional board games.
 * Enforces unique GameIds and metadata invariants at startup.
 */
@Singleton
class GameRegistry @Inject constructor() {

    private val games: List<GameDefinition> = listOf(
        PuliMekaDescriptor.definition,
        ChowkaBaraDescriptor.definition,
        AshtaChammaDescriptor.definition,
        NavakankariDescriptor.definition,
        PachisiDescriptor.definition,
        SnakesAndLaddersDescriptor.definition,
        PagadeDescriptor.definition,
        AlquerqueDescriptor.definition
    ).sortedBy { it.implementationOrder }

    private val gamesById: Map<GameId, GameDefinition> = games.associateBy { it.id }

    init {
        require(games.size == GameId.entries.size) {
            "Expected ${GameId.entries.size} registered games, found ${games.size}"
        }
        require(gamesById.size == games.size) {
            "Duplicate GameId entries detected in GameRegistry"
        }
        val rulesetIds = games.map { it.rulesetId }
        require(rulesetIds.distinct().size == rulesetIds.size) {
            "Duplicate rulesetId detected in GameRegistry"
        }
        games.forEach { game ->
            require(game.displayName.isNotBlank()) { "Game ${game.id} must have a non-blank displayName" }
            require(game.shortDescription.isNotBlank()) { "Game ${game.id} must have a non-blank shortDescription" }
            require(game.rulesetId.isNotBlank()) { "Game ${game.id} must have a non-blank rulesetId" }
            require(game.version.isNotBlank()) { "Game ${game.id} must have a non-blank version" }
            require(game.minPlayers in 1..game.maxPlayers) {
                "Game ${game.id} has invalid player bounds: ${game.minPlayers}..${game.maxPlayers}"
            }
        }
    }

    fun getAllGames(): List<GameDefinition> = games

    fun getGameById(id: GameId): GameDefinition? = gamesById[id]

    fun getFeaturedGame(): GameDefinition =
        games.firstOrNull { it.isFeatured } ?: games.first()

    fun getPopularGames(): List<GameDefinition> = games.take(5)

    fun searchAndFilter(
        query: String,
        category: GameCategory?
    ): List<GameDefinition> {
        val trimmed = query.trim().lowercase()
        return games.filter { game ->
            val matchesCategory = category == null || game.category == category
            val matchesQuery = trimmed.isEmpty() ||
                game.displayName.lowercase().contains(trimmed) ||
                game.shortDescription.lowercase().contains(trimmed) ||
                game.traditionalOrigin.lowercase().contains(trimmed)
            matchesCategory && matchesQuery
        }
    }
}
