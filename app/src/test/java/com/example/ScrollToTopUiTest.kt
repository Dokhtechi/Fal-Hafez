package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppThemeMode
import com.example.data.HafezLocalRepository
import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.ui.components.AppSettingsDialog
import com.example.ui.screens.FalReadingScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.theme.FalHafezTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.FalHafezUiState
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScrollToTopUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun loadDivan(): List<Ghazal> = cachedDivan ?: runBlocking {
        HafezLocalRepository(ApplicationProvider.getApplicationContext()).getAllGhazals()
    }.also { cachedDivan = it }

    @Test
    fun bottomBarScrollArrowsScrollToBottomAndBackToTopInBothOpenAndClosedStates() {
        val allGhazals = loadDivan()
        val ghazal261 = allGhazals.first { it.number == 261 }
        var isBarExpanded by mutableStateOf(true)

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            FalHafezTheme(darkTheme = false) {
                Column(modifier = Modifier.fillMaxSize()) {
                    FalReadingScreen(
                        state = FalHafezUiState(
                            isLoadingDivan = false,
                            allGhazals = allGhazals,
                            currentGhazal = ghazal261,
                            selectedIntention = IntentionTopic.SPIRITUAL,
                            selectedIntentionNote = ghazal261.intentionNotes["spiritual"],
                        ),
                        onDrawNewFal = {},
                        onOpenBrowse = {},
                        onShareAll = {},
                        onCopyAll = {},
                        onToggleFavorite = {},
                        onToggleBeytMeaning = {},
                        onToggleAllBeytMeanings = {},
                        onClearHighlight = {},
                        onSelectIntention = {},
                        onCycleFontSize = {},
                        onOpenSettings = {},
                        onCustomIntentionChange = {},
                        onRequestFreshAi = {},
                        listState = listState,
                        modifier = Modifier.weight(1f),
                    )
                    FalBottomNavigationBar(
                        activeTab = AppTab.FAL,
                        favoritesCount = 0,
                        showSettingsAction = true,
                        isExpanded = isBarExpanded,
                        onToggleExpanded = { isBarExpanded = !isBarExpanded },
                        onSetExpanded = { isBarExpanded = it },
                        onSelectTab = {},
                        onOpenSettings = {},
                        onScrollToTop = {
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        onScrollToBottom = {
                            scope.launch {
                                val count = listState.layoutInfo.totalItemsCount
                                if (count > 0) listState.animateScrollToItem(count - 1)
                            }
                        },
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Old floating FAB no longer exists; bottom bar scroll arrows are visible in expanded mode
        composeTestRule.onNodeWithTag("fal_scroll_to_top_fab").assertDoesNotExist()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("رفتن به پایین صفحه").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("رفتن به بالای صفحه").assertIsDisplayed()

        // Tap scroll-down -> reaches bottom repeat actions while music toggle stays visible
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("draw_random_fal_bottom_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bg_music_toggle_button").assertIsDisplayed()

        // Collapse bottom bar -> both scroll arrows remain visible and functional
        composeTestRule.onNodeWithTag("bottom_bar_drawer_handle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").assertIsDisplayed()

        // Tap scroll-up while collapsed -> smoothly returns to top
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("draw_random_fal_button").assertIsDisplayed()
    }

    @Test
    fun favoritesScreenTwoStepDeleteRequiresConfirmationBeforeRemoving() {
        val allGhazals = loadDivan()
        val firstFav = allGhazals.first()
        var removedIds by mutableStateOf(emptyList<Int>())
        var favorites by mutableStateOf(listOf(firstFav))

        composeTestRule.setContent {
            FalHafezTheme(darkTheme = false) {
                FavoritesScreen(
                    favoriteGhazals = favorites,
                    onSelectGhazal = {},
                    onToggleFavorite = { id ->
                        removedIds = removedIds + id
                        favorites = favorites.filterNot { it.id == id }
                    },
                    onOpenSettings = {},
                    onBackToFal = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(firstFav.title).assertIsDisplayed()

        // Step 1: tap delete icon -> opens confirmation dialog without deleting yet
        composeTestRule.onNodeWithTag("favorite_delete_button_${firstFav.number}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_favorite_dialog").assertIsDisplayed()
        assertEquals(emptyList<Int>(), removedIds)

        // Cancel keeps the favorite intact
        composeTestRule.onNodeWithTag("confirm_delete_favorite_no").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_favorite_dialog").assertDoesNotExist()
        assertEquals(emptyList<Int>(), removedIds)

        // Step 1 again -> Step 2 confirm deletes the favorite cleanly
        composeTestRule.onNodeWithTag("favorite_delete_button_${firstFav.number}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_favorite_yes").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(firstFav.id), removedIds)
    }

    @Test
    fun settingsDialogShowsCompactMusicCardWithoutDescAndVersionV10() {
        composeTestRule.setContent {
            FalHafezTheme(darkTheme = false) {
                AppSettingsDialog(
                    currentThemeMode = AppThemeMode.LIGHT,
                    currentFontScale = 1.20f,
                    currentApiKey = "",
                    isOnline = true,
                    onSelectThemeMode = {},
                    onSelectFontScale = {},
                    onSaveKey = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_bg_music_row").assertIsDisplayed()
        composeTestRule.onNodeWithText("موسیقی سنتی پس‌زمینه").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "پخش موسیقی سنتی هنگام ورود به برنامه (با توقف هنگام شروع خوانش صوتی غزل)",
        ).assertDoesNotExist()
        composeTestRule.onNodeWithText("V.1.0").assertExists()
    }

    companion object {
        @Volatile
        private var cachedDivan: List<Ghazal>? = null
    }
}
