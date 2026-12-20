package com.example.feature.competitive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.competitive.LaunchedCompetitiveMatch

@Composable
fun QuickMatchRouteScreen(
    onBackClick: () -> Unit,
    onMatchLaunched: (LaunchedCompetitiveMatch) -> Unit,
    viewModel: QuickMatchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    QuickMatchScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onSelectGame = viewModel::selectGame,
        onSelectMode = viewModel::selectMode,
        onSelectDifficulty = viewModel::selectDifficulty,
        onStartClick = { viewModel.launch(onMatchLaunched) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickMatchScreen(
    uiState: QuickMatchUiState,
    onBackClick: () -> Unit,
    onSelectGame: (GameId) -> Unit,
    onSelectMode: (MatchMode) -> Unit,
    onSelectDifficulty: (AIDifficulty) -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Quick Match") },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("quick_match_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingStateView(
                message = "Loading your last Quick Match setup…",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("quick_match_screen"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                SectionHeader(
                    title = "Instant Offline Match",
                    subtitle = "Remembers your last selected game, mode, and AI difficulty"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Match Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.matchMode == MatchMode.HUMAN_VS_AI,
                            onClick = { onSelectMode(MatchMode.HUMAN_VS_AI) },
                            label = {
                                Text(
                                    if (uiState.selectedGameId == GameId.SNAKES_AND_LADDERS) {
                                        "vs Auto Bot"
                                    } else {
                                        "vs Offline AI"
                                    }
                                )
                            },
                            modifier = Modifier.testTag("quick_match_mode_ai")
                        )
                        FilterChip(
                            selected = uiState.matchMode == MatchMode.HUMAN_VS_HUMAN,
                            onClick = { onSelectMode(MatchMode.HUMAN_VS_HUMAN) },
                            label = { Text("Local 2-Player") },
                            modifier = Modifier.testTag("quick_match_mode_hvh")
                        )
                    }
                }
            }

            if (uiState.matchMode == MatchMode.HUMAN_VS_AI) {
                item {
                    if (uiState.selectedGameId == GameId.SNAKES_AND_LADDERS) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Snakes & Ladders is pure chance — your opponent uses a fair automatic dice roller.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("AI Difficulty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AIDifficulty.entries.forEach { diff ->
                                    FilterChip(
                                        selected = uiState.aiDifficulty == diff,
                                        onClick = { onSelectDifficulty(diff) },
                                        label = { Text(diff.displayName) },
                                        modifier = Modifier.testTag("quick_match_diff_${diff.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Choose Board Game", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }

            items(uiState.games, key = { it.id.stableKey }) { game ->
                val isSelected = game.id == uiState.selectedGameId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelectGame(game.id) }
                        .testTag("quick_match_game_${game.id.stableKey}"),
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) extended.goldAccent else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GameBoardVectorArt(
                            gameId = game.id,
                            contentDescription = "${game.displayName} board",
                            modifier = Modifier.size(52.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${game.playerCountLabel} • ${game.category.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = extended.goldAccent
                            )
                        }
                    }
                }
            }

            uiState.errorMessage?.let { err ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onStartClick,
                    enabled = !uiState.isLaunching,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quick_match_start_button")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (uiState.isLaunching) "Starting Match…" else "Start Quick Match")
                }
            }
        }
    }
}
