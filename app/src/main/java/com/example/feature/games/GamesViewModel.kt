package com.example.feature.games

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameCategory
import com.example.core.model.GameId
import com.example.data.ads.AdsManager
import com.example.domain.ads.AdPlacement
import com.example.domain.game.GameRepository
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GamesViewModel @Inject constructor(
    gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
    statisticsRepository: StatisticsRepository,
    entitlementRepository: PlayEntitlementRepository,
    adsManager: AdsManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<GameCategory?>(null)
    private val selectedPlayerCount = MutableStateFlow(PlayerCountFilter.ALL)
    private val favoritesOnly = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val recentGameIdsFlow = playerRepository.observeActivePlayer()
        .flatMapLatest { player -> statisticsRepository.observeMatchHistory(player.playerId) }
        .map { matches ->
            matches.sortedByDescending { it.startTimeEpochMs }
                .map { it.gameId }
                .distinct()
                .take(4)
        }

    private val filterStateFlow = combine(
        searchQuery,
        selectedCategory,
        selectedPlayerCount,
        favoritesOnly
    ) { query, category, playerCount, favOnly ->
        GamesFilterSnapshot(query, category, playerCount, favOnly)
    }

    val uiState: StateFlow<GamesUiState> = combine(
        gameRepository.observeAllGames(),
        filterStateFlow,
        playerRepository.observeUserPreferences(),
        recentGameIdsFlow,
        combine(entitlementRepository.entitlement, adsManager.consentState) { e, c -> e to c }
    ) { allGames, filters, prefs, recentIds, _ ->
        val trimmed = filters.query.trim().lowercase()
        val favorites = prefs.favoriteGameIds
        val filtered = allGames.filter { game ->
            val matchesCategory = filters.category == null || game.category == filters.category
            val matchesPlayerCount = when (filters.playerCount) {
                PlayerCountFilter.ALL -> true
                PlayerCountFilter.TWO_PLAYERS -> game.minPlayers <= 2 && game.maxPlayers >= 2
                PlayerCountFilter.THREE_TO_FOUR -> game.maxPlayers >= 3
            }
            val matchesFavorite = !filters.favoritesOnly || favorites.contains(game.id.stableKey)
            val matchesQuery = trimmed.isEmpty() ||
                game.displayName.lowercase().contains(trimmed) ||
                game.shortDescription.lowercase().contains(trimmed) ||
                game.traditionalOrigin.lowercase().contains(trimmed)
            matchesCategory && matchesPlayerCount && matchesFavorite && matchesQuery
        }
        val byId = allGames.associateBy { it.id }
        val recentlyPlayed = recentIds.mapNotNull { byId[it] }
        val bannerEligible = adsManager.evaluateBannerEligibility(AdPlacement.GAMES_CATALOG_BANNER).isEligible
        GamesUiState(
            isLoading = false,
            searchQuery = filters.query,
            selectedCategory = filters.category,
            selectedPlayerCount = filters.playerCount,
            favoritesOnly = filters.favoritesOnly,
            favoriteGameIds = favorites,
            recentlyPlayedGames = recentlyPlayed,
            allGamesCount = allGames.size,
            filteredGames = filtered,
            showBannerAd = bannerEligible,
            bannerAdUnitId = adsManager.adConfig.unitIdFor(AdPlacement.GAMES_CATALOG_BANNER),
            isTestAd = adsManager.adConfig.useTestIds
        )
    }.catch { throwable ->
        emit(
            GamesUiState(
                isLoading = false,
                errorMessage = throwable.message ?: "Unable to load games catalog."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GamesUiState(isLoading = true)
    )

    fun onEvent(event: GamesUiEvent) {
        when (event) {
            is GamesUiEvent.SearchQueryChanged -> searchQuery.value = event.query
            is GamesUiEvent.CategorySelected -> selectedCategory.value = event.category
            is GamesUiEvent.PlayerCountSelected -> selectedPlayerCount.value = event.filter
            GamesUiEvent.ToggleFavoritesOnly -> favoritesOnly.value = !favoritesOnly.value
            is GamesUiEvent.ToggleFavoriteGame -> {
                viewModelScope.launch {
                    playerRepository.toggleFavoriteGame(event.gameId.stableKey)
                }
            }
            GamesUiEvent.ClearFilters -> {
                searchQuery.value = ""
                selectedCategory.value = null
                selectedPlayerCount.value = PlayerCountFilter.ALL
                favoritesOnly.value = false
            }
        }
    }

    private data class GamesFilterSnapshot(
        val query: String,
        val category: GameCategory?,
        val playerCount: PlayerCountFilter,
        val favoritesOnly: Boolean
    )
}

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    gameRepository: GameRepository
) : ViewModel() {

    private val gameIdArg: String = savedStateHandle.get<String>("gameId").orEmpty()
    private val parsedGameId: GameId? = GameId.fromKey(gameIdArg)

    val uiState: StateFlow<GameDetailUiState> =
        if (parsedGameId == null) {
            MutableStateFlow(GameDetailUiState(isLoading = false, notFound = true))
        } else {
            gameRepository.observeGame(parsedGameId)
                .map { definition ->
                    GameDetailUiState(
                        isLoading = false,
                        game = definition,
                        notFound = definition == null
                    )
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = GameDetailUiState(isLoading = true)
                )
        }
}
