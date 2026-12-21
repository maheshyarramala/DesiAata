package com.example.feature.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.ErrorStateView
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.OfflineReadyBadge
import com.example.core.designsystem.components.PlayerAvatarBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.components.resolvePlayerTokenColor
import com.example.core.designsystem.withScriptFallback
import com.example.core.model.AppLanguage
import com.example.core.model.DeleteProfileMode
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.ThemePreference
import com.example.domain.monetization.ProductCatalog
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

private val PROFILE_COLOR_TOKENS = listOf(
    "AMBER_GOLD" to "Amber Gold",
    "CRIMSON_SINDUR" to "Sindur Red",
    "PEACOCK_TEAL" to "Peacock Teal",
    "ROYAL_INDIGO" to "Royal Indigo",
    "EMERALD_LEAF" to "Emerald Leaf",
    "MARIGOLD_SAFFRON" to "Marigold"
)

@Composable
fun ProfileRouteScreen(
    onOpenAchievements: () -> Unit = {},
    onOpenStatistics: () -> Unit = {},
    onOpenMatchHistory: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onOpenDataBackup: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onOpenAchievements = onOpenAchievements,
        onOpenStatistics = onOpenStatistics,
        onOpenMatchHistory = onOpenMatchHistory,
        onOpenLeaderboard = onOpenLeaderboard,
        onReplayOnboarding = onReplayOnboarding,
        onOpenDataBackup = onOpenDataBackup,
        onOpenPremium = onOpenPremium
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    onOpenAchievements: () -> Unit = {},
    onOpenStatistics: () -> Unit = {},
    onOpenMatchHistory: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onOpenDataBackup: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        LoadingStateView(message = "Loading player profile…", modifier = modifier)
        return
    }
    if (uiState.errorMessage != null) {
        ErrorStateView(message = uiState.errorMessage, modifier = modifier)
        return
    }

    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val context = LocalContext.current
    val activity = context.findProfileActivity()
    val profile = uiState.playerProfile
    val prefs = uiState.preferences
    val stats = uiState.statistics

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .indianJaaliPattern(tint = extended.subtlePatternTint)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        uiState.statusMessage?.let { message ->
            item {
                Snackbar(
                    action = {
                        TextButton(onClick = { onEvent(ProfileUiEvent.DismissStatusMessage) }) {
                            Text("OK")
                        }
                    }
                ) {
                    Text(text = message)
                }
            }
        }

        item {
            SectionHeader(
                title = "Player Profiles",
                subtitle = "Local multi-profile storage • 100% offline",
                trailingAction = {
                    OutlinedButton(
                        onClick = { onEvent(ProfileUiEvent.OpenCreateProfileDialog) },
                        modifier = Modifier.testTag("create_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Profile")
                    }
                }
            )
        }

        // Local profile switcher & manager
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Saved Profiles (${uiState.allProfiles.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    uiState.allProfiles.forEach { entry ->
                        val isActive = entry.playerId == profile?.playerId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onEvent(ProfileUiEvent.SwitchProfile(entry.playerId)) }
                                .testTag("profile_switch_${entry.playerId}"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) extended.goldAccent else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerAvatarBadge(
                                    avatar = entry.avatar,
                                    accentColorToken = entry.preferredColorToken,
                                    isSelected = isActive,
                                    modifier = Modifier.size(40.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.nickname,
                                        style = MaterialTheme.typography.titleSmall.withScriptFallback(entry.nickname),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            isActive && entry.isGuest -> "Active • Guest Mode"
                                            isActive -> "Active Profile"
                                            entry.isGuest -> "Guest Profile"
                                            else -> "Tap to switch"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Active profile",
                                        tint = extended.goldAccent
                                    )
                                }
                                IconButton(
                                    onClick = { onEvent(ProfileUiEvent.RequestDeleteProfile(entry)) },
                                    modifier = Modifier.testTag("delete_profile_${entry.playerId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${entry.nickname}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Profile Editor Card (preserves all Bundle 1-4 testTags)
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PlayerAvatarBadge(
                            avatar = profile?.avatar ?: PlayerAvatar.TIGER_CREST,
                            accentColorToken = profile?.preferredColorToken,
                            modifier = Modifier.size(64.dp),
                            isSelected = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (uiState.isEditingNickname) {
                                OutlinedTextField(
                                    value = uiState.nicknameDraft,
                                    onValueChange = { onEvent(ProfileUiEvent.NicknameDraftChanged(it)) },
                                    label = { Text("Nickname") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nickname_input")
                                )
                            } else {
                                val nicknameText = profile?.nickname ?: "Desi Strategist"
                                Text(
                                    text = nicknameText,
                                    style = MaterialTheme.typography.headlineMedium.withScriptFallback(nicknameText),
                                    modifier = Modifier.testTag("profile_nickname_text")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OfflineReadyBadge()
                                    if (profile?.isGuest == true) {
                                        StatusPill(
                                            text = "Guest",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (!uiState.isEditingNickname) {
                            IconButton(
                                onClick = { onEvent(ProfileUiEvent.StartEditingNickname) },
                                modifier = Modifier.testTag("edit_nickname_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit nickname"
                                )
                            }
                        }
                    }

                    if (uiState.isEditingNickname) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { onEvent(ProfileUiEvent.CancelEditingNickname) }
                            ) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onEvent(ProfileUiEvent.SaveNickname) },
                                modifier = Modifier.testTag("save_nickname_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Choose Crest Avatar",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerAvatar.entries.forEach { avatar ->
                            val isSelected = profile?.avatar == avatar
                            PlayerAvatarBadge(
                                avatar = avatar,
                                accentColorToken = profile?.preferredColorToken,
                                isSelected = isSelected,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .clickable { onEvent(ProfileUiEvent.SelectAvatar(avatar)) }
                                    .semantics { contentDescription = "Select ${avatar.displayName}" }
                                    .testTag("avatar_option_${avatar.id}")
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Crest Accent Color",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PROFILE_COLOR_TOKENS.forEach { (token, label) ->
                            val color = resolvePlayerTokenColor(token, extended.goldAccent)
                            val isSelected = profile?.preferredColorToken == token
                            FilterChip(
                                selected = isSelected,
                                onClick = { onEvent(ProfileUiEvent.SelectColorToken(token)) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("color_token_$token")
                            )
                        }
                    }
                }
            }
        }

        // Progression & Analytics Shortcuts
        item {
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
                        ProfileStatItem("Games", stats.totalMatches.toString())
                        ProfileStatItem("Wins", stats.wins.toString())
                        ProfileStatItem("Streak", stats.bestWinStreak.toString())
                        ProfileStatItem(
                            "Win %",
                            String.format(Locale.US, "%.0f%%", stats.winPercentage)
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShortcutActionTile(
                            title = "Achievements",
                            subtitle = "${uiState.unlockedAchievementCount}/${uiState.totalAchievementCount}",
                            icon = Icons.Rounded.EmojiEvents,
                            onClick = onOpenAchievements,
                            testTag = "profile_open_achievements",
                            modifier = Modifier.weight(1f)
                        )
                        ShortcutActionTile(
                            title = "Analytics",
                            subtitle = "Charts & AI",
                            icon = Icons.Rounded.Analytics,
                            onClick = onOpenStatistics,
                            testTag = "profile_open_statistics",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShortcutActionTile(
                            title = "Match History",
                            subtitle = "Logs & Replays",
                            icon = Icons.Rounded.History,
                            onClick = onOpenMatchHistory,
                            testTag = "profile_open_history",
                            modifier = Modifier.weight(1f)
                        )
                        ShortcutActionTile(
                            title = "Leaderboard",
                            subtitle = "Local Ranks",
                            icon = Icons.Rounded.Leaderboard,
                            onClick = onOpenLeaderboard,
                            testTag = "profile_open_leaderboard",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Theme settings
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Appearance Theme",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreference.entries.forEach { option ->
                            val selected = prefs?.themePreference == option
                            FilterChip(
                                selected = selected,
                                onClick = { onEvent(ProfileUiEvent.SelectTheme(option)) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(option.displayName) },
                                modifier = Modifier.testTag("theme_option_${option.name}")
                            )
                        }
                    }
                }
            }
        }

        // Audio, Haptics & Board Safety Preferences
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Audio & Tactile Feedback",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    PreferenceSwitchRow(
                        title = "Sound Effects",
                        subtitle = "Original carved wood, stone & cowrie WAV cues",
                        checked = prefs?.soundEnabled ?: true,
                        onCheckedChange = { onEvent(ProfileUiEvent.ToggleSound(it)) },
                        testTag = "sound_toggle_switch"
                    )
                    val sfxVolume = prefs?.sfxVolume ?: 0.75f
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SFX Volume",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(sfxVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = sfxVolume,
                            onValueChange = { onEvent(ProfileUiEvent.SfxVolumeChanged(it)) },
                            enabled = prefs?.soundEnabled ?: true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sfx_volume_slider")
                        )
                    }
                    HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Ambient Music Architecture",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    PreferenceSwitchRow(
                        title = "Background Music",
                        subtitle = "Silent by default — no music track bundled yet (licensing-safe)",
                        checked = prefs?.musicEnabled ?: false,
                        onCheckedChange = { onEvent(ProfileUiEvent.ToggleMusic(it)) },
                        testTag = "music_toggle_switch"
                    )
                    val musicVolume = prefs?.musicVolume ?: 0.35f
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Music Volume",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(musicVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = musicVolume,
                            onValueChange = { onEvent(ProfileUiEvent.MusicVolumeChanged(it)) },
                            enabled = prefs?.musicEnabled ?: false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_volume_slider")
                        )
                    }
                    HorizontalDivider()
                    PreferenceSwitchRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle vibration on token placement",
                        checked = prefs?.hapticsEnabled ?: true,
                        onCheckedChange = { onEvent(ProfileUiEvent.ToggleHaptics(it)) },
                        testTag = "haptics_toggle_switch"
                    )
                    HorizontalDivider()
                    OutlinedButton(
                        onClick = onReplayOnboarding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("replay_onboarding_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Replay Intro Tour")
                    }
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Gameplay & Animation",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    PreferenceSwitchRow(
                        title = "Animations",
                        subtitle = "Smooth piece motion, dice rolls & capture feedback",
                        checked = prefs?.animationsEnabled ?: true,
                        onCheckedChange = { onEvent(ProfileUiEvent.ToggleAnimations(it)) },
                        testTag = "animations_toggle_switch"
                    )
                    val animsOn = prefs?.animationsEnabled ?: true
                    val currentIntensity = prefs?.animationIntensity ?: com.example.core.animation.AnimationIntensity.STANDARD
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Animation Intensity",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.example.core.animation.AnimationIntensity.entries.forEach { option ->
                                val selected = currentIntensity == option
                                FilterChip(
                                    selected = selected,
                                    enabled = animsOn,
                                    onClick = { onEvent(ProfileUiEvent.SelectAnimationIntensity(option)) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text(option.displayName) },
                                    modifier = Modifier.testTag("settings_intensity_${option.name}")
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    PreferenceSwitchRow(
                        title = "Confirm Match Restart",
                        subtitle = "Ask before resetting an active board",
                        checked = prefs?.confirmRestartEnabled ?: true,
                        onCheckedChange = { onEvent(ProfileUiEvent.ToggleConfirmRestart(it)) },
                        testTag = "confirm_restart_toggle_switch"
                    )
                    HorizontalDivider()
                    PreferenceSwitchRow(
                        title = "Confirm Match Exit",
                        subtitle = "Ask before leaving an in-progress match",
                        checked = prefs?.confirmExitEnabled ?: true,
                        onCheckedChange = { onEvent(ProfileUiEvent.ToggleConfirmExit(it)) },
                        testTag = "confirm_exit_toggle_switch"
                    )
                }
            }
        }

        // Language
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Language Settings Foundation",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { language ->
                            FilterChip(
                                selected = prefs?.language == language,
                                onClick = { onEvent(ProfileUiEvent.SelectLanguage(language)) },
                                label = {
                                    Text(
                                        text = language.displayName,
                                        style = MaterialTheme.typography.labelLarge.withScriptFallback(language.displayName)
                                    )
                                },
                                modifier = Modifier.testTag("language_option_${language.code}")
                            )
                        }
                    }
                }
            }
        }

        // Data & Backup (Bundle 8)
        item {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onOpenDataBackup)
                    .testTag("profile_open_backup_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Data & Backup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Export, share, restore & migrate your offline .desiaata backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "Offline",
                        containerColor = extended.successContainer,
                        contentColor = extended.onSuccessContainer
                    )
                }
            }
        }

        // Subscription & Premium (Bundle 9)
        item {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_subscription_card"),
                shape = MaterialTheme.shapes.medium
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = extended.goldAccent
                            )
                            Text(
                                text = "Subscription",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        StatusPill(
                            text = uiState.entitlement.effectiveState.displayLabel,
                            containerColor = if (uiState.entitlement.isPremiumActive) {
                                extended.successContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (uiState.entitlement.isPremiumActive) {
                                extended.onSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Text(
                        text = if (uiState.entitlement.isPremiumActive) {
                            "Plan: ${uiState.entitlement.activePlan.displayName} • Ad-free, all board themes & unlimited profiles."
                        } else {
                            "Plan: Free Heritage • All 8 offline games included. Upgrade for ad-free play, all board themes & unlimited profiles."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.entitlement.isOfflineGraceApplied) {
                        Text(
                            text = "Offline mode: using cached verified subscription status.",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.goldAccent
                        )
                    }
                    Button(
                        onClick = onOpenPremium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_premium_button")
                    ) {
                        Text(
                            text = if (uiState.entitlement.isPremiumActive) {
                                "View Plan & Board Themes"
                            } else {
                                "Upgrade to Premium"
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEvent(ProfileUiEvent.RestorePurchases) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_restore_purchases_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                val url = ProductCatalog.buildManageSubscriptionsUrl(
                                    packageName = context.packageName,
                                    productId = uiState.entitlement.productId
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_manage_subscription_button")
                        ) {
                            Text("Manage", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Privacy & Ad Consent Choices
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
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "About DesiAata & Privacy",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "All 8 games, AI opponents, profiles, achievements, and match logs stay privately on your device inside local Room and DataStore storage. Internet access is used only for optional Google Play Billing subscriptions and consent-gated ads (free tier).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.consentState.privacyOptionsRequired && activity != null) {
                        OutlinedButton(
                            onClick = { onEvent(ProfileUiEvent.OpenPrivacyChoices(activity)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_privacy_choices_button")
                        ) {
                            Text("Ad Privacy Choices")
                        }
                    }
                }
            }
        }
    }

    if (uiState.showCreateProfileDialog) {
        CreateProfileDialog(
            nickname = uiState.createNicknameDraft,
            selectedAvatar = uiState.createAvatarDraft,
            selectedColorToken = uiState.createColorTokenDraft,
            isGuest = uiState.createIsGuestDraft,
            onNicknameChanged = { onEvent(ProfileUiEvent.CreateNicknameDraftChanged(it)) },
            onAvatarSelected = { onEvent(ProfileUiEvent.CreateAvatarDraftSelected(it)) },
            onColorSelected = { onEvent(ProfileUiEvent.CreateColorDraftSelected(it)) },
            onGuestChanged = { onEvent(ProfileUiEvent.CreateGuestDraftChanged(it)) },
            onDismiss = { onEvent(ProfileUiEvent.DismissCreateProfileDialog) },
            onConfirm = { onEvent(ProfileUiEvent.ConfirmCreateProfile) }
        )
    }

    uiState.deleteCandidateProfile?.let { candidate ->
        DeleteProfileDialog(
            profile = candidate,
            onDismiss = { onEvent(ProfileUiEvent.DismissDeleteDialog) },
            onConfirm = { mode -> onEvent(ProfileUiEvent.ConfirmDeleteProfile(mode)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateProfileDialog(
    nickname: String,
    selectedAvatar: PlayerAvatar,
    selectedColorToken: String,
    isGuest: Boolean,
    onNicknameChanged: (String) -> Unit,
    onAvatarSelected: (PlayerAvatar) -> Unit,
    onColorSelected: (String) -> Unit,
    onGuestChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Local Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = onNicknameChanged,
                    label = { Text("Player Nickname") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_profile_nickname_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onGuestChanged(!isGuest) }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = isGuest,
                        onCheckedChange = onGuestChanged
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mark as Guest Profile",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text("Select Crest", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerAvatar.entries.forEach { avatar ->
                        PlayerAvatarBadge(
                            avatar = avatar,
                            accentColorToken = selectedColorToken,
                            isSelected = avatar == selectedAvatar,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onAvatarSelected(avatar) }
                        )
                    }
                }
                Text("Select Accent Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROFILE_COLOR_TOKENS.forEach { (token, label) ->
                        FilterChip(
                            selected = selectedColorToken == token,
                            onClick = { onColorSelected(token) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("create_profile_confirm_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DeleteProfileDialog(
    profile: PlayerProfile,
    onDismiss: () -> Unit,
    onConfirm: (DeleteProfileMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete ${profile.nickname}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose how to handle matches played by ${profile.nickname}. If this is the last profile on the device, a fresh default profile will be initialized automatically.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = { onConfirm(DeleteProfileMode.ANONYMIZE_HISTORY) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_mode_anonymize")
                ) {
                    Text("Anonymize & Keep Match History")
                }
                Button(
                    onClick = { onConfirm(DeleteProfileMode.DELETE_WITH_HISTORY) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_mode_wipe")
                ) {
                    Text("Delete Profile & Matches")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ShortcutActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProfileStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = DesiAataThemeTokens.typography.counterLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private tailrec fun Context.findProfileActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findProfileActivity()
    else -> null
}
