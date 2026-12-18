package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Ghazal
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.pressBounceScale
import com.example.ui.theme.AmiriPoemFontFamily
import com.example.ui.theme.FalTheme
import com.example.util.PersianNumbers
import com.example.util.rememberHighlightedPersianText

@Composable
fun BrowseGhazalsScreen(
    ghazals: List<Ghazal>,
    totalDatabaseCount: Int,
    favoriteIds: Set<Int>,
    searchQuery: String,
    availableMoods: List<String>,
    selectedMood: String?,
    onSearchQueryChange: (String) -> Unit,
    onSelectMood: (String?) -> Unit,
    onSelectGhazal: (Ghazal) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBackToFal: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    BackHandler(onBack = onBackToFal)

    val isFiltered = searchQuery.isNotBlank() || selectedMood != null
    val ext = FalTheme.extendedColors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.action_browse_ghazals),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("browse_count_badge"),
                        ) {
                            Text(
                                text = if (isFiltered) {
                                    "${PersianNumbers.toPersian(ghazals.size)} از ${PersianNumbers.toPersian(totalDatabaseCount)} غزل"
                                } else {
                                    "${PersianNumbers.toPersian(totalDatabaseCount)} غزل در دسترس"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        val settingsInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onOpenSettings,
                            interactionSource = settingsInteraction,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(48.dp)
                                .pressBounceScale(settingsInteraction)
                                .testTag("browse_settings_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.action_settings),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }

                // Modern Filled-Style Rounded Search Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ghazal_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "پاک کردن جستجو",
                                )
                            }
                        }
                    },
                )

                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "all_moods") {
                        FilterChip(
                            selected = selectedMood == null,
                            onClick = { onSelectMood(null) },
                            shape = RoundedCornerShape(50),
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedMood == null,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = Color.Transparent,
                            ),
                            label = {
                                Text(
                                    text = "همهٔ موضوعات",
                                    fontWeight = if (selectedMood == null) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                        )
                    }
                    items(availableMoods, key = { it }) { mood ->
                        val isSelected = selectedMood == mood
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectMood(mood) },
                            shape = RoundedCornerShape(50),
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = Color.Transparent,
                            ),
                            label = {
                                Text(
                                    text = mood,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                        )
                    }
                }
            }

            if (ghazals.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.SearchOff,
                    title = stringResource(R.string.search_empty_title),
                    body = stringResource(R.string.search_empty_body),
                    actionLabel = "نمایش همهٔ غزلیات",
                    onAction = {
                        onSearchQueryChange("")
                        onSelectMood(null)
                    },
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("browse_ghazals_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(ghazals, key = { it.id }) { ghazal ->
                            GhazalListCard(
                                ghazal = ghazal,
                                isFavorite = favoriteIds.contains(ghazal.id),
                                highlightQuery = searchQuery,
                                onClick = { onSelectGhazal(ghazal) },
                                onToggleFavorite = { onToggleFavorite(ghazal.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    favoriteGhazals: List<Ghazal>,
    onSelectGhazal: (Ghazal) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBackToFal: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    BackHandler(onBack = onBackToFal)
    val ext = FalTheme.extendedColors
    var pendingDeleteGhazal by remember { mutableStateOf<Ghazal?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = ext.favoriteContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = ext.favoriteAccent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.nav_favorites),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.favoriteContainer,
                        border = BorderStroke(0.9.dp, ext.favoriteAccent.copy(alpha = 0.25f)),
                    ) {
                        Text(
                            text = "${PersianNumbers.toPersian(favoriteGhazals.size)} نشان‌شده",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ext.onFavoriteContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }

                    val settingsInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onOpenSettings,
                        interactionSource = settingsInteraction,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .pressBounceScale(settingsInteraction)
                            .testTag("favorites_settings_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

            if (favoriteGhazals.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = stringResource(R.string.favorites_empty_title),
                    body = stringResource(R.string.favorites_empty_body),
                    actionLabel = "بازگشت به صفحهٔ فال",
                    onAction = onBackToFal,
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("favorites_ghazals_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(favoriteGhazals, key = { it.id }) { ghazal ->
                            GhazalListCard(
                                ghazal = ghazal,
                                isFavorite = true,
                                onClick = { onSelectGhazal(ghazal) },
                                onToggleFavorite = { pendingDeleteGhazal = ghazal },
                                isTwoStepDeleteMode = true,
                            )
                        }
                    }
                }
            }
        }
    }

    // Step 2: Confirmation dialog before removing a poem from Favorites
    val ghazalToDelete = pendingDeleteGhazal
    if (ghazalToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteGhazal = null },
            modifier = Modifier.testTag("confirm_delete_favorite_dialog"),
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
                    text = stringResource(R.string.favorite_delete_confirm_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.favorite_delete_confirm_body,
                        PersianNumbers.toPersian(ghazalToDelete.number),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = ghazalToDelete.id
                        pendingDeleteGhazal = null
                        onToggleFavorite(id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_delete_favorite_yes"),
                ) {
                    Text(
                        text = stringResource(R.string.favorite_delete_confirm_yes),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteGhazal = null },
                    modifier = Modifier.testTag("confirm_delete_favorite_no"),
                ) {
                    Text(
                        text = stringResource(R.string.favorite_delete_confirm_no),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}

@Composable
private fun GhazalListCard(
    ghazal: Ghazal,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    highlightQuery: String = "",
    isTwoStepDeleteMode: Boolean = false,
) {
    val ext = FalTheme.extendedColors
    val cardInteraction = remember { MutableInteractionSource() }
    val favInteraction = remember { MutableInteractionSource() }

    val favTint by animateColorAsState(
        targetValue = if (isFavorite) ext.favoriteAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "list_fav_tint_${ghazal.number}",
    )
    val favBg by animateColorAsState(
        targetValue = if (isFavorite) ext.favoriteContainer else Color.Transparent,
        animationSpec = tween(200),
        label = "list_fav_bg_${ghazal.number}",
    )
    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "list_fav_scale_${ghazal.number}",
    )

    Card(
        onClick = onClick,
        interactionSource = cardInteraction,
        modifier = Modifier
            .fillMaxWidth()
            .pressBounceScale(cardInteraction, pressedScale = 0.985f)
            .testTag("ghazal_list_item_${ghazal.number}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Squircle Gradient Ghazal Number Medallion
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ext.ctaGradientStart, ext.ctaGradientEnd),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = PersianNumbers.toPersian(ghazal.number),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ext.onCtaGradient,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = rememberHighlightedPersianText(ghazal.title, highlightQuery),
                    fontFamily = AmiriPoemFontFamily,
                    fontSize = 18.5.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = rememberHighlightedPersianText(
                        ghazal.beyts.firstOrNull()?.second.orEmpty(),
                        highlightQuery,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                ) {
                    Text(
                        text = rememberHighlightedPersianText(ghazal.moodCategory, highlightQuery),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }

            if (isTwoStepDeleteMode) {
                Surface(
                    onClick = onToggleFavorite,
                    interactionSource = favInteraction,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(48.dp)
                        .pressBounceScale(favInteraction)
                        .testTag("favorite_delete_button_${ghazal.number}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_favorite_remove),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onToggleFavorite,
                    interactionSource = favInteraction,
                    shape = CircleShape,
                    color = favBg,
                    modifier = Modifier
                        .size(48.dp)
                        .pressBounceScale(favInteraction)
                        .testTag("list_favorite_button_${ghazal.number}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = if (isFavorite) "حذف از علاقه‌مندی‌ها" else "نشان‌کردن غزل",
                            tint = favTint,
                            modifier = Modifier
                                .size(22.dp)
                                .scale(favScale),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val ext = FalTheme.extendedColors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.tertiaryContainer,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            GradientPrimaryButton(
                text = actionLabel,
                icon = Icons.Rounded.AutoAwesome,
                onClick = onAction,
                minHeight = 52.dp,
                shape = RoundedCornerShape(18.dp),
                gradientColors = listOf(ext.ctaGradientStart, ext.ctaGradientEnd),
                modifier = Modifier.widthIn(min = 210.dp),
            )
        }
    }
}
