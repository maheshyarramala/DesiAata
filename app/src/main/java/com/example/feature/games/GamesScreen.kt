package com.example.feature.games

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.EmptyStateCard
import com.example.core.designsystem.components.ErrorStateView
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.GameStatusBadge
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.OfflineReadyBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.AdBannerSlot
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.AiSupportStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.domain.ads.AdPlacement

@Composable
fun GamesRouteScreen(
    onOpenGameDetail: (GameId) -> Unit,
    viewModel: GamesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    GamesScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onOpenGameDetail = onOpenGameDetail
    )
}

@Composable
fun GamesScreen(
    uiState: GamesUiState,
    onEvent: (GamesUiEvent) -> Unit,
    onOpenGameDetail: (GameId) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        LoadingStateView(message = "Loading traditional games catalog…", modifier = modifier)
        return
    }
    if (uiState.errorMessage != null) {
        ErrorStateView(message = uiState.errorMessage, modifier = modifier)
        return
    }

    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .indianJaaliPattern(tint = extended.subtlePatternTint)
            .padding(horizontal = spacing.md)
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val columns = if (maxWidth >= 640.dp) 2 else 1
            val gridState = rememberLazyGridState()
            LaunchedEffect(
                uiState.selectedCategory,
                uiState.selectedPlayerCount,
                uiState.favoritesOnly
            ) {
                gridState.scrollToItem(0)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("games_catalog_grid"),
                contentPadding = PaddingValues(top = spacing.md, bottom = spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                item(key = "games_header", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        SectionHeader(
                            title = "Traditional Games",
                            subtitle = "${uiState.allGamesCount} heritage boards • Offline playable catalog"
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = { onEvent(GamesUiEvent.SearchQueryChanged(it)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("games_search_input"),
                            placeholder = { Text(text = "Search Puli Meka, Pachisi, Cowrie…") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onEvent(GamesUiEvent.SearchQueryChanged("")) },
                                        modifier = Modifier.testTag("games_search_clear_button")
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = uiState.favoritesOnly,
                                    onClick = { onEvent(GamesUiEvent.ToggleFavoritesOnly) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (uiState.favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(text = "Favorites (${uiState.favoriteGameIds.size})") },
                                    modifier = Modifier.testTag("games_filter_favorites")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = uiState.selectedCategory == null && !uiState.favoritesOnly,
                                    onClick = { onEvent(GamesUiEvent.CategorySelected(null)) },
                                    label = { Text(text = "All (${uiState.allGamesCount})") }
                                )
                            }
                            items(GameCategory.entries) { category ->
                                FilterChip(
                                    selected = uiState.selectedCategory == category,
                                    onClick = {
                                        val next = if (uiState.selectedCategory == category) null else category
                                        onEvent(GamesUiEvent.CategorySelected(next))
                                    },
                                    label = { Text(text = category.displayName) }
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(PlayerCountFilter.entries) { filter ->
                                FilterChip(
                                    selected = uiState.selectedPlayerCount == filter,
                                    onClick = { onEvent(GamesUiEvent.PlayerCountSelected(filter)) },
                                    label = { Text(text = filter.label) },
                                    modifier = Modifier.testTag("games_filter_players_${filter.name.lowercase()}")
                                )
                            }
                        }

                        if (uiState.recentlyPlayedGames.isNotEmpty() &&
                            uiState.searchQuery.isBlank() &&
                            uiState.selectedCategory == null &&
                            !uiState.favoritesOnly
                        ) {
                            Spacer(modifier = Modifier.height(spacing.xs))
                            Text(
                                text = "Recently Played",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                modifier = Modifier.testTag("games_recently_played_row")
                            ) {
                                items(uiState.recentlyPlayedGames, key = { "recent_${it.id.stableKey}" }) { game ->
                                    Surface(
                                        onClick = { onOpenGameDetail(game.id) },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            GameBoardVectorArt(
                                                gameId = game.id,
                                                contentDescription = "${game.displayName} board",
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                text = game.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.filteredGames.isEmpty()) {
                    item(key = "games_empty", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyStateCard(
                            title = if (uiState.favoritesOnly) "No Favorite Games Yet" else "No Matching Games",
                            description = if (uiState.favoritesOnly) {
                                "Tap the heart icon on any game card to pin it here for quick offline access."
                            } else {
                                "Try clearing your search or choosing a different category or player count."
                            },
                            icon = if (uiState.favoritesOnly) Icons.Rounded.FavoriteBorder else Icons.Rounded.SearchOff,
                            actionLabel = "Reset Filters",
                            onActionClick = { onEvent(GamesUiEvent.ClearFilters) },
                            modifier = Modifier.padding(top = spacing.md)
                        )
                    }
                } else {
                    items(uiState.filteredGames, key = { it.id.stableKey }) { game ->
                        GameCatalogCard(
                            game = game,
                            isFavorite = uiState.favoriteGameIds.contains(game.id.stableKey),
                            onToggleFavorite = { onEvent(GamesUiEvent.ToggleFavoriteGame(game.id)) },
                            onClick = { onOpenGameDetail(game.id) }
                        )
                    }
                }
            }
        }
        AdBannerSlot(
            isEligible = uiState.showBannerAd,
            placement = AdPlacement.GAMES_CATALOG_BANNER,
            adUnitId = uiState.bannerAdUnitId,
            isTestAd = uiState.isTestAd,
            modifier = Modifier.padding(top = spacing.xs, bottom = spacing.xs)
        )
    }
}

@Composable
private fun GameCatalogCard(
    game: GameDefinition,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("game_card_${game.id.stableKey}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameBoardVectorArt(
                gameId = game.id,
                contentDescription = "${game.displayName} traditional board artwork",
                modifier = Modifier.size(88.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = game.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("favorite_toggle_${game.id.stableKey}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) {
                                "Remove ${game.displayName} from favorites"
                            } else {
                                "Add ${game.displayName} to favorites"
                            },
                            tint = if (isFavorite) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = game.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${game.playerCountLabel} • ${game.category.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = game.id.estimatedDurationLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameStatusBadge(status = game.availabilityStatus)
                    val modeLabel = when (game.aiSupportStatus) {
                        AiSupportStatus.AVAILABLE_OFFLINE -> "Offline AI"
                        AiSupportStatus.AUTOMATED_OPPONENT -> "Fair Auto Bot"
                        else -> "Pass & Play"
                    }
                    StatusPill(
                        text = modeLabel,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (game.offlineSupported) {
                        OfflineReadyBadge()
                    }
                }
            }
        }
    }
}
