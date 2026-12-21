package com.example.feature.traditional.intro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.GameStatusBadge
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.OfflineReadyBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.core.model.GameAvailabilityStatus
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.tutorial.TutorialStatus
import java.util.Locale

@Composable
fun TraditionalIntroRouteScreen(
    onBackClick: () -> Unit,
    onPlayNewMatch: (gameId: String, rulesetId: String) -> Unit,
    onResumeMatch: (gameId: String, matchId: String) -> Unit,
    onOpenReplay: (gameId: String, matchId: String) -> Unit,
    onOpenTutorial: (gameId: String) -> Unit = {},
    viewModel: TraditionalIntroViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TraditionalIntroScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onQuickPlay = { viewModel.quickStartMatch(onResumeMatch) },
        onPlayNewMatch = onPlayNewMatch,
        onResumeMatch = onResumeMatch,
        onOpenReplay = onOpenReplay,
        onOpenTutorial = onOpenTutorial
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TraditionalIntroScreen(
    uiState: TraditionalIntroUiState,
    onEvent: (TraditionalIntroEvent) -> Unit,
    onBackClick: () -> Unit,
    onPlayNewMatch: (gameId: String, rulesetId: String) -> Unit,
    onResumeMatch: (gameId: String, matchId: String) -> Unit,
    onOpenReplay: (gameId: String, matchId: String) -> Unit,
    onOpenTutorial: (gameId: String) -> Unit = {},
    onQuickPlay: () -> Unit = {
        val g = uiState.game
        val r = uiState.selectedRuleset
        if (g != null && r != null) onPlayNewMatch(g.id.stableKey, r.rulesetId)
    },
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val game = uiState.game
    val ruleset = uiState.selectedRuleset

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = game?.displayName ?: "Traditional Game",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("traditional_intro_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (game != null && ruleset != null) {
                        IconButton(
                            onClick = { onPlayNewMatch(game.id.stableKey, ruleset.rulesetId) },
                            modifier = Modifier.testTag("traditional_play_offline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Match Setup",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { onEvent(TraditionalIntroEvent.ToggleFavorite) },
                        modifier = Modifier.testTag("traditional_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (uiState.isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (uiState.isFavorite) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading || game == null || ruleset == null) {
            LoadingStateView(
                message = "Preparing game overview…",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("traditional_intro_list"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        GameBoardVectorArt(
                            gameId = game.id,
                            contentDescription = "${game.displayName} board pattern",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x28101827), Color(0xEB101827))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OfflineReadyBadge()
                                StatusPill(
                                    text = game.playerCountLabel,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = game.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF6F0E4)
                            )
                            Text(
                                text = game.traditionalOrigin,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6DCE6)
                            )
                        }
                    }
                }
            }

            uiState.activeMatch?.let { saved ->
                item {
                    TraditionalResumeCard(
                        savedMatch = saved,
                        onResume = { onResumeMatch(game.id.stableKey, saved.matchId) },
                        onDiscard = { onEvent(TraditionalIntroEvent.DiscardActiveMatch(saved.matchId)) }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Button(
                        onClick = onQuickPlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("traditional_quick_play_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Play Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        FilledTonalButton(
                            onClick = { onEvent(TraditionalIntroEvent.ToggleHowToPlay(true)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("traditional_how_to_play_button")
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "How to Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onEvent(TraditionalIntroEvent.ToggleRulesetSheet(true)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("traditional_select_ruleset_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Rule, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Ruleset", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TextButton(
                        onClick = { onOpenTutorial(game.id.stableKey) },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("traditional_tutorial_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.tutorialStatus == TutorialStatus.COMPLETED) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.School
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (uiState.tutorialStatus == TutorialStatus.COMPLETED) {
                                extended.success
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (uiState.tutorialStatus) {
                                TutorialStatus.COMPLETED -> "Tutorial Completed"
                                TutorialStatus.IN_PROGRESS -> "Resume Tutorial"
                                TutorialStatus.NOT_STARTED -> "Practice Tutorial"
                            }
                        )
                    }
                }
            }

            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Rule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = ruleset.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = ruleset.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ruleset.ruleHighlights.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            uiState.stats?.let { stats ->
                if (stats.matchesPlayed > 0) {
                    item {
                        SectionHeader(
                            title = "Your ${game.displayName} Stats",
                            subtitle = "From completed local matches"
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IntroStatTile("Matches", stats.matchesPlayed.toString())
                                IntroStatTile("Captures", stats.totalCaptures.toString())
                                IntroStatTile("Draws", stats.draws.toString())
                                IntroStatTile(
                                    "Avg Moves",
                                    String.format(Locale.US, "%.1f", stats.averageMovesPerMatch)
                                )
                            }
                        }
                    }
                }

                if (stats.recentCompletedMatches.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Completed Matches & Replay",
                            subtitle = "Step through recorded moves from start to finish"
                        )
                    }
                    items(
                        items = stats.recentCompletedMatches,
                        key = { it.matchId }
                    ) { match ->
                        TraditionalReplaySummaryCard(
                            savedMatch = match,
                            onOpenReplay = { onOpenReplay(game.id.stableKey, match.matchId) }
                        )
                    }
                }
            }
        }
    }

    if (uiState.showHowToPlay && game != null && ruleset != null) {
        AlertDialog(
            onDismissRequest = { onEvent(TraditionalIntroEvent.ToggleHowToPlay(false)) },
            title = { Text(text = "How to Play ${game.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = game.detailedDescription,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    ruleset.ruleHighlights.forEachIndexed { idx, rule ->
                        Text(
                            text = "${idx + 1}. $rule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(TraditionalIntroEvent.ToggleHowToPlay(false)) },
                    modifier = Modifier.testTag("intro_how_to_play_close")
                ) {
                    Text("Got It")
                }
            }
        )
    }

    if (uiState.showRulesetSheet && ruleset != null) {
        AlertDialog(
            onDismissRequest = { onEvent(TraditionalIntroEvent.ToggleRulesetSheet(false)) },
            title = { Text("Select Regional Ruleset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.availableRulesets.forEach { item ->
                        val isSelected = item.rulesetId == ruleset.rulesetId
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onEvent(TraditionalIntroEvent.SelectRuleset(item.rulesetId)) }
                                .testTag("ruleset_option_${item.rulesetId}"),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onEvent(TraditionalIntroEvent.ToggleRulesetSheet(false)) }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun TraditionalResumeCard(
    savedMatch: TraditionalSavedMatch,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium
            )
            .testTag("traditional_resume_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Saved Match Ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val playersLabel = savedMatch.matchConfig.players.joinToString(" vs ") { it.displayName }
                    Text(
                        text = playersLabel,
                        style = MaterialTheme.typography.bodyMedium.withScriptFallback(playersLabel),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Move ${savedMatch.moveCount} • Turn: ${savedMatch.currentPlayerName} • ${savedMatch.currentPhase}",
                        style = DesiAataThemeTokens.typography.counterSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDiscard,
                    modifier = Modifier.testTag("traditional_discard_active_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Discard saved match",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("traditional_resume_button")
            ) {
                Icon(imageVector = Icons.Rounded.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Resume Saved Match")
            }
        }
    }
}

@Composable
private fun TraditionalReplaySummaryCard(
    savedMatch: TraditionalSavedMatch,
    onOpenReplay: () -> Unit
) {
    val winnerLabel = savedMatch.winnerName?.let { "$it Won" } ?: "Draw"
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = winnerLabel,
                    style = MaterialTheme.typography.titleSmall.withScriptFallback(winnerLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${savedMatch.moveCount} moves • ${savedMatch.captureCount} captures",
                    style = DesiAataThemeTokens.typography.counterSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onOpenReplay,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("traditional_replay_${savedMatch.matchId}")
            ) {
                Icon(imageVector = Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Replay")
            }
        }
    }
}

@Composable
private fun IntroStatTile(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = DesiAataThemeTokens.typography.counterMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
