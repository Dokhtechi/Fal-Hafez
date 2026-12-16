package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppThemeMode
import com.example.ui.components.AppSettingsDialog
import com.example.ui.components.ambientPersianBackdrop
import com.example.ui.screens.BrowseGhazalsScreen
import com.example.ui.screens.FalReadingScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.theme.FalHafezTheme
import com.example.ui.theme.FalTheme
import com.example.util.PersianNumbers
import com.example.viewmodel.AppTab
import com.example.viewmodel.FalHafezViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FalHafezApp()
        }
    }
}

@Composable
fun FalHafezApp(
    viewModel: FalHafezViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val batchDownloadState by viewModel.batchDownloadState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (state.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    FalHafezTheme(darkTheme = useDarkTheme) {
        val snackbarHostState = remember { SnackbarHostState() }
        val context = LocalContext.current
        val shareChooserTitle = stringResource(R.string.share_chooser_title)

        LaunchedEffect(Unit) {
            viewModel.snackbarEvents.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }

        val copyFullReading: () -> Unit = {
            val text = viewModel.buildShareableFullText()
            if (text.isNotBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("فال حافظ", text))
                viewModel.notifyCopied()
            }
        }

        val shareFullReading: () -> Unit = {
            val text = viewModel.buildShareableFullText()
            if (text.isNotBlank()) {
                val shareLaunched = runCatching {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "فال حافظ")
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    val chooser = Intent.createChooser(sendIntent, shareChooserTitle)
                    context.startActivity(chooser)
                }.isSuccess
                if (!shareLaunched) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("فال حافظ", text))
                    viewModel.notifyShareFallbackCopied()
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedWidth = maxWidth >= 720.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.secondary,
                        )
                    }
                },
                bottomBar = {
                    if (!isExpandedWidth) {
                        FalBottomNavigationBar(
                            activeTab = state.activeTab,
                            favoritesCount = state.favoriteIds.size,
                            onSelectTab = viewModel::selectTab,
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isExpandedWidth) {
                        FalNavigationRail(
                            activeTab = state.activeTab,
                            favoritesCount = state.favoriteIds.size,
                            onSelectTab = viewModel::selectTab,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .ambientPersianBackdrop(),
                    ) {
                        if (state.isLoadingDivan) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = state.activeTab,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(210)) +
                                        scaleIn(initialScale = 0.985f, animationSpec = tween(210))) togetherWith
                                        fadeOut(animationSpec = tween(150))
                                },
                                label = "main_tab_transition",
                            ) { currentTab ->
                                when (currentTab) {
                                    AppTab.FAL -> FalReadingScreen(
                                        state = state,
                                        audioState = audioState,
                                        onDrawNewFal = viewModel::drawNewRandomFal,
                                        onSelectGhazal = { ghazal -> viewModel.openGhazal(ghazal, "") },
                                        onOpenBrowse = { viewModel.selectTab(AppTab.BROWSE) },
                                        onShareAll = shareFullReading,
                                        onCopyAll = copyFullReading,
                                        onToggleFavorite = viewModel::toggleCurrentFavorite,
                                        onToggleBeytMeaning = viewModel::toggleBeytMeaning,
                                        onToggleAllBeytMeanings = viewModel::toggleAllBeytMeanings,
                                        onClearHighlight = viewModel::clearHighlight,
                                        onSelectIntention = viewModel::selectIntention,
                                        onCycleFontSize = viewModel::cycleFontScale,
                                        onOpenSettings = viewModel::openSettingsDialog,
                                        onCustomIntentionChange = viewModel::updateCustomIntentionInput,
                                        onRequestFreshAi = viewModel::requestOptionalGeminiInterpretation,
                                        onToggleAudioPlayPause = viewModel::toggleAudioPlayPause,
                                        onStopAllAudio = viewModel::stopAllAudio,
                                        onToggleAudioMute = viewModel::toggleAudioMute,
                                        onSeekAudioTo = viewModel::seekAudioTo,
                                        onDownloadOfflineAudio = viewModel::downloadCurrentGhazalAudio,
                                        onDeleteOfflineAudio = viewModel::deleteCurrentGhazalOfflineAudio,
                                        onRetryAudio = viewModel::retryAudioRecitation,
                                    )

                                    AppTab.BROWSE -> {
                                        val filtered = remember(
                                            state.allGhazals,
                                            state.searchQuery,
                                            state.selectedMoodFilter,
                                        ) {
                                            viewModel.getFilteredGhazals(state)
                                        }
                                        BrowseGhazalsScreen(
                                            ghazals = filtered,
                                            totalDatabaseCount = state.allGhazals.size,
                                            favoriteIds = state.favoriteIds,
                                            searchQuery = state.searchQuery,
                                            availableMoods = state.availableMoods,
                                            selectedMood = state.selectedMoodFilter,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onSelectMood = viewModel::selectMoodFilter,
                                            onSelectGhazal = { ghazal ->
                                                viewModel.openGhazal(ghazal, state.searchQuery)
                                            },
                                            onToggleFavorite = viewModel::toggleFavoriteById,
                                            onOpenSettings = viewModel::openSettingsDialog,
                                            onBackToFal = { viewModel.selectTab(AppTab.FAL) },
                                        )
                                    }

                                    AppTab.FAVORITES -> FavoritesScreen(
                                        favoriteGhazals = state.favoriteGhazals,
                                        onSelectGhazal = { ghazal -> viewModel.openGhazal(ghazal, "") },
                                        onToggleFavorite = viewModel::toggleFavoriteById,
                                        onOpenSettings = viewModel::openSettingsDialog,
                                        onBackToFal = { viewModel.selectTab(AppTab.FAL) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isSettingsDialogOpen) {
                AppSettingsDialog(
                    currentThemeMode = state.themeMode,
                    currentFontScale = state.fontScaleMultiplier,
                    currentApiKey = state.optionalApiKey,
                    isOnline = state.isOnline,
                    favoritesCount = state.favoriteIds.size,
                    offlineAudioStats = audioState.offlineCacheStats,
                    batchDownloadState = batchDownloadState,
                    backupState = state.backupState,
                    isAudioTransferInProgress = state.isAudioTransferInProgress,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSelectFontScale = viewModel::setFontScale,
                    onSaveKey = viewModel::saveOptionalApiKey,
                    onStartOrResumeBatchDownload = viewModel::startOrResumeBatchAudioDownload,
                    onPauseBatchDownload = viewModel::pauseBatchAudioDownload,
                    onCancelBatchDownload = viewModel::cancelBatchAudioDownload,
                    onClearOfflineAudioCache = viewModel::clearAllOfflineAudioCache,
                    onToggleBackupIncludeAudio = viewModel::setBackupIncludeAudio,
                    onToggleBackupIncludeSettings = viewModel::setBackupIncludeSettings,
                    onBackupAppToFolder = viewModel::backupAppToFolder,
                    onRestoreAppFromFolder = viewModel::restoreAppFromFolder,
                    onDismiss = viewModel::dismissSettingsDialog,
                )
            }
        }
    }
}

@Composable
private fun FalBottomNavigationBar(
    activeTab: AppTab,
    favoritesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val ext = FalTheme.extendedColors
    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column {
        HorizontalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            NavigationBarItem(
                selected = activeTab == AppTab.FAL,
                onClick = { onSelectTab(AppTab.FAL) },
                modifier = Modifier.testTag("nav_tab_fal"),
                colors = navItemColors,
                icon = {
                    Icon(
                        imageVector = if (activeTab == AppTab.FAL) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories,
                        contentDescription = stringResource(R.string.nav_fal),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_fal),
                        fontWeight = if (activeTab == AppTab.FAL) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )

            NavigationBarItem(
                selected = activeTab == AppTab.BROWSE,
                onClick = { onSelectTab(AppTab.BROWSE) },
                modifier = Modifier.testTag("nav_tab_browse"),
                colors = navItemColors,
                icon = {
                    Icon(
                        imageVector = if (activeTab == AppTab.BROWSE) Icons.Rounded.Search else Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.nav_browse),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_browse),
                        fontWeight = if (activeTab == AppTab.BROWSE) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )

            NavigationBarItem(
                selected = activeTab == AppTab.FAVORITES,
                onClick = { onSelectTab(AppTab.FAVORITES) },
                modifier = Modifier.testTag("nav_tab_favorites"),
                colors = navItemColors,
                icon = {
                    BadgedBox(
                        badge = {
                            if (favoritesCount > 0) {
                                Badge(
                                    containerColor = ext.favoriteAccent,
                                    contentColor = Color.White,
                                ) {
                                    Text(PersianNumbers.toPersian(favoritesCount))
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (activeTab == AppTab.FAVORITES) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.nav_favorites),
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_favorites),
                        fontWeight = if (activeTab == AppTab.FAVORITES) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )
        }
    }
}

@Composable
private fun FalNavigationRail(
    activeTab: AppTab,
    favoritesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val ext = FalTheme.extendedColors
    val railItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding(),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            NavigationRailItem(
                selected = activeTab == AppTab.FAL,
                onClick = { onSelectTab(AppTab.FAL) },
                modifier = Modifier.testTag("rail_tab_fal"),
                colors = railItemColors,
                icon = {
                    Icon(
                        imageVector = if (activeTab == AppTab.FAL) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories,
                        contentDescription = stringResource(R.string.nav_fal),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_fal),
                        fontWeight = if (activeTab == AppTab.FAL) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )

            NavigationRailItem(
                selected = activeTab == AppTab.BROWSE,
                onClick = { onSelectTab(AppTab.BROWSE) },
                modifier = Modifier.testTag("rail_tab_browse"),
                colors = railItemColors,
                icon = {
                    Icon(
                        imageVector = if (activeTab == AppTab.BROWSE) Icons.Rounded.Search else Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.nav_browse),
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_browse),
                        fontWeight = if (activeTab == AppTab.BROWSE) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )

            NavigationRailItem(
                selected = activeTab == AppTab.FAVORITES,
                onClick = { onSelectTab(AppTab.FAVORITES) },
                modifier = Modifier.testTag("rail_tab_favorites"),
                colors = railItemColors,
                icon = {
                    BadgedBox(
                        badge = {
                            if (favoritesCount > 0) {
                                Badge(
                                    containerColor = ext.favoriteAccent,
                                    contentColor = Color.White,
                                ) {
                                    Text(PersianNumbers.toPersian(favoritesCount))
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (activeTab == AppTab.FAVORITES) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.nav_favorites),
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(R.string.nav_favorites),
                        fontWeight = if (activeTab == AppTab.FAVORITES) FontWeight.Bold else FontWeight.Medium,
                    )
                },
            )
        }
        VerticalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        )
    }
}
