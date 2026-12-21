package com.example.feature.pulimeka.intro

import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.GameStatusBadge
import com.example.core.designsystem.components.OfflineReadyBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.core.model.GameAvailabilityStatus
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaSavedMatch
import com.example.domain.game.games.pulimeka.PuliMekaWinner
import com.example.domain.tutorial.TutorialStatus
import java.util.Locale

@Composable
fun PuliMekaIntroRouteScreen(
    onBackClick: () -> Unit,
    onPlayNewMatch: (String) -> Unit,
    onResumeMatch: (String) -> Unit,
    onOpenReplay: (String) -> Unit,
    onOpenTutorial: () -> Unit = {},
    viewModel: PuliMekaIntroViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PuliMekaIntroScreen(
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
fun PuliMekaIntroScreen(
    uiState: PuliMekaIntroUiState,
    onEvent: (PuliMekaIntroEvent) -> Unit,
    onBackClick: () -> Unit,
    onPlayNewMatch: (String) -> Unit,
    onResumeMatch: (String) -> Unit,
    onOpenReplay: (String) -> Unit,
    onOpenTutorial: () -> Unit = {},
    onQuickPlay: () -> Unit = { onPlayNewMatch(uiState.selectedRuleset.rulesetId) },
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Puli Meka",
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("puli_meka_intro_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onPlayNewMatch(uiState.selectedRuleset.rulesetId) },
                        modifier = Modifier.testTag("puli_meka_play_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Match Setup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onEvent(PuliMekaIntroEvent.ToggleFavorite) },
                        modifier = Modifier.testTag("puli_meka_favorite_button")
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("puli_meka_intro_list"),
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
                        Image(
                            painter = painterResource(id = R.drawable.img_puli_meka_art),
                            contentDescription = stringResource(R.string.cd_puli_meka_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x33101827), Color(0xEC101827))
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
                                StatusPill(
                                    text = "2 Players",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    text = "Offline AI",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = "Puli Meka",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF6F0E4)
                            )
                            Text(
                                text = "Tigers & Goats • Local 2P or 4 AI tiers",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6DCE6)
                            )
                        }
                    }
                }
            }

            uiState.activeMatch?.let { saved ->
                item {
                    ActiveMatchResumeCard(
                        savedMatch = saved,
                        onResume = { onResumeMatch(saved.state.matchId) },
                        onDiscard = { onEvent(PuliMekaIntroEvent.DiscardActiveMatch(saved.state.matchId)) }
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
                            .testTag("puli_meka_quick_play_button")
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
                            onClick = { onEvent(PuliMekaIntroEvent.ToggleHowToPlay(true)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("puli_meka_how_to_play_button")
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "How to Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onEvent(PuliMekaIntroEvent.ToggleRulesetSheet(true)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("puli_meka_select_ruleset_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Rule, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Ruleset", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TextButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("puli_meka_tutorial_button")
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
                RulesSummaryCard(ruleset = uiState.selectedRuleset)
            }

            if (uiState.stats.matchesPlayed > 0) {
                item {
                    SectionHeader(
                        title = "Your Puli Meka Stats",
                        subtitle = "From completed local matches"
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatTile("Matches", uiState.stats.matchesPlayed.toString())
                                StatTile("Tiger Wins", uiState.stats.tigerVictories.toString())
                                StatTile("Goat Wins", uiState.stats.goatVictories.toString())
                                StatTile("Draws", uiState.stats.draws.toString())
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatTile("Captures", uiState.stats.totalCaptures.toString())
                                StatTile(
                                    "Tiger Win %",
                                    String.format(Locale.US, "%.0f%%", uiState.stats.tigerWinPercentage)
                                )
                                StatTile(
                                    "Avg Moves",
                                    String.format(Locale.US, "%.1f", uiState.stats.averageMovesPerMatch)
                                )
                                StatTile(
                                    "Avg Time",
                                    formatDurationShort(uiState.stats.averageDurationMs)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatTile("Local 2P", uiState.stats.humanVsHumanMatches.toString())
                                StatTile("vs AI", uiState.stats.humanVsAiMatches.toString())
                                StatTile("AI Wins", uiState.stats.humanAiWins.toString())
                                StatTile("AI Losses", uiState.stats.humanAiLosses.toString())
                            }
                        }
                    }
                }
            }

            if (uiState.stats.recentCompletedMatches.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Completed Matches & Replay",
                        subtitle = "Step through recorded moves from start to finish"
                    )
                }
                items(
                    items = uiState.stats.recentCompletedMatches,
                    key = { it.state.matchId }
                ) { match ->
                    CompletedMatchReplayCard(
                        savedMatch = match,
                        onOpenReplay = { onOpenReplay(match.state.matchId) }
                    )
                }
            }
        }
    }

    if (uiState.showHowToPlay) {
        HowToPlayDialog(
            ruleset = uiState.selectedRuleset,
            onDismiss = { onEvent(PuliMekaIntroEvent.ToggleHowToPlay(false)) }
        )
    }

    if (uiState.showRulesetSheet) {
        RulesetSelectionDialog(
            rulesets = uiState.availableRulesets,
            selectedRulesetId = uiState.selectedRuleset.rulesetId,
            onSelect = { onEvent(PuliMekaIntroEvent.SelectRuleset(it)) },
            onDismiss = { onEvent(PuliMekaIntroEvent.ToggleRulesetSheet(false)) }
        )
    }
}

@Composable
private fun ActiveMatchResumeCard(
    savedMatch: PuliMekaSavedMatch,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val state = savedMatch.state
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium
            )
            .testTag("puli_meka_resume_card"),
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Unfinished Match Available",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (savedMatch.assignment.isAiMatch) {
                            StatusPill(
                                text = "vs AI • ${savedMatch.assignment.aiDifficulty?.displayName ?: "AI"}",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    val matchupText = "${savedMatch.assignment.tigerPlayerName} (Tigers) vs ${savedMatch.assignment.goatPlayerName} (Goats)"
                    Text(
                        text = matchupText,
                        style = MaterialTheme.typography.bodyMedium.withScriptFallback(matchupText),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Move ${state.moveCount} • Turn: ${state.currentPlayer.displayName} • Captured: ${state.capturedGoatCount}",
                        style = DesiAataThemeTokens.typography.counterSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDiscard,
                    modifier = Modifier.testTag("puli_meka_discard_active_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Discard unfinished match",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("puli_meka_resume_button")
            ) {
                Icon(imageVector = Icons.Rounded.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Resume Saved Match")
            }
        }
    }
}

@Composable
private fun RulesSummaryCard(ruleset: PuliMekaRuleset) {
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatusPill(
                    text = "3 Tigers vs ${ruleset.totalGoats} Goats",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    text = "Win: ${ruleset.captureThreshold} Captures",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = "Phase 1 (Placement): Goats place 1 piece per turn on any empty intersection while Tigers may move or leap over adjacent Goats to capture. Phase 2 (Movement): Once all ${ruleset.totalGoats} Goats are placed, Goats slide along edges to block all 3 Tigers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompletedMatchReplayCard(
    savedMatch: PuliMekaSavedMatch,
    onOpenReplay: () -> Unit
) {
    val winnerLabel = when (val winner = savedMatch.state.winner) {
        is PuliMekaWinner.PlayerVictory -> "${savedMatch.assignment.nameFor(winner.winner)} (${winner.winner.displayName}) Won"
        is PuliMekaWinner.Draw -> "Draw"
        null -> "Completed"
    }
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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = winnerLabel,
                    style = MaterialTheme.typography.titleSmall.withScriptFallback(winnerLabel),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${savedMatch.state.moveCount} moves • ${savedMatch.state.capturedGoatCount} captures • ${savedMatch.ruleset.displayName}",
                    style = DesiAataThemeTokens.typography.counterSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onOpenReplay,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("replay_match_${savedMatch.state.matchId}")
            ) {
                Icon(imageVector = Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Replay")
            }
        }
    }
}

@Composable
private fun HowToPlayDialog(
    ruleset: PuliMekaRuleset,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "How to Play Puli Meka") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Setup: 3 Tigers start on ${ruleset.startingTigerPositions.joinToString(", ")}. ${ruleset.totalGoats} Goats start off-board.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "2. Goat Placement: Goats play first, placing one goat per turn onto any empty intersection. Goats cannot slide until all ${ruleset.totalGoats} are placed.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "3. Tiger Captures: On any turn, a Tiger may slide to an adjacent empty intersection OR jump in a straight line over an adjacent Goat onto an empty landing node to capture it.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "4. Victory: Tigers win by capturing ${ruleset.captureThreshold} Goats. Goats win if all 3 Tigers have zero legal moves or captures.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "5. Draws: In Movement phase, repeating the same position ${ruleset.repetitionThreshold} times or ${ruleset.maxMovesWithoutProgressLimit ?: 60} moves without capture declares a draw.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Got It")
            }
        }
    )
}

@Composable
private fun RulesetSelectionDialog(
    rulesets: List<PuliMekaRuleset>,
    selectedRulesetId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Select Puli Meka Ruleset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rulesets.forEach { ruleset ->
                    val isSelected = ruleset.rulesetId == selectedRulesetId
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelect(ruleset.rulesetId) }
                            .testTag("ruleset_option_${ruleset.rulesetId}"),
                        border = androidx.compose.foundation.BorderStroke(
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
                                    text = ruleset.displayName,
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
                                text = ruleset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Close")
            }
        }
    )
}

@Composable
private fun StatTile(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = DesiAataThemeTokens.typography.counterMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatDurationShort(durationMs: Long): String {
    if (durationMs <= 0L) return "0s"
    val totalSec = durationMs / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return if (min > 0L) "${min}m ${sec}s" else "${sec}s"
}
