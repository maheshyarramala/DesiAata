package com.example.feature.backup

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupPreview
import com.example.domain.backup.BackupProgress
import com.example.domain.backup.RestoreMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DataBackupRouteScreen(
    onBackClick: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupConstants.BACKUP_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(BackupUiEvent.RequestExportToUri(uri))
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(BackupUiEvent.OnImportUriSelected(uri))
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onEvent(BackupUiEvent.ToggleReminder(true))
        }
    }

    DataBackupScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onEvent = viewModel::onEvent,
        onExportClick = {
            val defaultName = "desiaata_backup_${
                SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            }.${BackupConstants.BACKUP_FILE_EXTENSION}"
            exportLauncher.launch(defaultName)
        },
        onShareClick = {
            viewModel.prepareShareUri { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = BackupConstants.BACKUP_MIME_TYPE
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "DesiAata Offline Backup")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share .desiaata Backup"))
            }
        },
        onImportClick = {
            importLauncher.launch(arrayOf("*/*"))
        },
        onToggleReminderClick = { enable ->
            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return@DataBackupScreen
                }
            }
            viewModel.onEvent(BackupUiEvent.ToggleReminder(enable))
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DataBackupScreen(
    uiState: BackupUiState,
    onBackClick: () -> Unit,
    onEvent: (BackupUiEvent) -> Unit,
    onExportClick: () -> Unit,
    onShareClick: () -> Unit,
    onImportClick: () -> Unit,
    onToggleReminderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val isBusy = uiState.progress is BackupProgress.Running

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Data & Backup") },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("backup_back_button")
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
                message = "Inspecting local data…",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val listState = rememberLazyListState()
        val hasFeedback = uiState.errorMessage != null || uiState.statusMessage != null
        LaunchedEffect(uiState.errorMessage, uiState.statusMessage) {
            if (hasFeedback) {
                listState.scrollToItem(0)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("data_backup_screen"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Progress banner
            if (uiState.progress is BackupProgress.Running) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_progress_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = uiState.progress.stage,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            LinearProgressIndicator(
                                progress = { uiState.progress.fraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Status / Error feedback
            val feedback = uiState.errorMessage ?: uiState.statusMessage
            if (feedback != null) {
                item {
                    val isError = uiState.errorMessage != null
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_feedback_banner"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isError) MaterialTheme.colorScheme.errorContainer else extended.successContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isError) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else extended.onSuccessContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else extended.onSuccessContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onEvent(BackupUiEvent.DismissFeedback) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else extended.onSuccessContainer
                                )
                            }
                        }
                    }
                }
            }

            // Summary info card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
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
                                Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Offline Backup Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            StatusPill(
                                text = "100% Local",
                                containerColor = extended.successContainer,
                                contentColor = extended.onSuccessContainer
                            )
                        }
                        val lastEpoch = uiState.meta.lastBackupEpochMs
                        Text(
                            text = if (lastEpoch != null) {
                                "Last backup: ${formatDateTime(lastEpoch)} (${formatFileSize(uiState.meta.lastBackupSizeBytes)})"
                            } else {
                                "No backup created yet on this device."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        uiState.meta.lastBackupSummary?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                        Text(
                            text = "Current device data: ${uiState.currentCounts.profiles} profiles • ${uiState.currentCounts.totalGameProgressRecords} matches (${uiState.currentCounts.activeMatches} active) • ${uiState.currentCounts.tournaments} tournaments • ${uiState.currentCounts.challenges} challenges • ${uiState.currentCounts.achievements} milestones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Format v${BackupConstants.BACKUP_FORMAT_VERSION} • Database schema v${BackupConstants.DATABASE_SCHEMA_VERSION} • Extension .${BackupConstants.BACKUP_FILE_EXTENSION}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Primary Backup Actions
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Create & Transfer",
                            subtitle = "Save a local snapshot or export via Android Storage Access Framework"
                        )
                        Button(
                            onClick = { onEvent(BackupUiEvent.RequestLocalBackup) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_now_button")
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Backup Now")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportClick,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export")
                            }
                            OutlinedButton(
                                onClick = onShareClick,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_backup_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                        FilledTonalButton(
                            onClick = onImportClick,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("import_backup_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import .desiaata Backup")
                        }
                    }
                }
            }

            // Backup Preview (shown before restore!)
            uiState.preview?.let { preview ->
                item {
                    BackupPreviewCard(
                        preview = preview,
                        selectedMode = uiState.selectedRestoreMode,
                        isBusy = isBusy,
                        onSelectMode = { onEvent(BackupUiEvent.SelectRestoreMode(it)) },
                        onRestoreClick = { onEvent(BackupUiEvent.RequestRestoreConfirmation) },
                        onCancelClick = { onEvent(BackupUiEvent.ClearPreview) }
                    )
                }
            }

            // Restore result summary
            uiState.lastRestoreSummary?.let { summary ->
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_summary_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = extended.successContainer,
                        border = BorderStroke(1.dp, extended.onSuccessContainer.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${summary.mode.displayName} Verified",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.onSuccessContainer
                            )
                            Text(
                                text = "Profiles: ${summary.profilesRestored} • Matches: ${summary.matchesRestored} • Tournaments: ${summary.tournamentsRestored} • Challenges: ${summary.challengesRestored} • Achievements: ${summary.achievementsRestored}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.onSuccessContainer
                            )
                            if (summary.skippedDuplicates > 0) {
                                Text(
                                    text = "Preserved ${summary.skippedDuplicates} existing/conflicting record(s).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.onSuccessContainer
                                )
                            }
                            summary.safetyBackupFileName?.let { file ->
                                Text(
                                    text = "Pre-restore safety backup saved: $file",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.onSuccessContainer
                                )
                            }
                        }
                    }
                }
            }

            // Safety Backups list
            if (uiState.safetyBackups.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Safety Backups",
                        subtitle = "Automatic snapshots captured right before any restore"
                    )
                }
                items(uiState.safetyBackups, key = { it.fileName }) { safety ->
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(safety.fileName, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${formatDateTime(safety.createdAtEpochMs)} • ${formatFileSize(safety.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onEvent(BackupUiEvent.OnSelectSafetyBackup(safety)) },
                                modifier = Modifier.testTag("safety_restore_${safety.fileName}")
                            ) {
                                Text("Preview")
                            }
                        }
                    }
                }
            }

            // Optional Backup Reminders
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
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Local Backup Reminders", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Optional WorkManager reminder when no fresh backup exists.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.meta.reminderEnabled,
                                onCheckedChange = onToggleReminderClick,
                                modifier = Modifier.testTag("backup_reminder_switch")
                            )
                        }
                        if (uiState.meta.reminderEnabled) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(7, 14, 30).forEach { days ->
                                    FilterChip(
                                        selected = uiState.meta.reminderIntervalDays == days,
                                        onClick = { onEvent(BackupUiEvent.SelectReminderInterval(days)) },
                                        label = { Text("Every $days days") },
                                        modifier = Modifier.testTag("backup_reminder_${days}d")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Device Migration Guide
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
                            Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Moving to a New Device?", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "1. Old device: Tap Export to save a .desiaata file (or Share via Bluetooth, USB, or nearby transfer).\n2. New device: Install DesiAata, open Profile → Data & Backup, and tap Import .desiaata Backup.\n3. Review the preview, choose Full Restore or Merge Import, and continue playing offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Optional encryption / unlock password dialog
    uiState.passwordDialogMode?.let { mode ->
        val isUnlock = mode == PasswordDialogMode.UNLOCK_IMPORT
        AlertDialog(
            onDismissRequest = { onEvent(BackupUiEvent.DismissPasswordDialog) },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = {
                Text(if (isUnlock) "Unlock Encrypted Backup" else "Protect Backup with Password?")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isUnlock) {
                            "Enter the password used to encrypt this .desiaata file. AES-256-GCM authentication will verify integrity before restoring."
                        } else {
                            "Optional AES-256-GCM encryption protects your file during transfer. Important: forgotten backup passwords cannot be recovered."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = uiState.exportPasswordDraft,
                        onValueChange = { onEvent(BackupUiEvent.UpdatePasswordDraft(it)) },
                        label = { Text("Backup Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onEvent(BackupUiEvent.ConfirmPasswordDialog) },
                    modifier = Modifier.testTag("backup_password_confirm_button")
                ) {
                    Text(if (isUnlock) "Unlock & Preview" else "Encrypt & Save")
                }
            },
            dismissButton = {
                if (!isUnlock) {
                    TextButton(
                        onClick = { onEvent(BackupUiEvent.SkipOptionalPassword) },
                        modifier = Modifier.testTag("backup_password_skip_button")
                    ) {
                        Text("No Password")
                    }
                } else {
                    TextButton(onClick = { onEvent(BackupUiEvent.DismissPasswordDialog) }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    // Explicit destructive confirmation before Restore
    if (uiState.showRestoreConfirmDialog) {
        val mode = uiState.selectedRestoreMode
        AlertDialog(
            onDismissRequest = { onEvent(BackupUiEvent.DismissRestoreConfirmation) },
            icon = { Icon(Icons.Rounded.Security, contentDescription = null) },
            title = { Text("Confirm ${mode.displayName}?") },
            text = {
                Text(
                    text = if (mode == RestoreMode.FULL_RESTORE) {
                        "Full Restore will replace current local profiles, matches, tournaments, challenges, and settings with the selected backup. An automatic safety backup will be created first."
                    } else {
                        "Merge Import will add non-conflicting records while preserving existing profiles, matches, tournaments, and device preferences. An automatic safety backup will be created first."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = { onEvent(BackupUiEvent.ConfirmRestore) },
                    modifier = Modifier.testTag("backup_restore_confirm_button")
                ) {
                    Text("Proceed")
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(BackupUiEvent.DismissRestoreConfirmation) }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BackupPreviewCard(
    preview: BackupPreview,
    selectedMode: RestoreMode,
    isBusy: Boolean,
    onSelectMode: (RestoreMode) -> Unit,
    onRestoreClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val badgeColors = when (preview.compatibilityStatus) {
        BackupCompatibilityStatus.FULLY_COMPATIBLE -> extended.successContainer to extended.onSuccessContainer
        BackupCompatibilityStatus.MIGRATION_REQUIRED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BackupCompatibilityStatus.PASSWORD_REQUIRED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    val canRestore = preview.compatibilityStatus == BackupCompatibilityStatus.FULLY_COMPATIBLE ||
        preview.compatibilityStatus == BackupCompatibilityStatus.MIGRATION_REQUIRED ||
        preview.compatibilityStatus == BackupCompatibilityStatus.PASSWORD_REQUIRED

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_preview_card"),
        shape = MaterialTheme.shapes.large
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
                Text("Backup Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusPill(
                    text = preview.compatibilityStatus.displayName,
                    containerColor = badgeColors.first,
                    contentColor = badgeColors.second
                )
            }
            Text(
                text = "${preview.sourceLabel} • ${formatFileSize(preview.fileSizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Created: ${formatDateTime(preview.createdAtEpochMs)} • App v${preview.appVersionName} • Format v${preview.backupFormatVersion} • DB v${preview.databaseSchemaVersion}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = preview.compatibilityMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (preview.compatibilityStatus != BackupCompatibilityStatus.PASSWORD_REQUIRED) {
                val c = preview.counts
                Text(
                    text = "Profiles: ${c.profiles} • Completed Matches: ${c.completedMatches} • Active Matches: ${c.activeMatches}\nTournaments: ${c.tournaments} • Achievements: ${c.achievements} • Challenges: ${c.challenges}\nGame Progress Records: ${c.totalGameProgressRecords} • Series: ${c.series}",
                    style = DesiAataThemeTokens.typography.counterSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider()
                Text("Restore Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                RestoreMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedMode == mode,
                                onClick = { onSelectMode(mode) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp)
                            .testTag("restore_mode_${mode.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMode == mode,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("backup_preview_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onRestoreClick,
                    enabled = canRestore && !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("backup_preview_restore_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (preview.compatibilityStatus == BackupCompatibilityStatus.PASSWORD_REQUIRED) {
                            "Unlock"
                        } else {
                            "Restore"
                        }
                    )
                }
            }
        }
    }
}

private fun formatDateTime(epochMs: Long): String =
    SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.US).format(Date(epochMs))

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}
