package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.GhazalAudioUiState
import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.ui.components.GhazalAudioPlayerCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.PersianOrnamentalDivider
import com.example.ui.components.StructuredInterpretationCard
import com.example.ui.components.pressBounceScale
import com.example.ui.theme.AmiriPoemFontFamily
import com.example.ui.theme.FalTheme
import com.example.ui.theme.VazirmatnFontFamily
import com.example.util.PersianHighlight
import com.example.util.PersianNumbers
import com.example.util.SingleLineHemistich
import com.example.util.rememberHighlightedPersianText
import com.example.viewmodel.FalHafezUiState

@Composable
fun FalReadingScreen(
    state: FalHafezUiState,
    audioState: GhazalAudioUiState = GhazalAudioUiState(),
    isBackgroundMusicActive: Boolean = state.isBackgroundMusicEnabled,
    onDrawNewFal: () -> Unit,
    onResetToIntention: () -> Unit = {},
    onSelectGhazal: (Ghazal) -> Unit = {},
    onOpenBrowse: () -> Unit,
    onShareAll: () -> Unit,
    onCopyAll: () -> Unit,
    onCopyPoemOnly: () -> Unit = {},
    onCopyBeyt: (Int) -> Unit = {},
    onShareBeyt: (Int) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onToggleBeytMeaning: (Int) -> Unit,
    onToggleAllBeytMeanings: () -> Unit,
    onClearHighlight: () -> Unit,
    onSelectIntention: (IntentionTopic) -> Unit,
    onCycleFontSize: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleBackgroundMusic: () -> Unit = {},
    onCustomIntentionChange: (String) -> Unit,
    onRequestFreshAi: () -> Unit,
    onToggleAudioPlayPause: () -> Unit = {},
    onStopAllAudio: () -> Unit = {},
    onToggleAudioMute: () -> Unit = {},
    onSeekAudioTo: (Long) -> Unit = {},
    onDownloadOfflineAudio: () -> Unit = {},
    onDeleteOfflineAudio: () -> Unit = {},
    onRetryAudio: () -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val ext = FalTheme.extendedColors

    LaunchedEffect(state.falDrawCounter) {
        if (state.falDrawCounter > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val ghazal = state.currentGhazal
    if (ghazal == null) {
        // On the initial screen, do NOT intercept system Back so pressing Back exits the app cleanly.
        FullScreenHafezIntentionView(
            isBackgroundMusicEnabled = isBackgroundMusicActive,
            onToggleBackgroundMusic = onToggleBackgroundMusic,
            onDrawNewFal = onDrawNewFal,
            modifier = modifier,
        )
        return
    }

    // On the poem/reading screen, pressing system Back returns to the initial Hafezieh screen and resumes music.
    BackHandler(onBack = onResetToIntention)

    val isScrolledPastHero by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("fal_reading_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            // 1. Clean Hero Banner with Font Size Control (Music Icon Pinned Floating Above Scroll)
            item(key = "hero_header") {
                HafezHeroBanner(
                    onCycleFontSize = onCycleFontSize,
                )
            }

            // 2. Unified "یک فاتحه بخوانید" + "نیت کنید (نیت مجدد)" Button + Compact Secondary Toolbar
            item(key = "primary_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val niyatInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onDrawNewFal,
                            interactionSource = niyatInteraction,
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            shadowElevation = 4.dp,
                            border = BorderStroke(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressBounceScale(niyatInteraction)
                                .testTag("draw_random_fal_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(ext.ctaGradientStart, ext.ctaGradientEnd),
                                        ),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.fatiha_prompt),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color(0xFFFFF3C4),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("fatiha_prompt_text"),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = ext.onCtaGradient,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${stringResource(R.string.action_niyat_konid)} (${stringResource(R.string.action_niyat_again)})",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = ext.onCtaGradient,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                }
            }

                // 3. Compact Audio Player + Open Poem Section + Open Interpretation Section
                if (state.activeHighlightQuery.isNotBlank()) {
                    item(key = "active_highlight_banner") {
                        val matchCount = PersianHighlight.countMatchesInGhazal(ghazal, state.activeHighlightQuery)
                        ActiveSearchHighlightBanner(
                            query = state.activeHighlightQuery,
                            matchCount = matchCount,
                            onClearHighlight = onClearHighlight,
                        )
                    }
                }

                item(key = "ghazal_audio_player_${ghazal.id}") {
                    GhazalAudioPlayerCard(
                        audioState = audioState,
                        onTogglePlayPause = onToggleAudioPlayPause,
                        onStopAll = onStopAllAudio,
                        onToggleMute = onToggleAudioMute,
                        onSeekTo = onSeekAudioTo,
                        onDownloadOffline = onDownloadOfflineAudio,
                        onDeleteOffline = onDeleteOfflineAudio,
                        onRetry = onRetryAudio,
                    )
                }

                item(key = "ghazal_poem_${ghazal.id}") {
                    AnimatedContent(
                        targetState = ghazal,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(250)) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(250))) togetherWith
                                fadeOut(animationSpec = tween(160))
                        },
                        contentKey = { it.id },
                        label = "ghazal_transition",
                    ) { activeGhazal ->
                        GhazalPoemSection(
                            ghazal = activeGhazal,
                            allGhazals = state.allGhazals,
                            fontScale = state.fontScaleMultiplier,
                            highlightQuery = state.activeHighlightQuery,
                            isFavorite = state.isCurrentFavorite,
                            expandedBeytIndices = state.expandedBeytIndices,
                            areAllBeytsExpanded = state.areAllBeytsExpanded,
                            onSelectGhazal = onSelectGhazal,
                            onOpenBrowse = onOpenBrowse,
                            onToggleFavorite = onToggleFavorite,
                            onCopyPoemOnly = onCopyPoemOnly,
                            onCopyBeyt = onCopyBeyt,
                            onShareBeyt = onShareBeyt,
                            onToggleBeytMeaning = onToggleBeytMeaning,
                            onToggleAllBeytMeanings = onToggleAllBeytMeanings,
                        )
                    }
                }

                item(key = "ghazal_interpretation_${ghazal.id}") {
                    StructuredInterpretationCard(
                        ghazal = ghazal,
                        fontScale = state.fontScaleMultiplier,
                        selectedIntention = state.selectedIntention,
                        selectedIntentionNote = state.selectedIntentionNote,
                        onSelectIntention = onSelectIntention,
                        highlightQuery = state.activeHighlightQuery,
                    )
                }

                // 4. Bottom Repeat Actions for Long-Form Reading Comfort
                item(key = "bottom_repeat_actions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GradientPrimaryButton(
                            text = "فال جدید",
                            icon = Icons.Rounded.Casino,
                            onClick = onDrawNewFal,
                            minHeight = 38.dp,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("draw_random_fal_bottom_button"),
                        )

                        val shareBottomInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onShareAll,
                            interactionSource = shareBottomInteraction,
                            modifier = Modifier
                                .weight(1.05f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                .pressBounceScale(shareBottomInteraction)
                                .testTag("share_fal_bottom_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_share),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val copyBottomInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = onCopyAll,
                            interactionSource = copyBottomInteraction,
                            modifier = Modifier
                                .weight(0.85f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                .pressBounceScale(copyBottomInteraction)
                                .testTag("copy_fal_bottom_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "کپی",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Always-Visible Floating Music Toggle Pinned at Top-Right Across Every Scroll Position
            val floatingMusicInteraction = remember { MutableInteractionSource() }
            val musicTopPadding by animateDpAsState(
                targetValue = if (isScrolledPastHero) 10.dp else 26.dp,
                animationSpec = tween(200),
                label = "floating_music_top_padding",
            )
            val musicHorizontalPadding by animateDpAsState(
                targetValue = if (isScrolledPastHero) 12.dp else 30.dp,
                animationSpec = tween(200),
                label = "floating_music_horizontal_padding",
            )
            val musicElevation by animateDpAsState(
                targetValue = if (isScrolledPastHero) 8.dp else 3.dp,
                animationSpec = tween(200),
                label = "floating_music_elevation",
            )
            val musicBgColor by animateColorAsState(
                targetValue = when {
                    isScrolledPastHero && isBackgroundMusicActive -> Color(0xFF00897B)
                    isScrolledPastHero && !isBackgroundMusicActive -> if (ext.isDark) {
                        Color(0xEB334155)
                    } else {
                        Color(0xEB1E293B)
                    }
                    isBackgroundMusicActive -> Color(0x730F3D3E)
                    else -> Color(0x52090E1E)
                },
                animationSpec = tween(200),
                label = "floating_music_bg",
            )
            val musicBorderColor by animateColorAsState(
                targetValue = when {
                    isBackgroundMusicActive -> Color(0xCC99F6E4)
                    isScrolledPastHero -> Color(0x88FFFFFF)
                    else -> Color(0x4DFFFFFF)
                },
                animationSpec = tween(200),
                label = "floating_music_border",
            )
            val musicIconTint by animateColorAsState(
                targetValue = when {
                    isScrolledPastHero -> Color.White
                    isBackgroundMusicActive -> Color(0xFF99F6E4)
                    else -> Color(0xCCFFFFFF)
                },
                animationSpec = tween(200),
                label = "floating_music_tint",
            )

            Surface(
                onClick = onToggleBackgroundMusic,
                interactionSource = floatingMusicInteraction,
                shape = CircleShape,
                color = musicBgColor,
                shadowElevation = musicElevation,
                border = BorderStroke(1.2.dp, musicBorderColor),
                modifier = Modifier
                    .align(AbsoluteAlignment.TopRight)
                    .padding(top = musicTopPadding, start = musicHorizontalPadding, end = musicHorizontalPadding)
                    .size(48.dp)
                    .pressBounceScale(floatingMusicInteraction)
                    .testTag("bg_music_toggle_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isBackgroundMusicActive) {
                            Icons.Rounded.MusicNote
                        } else {
                            Icons.Rounded.MusicOff
                        },
                        contentDescription = stringResource(
                            if (isBackgroundMusicActive) {
                                R.string.bg_music_mute_desc
                            } else {
                                R.string.bg_music_unmute_desc
                            },
                        ),
                        tint = musicIconTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSearchHighlightBanner(
    query: String,
    matchCount: Int,
    onClearHighlight: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_highlight_banner"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Highlight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.highlight_banner_label, query),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (matchCount > 0) {
                        "${PersianNumbers.toPersian(matchCount)} مورد در متن غزل و تعبیر مشخص شد"
                    } else {
                        "تطابق در عنوان یا شمارهٔ غزل"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            OutlinedButton(
                onClick = onClearHighlight,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clear_highlight_button"),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.highlight_clear_action),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun LuminousNiyatButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val infiniteTransition = rememberInfiniteTransition(label = "luminous_niyat_transition")

    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "niyat_sheen_sweep",
    )

    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "niyat_aura_pulse",
    )

    val rimPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "niyat_rim_phase",
    )

    val pillShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .width(268.dp)
            .height(92.dp)
            .pressBounceScale(interactionSource),
        contentAlignment = Alignment.Center,
    ) {
        // Outer Ambient Turquoise & Warm Coral-Gold Glow Halo (No Stars)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowCorner = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF00D4C8).copy(alpha = 0.34f * auraPulse),
                        Color(0xFF38BDF8).copy(alpha = 0.28f * auraPulse),
                        Color(0xFFFF7A59).copy(alpha = 0.34f * auraPulse),
                    ),
                ),
                topLeft = Offset(6.dp.toPx(), 8.dp.toPx()),
                size = Size(size.width - 12.dp.toPx(), size.height - 16.dp.toPx()),
                cornerRadius = CornerRadius(glowCorner, glowCorner),
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF5EEAD4).copy(alpha = 0.55f * auraPulse),
                        Color(0xFFFDE68A).copy(alpha = 0.45f * auraPulse),
                        Color(0xFFFF8A65).copy(alpha = 0.55f * auraPulse),
                    ),
                ),
                topLeft = Offset(11.dp.toPx(), 13.dp.toPx()),
                size = Size(size.width - 22.dp.toPx(), size.height - 26.dp.toPx()),
                cornerRadius = CornerRadius(36.dp.toPx(), 36.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Modern Glassmorphic Jewel Pill Button — Pure Clean Typography (No Star Icons Inside)
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = pillShape,
            color = Color.Transparent,
            shadowElevation = 12.dp,
            modifier = Modifier
                .width(238.dp)
                .height(64.dp)
                .testTag("draw_random_fal_button"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFF00B8A9),
                                0.48f to Color(0xFF0EA5E9),
                                1.00f to Color(0xFFFF6B4A),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Smooth Flowing Glass Light-Sheen & Luminous Double Border
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val radius = h / 2f

                    // Top crystal-glass highlight band
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.06f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = h * 0.58f,
                        ),
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = Size(w - 4.dp.toPx(), h * 0.56f),
                        cornerRadius = CornerRadius(radius, radius),
                    )

                    // Sweeping diagonal luminous glass sheen
                    val sheenCenterX = w * sheenProgress
                    val sheenSpan = w * 0.36f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.36f),
                                Color.Transparent,
                            ),
                            start = Offset(sheenCenterX - sheenSpan, 0f),
                            end = Offset(sheenCenterX + sheenSpan, h),
                        ),
                    )

                    // Animated luminous outer rim border
                    val rimShift = w * rimPhase
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF99F6E4),
                                Color.White,
                                Color(0xFFFDE68A),
                                Color(0xFFFFB4A2),
                                Color(0xFF99F6E4),
                            ),
                            start = Offset(rimShift - w, 0f),
                            end = Offset(rimShift + w, h),
                        ),
                        topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                        size = Size(w - 3.dp.toPx(), h - 3.dp.toPx()),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = 2.4.dp.toPx()),
                    )

                    // Delicate inner hairline frame
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(5.5.dp.toPx(), 5.5.dp.toPx()),
                        size = Size(w - 11.dp.toPx(), h - 11.dp.toPx()),
                        cornerRadius = CornerRadius(radius - 4.dp.toPx(), radius - 4.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                // Clean Minimalist Flanking Accents + Bold "نیت کنید" (Zero Stars)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.72f)),
                    )
                    Text(
                        text = stringResource(R.string.action_niyat_konid),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(
                                color = Color(0x55002B36),
                                offset = Offset(0f, 2f),
                                blurRadius = 6f,
                            ),
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.72f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenHafezIntentionView(
    isBackgroundMusicEnabled: Boolean,
    onToggleBackgroundMusic: () -> Unit,
    onDrawNewFal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val musicInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("intention_ready_card"),
    ) {
        // Full-Screen Hafezieh Night Photo (Edge-to-Edge)
        Image(
            painter = painterResource(id = R.drawable.img_hafez_header_1797261879575),
            contentDescription = stringResource(R.string.header_banner_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle Atmospheric Gradient Scrim Keeping Hafezieh Vivid & Text Legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x7A090A1F),
                            0.28f to Color(0x26090A1F),
                            0.55f to Color(0x3D0A0C22),
                            0.82f to Color(0xB3070918),
                            1.0f to Color(0xDB050714),
                        ),
                    ),
                ),
        )

        // Top-Right: Music Toggle Only (Font & Settings Appear After Drawing a Fal)
        Surface(
            onClick = onToggleBackgroundMusic,
            interactionSource = musicInteraction,
            shape = CircleShape,
            color = if (isBackgroundMusicEnabled) Color(0x730F3D3E) else Color(0x66090E1E),
            border = BorderStroke(
                1.dp,
                if (isBackgroundMusicEnabled) Color(0xAA2DD4BF) else Color(0x55FFFFFF),
            ),
            modifier = Modifier
                .align(AbsoluteAlignment.TopRight)
                .statusBarsPadding()
                .padding(16.dp)
                .size(48.dp)
                .pressBounceScale(musicInteraction)
                .testTag("bg_music_toggle_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isBackgroundMusicEnabled) {
                        Icons.Rounded.MusicNote
                    } else {
                        Icons.Rounded.MusicOff
                    },
                    contentDescription = stringResource(
                        if (isBackgroundMusicEnabled) {
                            R.string.bg_music_mute_desc
                        } else {
                            R.string.bg_music_unmute_desc
                        },
                    ),
                    tint = if (isBackgroundMusicEnabled) Color(0xFF99F6E4) else Color(0xD9FFFFFF),
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        // Centered "فال حافظ" Title in the Middle of the Full-Screen Frame
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("hero_app_title"),
            )
        }

        // Bottom Area Inside the Full-Screen Frame: "یک فاتحه بخوانید" + Luminous Jewel Pill "نیت کنید"
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x7806202B),
                border = BorderStroke(1.dp, Color(0x995EEAD4)),
            ) {
                Text(
                    text = stringResource(R.string.fatiha_prompt),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFE6FFFA),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("fatiha_prompt_text"),
                )
            }

            LuminousNiyatButton(onClick = onDrawNewFal)
        }
    }
}

@Composable
private fun HafezHeroBanner(
    onCycleFontSize: () -> Unit,
) {
    val ext = FalTheme.extendedColors
    val fontInteraction = remember { MutableInteractionSource() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hafez_header_1797261879575),
                contentDescription = stringResource(R.string.header_banner_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ext.heroOverlayTop,
                                ext.heroOverlayMid,
                                ext.heroOverlayBottom,
                            ),
                        ),
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x2EFBBF24),
                                Color.Transparent,
                                Color(0x282DD4BF),
                            ),
                        ),
                    ),
            )

            // Top-Left Font Size Control (Music Control Floats Pinned at Top-Right Above Scroll)
            Surface(
                onClick = onCycleFontSize,
                interactionSource = fontInteraction,
                shape = CircleShape,
                color = Color(0x52090E1E),
                border = BorderStroke(1.dp, Color(0x4DFFFFFF)),
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .padding(14.dp)
                    .size(48.dp)
                    .pressBounceScale(fontInteraction)
                    .testTag("font_size_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.FormatSize,
                        contentDescription = stringResource(R.string.font_size_toggle_desc),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Centered "فال حافظ" Title in the Middle of the Banner
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 20.dp, start = 16.dp, end = 16.dp)
                    .testTag("hero_app_title"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun GhazalPoemSection(
    ghazal: Ghazal,
    allGhazals: List<Ghazal>,
    fontScale: Float,
    highlightQuery: String = "",
    isFavorite: Boolean = false,
    expandedBeytIndices: Set<Int> = emptySet(),
    areAllBeytsExpanded: Boolean = false,
    onSelectGhazal: (Ghazal) -> Unit = {},
    onOpenBrowse: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onCopyPoemOnly: () -> Unit = {},
    onCopyBeyt: (Int) -> Unit = {},
    onShareBeyt: (Int) -> Unit = {},
    onToggleBeytMeaning: (Int) -> Unit = {},
    onToggleAllBeytMeanings: () -> Unit = {},
) {
    val meaningFontSize = (14.5f * fontScale).sp
    val meaningLineHeight = (26.5f * fontScale).sp
    val textMeasurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    val ext = FalTheme.extendedColors
    var selectedBeytForActions by remember(ghazal.id) { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("ghazal_poem_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Unified Compact Header Row: [Ghazal Number Badge + Search] on Start/Right and [Copy Poem + Heart Favorite] on End/Left
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GhazalNumberBadge(
                    currentGhazal = ghazal,
                    highlightQuery = highlightQuery,
                )

                val browseInteraction = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = onOpenBrowse,
                    interactionSource = browseInteraction,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                        .pressBounceScale(browseInteraction)
                        .testTag("browse_ghazals_button"),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "جستجو",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val copyPoemInteraction = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = onCopyPoemOnly,
                    interactionSource = copyPoemInteraction,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                        .pressBounceScale(copyPoemInteraction)
                        .testTag("copy_poem_only_button"),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy_poem_only),
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_copy_poem_only),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                // Heart Favorite Button positioned right beside "کپی شعر"
                val favInteraction = remember { MutableInteractionSource() }
                val favBg by animateColorAsState(
                    targetValue = if (isFavorite) ext.favoriteAccent else ext.favoriteContainer,
                    animationSpec = tween(220),
                    label = "fav_poem_row_bg",
                )
                val favTint by animateColorAsState(
                    targetValue = if (isFavorite) Color.White else ext.favoriteAccent,
                    animationSpec = tween(220),
                    label = "fav_poem_row_tint",
                )
                val favIconScale by animateFloatAsState(
                    targetValue = if (isFavorite) 1.14f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "fav_poem_row_scale",
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressBounceScale(favInteraction)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = favInteraction,
                            indication = ripple(),
                            onClick = onToggleFavorite,
                        )
                        .testTag("favorite_toggle_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(50),
                        color = favBg,
                        border = BorderStroke(
                            width = if (isFavorite) 1.2.dp else 1.dp,
                            color = ext.favoriteAccent.copy(alpha = if (isFavorite) 0.85f else 0.42f),
                        ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFavorite) {
                                    Icons.Rounded.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add,
                                ),
                                tint = favTint,
                                modifier = Modifier
                                    .size(19.dp)
                                    .scale(favIconScale),
                            )
                        }
                    }
                }
            }
        }

        PersianOrnamentalDivider()

        // Open, Frameless Verses — Strictly Single-Line per Hemistich with Long-Press Share & Copy Per Beyt
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidthPx = with(LocalDensity.current) { (maxWidth - 12.dp).coerceAtLeast(1.dp).toPx() }
                .toInt()
                .coerceAtLeast(1)
            val uniformFit = remember(ghazal.id, availableWidthPx) {
                SingleLineHemistich.computeUniformGhazalFit(
                    ghazal = ghazal,
                    maxFontSp = 26f,
                    minFontSp = 10.5f,
                    availableWidthPx = availableWidthPx,
                    textMeasurer = textMeasurer,
                    fontWeight = FontWeight.Bold,
                )
            }
            val normalizedScaleLevel = ((fontScale - 1.0f) / 0.38f).coerceIn(0f, 1f)
            val verseScaleRatio = 0.78f + (0.22f * normalizedScaleLevel)
            val scaledVerseFontSp = (uniformFit.fontSizeSp * verseScaleRatio).coerceAtLeast(10.5f)
            val preferredSpaceRatio = if (fontScale >= 1.15f) {
                minOf(uniformFit.spaceRatio, 0.58f)
            } else {
                uniformFit.spaceRatio
            }
            val isDark = FalTheme.extendedColors.isDark

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ghazal.beyts.forEachIndexed { idx, beyt ->
                    val isExpanded = idx in expandedBeytIndices
                    val isSelectedForActions = selectedBeytForActions == idx
                    val resolvedMeaning = remember(ghazal.id, idx) {
                        ghazal.resolveBeytMeaning(idx)
                    }
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "beyt_chevron_$idx",
                    )

                    val firstHighlighted = rememberHighlightedPersianText(beyt.first, highlightQuery)
                    val secondHighlighted = rememberHighlightedPersianText(beyt.second, highlightQuery)

                    val fitOne = remember(beyt.first, scaledVerseFontSp, preferredSpaceRatio, availableWidthPx) {
                        SingleLineHemistich.fitSingleLine(
                            text = beyt.first,
                            startFontSp = scaledVerseFontSp,
                            minFontSp = 9.5f,
                            preferredSpaceRatio = preferredSpaceRatio,
                            fontWeight = FontWeight.Bold,
                            availableWidthPx = availableWidthPx,
                            textMeasurer = textMeasurer,
                        )
                    }
                    val fitTwo = remember(beyt.second, scaledVerseFontSp, preferredSpaceRatio, availableWidthPx) {
                        SingleLineHemistich.fitSingleLine(
                            text = beyt.second,
                            startFontSp = scaledVerseFontSp,
                            minFontSp = 9.5f,
                            preferredSpaceRatio = preferredSpaceRatio,
                            fontWeight = FontWeight.Bold,
                            availableWidthPx = availableWidthPx,
                            textMeasurer = textMeasurer,
                        )
                    }
                    val beytFontSp = minOf(fitOne.fontSizeSp, fitTwo.fontSizeSp)
                    val beytSpaceRatio = minOf(fitOne.spaceRatio, fitTwo.spaceRatio)
                    val beytLineHeight = (beytFontSp * 1.68f).sp

                    val compactFirst = remember(firstHighlighted, beytFontSp, beytSpaceRatio) {
                        SingleLineHemistich.applyCompactWordSpacing(
                            annotated = firstHighlighted,
                            fontSizeSp = beytFontSp,
                            spaceRatio = beytSpaceRatio,
                        )
                    }
                    val compactSecond = remember(secondHighlighted, beytFontSp, beytSpaceRatio) {
                        SingleLineHemistich.applyCompactWordSpacing(
                            annotated = secondHighlighted,
                            fontSizeSp = beytFontSp,
                            spaceRatio = beytSpaceRatio,
                        )
                    }

                    val beytHighlightBg by animateColorAsState(
                        targetValue = if (isSelectedForActions) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.42f else 0.50f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(180),
                        label = "beyt_select_bg_$idx",
                    )
                    val beytHighlightBorder by animateColorAsState(
                        targetValue = if (isSelectedForActions) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(180),
                        label = "beyt_select_border_$idx",
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Floating Share & Copy Bar Appearing Directly Above This Couplet on Long-Press
                        AnimatedVisibility(
                            visible = isSelectedForActions,
                            enter = fadeIn(animationSpec = tween(160)) +
                                expandVertically(
                                    expandFrom = Alignment.Bottom,
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = 460f,
                                    ),
                                ),
                            exit = fadeOut(animationSpec = tween(130)) +
                                shrinkVertically(
                                    shrinkTowards = Alignment.Bottom,
                                    animationSpec = tween(150),
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(
                                        width = 1.2.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.48f),
                                    ),
                                    modifier = Modifier.testTag("beyt_action_bar_$idx"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val shareBeytInteraction = remember { MutableInteractionSource() }
                                        FilledTonalButton(
                                            onClick = {
                                                selectedBeytForActions = null
                                                onShareBeyt(idx)
                                            },
                                            interactionSource = shareBeytInteraction,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                                .pressBounceScale(shareBeytInteraction)
                                                .testTag("beyt_share_button_$idx"),
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = stringResource(R.string.action_share),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                maxLines = 1,
                                            )
                                        }

                                        val copyBeytInteraction = remember { MutableInteractionSource() }
                                        FilledTonalButton(
                                            onClick = {
                                                selectedBeytForActions = null
                                                onCopyBeyt(idx)
                                            },
                                            interactionSource = copyBeytInteraction,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                                .pressBounceScale(copyBeytInteraction)
                                                .testTag("beyt_copy_button_$idx"),
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = stringResource(R.string.action_copy),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                maxLines = 1,
                                            )
                                        }

                                        IconButton(
                                            onClick = { selectedBeytForActions = null },
                                            modifier = Modifier.testTag("beyt_action_close_button_$idx"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.beyt_action_close_desc),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Individual Long-Pressable Couplet Container
                        val beytLongClickLabel = stringResource(R.string.beyt_long_press_label)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(beytHighlightBg)
                                .border(
                                    width = 1.dp,
                                    color = beytHighlightBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (isSelectedForActions) {
                                            selectedBeytForActions = null
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedBeytForActions = idx
                                    },
                                    onLongClickLabel = beytLongClickLabel,
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("beyt_item_$idx"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = compactFirst,
                                fontFamily = AmiriPoemFontFamily,
                                fontSize = beytFontSp.sp,
                                lineHeight = beytLineHeight,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Start,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Text(
                                text = compactSecond,
                                fontFamily = AmiriPoemFontFamily,
                                fontSize = beytFontSp.sp,
                                lineHeight = beytLineHeight,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    Color(0xFF062C3B)
                                },
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // Per-Beyt Expandable Meaning Trigger Row
                        val toggleInteraction = remember { MutableInteractionSource() }
                        val triggerBg by animateColorAsState(
                            targetValue = if (isExpanded) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(200),
                            label = "beyt_trigger_bg_$idx",
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(triggerBg)
                                .clickable(
                                    interactionSource = toggleInteraction,
                                    indication = null,
                                    onClick = { onToggleBeytMeaning(idx) },
                                )
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("beyt_meaning_toggle_$idx"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = if (isExpanded) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (isExpanded) {
                                            R.string.beyt_meaning_hide_label
                                        } else {
                                            R.string.beyt_meaning_show_label
                                        },
                                        PersianNumbers.toPersian(idx + 1),
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (isExpanded) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.beyt_meaning_toggle_desc),
                                tint = if (isExpanded) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation),
                            )
                        }

                        // Expandable Meaning Content Inside a Joyful, Vibrant Colored Card
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn(animationSpec = tween(200)) +
                                expandVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = 380f,
                                    ),
                                ),
                            exit = fadeOut(animationSpec = tween(150)) +
                                shrinkVertically(animationSpec = tween(190)),
                        ) {
                            val meaningGradient = if (isDark) {
                                listOf(
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.88f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f),
                                )
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, bottom = 4.dp)
                                    .testTag("beyt_meaning_panel_$idx"),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = 1.3.dp,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                                ),
                                shadowElevation = 2.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .background(Brush.linearGradient(meaningGradient)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .fillMaxHeight()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        MaterialTheme.colorScheme.tertiary,
                                                        MaterialTheme.colorScheme.secondary,
                                                    ),
                                                ),
                                            ),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.beyt_meaning_show_label,
                                                    PersianNumbers.toPersian(idx + 1),
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                        Text(
                                            text = rememberHighlightedPersianText(
                                                text = resolvedMeaning.text,
                                                query = highlightQuery,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = VazirmatnFontFamily,
                                                fontSize = meaningFontSize,
                                                lineHeight = meaningLineHeight,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                            }
                        }

                        // Horizontal Divider Line Under Every Beyt & Meaning Before the Next Beyt
                        Spacer(modifier = Modifier.height(2.dp))
                        HorizontalDivider(
                            thickness = 0.9.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }

        PersianOrnamentalDivider()

        Row(
            modifier = Modifier.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
            Text(
                text = "خواجه شمس‌الدین محمد حافظ شیرازی",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
        }
    }
}

@Composable
private fun GhazalNumberBadge(
    currentGhazal: Ghazal,
    highlightQuery: String,
) {
    val ext = FalTheme.extendedColors
    val badgeGradient = if (ext.isDark) {
        listOf(ext.ctaGradientStart, ext.ctaGradientEnd)
    } else {
        listOf(Color(0xFFFF6B35), Color(0xFFFF9F1C))
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier.testTag("ghazal_number_badge"),
    ) {
        Box(
            modifier = Modifier
                .background(Brush.horizontalGradient(colors = badgeGradient))
                .padding(horizontal = 11.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = rememberHighlightedPersianText(
                    text = stringResource(
                        R.string.section_ghazal_title,
                        PersianNumbers.toPersian(currentGhazal.number),
                    ),
                    query = highlightQuery,
                ),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}
