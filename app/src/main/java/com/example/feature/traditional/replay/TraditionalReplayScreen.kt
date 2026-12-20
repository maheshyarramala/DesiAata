package com.example.feature.traditional.replay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.ErrorStateView
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.feature.traditional.boards.TraditionalBoardRenderer

@Composable
fun TraditionalReplayRouteScreen(
    onBackClick: () -> Unit,
    viewModel: TraditionalReplayViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TraditionalReplayScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TraditionalReplayScreen(
    uiState: TraditionalReplayUiState,
    onEvent: (TraditionalReplayEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val spacing = DesiAataThemeTokens.spacing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${uiState.gameDisplayName} Replay",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.matchupTitle,
                            style = MaterialTheme.typography.labelSmall.withScriptFallback(uiState.matchupTitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("replay_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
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
        when {
            uiState.isLoading -> {
                LoadingStateView(
                    message = "Reconstructing move history…",
                    modifier = Modifier.padding(innerPadding)
                )
            }
            uiState.notFound || uiState.currentSnapshot == null -> {
                ErrorStateView(
                    message = "Saved match could not be found for replay.",
                    onRetry = onBackClick,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            else -> {
                val snap = uiState.currentSnapshot
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .indianJaaliPattern(tint = extended.subtlePatternTint)
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step ${uiState.stepIndex} of ${uiState.moves.size}",
                            style = DesiAataThemeTokens.typography.counterMedium,
                            modifier = Modifier.testTag("replay_step_counter")
                        )
                        if (uiState.isVerifiedConsistent) {
                            StatusPill(
                                text = "Engine Verified",
                                containerColor = extended.successContainer,
                                contentColor = extended.onSuccessContainer,
                                icon = Icons.Rounded.Verified
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.1f),
                        contentAlignment = Alignment.Center
                    ) {
                        TraditionalBoardRenderer(
                            snapshot = snap,
                            interactive = false,
                            onNodeTapped = {},
                            onTokenTapped = {}
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onEvent(TraditionalReplayEvent.FirstStep) },
                            enabled = uiState.stepIndex > 0,
                            modifier = Modifier.testTag("replay_first_button")
                        ) {
                            Icon(Icons.Rounded.FirstPage, contentDescription = "First move")
                        }
                        IconButton(
                            onClick = { onEvent(TraditionalReplayEvent.PreviousStep) },
                            enabled = uiState.stepIndex > 0,
                            modifier = Modifier.testTag("replay_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous move")
                        }
                        FilledIconButton(
                            onClick = { onEvent(TraditionalReplayEvent.ToggleAutoPlay) },
                            modifier = Modifier.testTag("replay_autoplay_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (uiState.isAutoPlaying) "Pause replay" else "Auto-play replay"
                            )
                        }
                        IconButton(
                            onClick = { onEvent(TraditionalReplayEvent.NextStep) },
                            enabled = uiState.stepIndex < uiState.moves.size,
                            modifier = Modifier.testTag("replay_next_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next move")
                        }
                        IconButton(
                            onClick = { onEvent(TraditionalReplayEvent.LastStep) },
                            enabled = uiState.stepIndex < uiState.moves.size,
                            modifier = Modifier.testTag("replay_last_button")
                        ) {
                            Icon(Icons.Rounded.LastPage, contentDescription = "Last move")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.75f)
                            .testTag("replay_move_list"),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(uiState.moves, key = { _, m -> m.moveNumber }) { index, move ->
                            val stepForMove = index + 1
                            val isSelected = stepForMove == uiState.stepIndex
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onEvent(TraditionalReplayEvent.JumpToStep(stepForMove)) }
                                    .testTag("replay_move_${move.moveNumber}"),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${move.moveNumber} • ${move.actionSummary}",
                                        style = DesiAataThemeTokens.typography.moveLogEntry,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(
                                        text = move.playerName,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
