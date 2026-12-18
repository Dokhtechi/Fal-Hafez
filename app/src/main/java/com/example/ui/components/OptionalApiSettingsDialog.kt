package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.BatchDownloadStatus
import com.example.audio.BatchDownloadUiState
import com.example.audio.GhazalAudioRepository
import com.example.audio.OfflineAudioCacheStats
import com.example.data.AppThemeMode
import com.example.ui.theme.FalTheme
import com.example.util.PersianNumbers
import com.example.viewmodel.BackupOperationType
import com.example.viewmodel.BackupTransferUiState

@Suppress("UNUSED_PARAMETER")
@Composable
fun AppSettingsDialog(
    currentThemeMode: AppThemeMode,
    currentFontScale: Float,
    currentApiKey: String,
    isOnline: Boolean,
    isBackgroundMusicEnabled: Boolean = true,
    favoritesCount: Int = 0,
    offlineAudioStats: OfflineAudioCacheStats = OfflineAudioCacheStats(),
    batchDownloadState: BatchDownloadUiState = BatchDownloadUiState(),
    backupState: BackupTransferUiState = BackupTransferUiState(),
    isAudioTransferInProgress: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectFontScale: (Float) -> Unit,
    onSetBackgroundMusicEnabled: (Boolean) -> Unit = {},
    onSaveKey: (String) -> Unit,
    onStartOrResumeBatchDownload: () -> Unit = {},
    onPauseBatchDownload: () -> Unit = {},
    onCancelBatchDownload: () -> Unit = {},
    onClearOfflineAudioCache: () -> Unit = {},
    onToggleBackupIncludeAudio: (Boolean) -> Unit = {},
    onToggleBackupIncludeSettings: (Boolean) -> Unit = {},
    onBackupAppToFolder: (Uri) -> Unit = {},
    onRestoreAppFromFolder: (Uri) -> Unit = {},
    onExportOfflineAudioToFolder: (Uri) -> Unit = onBackupAppToFolder,
    onImportOfflineAudioFromFolder: (Uri) -> Unit = onRestoreAppFromFolder,
    onDismiss: () -> Unit,
) {
    val ext = FalTheme.extendedColors
    var showClearAudioConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("settings_dialog"),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ext.ctaGradientStart, ext.ctaGradientEnd),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = ext.onCtaGradient,
                    modifier = Modifier.size(25.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Theme Mode Selector (Light / Dark / System)
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SettingsSectionHeader(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.settings_theme_section),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeOptionTile(
                            label = stringResource(R.string.theme_mode_light),
                            icon = Icons.Outlined.LightMode,
                            selected = currentThemeMode == AppThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_light"),
                        )
                        ThemeOptionTile(
                            label = stringResource(R.string.theme_mode_dark),
                            icon = Icons.Outlined.DarkMode,
                            selected = currentThemeMode == AppThemeMode.DARK,
                            onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_dark"),
                        )
                        ThemeOptionTile(
                            label = stringResource(R.string.theme_mode_system),
                            icon = Icons.Outlined.BrightnessAuto,
                            selected = currentThemeMode == AppThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_system"),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // 2. Reading Font Size Selector
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SettingsSectionHeader(
                        icon = Icons.Outlined.FormatSize,
                        title = stringResource(R.string.settings_font_section),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FontScaleTile(
                            label = stringResource(R.string.font_scale_normal),
                            selected = currentFontScale < 1.10f,
                            onClick = { onSelectFontScale(1.0f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("font_scale_normal"),
                        )
                        FontScaleTile(
                            label = stringResource(R.string.font_scale_large),
                            selected = currentFontScale in 1.10f..1.30f,
                            onClick = { onSelectFontScale(1.20f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("font_scale_large"),
                        )
                        FontScaleTile(
                            label = stringResource(R.string.font_scale_xlarge),
                            selected = currentFontScale > 1.30f,
                            onClick = { onSelectFontScale(1.38f) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("font_scale_xlarge"),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // 2.5 Compact Background Traditional Instrumental Music Toggle
                Surface(
                    onClick = { onSetBackgroundMusicEnabled(!isBackgroundMusicEnabled) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isBackgroundMusicEnabled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_bg_music_row"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isBackgroundMusicEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isBackgroundMusicEnabled) {
                                        Icons.Rounded.MusicNote
                                    } else {
                                        Icons.Rounded.MusicOff
                                    },
                                    contentDescription = null,
                                    tint = if (isBackgroundMusicEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_bg_music_section),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        Switch(
                            checked = isBackgroundMusicEnabled,
                            onCheckedChange = onSetBackgroundMusicEnabled,
                            modifier = Modifier.testTag("settings_bg_music_switch"),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // 3. Dedicated App & Audio Backup / Restore Section
                AppBackupRestoreSection(
                    favoritesCount = favoritesCount,
                    totalGhazalsCount = batchDownloadState.totalCount.coerceAtLeast(495),
                    offlineAudioStats = offlineAudioStats,
                    batchDownloadRunning = batchDownloadState.status == BatchDownloadStatus.RUNNING,
                    backupState = backupState,
                    onToggleIncludeAudio = onToggleBackupIncludeAudio,
                    onToggleIncludeSettings = onToggleBackupIncludeSettings,
                    onBackupToFolder = onBackupAppToFolder,
                    onRestoreFromFolder = onRestoreAppFromFolder,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // 4. Compact Expandable Batch Audio Downloader Section
                BatchOfflineAudioSection(
                    offlineAudioStats = offlineAudioStats,
                    batchDownloadState = batchDownloadState,
                    isAudioTransferInProgress = isAudioTransferInProgress || backupState.isInProgress,
                    onStartOrResume = onStartOrResumeBatchDownload,
                    onPause = onPauseBatchDownload,
                    onCancel = onCancelBatchDownload,
                    onRequestClearCache = { showClearAudioConfirm = true },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // 5. About App Creator Card
                AboutCreatorSection()
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_settings_dialog_button"),
            ) {
                Text(
                    text = stringResource(R.string.dialog_api_close),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )

    // Confirmation Dialog Before Clearing Audio Cache
    if (showClearAudioConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAudioConfirm = false },
            modifier = Modifier.testTag("confirm_clear_audio_dialog"),
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp),
                    )
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_clear_audio_confirm_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_clear_audio_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAudioConfirm = false
                        onClearOfflineAudioCache()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_clear_audio_cache_button"),
                ) {
                    Text(
                        text = stringResource(R.string.settings_clear_audio_confirm_yes),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAudioConfirm = false },
                    modifier = Modifier.testTag("cancel_clear_audio_cache_button"),
                ) {
                    Text(stringResource(R.string.settings_clear_audio_confirm_no))
                }
            },
        )
    }
}

@Composable
private fun AboutCreatorSection() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("about_creator_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsSectionHeader(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.settings_about_title),
                accentSecondary = true,
            )

            AboutInfoRow(
                icon = Icons.Outlined.Person,
                label = stringResource(R.string.settings_about_creator_label),
                value = stringResource(R.string.settings_about_creator_name),
            )
            AboutInfoRow(
                icon = Icons.Outlined.Verified,
                label = stringResource(R.string.settings_about_version_label),
                value = stringResource(R.string.settings_about_version_value),
            )
            AboutInfoRow(
                icon = Icons.Outlined.CalendarToday,
                label = stringResource(R.string.settings_about_date_label),
                value = stringResource(R.string.settings_about_date_value),
            )
        }
    }
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    accentSecondary: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (accentSecondary) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
            },
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accentSecondary) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        },
        animationSpec = tween(200),
        label = "theme_tile_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "theme_tile_fg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(200),
        label = "theme_tile_border",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 66.dp)
            .pressBounceScale(interactionSource),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FontScaleTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        },
        animationSpec = tween(200),
        label = "font_tile_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "font_tile_fg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(200),
        label = "font_tile_border",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressBounceScale(interactionSource),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AppBackupRestoreSection(
    favoritesCount: Int,
    totalGhazalsCount: Int,
    offlineAudioStats: OfflineAudioCacheStats,
    batchDownloadRunning: Boolean,
    backupState: BackupTransferUiState,
    onToggleIncludeAudio: (Boolean) -> Unit,
    onToggleIncludeSettings: (Boolean) -> Unit,
    onBackupToFolder: (Uri) -> Unit,
    onRestoreFromFolder: (Uri) -> Unit,
) {
    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            onBackupToFolder(uri)
        }
    }
    val restoreFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            onRestoreFromFolder(uri)
        }
    }

    val controlsEnabled = !backupState.isInProgress && !batchDownloadRunning
    val canStartAction = controlsEnabled && (backupState.includeAudioFiles || backupState.includeAppSettings)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .testTag("app_backup_restore_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_backup_restore_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (offlineAudioStats.totalBytes > 0L) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Text(
                            text = GhazalAudioRepository.formatFileSizePersian(offlineAudioStats.totalBytes),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_backup_restore_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Selectable items to back up / restore
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BackupSelectionRow(
                    label = stringResource(
                        R.string.settings_backup_include_audio,
                        PersianNumbers.toPersian(offlineAudioStats.downloadedCount),
                        PersianNumbers.toPersian(totalGhazalsCount),
                    ),
                    checked = backupState.includeAudioFiles,
                    enabled = controlsEnabled,
                    onCheckedChange = onToggleIncludeAudio,
                    modifier = Modifier.testTag("backup_toggle_audio"),
                )
                BackupSelectionRow(
                    label = stringResource(
                        R.string.settings_backup_include_settings,
                        PersianNumbers.toPersian(favoritesCount),
                    ),
                    checked = backupState.includeAppSettings,
                    enabled = controlsEnabled,
                    onCheckedChange = onToggleIncludeSettings,
                    modifier = Modifier.testTag("backup_toggle_settings"),
                )
            }

            if (backupState.isInProgress) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val progressTitle = if (backupState.operation == BackupOperationType.BACKING_UP) {
                        stringResource(R.string.settings_backup_in_progress)
                    } else {
                        stringResource(R.string.settings_restore_in_progress)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = progressTitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (backupState.totalFiles > 0) {
                            Text(
                                text = "${PersianNumbers.toPersian(backupState.processedFiles)} از ${PersianNumbers.toPersian(backupState.totalFiles)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val fraction = backupState.progressFraction
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                    }
                }
            }

            val statusMsg = backupState.lastStatusMessage
            AnimatedVisibility(visible = !statusMsg.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (backupState.isLastStatusError) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (backupState.isLastStatusError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("backup_status_message"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { backupFolderLauncher.launch(null) },
                    enabled = canStartAction,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("backup_app_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.settings_backup_action),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = { restoreFolderLauncher.launch(null) },
                    enabled = canStartAction,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("restore_app_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.settings_restore_action),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupSelectionRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatchOfflineAudioSection(
    offlineAudioStats: OfflineAudioCacheStats,
    batchDownloadState: BatchDownloadUiState,
    isAudioTransferInProgress: Boolean = false,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onRequestClearCache: () -> Unit,
) {
    val totalCount = batchDownloadState.totalCount.coerceAtLeast(1)
    val effectiveDownloaded = maxOf(batchDownloadState.downloadedCount, offlineAudioStats.downloadedCount)
    val effectiveBytes = if (batchDownloadState.downloadedCount >= offlineAudioStats.downloadedCount) {
        batchDownloadState.totalBytesOnDisk
    } else {
        offlineAudioStats.totalBytes
    }
    val progressFraction = (effectiveDownloaded.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val isComplete = effectiveDownloaded >= totalCount

    var isExpanded by remember {
        mutableStateOf(batchDownloadState.status == BatchDownloadStatus.RUNNING)
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(200),
        label = "batch_audio_chevron",
    )

    val statusText = when {
        batchDownloadState.status == BatchDownloadStatus.RUNNING ->
            stringResource(R.string.settings_batch_status_running)
        batchDownloadState.status == BatchDownloadStatus.PAUSED ->
            stringResource(R.string.settings_batch_status_paused)
        batchDownloadState.status == BatchDownloadStatus.STOPPED_ERROR ->
            stringResource(R.string.settings_batch_status_error)
        batchDownloadState.status == BatchDownloadStatus.COMPLETED || isComplete ->
            stringResource(R.string.settings_batch_status_completed)
        else -> stringResource(R.string.settings_batch_status_idle)
    }

    val statusContainerColor = when {
        batchDownloadState.status == BatchDownloadStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        batchDownloadState.status == BatchDownloadStatus.PAUSED -> MaterialTheme.colorScheme.secondaryContainer
        batchDownloadState.status == BatchDownloadStatus.STOPPED_ERROR -> MaterialTheme.colorScheme.errorContainer
        batchDownloadState.status == BatchDownloadStatus.COMPLETED || isComplete -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val statusContentColor = when {
        batchDownloadState.status == BatchDownloadStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
        batchDownloadState.status == BatchDownloadStatus.PAUSED -> MaterialTheme.colorScheme.onSecondaryContainer
        batchDownloadState.status == BatchDownloadStatus.STOPPED_ERROR -> MaterialTheme.colorScheme.onErrorContainer
        batchDownloadState.status == BatchDownloadStatus.COMPLETED || isComplete -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .testTag("batch_offline_audio_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Expandable Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("batch_audio_expand_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isComplete) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isComplete) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.DownloadForOffline
                                },
                                contentDescription = null,
                                tint = if (isComplete) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.settings_offline_audio_section),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${PersianNumbers.toPersian(effectiveDownloaded)} از ${PersianNumbers.toPersian(totalCount)} غزل · $statusText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("batch_audio_count_label"),
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "بستن" else "باز کردن",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )
            }

            // Expandable Body
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusContainerColor,
                            contentColor = statusContentColor,
                            modifier = Modifier.testTag("batch_audio_status_badge"),
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = if (effectiveBytes > 0L) {
                                GhazalAudioRepository.formatFileSizePersian(effectiveBytes)
                            } else {
                                "۰ کیلوبایت"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("batch_audio_size_label"),
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_batch_audio_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("batch_audio_progress_bar"),
                        color = if (isComplete) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface,
                    )

                    val activeMessage = batchDownloadState.statusMessage
                    AnimatedVisibility(visible = !activeMessage.isNullOrBlank() || batchDownloadState.processedInRun > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!activeMessage.isNullOrBlank()) {
                                val progressSuffix = batchDownloadState.currentGhazalProgress?.let { p ->
                                    val pct = (p * 100f).toInt().coerceIn(0, 100)
                                    " (${PersianNumbers.toPersian(pct)}٪)"
                                }.orEmpty()
                                Text(
                                    text = "$activeMessage$progressSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (batchDownloadState.status == BatchDownloadStatus.STOPPED_ERROR) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.testTag("batch_audio_status_message"),
                                )
                            }

                            if (batchDownloadState.processedInRun > 0) {
                                val runSummary = buildString {
                                    append("موفق: ")
                                    append(PersianNumbers.toPersian(batchDownloadState.succeededInRun))
                                    append(" · موجود قبلی: ")
                                    append(PersianNumbers.toPersian(batchDownloadState.skippedInRun))
                                    append(" · ناموفق: ")
                                    append(PersianNumbers.toPersian(batchDownloadState.failedInRun))
                                }
                                Text(
                                    text = runSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("batch_audio_run_summary"),
                                )
                            }
                        }
                    }

                    when (batchDownloadState.status) {
                        BatchDownloadStatus.RUNNING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onPause,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("batch_audio_pause_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.settings_batch_pause))
                                }
                                OutlinedButton(
                                    onClick = onCancel,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("batch_audio_cancel_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.settings_batch_cancel))
                                }
                            }
                        }

                        BatchDownloadStatus.PAUSED,
                        BatchDownloadStatus.STOPPED_ERROR,
                        -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GradientPrimaryButton(
                                    text = stringResource(R.string.settings_batch_resume_all),
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = onStartOrResume,
                                    minHeight = 48.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("batch_audio_start_resume_button"),
                                )
                                OutlinedButton(
                                    onClick = onCancel,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .heightIn(min = 48.dp)
                                        .testTag("batch_audio_cancel_button"),
                                ) {
                                    Text(stringResource(R.string.settings_batch_cancel))
                                }
                            }
                        }

                        BatchDownloadStatus.IDLE,
                        BatchDownloadStatus.COMPLETED,
                        -> {
                            if (!isComplete) {
                                val isResume = effectiveDownloaded > 0
                                GradientPrimaryButton(
                                    text = stringResource(
                                        if (isResume) {
                                            R.string.settings_batch_resume_all
                                        } else {
                                            R.string.settings_batch_start_all
                                        },
                                    ),
                                    icon = if (isResume) {
                                        Icons.Rounded.PlayArrow
                                    } else {
                                        Icons.Rounded.CloudDownload
                                    },
                                    onClick = onStartOrResume,
                                    minHeight = 48.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("batch_audio_start_resume_button"),
                                )
                            }
                        }
                    }

                    if (effectiveDownloaded > 0 && batchDownloadState.status != BatchDownloadStatus.RUNNING && !isAudioTransferInProgress) {
                        OutlinedButton(
                            onClick = onRequestClearCache,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("clear_offline_audio_cache_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.settings_clear_offline_audio))
                        }
                    }
                }
            }
        }
    }
}
