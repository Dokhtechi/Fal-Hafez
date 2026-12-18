package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.GhazalAudioRepository
import com.example.audio.GhazalAudioUiState
import com.example.audio.RecitationPlaybackStatus
import com.example.ui.theme.FalTheme
import com.example.util.PersianNumbers
import kotlin.math.roundToInt

@Composable
fun GhazalAudioPlayerCard(
    audioState: GhazalAudioUiState,
    onTogglePlayPause: () -> Unit,
    onStopAll: () -> Unit,
    onToggleMute: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onDownloadOffline: () -> Unit,
    onDeleteOffline: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = audioState.isPlaying
    val isBusy = audioState.isBusy
    val isDownloading = audioState.playbackStatus == RecitationPlaybackStatus.DOWNLOADING
    val canSeek = audioState.hasLoadedTrack
    val extended = FalTheme.extendedColors

    var isUserScrubbing by remember(audioState.ghazalNumber) { mutableStateOf(false) }
    var scrubFraction by remember(audioState.ghazalNumber) { mutableFloatStateOf(0f) }

    LaunchedEffect(canSeek) {
        if (!canSeek) {
            isUserScrubbing = false
            scrubFraction = 0f
        }
    }

    val displayedFraction = if (canSeek && isUserScrubbing) scrubFraction else audioState.progressFraction
    val displayedPositionMs = if (canSeek && isUserScrubbing) {
        (scrubFraction * audioState.durationMs).toLong()
    } else if (canSeek) {
        audioState.positionMs
    } else {
        0L
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isPlaying || isBusy -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
            audioState.isDownloadedOffline -> MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        },
        animationSpec = tween(240),
        label = "audio_card_border",
    )

    val playInteractionSource = remember { MutableInteractionSource() }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .testTag("ghazal_audio_player_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.2.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPlaying) 4.dp else 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isPlaying) {
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f),
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            )
                        } else if (!extended.isDark) {
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                Color(0xFFFFFCF7),
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f),
                            )
                        } else {
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                                Color.Transparent,
                            )
                        },
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                // Ultra-Compact Top Row: Emblem + Title + Status/Time Pill + Download/Delete Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PulsingAudioEmblem(isActive = isPlaying && !audioState.isMuted)

                        Text(
                            text = stringResource(R.string.audio_section_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (audioState.isMuted) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.audio_muted_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        ) {
                            val statusOrTimeText = when {
                                canSeek -> "${GhazalAudioRepository.formatDurationPersian(displayedPositionMs)} / ${GhazalAudioRepository.formatDurationPersian(audioState.durationMs)}"
                                audioState.playbackStatus == RecitationPlaybackStatus.RESOLVING -> stringResource(R.string.audio_status_preparing_short)
                                isDownloading -> {
                                    val pct = audioState.downloadProgress?.let {
                                        " ${PersianNumbers.toPersian((it * 100f).roundToInt())}٪"
                                    }.orEmpty()
                                    "${stringResource(R.string.audio_status_downloading_short)}$pct"
                                }
                                audioState.playbackStatus == RecitationPlaybackStatus.ERROR -> stringResource(R.string.audio_status_unavailable_short)
                                audioState.isDownloadedOffline -> stringResource(R.string.audio_status_offline_ready_short)
                                else -> stringResource(R.string.audio_status_ready_short)
                            }
                            Text(
                                text = statusOrTimeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                            )
                        }

                        if (!isBusy) {
                            if (audioState.isDownloadedOffline) {
                                IconButton(
                                    onClick = onDeleteOffline,
                                    modifier = Modifier.testTag("audio_delete_offline_button"),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.audio_delete_offline_desc),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = onDownloadOffline,
                                    modifier = Modifier.testTag("audio_download_offline_button"),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = stringResource(R.string.audio_download_offline_desc),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Single Compact Controls + Slider Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        interactionSource = playInteractionSource,
                        modifier = Modifier
                            .pressBounceScale(playInteractionSource, pressedScale = 0.92f)
                            .testTag("audio_play_pause_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(extended.ctaGradientStart, extended.ctaGradientEnd),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = extended.onCtaGradient,
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.audio_pause_desc else R.string.audio_play_desc,
                                    ),
                                    tint = extended.onCtaGradient,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onStopAll,
                        enabled = audioState.canStop,
                        modifier = Modifier.testTag("audio_stop_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (audioState.canStop) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = stringResource(R.string.audio_stop_desc),
                                tint = if (audioState.canStop) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.45f)
                                },
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("audio_mute_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (audioState.isMuted) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (audioState.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = stringResource(
                                    if (audioState.isMuted) R.string.audio_unmute_desc else R.string.audio_mute_desc,
                                ),
                                tint = if (audioState.isMuted) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }

                    if (isDownloading) {
                        val dlProgress = audioState.downloadProgress
                        if (dlProgress != null) {
                            LinearProgressIndicator(
                                progress = { dlProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 6.dp, end = 4.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .testTag("audio_download_progress_bar"),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 6.dp, end = 4.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .testTag("audio_download_progress_bar"),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    } else {
                        Slider(
                            value = displayedFraction,
                            onValueChange = { value ->
                                if (canSeek) {
                                    isUserScrubbing = true
                                    scrubFraction = value.coerceIn(0f, 1f)
                                }
                            },
                            onValueChangeFinished = {
                                if (canSeek && isUserScrubbing) {
                                    onSeekTo((scrubFraction * audioState.durationMs).toLong())
                                }
                                isUserScrubbing = false
                            },
                            enabled = canSeek,
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .testTag("audio_progress_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        )
                    }
                }

                // Error Banner with Retry
                AnimatedVisibility(
                    visible = !audioState.errorMessage.isNullOrBlank(),
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically(),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_error_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.38f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = audioState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("audio_retry_button"),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.audio_retry_action),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PulsingAudioEmblem(isActive: Boolean) {
    val pulseScale = if (isActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "audio_pulse")
        val anim by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.16f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "audio_pulse_scale",
        )
        anim
    } else {
        1f
    }

    Box(
        modifier = Modifier.size(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            )
        }
        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isActive) {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.tertiaryContainer,
                            ),
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            ),
                        )
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
