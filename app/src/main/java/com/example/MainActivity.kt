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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.launch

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
    val backgroundMusicState by viewModel.backgroundMusicState.collectAsStateWithLifecycle()
    val batchDownloadState by viewModel.batchDownloadState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START,
                Lifecycle.Event.ON_RESUME,
                -> viewModel.onAppForegrounded()

                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.onAppForegrounded()
        }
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
                controller.isAppearanceLightNavigationBars = false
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

        val copyPoemOnly: () -> Unit = {
            val text = viewModel.buildCopyablePoemOnlyText()
            if (text.isNotBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("شعر غزل حافظ", text))
                viewModel.notifyPoemOnlyCopied()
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

        val copySingleBeyt: (Int) -> Unit = { beytIndex ->
            val text = viewModel.buildCopyableBeytText(beytIndex)
            if (text.isNotBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("بیت حافظ", text))
                viewModel.notifyBeytCopied()
            }
        }

        val shareSingleBeyt: (Int) -> Unit = { beytIndex ->
            val text = viewModel.buildShareableBeytText(beytIndex)
            if (text.isNotBlank()) {
                val shareLaunched = runCatching {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "بیتی از حافظ شیرازی")
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    val chooser = Intent.createChooser(sendIntent, shareChooserTitle)
                    context.startActivity(chooser)
                }.isSuccess
                if (!shareLaunched) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("بیت حافظ", text))
                    viewModel.notifyBeytShareFallbackCopied()
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedWidth = maxWidth >= 720.dp
            var isBottomBarExpanded by rememberSaveable { mutableStateOf(true) }
            val isOnInitialLaunchScreen = state.activeTab == AppTab.FAL && state.currentGhazal == null
            val showPoemSettingsInBar = state.activeTab == AppTab.FAL && state.currentGhazal != null

            val falListState = rememberLazyListState()
            val browseListState = rememberLazyListState()
            val favoritesListState = rememberLazyListState()
            val scrollScope = rememberCoroutineScope()

            val activeListState = when (state.activeTab) {
                AppTab.FAL -> falListState
                AppTab.BROWSE -> browseListState
                AppTab.FAVORITES -> favoritesListState
            }
            val scrollToTop: () -> Unit = {
                scrollScope.launch {
                    activeListState.animateScrollToItem(index = 0, scrollOffset = 0)
                }
            }
            val scrollToBottom: () -> Unit = {
                scrollScope.launch {
                    val totalItems = activeListState.layoutInfo.totalItemsCount
                    if (totalItems > 0) {
                        activeListState.animateScrollToItem(index = totalItems - 1)
                        if (activeListState.canScrollForward) {
                            val extraScroll = (activeListState.layoutInfo.viewportSize.height.coerceAtLeast(800) * 4).toFloat()
                            activeListState.animateScrollBy(extraScroll)
                        }
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (isOnInitialLaunchScreen) {
                    WindowInsets(0, 0, 0, 0)
                } else {
                    WindowInsets.safeDrawing
                },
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
                    if (!isExpandedWidth && !isOnInitialLaunchScreen) {
                        FalBottomNavigationBar(
                            activeTab = state.activeTab,
                            favoritesCount = state.favoriteIds.size,
                            showSettingsAction = showPoemSettingsInBar,
                            isExpanded = isBottomBarExpanded,
                            onToggleExpanded = { isBottomBarExpanded = !isBottomBarExpanded },
                            onSetExpanded = { isBottomBarExpanded = it },
                            onSelectTab = viewModel::selectTab,
                            onOpenSettings = viewModel::openSettingsDialog,
                            onScrollToTop = scrollToTop,
                            onScrollToBottom = scrollToBottom,
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isExpandedWidth && !isOnInitialLaunchScreen) {
                        FalNavigationRail(
                            activeTab = state.activeTab,
                            favoritesCount = state.favoriteIds.size,
                            showSettingsAction = showPoemSettingsInBar,
                            onSelectTab = viewModel::selectTab,
                            onOpenSettings = viewModel::openSettingsDialog,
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
                                        isBackgroundMusicActive = backgroundMusicState.isActiveForUi,
                                        onDrawNewFal = viewModel::drawNewRandomFal,
                                        onResetToIntention = viewModel::resetToIntentionState,
                                        onSelectGhazal = { ghazal -> viewModel.openGhazal(ghazal, "") },
                                        onOpenBrowse = { viewModel.selectTab(AppTab.BROWSE) },
                                        onShareAll = shareFullReading,
                                        onCopyAll = copyFullReading,
                                        onCopyPoemOnly = copyPoemOnly,
                                        onCopyBeyt = copySingleBeyt,
                                        onShareBeyt = shareSingleBeyt,
                                        onToggleFavorite = viewModel::toggleCurrentFavorite,
                                        onToggleBeytMeaning = viewModel::toggleBeytMeaning,
                                        onToggleAllBeytMeanings = viewModel::toggleAllBeytMeanings,
                                        onClearHighlight = viewModel::clearHighlight,
                                        onSelectIntention = viewModel::selectIntention,
                                        onCycleFontSize = viewModel::cycleFontScale,
                                        onOpenSettings = viewModel::openSettingsDialog,
                                        onToggleBackgroundMusic = viewModel::toggleBackgroundMusic,
                                        onCustomIntentionChange = viewModel::updateCustomIntentionInput,
                                        onRequestFreshAi = viewModel::requestOptionalGeminiInterpretation,
                                        onToggleAudioPlayPause = viewModel::toggleAudioPlayPause,
                                        onStopAllAudio = viewModel::stopAllAudio,
                                        onToggleAudioMute = viewModel::toggleAudioMute,
                                        onSeekAudioTo = viewModel::seekAudioTo,
                                        onDownloadOfflineAudio = viewModel::downloadCurrentGhazalAudio,
                                        onDeleteOfflineAudio = viewModel::deleteCurrentGhazalOfflineAudio,
                                        onRetryAudio = viewModel::retryAudioRecitation,
                                        listState = falListState,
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
                                            listState = browseListState,
                                        )
                                    }

                                    AppTab.FAVORITES -> FavoritesScreen(
                                        favoriteGhazals = state.favoriteGhazals,
                                        onSelectGhazal = { ghazal -> viewModel.openGhazal(ghazal, "") },
                                        onToggleFavorite = viewModel::toggleFavoriteById,
                                        onOpenSettings = viewModel::openSettingsDialog,
                                        onBackToFal = { viewModel.selectTab(AppTab.FAL) },
                                        listState = favoritesListState,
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
                    isBackgroundMusicEnabled = state.isBackgroundMusicEnabled,
                    favoritesCount = state.favoriteIds.size,
                    offlineAudioStats = audioState.offlineCacheStats,
                    batchDownloadState = batchDownloadState,
                    backupState = state.backupState,
                    isAudioTransferInProgress = state.isAudioTransferInProgress,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSelectFontScale = viewModel::setFontScale,
                    onSetBackgroundMusicEnabled = { enabled ->
                        viewModel.setBackgroundMusicEnabled(enabled, showSnackbar = false)
                    },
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
internal fun FalBottomNavigationBar(
    activeTab: AppTab,
    favoritesCount: Int,
    showSettingsAction: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSetExpanded: (Boolean) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenSettings: () -> Unit,
    onScrollToTop: () -> Unit = {},
    onScrollToBottom: () -> Unit = {},
) {
    val ext = FalTheme.extendedColors
    val barGradient = if (ext.isDark) {
        listOf(
            Color(0xFF0E294B),
            Color(0xFF1A3A6E),
            Color(0xFF0F4C5C),
        )
    } else {
        listOf(
            Color(0xFF00A896),
            Color(0xFF0284C7),
            Color(0xFF2563EB),
        )
    }
    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = if (ext.isDark) Color(0xFF0B1F3A) else Color(0xFF006D77),
        selectedTextColor = Color.White,
        indicatorColor = if (ext.isDark) Color(0xFF7DD3FC) else Color.White,
        unselectedIconColor = Color.White.copy(alpha = 0.88f),
        unselectedTextColor = Color.White.copy(alpha = 0.90f),
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 0f else 180f,
        animationSpec = tween(220),
        label = "bottom_bar_chevron_rotation",
    )
    val handleContentDesc = stringResource(
        if (isExpanded) R.string.bottom_bar_collapse_desc else R.string.bottom_bar_expand_desc,
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(isExpanded) {
                var accumulatedDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (isExpanded && accumulatedDrag > 24f) {
                            onSetExpanded(false)
                            accumulatedDrag = 0f
                        } else if (!isExpanded && accumulatedDrag < -24f) {
                            onSetExpanded(true)
                            accumulatedDrag = 0f
                        }
                    },
                )
            },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (ext.isDark) {
                Color(0xFF38BDF8).copy(alpha = 0.42f)
            } else {
                Color.White.copy(alpha = 0.50f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(colors = barGradient))
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Always-Visible Top Header Bar: Centered Sliding Drawer Handle + Right-Side Scroll Down & Scroll Up Arrows
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .minimumInteractiveComponentSize()
                        .clickable(
                            role = Role.Button,
                            onClick = onToggleExpanded,
                        )
                        .semantics {
                            contentDescription = handleContentDesc
                        }
                        .testTag("bottom_bar_drawer_handle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.24f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.55f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.92f)),
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                    }
                }

                // Right-side Scroll-Down (rightmost) + Scroll-Up (next to it) — always visible in open & closed states
                Row(
                    modifier = Modifier.align(AbsoluteAlignment.CenterRight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(
                        onClick = onScrollToBottom,
                        modifier = Modifier.testTag("bottom_bar_scroll_to_bottom_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.62f)),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = stringResource(R.string.action_scroll_to_bottom),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onScrollToTop,
                        modifier = Modifier.testTag("bottom_bar_scroll_to_top_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.62f)),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = stringResource(R.string.action_scroll_to_top),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = tween(220),
                ) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = tween(200),
                ) + fadeOut(animationSpec = tween(140)),
            ) {
                NavigationBar(
                    modifier = Modifier.height(68.dp),
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0),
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

                    // Bottom-Left corner (End in RTL) Settings action on the poem screen
                    if (showSettingsAction) {
                        NavigationBarItem(
                            selected = false,
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button"),
                            colors = navItemColors,
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.action_settings),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.action_settings),
                                    fontWeight = FontWeight.Medium,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FalNavigationRail(
    activeTab: AppTab,
    favoritesCount: Int,
    showSettingsAction: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onOpenSettings: () -> Unit,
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

            if (showSettingsAction) {
                Spacer(modifier = Modifier.weight(1f))
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button"),
                    colors = railItemColors,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.action_settings),
                            fontWeight = FontWeight.Medium,
                        )
                    },
                )
            }
        }
        VerticalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        )
    }
}
