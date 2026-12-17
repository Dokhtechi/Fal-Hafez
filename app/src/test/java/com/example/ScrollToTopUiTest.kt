package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.HafezLocalRepository
import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.ui.screens.BrowseGhazalsScreen
import com.example.ui.screens.FalReadingScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.theme.FalHafezTheme
import com.example.viewmodel.FalHafezUiState
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ScrollToTopUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun loadDivan(): List<Ghazal> = cachedDivan ?: runBlocking {
        HafezLocalRepository(ApplicationProvider.getApplicationContext()).getAllGhazals()
    }.also { cachedDivan = it }

    private fun waitUntilTagCount(tag: String, expectedCount: Int, timeoutMillis: Long = 5_000L) {
        composeTestRule.waitUntil(timeoutMillis = timeoutMillis) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size == expectedCount
        }
    }

    @Test
    fun falReadingScreenScrollToTopAppearsAfterScrollingAndReturnsToTop() {
        val allGhazals = loadDivan()
        val ghazal261 = allGhazals.first { it.number == 261 }

        composeTestRule.setContent {
            FalHafezTheme(darkTheme = false) {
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
                )
            }
        }

        composeTestRule.waitForIdle()

        // 1. At initial top of screen: FAB must be hidden
        composeTestRule.onNodeWithTag("draw_random_fal_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fal_scroll_to_top_fab").assertDoesNotExist()

        // 2. Scroll down to bottom repeat actions on the long reading page
        composeTestRule.onNodeWithTag("fal_reading_list")
            .performScrollToNode(hasTestTag("draw_random_fal_bottom_button"))
        waitUntilTagCount("fal_scroll_to_top_fab", expectedCount = 1)

        // 3. FAB must now appear with proper accessibility contentDescription
        composeTestRule.onNodeWithTag("fal_scroll_to_top_fab").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("بازگشت به بالای صفحه").assertIsDisplayed()

        // 4. Tap FAB -> smoothly returns to top and hides FAB again
        composeTestRule.onNodeWithTag("fal_scroll_to_top_fab").performClick()
        waitUntilTagCount("fal_scroll_to_top_fab", expectedCount = 0)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("draw_random_fal_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fal_scroll_to_top_fab").assertDoesNotExist()

        // 5. Scroll down a second time past the poem to the interpretation section -> FAB re-appears cleanly
        composeTestRule.onNodeWithTag("fal_reading_list")
            .performScrollToIndex(4)
        waitUntilTagCount("fal_scroll_to_top_fab", expectedCount = 1)
        composeTestRule.onNodeWithTag("fal_scroll_to_top_fab").assertIsDisplayed()
    }

    @Test
    fun browseScreenShowsScrollToTopWhenScrolledAndShortFavoritesKeepsItHidden() {
        val allGhazals = loadDivan()
        val subset25 = allGhazals.filter { it.number in 251..275 }

        composeTestRule.setContent {
            FalHafezTheme(darkTheme = true) {
                BrowseGhazalsScreen(
                    ghazals = subset25,
                    totalDatabaseCount = allGhazals.size,
                    favoriteIds = emptySet(),
                    searchQuery = "",
                    availableMoods = emptyList(),
                    selectedMood = null,
                    onSearchQueryChange = {},
                    onSelectMood = {},
                    onSelectGhazal = {},
                    onToggleFavorite = {},
                    onOpenSettings = {},
                    onBackToFal = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("browse_scroll_to_top_fab").assertDoesNotExist()

        // Scroll down past item index 12
        composeTestRule.onNodeWithTag("browse_ghazals_list")
            .performScrollToIndex(12)
        waitUntilTagCount("browse_scroll_to_top_fab", expectedCount = 1)

        composeTestRule.onNodeWithTag("browse_scroll_to_top_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browse_scroll_to_top_fab").performClick()
        waitUntilTagCount("browse_scroll_to_top_fab", expectedCount = 0)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("browse_scroll_to_top_fab").assertDoesNotExist()
        composeTestRule.onNodeWithTag("ghazal_list_item_251").assertIsDisplayed()
    }

    @Test
    fun shortFavoritesListDoesNotShowScrollToTopButton() {
        val allGhazals = loadDivan()
        val twoFavorites = allGhazals.take(2)

        composeTestRule.setContent {
            FalHafezTheme(darkTheme = false) {
                FavoritesScreen(
                    favoriteGhazals = twoFavorites,
                    onSelectGhazal = {},
                    onToggleFavorite = {},
                    onOpenSettings = {},
                    onBackToFal = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(twoFavorites.first().title).assertIsDisplayed()
        composeTestRule.onNodeWithTag("favorites_scroll_to_top_fab").assertDoesNotExist()
    }

    companion object {
        @Volatile
        private var cachedDivan: List<Ghazal>? = null
    }
}
