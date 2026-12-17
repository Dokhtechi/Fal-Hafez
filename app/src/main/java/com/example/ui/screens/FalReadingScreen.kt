package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.audio.GhazalAudioUiState
import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.ui.components.GhazalAudioPlayerCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.LazyScrollToTopButton
import com.example.ui.components.PersianOrnamentalDivider
import com.example.ui.components.StructuredInterpretationCard
import com.example.ui.components.pressBounceScale
import com.example.ui.theme.AmiriPoemFontFamily
import com.example.ui.theme.FalTheme
import com.example.ui.theme.VazirmatnFontFamily
import com.example.util.PersianHighlight
import com.example.util.PersianNumbers
import com.example.util.rememberHighlightedPersianText
import com.example.viewmodel.FalHafezUiState

@Composable
fun FalReadingScreen(
    state: FalHafezUiState,
    audioState: GhazalAudioUiState = GhazalAudioUiState(),
    onDrawNewFal: () -> Unit,
    onSelectGhazal: (Ghazal) -> Unit = {},
    onOpenBrowse: () -> Unit,
    onShareAll: () -> Unit,
    onCopyAll: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleBeytMeaning: (Int) -> Unit,
    onToggleAllBeytMeanings: () -> Unit,
    onClearHighlight: () -> Unit,
    onSelectIntention: (IntentionTopic) -> Unit,
    onCycleFontSize: () -> Unit,
    onOpenSettings: () -> Unit,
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
) {
    val listState = rememberLazyListState()
    val ext = FalTheme.extendedColors

    LaunchedEffect(state.falDrawCounter) {
        if (state.falDrawCounter > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val scrollThresholdOffsetPx = with(LocalDensity.current) { 72.dp.roundToPx() }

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
            // 1. Clean Hero Banner
            item(key = "hero_header") {
                HafezHeroBanner(
                    onCycleFontSize = onCycleFontSize,
                    onOpenSettings = onOpenSettings,
                )
            }

            // 2. Primary Gradient CTA + Secondary Toolbar
            item(key = "primary_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientPrimaryButton(
                        text = stringResource(R.string.action_new_fal),
                        icon = Icons.Rounded.Casino,
                        onClick = onDrawNewFal,
                        minHeight = 56.dp,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draw_random_fal_button"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val browseInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onOpenBrowse,
                            interactionSource = browseInteraction,
                            modifier = Modifier
                                .weight(1.1f)
                                .heightIn(min = 48.dp)
                                .pressBounceScale(browseInteraction)
                                .testTag("browse_ghazals_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "جستجو",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val shareInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onShareAll,
                            interactionSource = shareInteraction,
                            modifier = Modifier
                                .weight(1.15f)
                                .heightIn(min = 48.dp)
                                .pressBounceScale(shareInteraction)
                                .testTag("share_fal_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.action_share),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val copyInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = onCopyAll,
                            interactionSource = copyInteraction,
                            modifier = Modifier
                                .weight(0.95f)
                                .heightIn(min = 48.dp)
                                .pressBounceScale(copyInteraction)
                                .testTag("copy_fal_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "کپی",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val isFav = state.isCurrentFavorite
                        val favInteraction = remember { MutableInteractionSource() }
                        val favBg by animateColorAsState(
                            targetValue = if (isFav) {
                                ext.favoriteContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            animationSpec = tween(220),
                            label = "fav_toolbar_bg",
                        )
                        val favTint by animateColorAsState(
                            targetValue = if (isFav) {
                                ext.favoriteAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(220),
                            label = "fav_toolbar_tint",
                        )
                        val favIconScale by animateFloatAsState(
                            targetValue = if (isFav) 1.14f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "fav_toolbar_scale",
                        )
                        Surface(
                            onClick = onToggleFavorite,
                            interactionSource = favInteraction,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressBounceScale(favInteraction)
                                .testTag("favorite_toggle_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = favBg,
                            border = BorderStroke(
                                width = if (isFav) 1.2.dp else 1.dp,
                                color = if (isFav) {
                                    ext.favoriteAccent.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isFav) {
                                        Icons.Rounded.Favorite
                                    } else {
                                        Icons.Outlined.FavoriteBorder
                                    },
                                    contentDescription = stringResource(
                                        if (isFav) R.string.action_favorite_remove else R.string.action_favorite_add,
                                    ),
                                    tint = favTint,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .scale(favIconScale),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Compact Audio Player + Open Poem Section + Open Interpretation Section
            val ghazal = state.currentGhazal
            if (ghazal != null) {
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
                            expandedBeytIndices = state.expandedBeytIndices,
                            areAllBeytsExpanded = state.areAllBeytsExpanded,
                            onSelectGhazal = onSelectGhazal,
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
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GradientPrimaryButton(
                            text = "فال جدید",
                            icon = Icons.Rounded.Casino,
                            onClick = onDrawNewFal,
                            minHeight = 52.dp,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("draw_random_fal_bottom_button"),
                        )

                        val shareBottomInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onShareAll,
                            interactionSource = shareBottomInteraction,
                            modifier = Modifier
                                .weight(1.05f)
                                .heightIn(min = 52.dp)
                                .pressBounceScale(shareBottomInteraction)
                                .testTag("share_fal_bottom_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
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
                                .heightIn(min = 52.dp)
                                .pressBounceScale(copyBottomInteraction)
                                .testTag("copy_fal_bottom_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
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
            }

            LazyScrollToTopButton(
                listState = listState,
                minItemIndex = 2,
                fallbackAtPrevIndexOffsetPx = scrollThresholdOffsetPx,
                enabled = state.currentGhazal != null,
                testTag = "fal_scroll_to_top_fab",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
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
private fun HafezHeroBanner(
    onCycleFontSize: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val ext = FalTheme.extendedColors
    val fontInteraction = remember { MutableInteractionSource() }
    val settingsInteraction = remember { MutableInteractionSource() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onCycleFontSize,
                            interactionSource = fontInteraction,
                            shape = CircleShape,
                            color = Color(0x52090E1E),
                            border = BorderStroke(1.dp, Color(0x4DFFFFFF)),
                            modifier = Modifier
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

                        Surface(
                            onClick = onOpenSettings,
                            interactionSource = settingsInteraction,
                            shape = CircleShape,
                            color = Color(0x52090E1E),
                            border = BorderStroke(1.dp, Color(0x66FBBF24)),
                            modifier = Modifier
                                .size(48.dp)
                                .pressBounceScale(settingsInteraction)
                                .testTag("settings_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.action_settings),
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.niyat_banner_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE6EDFF),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun GhazalPoemSection(
    ghazal: Ghazal,
    allGhazals: List<Ghazal>,
    fontScale: Float,
    highlightQuery: String = "",
    expandedBeytIndices: Set<Int> = emptySet(),
    areAllBeytsExpanded: Boolean = false,
    onSelectGhazal: (Ghazal) -> Unit = {},
    onToggleBeytMeaning: (Int) -> Unit = {},
    onToggleAllBeytMeanings: () -> Unit = {},
) {
    val meaningFontSize = (14.5f * fontScale).sp
    val meaningLineHeight = (26.5f * fontScale).sp
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("ghazal_poem_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Row: Dropdown Ghazal Number Selector + Expand/Collapse All Meanings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GhazalNumberDropdownSelector(
                currentGhazal = ghazal,
                allGhazals = allGhazals,
                highlightQuery = highlightQuery,
                onSelectGhazal = onSelectGhazal,
            )

            Spacer(modifier = Modifier.width(8.dp))

            val toggleAllInteraction = remember { MutableInteractionSource() }
            val toggleAllBg by animateColorAsState(
                targetValue = if (areAllBeytsExpanded) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                },
                animationSpec = tween(200),
                label = "toggle_all_bg",
            )
            val toggleAllFg by animateColorAsState(
                targetValue = if (areAllBeytsExpanded) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                animationSpec = tween(200),
                label = "toggle_all_fg",
            )

            FilledTonalButton(
                onClick = onToggleAllBeytMeanings,
                interactionSource = toggleAllInteraction,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 42.dp)
                    .pressBounceScale(toggleAllInteraction)
                    .testTag("toggle_all_beyt_meanings_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = toggleAllBg,
                    contentColor = toggleAllFg,
                ),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = if (areAllBeytsExpanded) {
                        Icons.Rounded.UnfoldLess
                    } else {
                        Icons.Rounded.UnfoldMore
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(
                        if (areAllBeytsExpanded) {
                            R.string.action_collapse_all_meanings
                        } else {
                            R.string.action_expand_all_meanings
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        PersianOrnamentalDivider()

        // Open, Frameless Verses — Strictly Single-Line per Hemistich, Responsive to Font Scale
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidthPx = with(LocalDensity.current) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
            val maxSingleLineFitSp = remember(ghazal.id, availableWidthPx) {
                computeUniformSingleLineFontSp(
                    ghazal = ghazal,
                    maxFontSp = 24f,
                    minFontSp = 10.5f,
                    availableWidthPx = availableWidthPx,
                    textMeasurer = textMeasurer,
                )
            }
            val normalizedScaleLevel = ((fontScale - 1.0f) / 0.38f).coerceIn(0f, 1f)
            val verseScaleRatio = 0.74f + (0.26f * normalizedScaleLevel)
            val scaledVerseFontSp = (maxSingleLineFitSp * verseScaleRatio).coerceAtLeast(10.5f)
            val isDark = FalTheme.extendedColors.isDark

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ghazal.beyts.forEachIndexed { idx, beyt ->
                    val isExpanded = idx in expandedBeytIndices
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

                    val lineOneSp = remember(beyt.first, scaledVerseFontSp, availableWidthPx) {
                        fitSingleLineFontSp(
                            text = beyt.first,
                            startFontSp = scaledVerseFontSp,
                            minFontSp = 9.5f,
                            fontWeight = FontWeight.Bold,
                            availableWidthPx = availableWidthPx,
                            textMeasurer = textMeasurer,
                        )
                    }
                    val lineTwoSp = remember(beyt.second, scaledVerseFontSp, availableWidthPx) {
                        fitSingleLineFontSp(
                            text = beyt.second,
                            startFontSp = scaledVerseFontSp,
                            minFontSp = 9.5f,
                            fontWeight = FontWeight.Normal,
                            availableWidthPx = availableWidthPx,
                            textMeasurer = textMeasurer,
                        )
                    }
                    val beytFontSp = minOf(lineOneSp, lineTwoSp)
                    val beytLineHeight = (beytFontSp * 1.72f).sp

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = firstHighlighted,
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
                            text = secondHighlighted,
                            fontFamily = AmiriPoemFontFamily,
                            fontSize = beytFontSp.sp,
                            lineHeight = beytLineHeight,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.fillMaxWidth(),
                        )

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
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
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
private fun GhazalNumberDropdownSelector(
    currentGhazal: Ghazal,
    allGhazals: List<Ghazal>,
    highlightQuery: String,
    onSelectGhazal: (Ghazal) -> Unit,
) {
    val ext = FalTheme.extendedColors
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "ghazal_picker_arrow",
    )

    Surface(
        onClick = { expanded = true },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .pressBounceScale(interactionSource)
            .testTag("ghazal_number_selector"),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ext.ctaGradientStart, ext.ctaGradientEnd),
                    ),
                )
                .padding(start = 15.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = rememberHighlightedPersianText(
                    text = stringResource(
                        R.string.section_ghazal_title,
                        PersianNumbers.toPersian(currentGhazal.number),
                    ),
                    query = highlightQuery,
                ),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ext.onCtaGradient,
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "انتخاب شماره غزل",
                tint = ext.onCtaGradient,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation),
            )
        }
    }

    if (expanded) {
        GhazalNumberPickerDialog(
            currentGhazalNumber = currentGhazal.number,
            allGhazals = allGhazals,
            onSelectGhazal = { picked ->
                expanded = false
                onSelectGhazal(picked)
            },
            onDismiss = { expanded = false },
        )
    }
}

@Composable
private fun GhazalNumberPickerDialog(
    currentGhazalNumber: Int,
    allGhazals: List<Ghazal>,
    onSelectGhazal: (Ghazal) -> Unit,
    onDismiss: () -> Unit,
) {
    var filterQuery by remember { mutableStateOf("") }
    val pickerListState = rememberLazyListState()

    val normalizedQuery = remember(filterQuery) {
        PersianNumbers.normalizePersianForSearch(filterQuery)
    }
    val isNumericQuery = remember(normalizedQuery) {
        normalizedQuery.isNotEmpty() && normalizedQuery.all { it.isDigit() }
    }

    val filteredGhazals = remember(allGhazals, normalizedQuery, isNumericQuery) {
        when {
            normalizedQuery.isEmpty() -> allGhazals
            isNumericQuery -> {
                val exactNumber = normalizedQuery.toIntOrNull()
                if (exactNumber != null) {
                    allGhazals.filter { it.number == exactNumber }
                } else {
                    emptyList()
                }
            }
            else -> allGhazals.filter { g ->
                PersianNumbers.normalizePersianForSearch(g.title).contains(normalizedQuery)
            }
        }
    }

    val submitSearch: () -> Unit = {
        if (normalizedQuery.isNotEmpty()) {
            val target = if (isNumericQuery) {
                val exactNumber = normalizedQuery.toIntOrNull()
                allGhazals.firstOrNull { it.number == exactNumber }
            } else {
                filteredGhazals.firstOrNull()
            }
            if (target != null) {
                onSelectGhazal(target)
            }
        }
    }

    LaunchedEffect(normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            val currentIdx = allGhazals.indexOfFirst { it.number == currentGhazalNumber }
            if (currentIdx in allGhazals.indices) {
                pickerListState.scrollToItem(currentIdx)
            }
        } else {
            pickerListState.scrollToItem(0)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .heightIn(min = 240.dp, max = 500.dp)
                .testTag("ghazal_number_dropdown_menu"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "انتخاب شماره غزل",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "بستن",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val canSubmitSearch = normalizedQuery.isNotEmpty() && filteredGhazals.isNotEmpty()

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ghazal_picker_search_input"),
                    placeholder = {
                        Text(
                            text = "شماره غزل (۱ تا ۴۹۵) یا مطلع…",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { submitSearch() },
                        onDone = { submitSearch() },
                    ),
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    leadingIcon = {
                        IconButton(
                            onClick = submitSearch,
                            enabled = canSubmitSearch,
                            modifier = Modifier.testTag("ghazal_picker_search_action"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "جستجو و رفتن به غزل",
                                tint = if (canSubmitSearch) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "پاک کردن",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                )

                if (filteredGhazals.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isNumericQuery) {
                                "غزلی با شماره ${PersianNumbers.toPersian(normalizedQuery)} یافت نشد (۱ تا ۴۹۵)"
                            } else {
                                "غزلی با این عبارت یافت نشد"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        state = pickerListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(filteredGhazals, key = { it.id }) { item ->
                            val isSelected = item.number == currentGhazalNumber
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        },
                                    )
                                    .clickable { onSelectGhazal(item) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("ghazal_picker_item_${item.number}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                ) {
                                    Text(
                                        text = PersianNumbers.toPersian(item.number),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = AmiriPoemFontFamily,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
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

/**
 * Computes a harmonious font size for the entire ghazal so that all hemistichs fit cleanly on a
 * single line without wrapping, preserving classic Persian poetic rhythm.
 */
private fun computeUniformSingleLineFontSp(
    ghazal: Ghazal,
    maxFontSp: Float,
    minFontSp: Float,
    availableWidthPx: Int,
    textMeasurer: TextMeasurer,
): Float {
    var bestSp = maxFontSp
    for (beyt in ghazal.beyts) {
        bestSp = fitSingleLineFontSp(
            text = beyt.first,
            startFontSp = bestSp,
            minFontSp = minFontSp,
            fontWeight = FontWeight.Bold,
            availableWidthPx = availableWidthPx,
            textMeasurer = textMeasurer,
        )
        bestSp = fitSingleLineFontSp(
            text = beyt.second,
            startFontSp = bestSp,
            minFontSp = minFontSp,
            fontWeight = FontWeight.Normal,
            availableWidthPx = availableWidthPx,
            textMeasurer = textMeasurer,
        )
        if (bestSp <= minFontSp) break
    }
    return bestSp
}

/**
 * Measures [text] with [textMeasurer] and returns the largest font size (in sp, <= [startFontSp])
 * that fits strictly within [availableWidthPx] on a single line.
 */
private fun fitSingleLineFontSp(
    text: String,
    startFontSp: Float,
    minFontSp: Float,
    fontWeight: FontWeight,
    availableWidthPx: Int,
    textMeasurer: TextMeasurer,
): Float {
    if (text.isBlank()) return startFontSp
    val safeWidthPx = (availableWidthPx - 4).coerceAtLeast(1)
    var candidate = startFontSp
    while (candidate > minFontSp) {
        val layout = textMeasurer.measure(
            text = AnnotatedString(text),
            style = TextStyle(
                fontFamily = AmiriPoemFontFamily,
                fontSize = candidate.sp,
                fontWeight = fontWeight,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
        if (layout.size.width <= safeWidthPx && !layout.hasVisualOverflow) {
            return candidate
        }
        candidate = (candidate - 0.5f).coerceAtLeast(minFontSp)
    }
    return minFontSp
}
