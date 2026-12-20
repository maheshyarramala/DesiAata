package com.example.feature.pulimeka.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.domain.game.games.pulimeka.PuliMekaMatchMode
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty

@Composable
fun PuliMekaSetupRouteScreen(
    onBackClick: () -> Unit,
    onMatchStarted: (String) -> Unit,
    viewModel: PuliMekaSetupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PuliMekaSetupScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onStartMatch = { viewModel.startMatch(onMatchStarted) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuliMekaSetupScreen(
    uiState: PuliMekaSetupUiState,
    onEvent: (PuliMekaSetupEvent) -> Unit,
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
                    Text(
                        text = "Match Setup",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("puli_meka_setup_back_button")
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
                .testTag("puli_meka_setup_list"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                SectionHeader(
                    title = "Match Mode",
                    subtitle = "Choose local pass-and-play or solo offline AI"
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    MatchModeOptionCard(
                        title = "Local Two Players",
                        subtitle = "Pass & play on device",
                        icon = Icons.Rounded.Groups,
                        selected = uiState.matchMode == PuliMekaMatchMode.HUMAN_VS_HUMAN,
                        onClick = {
                            onEvent(PuliMekaSetupEvent.MatchModeSelected(PuliMekaMatchMode.HUMAN_VS_HUMAN))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_mode_HUMAN_VS_HUMAN")
                    )
                    MatchModeOptionCard(
                        title = "Play Against AI",
                        subtitle = "4 offline skill tiers",
                        icon = Icons.Rounded.SmartToy,
                        selected = uiState.matchMode == PuliMekaMatchMode.HUMAN_VS_AI,
                        onClick = {
                            onEvent(PuliMekaSetupEvent.MatchModeSelected(PuliMekaMatchMode.HUMAN_VS_AI))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_mode_HUMAN_VS_AI")
                    )
                }
            }

            if (uiState.isAiMode) {
                item {
                    SectionHeader(
                        title = "Your Side & Player Name",
                        subtitle = "Pick Tigers or Goats; DesiAata AI commands the opposite pieces"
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
                            if (uiState.availableProfiles.isNotEmpty()) {
                                ProfileChipSelectorRow(
                                    profiles = uiState.availableProfiles,
                                    selectedProfileId = uiState.playerOneProfileId,
                                    onSelect = { onEvent(PuliMekaSetupEvent.PlayerOneProfileSelected(it)) },
                                    tagPrefix = "setup_p1_profile"
                                )
                            }
                            OutlinedTextField(
                                value = uiState.playerOneName,
                                onValueChange = { onEvent(PuliMekaSetupEvent.PlayerOneNameChanged(it)) },
                                label = { Text("Your Name (${uiState.playerOneRole.displayName})") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_player_one_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                RolePickerCard(
                                    title = "Play as Goats",
                                    subtitle = "15 Goats • Moves first",
                                    selected = uiState.playerOneRole == PuliMekaPlayer.GOAT,
                                    onClick = {
                                        onEvent(PuliMekaSetupEvent.HumanRoleSelected(PuliMekaPlayer.GOAT))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("setup_human_role_GOAT")
                                )
                                RolePickerCard(
                                    title = "Play as Tigers",
                                    subtitle = "3 Tigers • Hunt & capture",
                                    selected = uiState.playerOneRole == PuliMekaPlayer.TIGER,
                                    onClick = {
                                        onEvent(PuliMekaSetupEvent.HumanRoleSelected(PuliMekaPlayer.TIGER))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("setup_human_role_TIGER")
                                )
                            }
                            val aiSummary = "AI plays ${uiState.playerTwoRole.displayName}: ${uiState.aiOpponentDisplayName}"
                            Text(
                                text = aiSummary,
                                style = MaterialTheme.typography.titleSmall.withScriptFallback(aiSummary),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "AI Difficulty",
                        subtitle = "Offline tactical & alpha-beta search levels"
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        PuliMekaDifficulty.entries.forEach { difficulty ->
                            val selected = uiState.selectedDifficulty == difficulty
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        onEvent(PuliMekaSetupEvent.DifficultySelected(difficulty))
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
                                            onEvent(PuliMekaSetupEvent.DifficultySelected(difficulty))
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
            } else {
                item {
                    SectionHeader(
                        title = "Local Players",
                        subtitle = "Pass-and-play on a single device"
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
                            if (uiState.availableProfiles.isNotEmpty()) {
                                ProfileChipSelectorRow(
                                    profiles = uiState.availableProfiles,
                                    selectedProfileId = uiState.playerOneProfileId,
                                    onSelect = { onEvent(PuliMekaSetupEvent.PlayerOneProfileSelected(it)) },
                                    tagPrefix = "setup_p1_profile"
                                )
                            }
                            OutlinedTextField(
                                value = uiState.playerOneName,
                                onValueChange = { onEvent(PuliMekaSetupEvent.PlayerOneNameChanged(it)) },
                                label = {
                                    Text("Player 1 (${uiState.playerOneRole.displayName})")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_player_one_input")
                            )
                            if (uiState.availableProfiles.isNotEmpty()) {
                                ProfileChipSelectorRow(
                                    profiles = uiState.availableProfiles,
                                    selectedProfileId = uiState.playerTwoProfileId,
                                    onSelect = { onEvent(PuliMekaSetupEvent.PlayerTwoProfileSelected(it)) },
                                    tagPrefix = "setup_p2_profile"
                                )
                            }
                            OutlinedTextField(
                                value = uiState.playerTwoName,
                                onValueChange = { onEvent(PuliMekaSetupEvent.PlayerTwoNameChanged(it)) },
                                label = {
                                    Text("Player 2 (${uiState.playerTwoRole.displayName})")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_player_two_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val tigerLabel = "Tigers: ${uiState.tigerPlayerName}"
                                    val goatLabel = "Goats: ${uiState.goatPlayerName} (moves first)"
                                    Text(
                                        text = tigerLabel,
                                        style = MaterialTheme.typography.titleSmall.withScriptFallback(tigerLabel),
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = goatLabel,
                                        style = MaterialTheme.typography.titleSmall.withScriptFallback(goatLabel),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onEvent(PuliMekaSetupEvent.SwapRoles) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("setup_swap_roles_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.SwapHoriz, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Swap Roles")
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Ruleset",
                    subtitle = "Choose board rules & capture threshold"
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    uiState.availableRulesets.forEach { ruleset ->
                        val selected = ruleset.rulesetId == uiState.selectedRulesetId
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onEvent(PuliMekaSetupEvent.RulesetSelected(ruleset.rulesetId)) }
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
                                    onClick = { onEvent(PuliMekaSetupEvent.RulesetSelected(ruleset.rulesetId)) }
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
                    subtitle = "Configure undo permissions & local audio"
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
                                onCheckedChange = { onEvent(PuliMekaSetupEvent.PracticeModeToggled(it)) },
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
                                    text = "Play wooden placement, movement, capture, and victory cues.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = uiState.soundEnabled,
                                onCheckedChange = { onEvent(PuliMekaSetupEvent.SoundToggled(it)) },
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
private fun MatchModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@Composable
private fun RolePickerCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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

@Composable
private fun ProfileChipSelectorRow(
    profiles: List<com.example.core.model.PlayerProfile>,
    selectedProfileId: String?,
    onSelect: (com.example.core.model.PlayerProfile?) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        profiles.forEach { profile ->
            FilterChip(
                selected = selectedProfileId == profile.playerId,
                onClick = { onSelect(profile) },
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
                    .testTag("${tagPrefix}_${profile.playerId}")
            )
        }
        FilterChip(
            selected = selectedProfileId == null,
            onClick = { onSelect(null) },
            label = { Text("Guest") },
            modifier = Modifier
                .height(48.dp)
                .testTag("${tagPrefix}_guest")
        )
    }
}
