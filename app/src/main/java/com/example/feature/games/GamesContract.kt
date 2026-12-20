package com.example.feature.games

import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

enum class PlayerCountFilter(val label: String) {
    ALL("Any Players"),
    TWO_PLAYERS("2P"),
    THREE_TO_FOUR("3–4P")
}

data class GamesUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val selectedCategory: GameCategory? = null,
    val selectedPlayerCount: PlayerCountFilter = PlayerCountFilter.ALL,
    val favoritesOnly: Boolean = false,
    val favoriteGameIds: Set<String> = emptySet(),
    val recentlyPlayedGames: List<GameDefinition> = emptyList(),
    val allGamesCount: Int = 0,
    val filteredGames: List<GameDefinition> = emptyList(),
    val showBannerAd: Boolean = false,
    val bannerAdUnitId: String = "",
    val isTestAd: Boolean = true
)

sealed interface GamesUiEvent {
    data class SearchQueryChanged(val query: String) : GamesUiEvent
    data class CategorySelected(val category: GameCategory?) : GamesUiEvent
    data class PlayerCountSelected(val filter: PlayerCountFilter) : GamesUiEvent
    data object ToggleFavoritesOnly : GamesUiEvent
    data class ToggleFavoriteGame(val gameId: GameId) : GamesUiEvent
    data object ClearFilters : GamesUiEvent
}

data class GameDetailUiState(
    val isLoading: Boolean = true,
    val game: GameDefinition? = null,
    val notFound: Boolean = false
)

fun GameId.estimatedDurationLabel(): String = when (this) {
    GameId.PULI_MEKA -> "10–20 min"
    GameId.CHOWKA_BARA -> "15–25 min"
    GameId.ASHTA_CHAMMA -> "15–25 min"
    GameId.NAVAKANKARI -> "10–15 min"
    GameId.PACHISI -> "20–35 min"
    GameId.SNAKES_AND_LADDERS -> "8–15 min"
    GameId.PAGADE -> "20–35 min"
    GameId.ALQUERQUE -> "10–20 min"
}
