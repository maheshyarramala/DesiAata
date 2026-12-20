package com.example.feature.traditional.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.engine.TraditionalColorToken

@Composable
fun TraditionalSetupRouteScreen(
    onBackClick: () -> Unit,
    onMatchStarted: (gameIdKey: String, matchId: String) -> Unit,
    viewModel: TraditionalSetupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TraditionalSetupScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onStartMatch = { viewModel.startMatch(onMatchStarted) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TraditionalSetupScreen(
    uiState: TraditionalSetupUiState,
    onEvent: (TraditionalSetupEvent) -> Unit,
    onBackClick: () -> Unit,
    onStartMatch: () -> Unit,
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
                    Column {
                        Text(
                            text = "Match Setup",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val modeSubtitle = if (uiState.isAiMode) {
                            if (uiState.isChanceBasedOpponentOnly) "vs Fair Automated Opponent" else "vs Offline AI (${uiState.selectedDifficulty.displayName})"
                        } else {
                            "Local Pass & Play"
                        }
                        Text(
                            text = "${uiState.gameDisplayName} • $modeSubtitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("traditional_setup_back_button")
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("traditional_setup_list"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                SectionHeader(
                    title = "Match Mode",
                    subtitle = "Choose local pass-and-play or solo offline opponent"
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    TraditionalModeOptionCard(
                        title = "Pass & Play",
                        subtitle = "Local friends on device",
                        icon = Icons.Rounded.Groups,
                        selected = uiState.matchMode == MatchMode.HUMAN_VS_HUMAN,
                        onClick = { onEvent(TraditionalSetupEvent.MatchModeSelected(MatchMode.HUMAN_VS_HUMAN)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_mode_HUMAN_VS_HUMAN")
                    )
                    TraditionalModeOptionCard(
                        title = if (uiState.isChanceBasedOpponentOnly) "vs Auto Bot" else "Play vs AI",
                        subtitle = if (uiState.isChanceBasedOpponentOnly) "Fair 1–6 dice turns" else "4 offline skill tiers",
                        icon = if (uiState.isChanceBasedOpponentOnly) Icons.Rounded.Casino else Icons.Rounded.SmartToy,
                        selected = uiState.matchMode == MatchMode.HUMAN_VS_AI,
                        onClick = { onEvent(TraditionalSetupEvent.MatchModeSelected(MatchMode.HUMAN_VS_AI)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_mode_HUMAN_VS_AI")
                    )
                }
            }

            if (uiState.isAiMode) {
                item {
                    if (uiState.isChanceBasedOpponentOnly) {
                        SectionHeader(
                            title = "Automated Opponent",
                            subtitle = "Strictly unbiased dice simulation"
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_fair_dice_notice")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Fair Automated Opponent (1–6 Dice)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Snakes & Ladders is pure chance. Auto Bot rolls the exact same fair 6-sided die with zero rigged rolls.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    } else {
                        SectionHeader(
                            title = "AI Difficulty",
                            subtitle = "Offline tactical search tiers"
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            AIDifficulty.entries.forEach { difficulty ->
                                val selected = uiState.selectedDifficulty == difficulty
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable {
                                            onEvent(TraditionalSetupEvent.DifficultySelected(difficulty))
                                        }
                                        .testTag("setup_difficulty_${difficulty.name}"),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = {
                                                onEvent(TraditionalSetupEvent.DifficultySelected(difficulty))
                                            }
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = difficulty.displayName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                StatusPill(
                                                    text = "Tier ${difficulty.difficultyLevel}",
                                                    containerColor = if (selected) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    contentColor = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                            Text(
                                                text = difficulty.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Players & Profiles",
                    subtitle = if (uiState.isAiMode) {
                        "Bind your local profile to Seat 1 and pick table size"
                    } else if (uiState.supportedPlayerCounts.size > 1) {
                        "Choose player count, saved profiles, and token colors"
                    } else {
                        "Assign local profiles or custom player names"
                    }
                )
                Spacer(modifier = Modifier.height(spacing.xs))

                if (uiState.supportedPlayerCounts.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        uiState.supportedPlayerCounts.forEach { count ->
                            val selected = count == uiState.selectedPlayerCount
                            val label = if (uiState.isAiMode) {
                                "1v${count - 1} ($count)"
                            } else {
                                "$count Players"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onEvent(TraditionalSetupEvent.PlayerCountSelected(count)) },
                                label = { Text(label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("setup_player_count_$count")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.sm))
                }

                if (uiState.isTeamsModeActive) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = spacing.sm)
                            .testTag("setup_teams_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Royal Pachisi 2v2 Teams Active",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Team 1: Seat 1 & Seat 3 vs Team 2: Seat 2 & Seat 4. Both partners must bring all pawns to Charkoni.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        uiState.playerDrafts.take(uiState.selectedPlayerCount).forEach { draft ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Seat ${draft.seatIndex + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (draft.isAi) {
                                            StatusPill(
                                                text = if (uiState.isChanceBasedOpponentOnly) "AUTO BOT" else "AI",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    if (uiState.isTeamsModeActive) {
                                        val teamNum = (draft.seatIndex % 2) + 1
                                        StatusPill(
                                            text = "Team $teamNum",
                                            containerColor = if (teamNum == 1) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                            contentColor = if (teamNum == 1) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                        )
                                    }
                                }

                                if (!draft.isAi && uiState.availableProfiles.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        uiState.availableProfiles.forEach { profile ->
                                            val isAssigned = draft.playerId == profile.playerId
                                            FilterChip(
                                                selected = isAssigned,
                                                onClick = {
                                                    onEvent(TraditionalSetupEvent.ProfileAssignedToSeat(draft.seatIndex, profile))
                                                },
                                                label = {
                                                    Text(
                                                        text = profile.nickname,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("setup_seat_${draft.seatIndex}_profile_${profile.playerId}")
                                            )
                                        }
                                        FilterChip(
                                            selected = draft.playerId == null,
                                            onClick = {
                                                onEvent(TraditionalSetupEvent.ProfileAssignedToSeat(draft.seatIndex, null))
                                            },
                                            label = { Text("Guest") },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("setup_seat_${draft.seatIndex}_guest")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = draft.name,
                                    onValueChange = {
                                        onEvent(TraditionalSetupEvent.PlayerNameChanged(draft.seatIndex, it))
                                    },
                                    enabled = !draft.isAi,
                                    label = {
                                        Text(
                                            if (draft.isAi) "Automated Seat ${draft.seatIndex + 1}"
                                            else "Player ${draft.seatIndex + 1} Name"
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_player_name_${draft.seatIndex}")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Token:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TraditionalColorToken.entries.forEach { token ->
                                        val isChosen = draft.colorToken == token
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    onEvent(
                                                        TraditionalSetupEvent.PlayerColorSelected(
                                                            seatIndex = draft.seatIndex,
                                                            color = token
                                                        )
                                                    )
                                                }
                                                .semantics {
                                                    contentDescription = "Select ${token.displayName} for Player ${draft.seatIndex + 1}"
                                                }
                                                .testTag("setup_player_${draft.seatIndex}_color_${token.name}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(token.primaryHex))
                                                    .border(
                                                        width = if (isChosen) 3.dp else 1.dp,
                                                        color = if (isChosen) MaterialTheme.colorScheme.onSurface else Color(token.darkHex),
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isChosen) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = if (token == TraditionalColorToken.IVORY) Color(0xFF101827) else Color.White,
                                                        modifier = Modifier.size(16.dp)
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
            }

            item {
                SectionHeader(
                    title = "Regional Ruleset",
                    subtitle = "Choose board rules and traditional variations"
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    uiState.availableRulesets.forEach { ruleset ->
                        val selected = ruleset.rulesetId == uiState.selectedRulesetId
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    onEvent(TraditionalSetupEvent.RulesetSelected(ruleset.rulesetId))
                                }
                                .testTag("setup_ruleset_${ruleset.rulesetId}"),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onEvent(TraditionalSetupEvent.RulesetSelected(ruleset.rulesetId))
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ruleset.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = ruleset.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Match Options",
                    subtitle = "Configure undo permissions and audio feedback"
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Practice Mode (Enable Undo)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (uiState.isPracticeMode) {
                                        "Undo is enabled for learning; match won't count toward competitive stats."
                                    } else {
                                        "Competitive mode: Undo is locked and results update your local statistics."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = uiState.isPracticeMode,
                                onCheckedChange = {
                                    onEvent(TraditionalSetupEvent.PracticeModeToggled(it))
                                },
                                modifier = Modifier.testTag("setup_practice_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Board Sound Effects",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Play wooden stone, capture, dice, and victory cues.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = uiState.soundEnabled,
                                onCheckedChange = {
                                    onEvent(TraditionalSetupEvent.SoundToggled(it))
                                },
                                modifier = Modifier.testTag("setup_sound_switch")
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onStartMatch,
                    enabled = !uiState.isStarting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("setup_start_match_button")
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            uiState.isStarting -> "Preparing Board…"
                            uiState.isAiMode && uiState.isChanceBasedOpponentOnly -> "Start vs Auto Bot"
                            uiState.isAiMode -> "Start vs AI (${uiState.selectedDifficulty.displayName})"
                            else -> "Start Match"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TraditionalModeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
