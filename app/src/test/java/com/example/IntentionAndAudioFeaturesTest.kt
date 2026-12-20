package com.example

import android.app.Application
import android.os.Looper
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.audio.BackgroundMusicController
import com.example.audio.BackgroundMusicEngine
import com.example.data.HafezLocalRepository
import com.example.model.Ghazal
import com.example.ui.screens.FalReadingScreen
import com.example.ui.theme.FalHafezTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.FalHafezUiState
import com.example.viewmodel.FalHafezViewModel
import com.example.viewmodel.LARGE_FONT_SCALE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IntentionAndAudioFeaturesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class FakeBackgroundMusicEngine(
        override val hasAudioSource: Boolean = true,
    ) : BackgroundMusicEngine {
        override var isPlaying: Boolean = false
            private set
        var startCount: Int = 0
            private set
        var pauseCount: Int = 0
            private set
        var released: Boolean = false
            private set
        var lastVolume: Float = -1f
            private set

        override fun startLooping(volume: Float): Boolean {
            if (!hasAudioSource || released) return false
            lastVolume = volume
            isPlaying = true
            startCount++
            return true
        }

        override fun pause() {
            if (isPlaying) {
                isPlaying = false
                pauseCount++
            }
        }

        override fun setVolume(volume: Float) {
            lastVolume = volume
        }

        override fun release() {
            isPlaying = false
            released = true
        }
    }

    @Test
    fun backgroundMusicPlaysOnLaunchStopsOnRecitationAndDoesNotAutoResumeAfterRecitation() {
        val engine = FakeBackgroundMusicEngine(hasAudioSource = true)
        val controller = BackgroundMusicController(engine = engine, softVolume = 0.55f)

        // Initially not foregrounded -> not playing
        assertFalse(engine.isPlaying)
        assertTrue(controller.state.value.isUserEnabled)

        // App enters foreground -> auto-plays bundled music
        controller.setAppInForeground(true)
        assertTrue(engine.isPlaying)
        assertTrue(controller.state.value.isPlaying)
        assertTrue(controller.state.value.isActiveForUi)
        assertEquals(0.55f, engine.lastVolume, 0.001f)

        // Ghazal recitation starts -> background music stops immediately
        controller.setRecitationActive(true)
        assertFalse(engine.isPlaying)
        assertFalse(controller.state.value.isPlaying)
        assertTrue(controller.state.value.isPausedForRecitation)
        assertTrue(controller.state.value.isStoppedByRecitation)
        assertFalse(controller.state.value.isActiveForUi)

        // Ghazal recitation finishes/stops -> background music MUST STAY STOPPED (no auto-resume)
        controller.setRecitationActive(false)
        assertFalse(engine.isPlaying)
        assertFalse(controller.state.value.isPlaying)
        assertFalse(controller.state.value.isPausedForRecitation)
        assertTrue(controller.state.value.isStoppedByRecitation)
        assertFalse(controller.state.value.isActiveForUi)

        // Backgrounding and returning after recitation also keeps it stopped
        controller.setAppInForeground(false)
        controller.setAppInForeground(true)
        assertFalse(engine.isPlaying)

        // Returning to the first screen (intention screen) resumes music cleanly
        controller.onEnteredIntentionScreen()
        assertTrue(engine.isPlaying)
        assertTrue(controller.state.value.isActiveForUi)
        assertFalse(controller.state.value.isStoppedByRecitation)

        // Manual tap on music toggle mutes music; entering intention screen keeps it muted
        controller.toggleUserEnabled()
        assertFalse(engine.isPlaying)
        assertFalse(controller.state.value.isUserEnabled)
        controller.onEnteredIntentionScreen()
        assertFalse(engine.isPlaying)

        // Manual tap re-enables music cleanly
        controller.toggleUserEnabled()
        assertTrue(engine.isPlaying)
        assertTrue(controller.state.value.isActiveForUi)
        assertFalse(controller.state.value.isStoppedByRecitation)

        // Background pauses, foreground resumes when not suppressed
        controller.setAppInForeground(false)
        assertFalse(engine.isPlaying)
        controller.setAppInForeground(true)
        assertTrue(engine.isPlaying)

        controller.release()
        assertTrue(engine.released)
        assertFalse(engine.isPlaying)
    }

    @Test
    fun androidBackgroundMusicControllerDetectsBundledTrackAndHandlesLifecycleSafely() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val controller = BackgroundMusicController(context)

        assertTrue("Bundled res/raw/bg_traditional_music.mp3 should be detected", controller.state.value.hasAudioTrack)
        controller.setAppInForeground(true)
        controller.setRecitationActive(true)
        controller.setRecitationActive(false)
        controller.toggleUserEnabled()
        controller.toggleUserEnabled()
        controller.setAppInForeground(false)
        controller.release()

        assertFalse(controller.state.value.isPlaying)
    }

    @Test
    fun viewModelStartsInIntentionReadyStateDrawsOnDemandAndCopiesPoemOnly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = FalHafezViewModel(app)

        // Wait briefly for coroutine loading offline JSON while draining Robolectric main looper
        val deadline = System.currentTimeMillis() + 5_000L
        while (viewModel.uiState.value.isLoadingDivan && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val initialState = viewModel.uiState.value
        assertFalse("Divan should finish loading", initialState.isLoadingDivan)
        assertEquals(495, initialState.allGhazals.size)
        assertNull("App must start in intention-ready state without showing a ghazal", initialState.currentGhazal)
        assertEquals("", viewModel.buildCopyablePoemOnlyText())

        // Drawing a Fal populates currentGhazal and automatically sets font to Large (1.20f)
        viewModel.setFontScale(1.0f)
        assertEquals(1.0f, viewModel.uiState.value.fontScaleMultiplier, 0.001f)
        viewModel.drawNewRandomFal()
        val drawn = viewModel.uiState.value.currentGhazal
        assertNotNull("Drawing Fal should pick a ghazal", drawn)
        assertEquals(LARGE_FONT_SCALE, viewModel.uiState.value.fontScaleMultiplier, 0.001f)
        drawn!!

        // Opening a specific ghazal also automatically sets font to Large (1.20f)
        viewModel.cycleFontScale()
        assertTrue(viewModel.uiState.value.fontScaleMultiplier > LARGE_FONT_SCALE)
        viewModel.openGhazal(initialState.allGhazals.first())
        assertEquals(LARGE_FONT_SCALE, viewModel.uiState.value.fontScaleMultiplier, 0.001f)
        val opened = viewModel.uiState.value.currentGhazal!!

        // Poem-only copy must contain verses and exclude interpretation text
        val poemOnly = viewModel.buildCopyablePoemOnlyText()
        assertTrue(poemOnly.contains(opened.beyts.first().first.trim()))
        assertTrue(poemOnly.contains(opened.beyts.last().second.trim()))
        assertFalse(poemOnly.contains("تعبیر و پیام غزل"))
        assertFalse(poemOnly.contains(opened.interpretation.openingMeaning))
        assertFalse(poemOnly.contains(opened.interpretation.summaryHeadline))

        // Full copy still contains both poem and interpretation
        val fullText = viewModel.buildShareableFullText()
        assertTrue(fullText.contains(opened.beyts.first().first.trim()))
        assertTrue(fullText.contains("تعبیر و پیام غزل"))
        assertTrue(fullText.contains(opened.interpretation.openingMeaning))

        // Single-beyt copy & share builders format individual couplets cleanly
        val singleBeytCopy = viewModel.buildCopyableBeytText(1)
        assertEquals(
            "${opened.beyts[1].first.trim()}\n${opened.beyts[1].second.trim()}",
            singleBeytCopy,
        )
        val singleBeytShare = viewModel.buildShareableBeytText(1)
        assertTrue(singleBeytShare.contains(opened.beyts[1].first.trim()))
        assertTrue(singleBeytShare.contains(opened.beyts[1].second.trim()))
        assertTrue(singleBeytShare.contains("حافظ شیرازی"))
        assertEquals("", viewModel.buildCopyableBeytText(999))
        assertEquals("", viewModel.buildShareableBeytText(-1))

        // Returning to intention state clears currentGhazal cleanly
        viewModel.resetToIntentionState()
        assertNull(viewModel.uiState.value.currentGhazal)
    }

    @Test
    fun falReadingScreenShowsIntentionPromptInitiallyAndCopyPoemButtonWhenOpen() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val allGhazals = runBlocking { HafezLocalRepository(context).getAllGhazals() }
        val sampleGhazal: Ghazal = allGhazals.first()

        var currentState by mutableStateOf(
            FalHafezUiState(
                isLoadingDivan = false,
                allGhazals = allGhazals,
                currentGhazal = null,
                isBackgroundMusicEnabled = true,
            ),
        )
        var copyPoemOnlyCount = 0
        var toggleBgMusicCount = 0
        var backDispatcher: OnBackPressedDispatcher? = null

        composeTestRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            FalHafezTheme {
                FalReadingScreen(
                    state = currentState,
                    onDrawNewFal = {
                        currentState = currentState.copy(
                            currentGhazal = sampleGhazal,
                            falDrawCounter = currentState.falDrawCounter + 1,
                        )
                    },
                    onResetToIntention = {
                        currentState = currentState.copy(currentGhazal = null)
                    },
                    onOpenBrowse = {},
                    onShareAll = {},
                    onCopyAll = {},
                    onCopyPoemOnly = { copyPoemOnlyCount++ },
                    onToggleFavorite = {},
                    onToggleBeytMeaning = {},
                    onToggleAllBeytMeanings = {},
                    onClearHighlight = {},
                    onSelectIntention = {},
                    onCycleFontSize = {},
                    onOpenSettings = {},
                    onToggleBackgroundMusic = {
                        toggleBgMusicCount++
                        currentState = currentState.copy(
                            isBackgroundMusicEnabled = !currentState.isBackgroundMusicEnabled,
                        )
                    },
                    onCustomIntentionChange = {},
                    onRequestFreshAi = {},
                )
            }
        }

        // Full-screen initial Hafezieh view: no separate portrait, music icon only (no font/settings), centered "فال حافظ", bottom glowing octagonal "نیت کنید"
        composeTestRule.onNodeWithTag("intention_ready_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hafez_portrait_image").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hero_app_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("فال حافظ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fatiha_prompt_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("یک فاتحه بخوانید").assertIsDisplayed()
        composeTestRule.onNodeWithTag("draw_random_fal_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bg_music_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("font_size_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("آماده برای نیت").assertDoesNotExist()
        composeTestRule.onNodeWithText("نیت کنید، چشم بر هم بگذارید و با یاد حافظ شیرازی فال خود را بگشایید").assertDoesNotExist()
        composeTestRule.onNodeWithTag("ghazal_poem_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("copy_poem_only_button").assertDoesNotExist()
        // On the initial screen, Back must NOT be intercepted so pressing Back exits the app cleanly
        assertFalse(
            "Initial screen should not intercept system Back",
            backDispatcher?.hasEnabledCallbacks() == true,
        )

        // Toggle background music from top bar
        composeTestRule.onNodeWithTag("bg_music_toggle_button").performClick()
        assertEquals(1, toggleBgMusicCount)
        assertFalse(currentState.isBackgroundMusicEnabled)

        // Tap glowing octagonal "نیت کنید" -> reveals ONLY music + font icons in top header (no settings, no circular arrow reset icon)
        composeTestRule.onNodeWithTag("draw_random_fal_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("intention_ready_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hafez_portrait_image").assertDoesNotExist()
        composeTestRule.onNodeWithTag("bg_music_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("font_size_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reset_to_intention_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("draw_random_fal_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fatiha_prompt_text", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("return_to_niyat_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("share_fal_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("copy_fal_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("fal_reading_list")
            .performScrollToNode(hasTestTag("ghazal_poem_card"))
        composeTestRule.waitForIdle()
        // Music icon remains visible even after scrolling past the hero banner
        composeTestRule.onNodeWithTag("bg_music_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ghazal_number_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browse_ghazals_button").assertIsDisplayed()
        // Verse count ("... بیت") and Expand All Meanings controls are removed
        composeTestRule.onNodeWithTag("toggle_all_beyt_meanings_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("${com.example.util.PersianNumbers.toPersian(sampleGhazal.beyts.size)} بیت").assertDoesNotExist()
        // Heart favorite button sits right next to "کپی شعر"
        composeTestRule.onNodeWithTag("copy_poem_only_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("favorite_toggle_button").assertIsDisplayed()
        val favBounds = composeTestRule.onNodeWithTag("favorite_toggle_button").getUnclippedBoundsInRoot()
        val copyPoemBounds = composeTestRule.onNodeWithTag("copy_poem_only_button").getUnclippedBoundsInRoot()
        assertTrue(
            "Favorite heart button should sit beside Copy Poem on the same row",
            kotlin.math.abs(favBounds.top.value - copyPoemBounds.top.value) < 20f &&
                favBounds.left < copyPoemBounds.left,
        )
        composeTestRule.onNodeWithTag("ghazal_number_selector").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("انتخاب شماره غزل").assertDoesNotExist()
        composeTestRule.onNodeWithTag("copy_poem_only_button").performClick()
        assertEquals(1, copyPoemOnlyCount)

        // Scrolling all the way to the bottom keeps the music icon visible and clickable
        composeTestRule.onNodeWithTag("fal_reading_list")
            .performScrollToNode(hasTestTag("draw_random_fal_bottom_button"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bg_music_toggle_button").assertIsDisplayed()

        // Pressing system Back on the poem screen returns cleanly to the first screen (with Hafezieh photo)
        assertTrue(
            "Poem screen should intercept system Back to return to initial screen",
            backDispatcher?.hasEnabledCallbacks() == true,
        )
        composeTestRule.runOnUiThread {
            backDispatcher?.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("intention_ready_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ghazal_poem_card").assertDoesNotExist()
        assertFalse(
            "After returning to initial screen, Back should once again exit the app",
            backDispatcher?.hasEnabledCallbacks() == true,
        )
    }

    @Test
    fun slidingBottomBarShowsSettingsOnLeftAndKeepsScrollArrowsVisibleWhenOpenOrClosed() {
        var isExpanded by mutableStateOf(true)
        var showSettings by mutableStateOf(false)
        var settingsOpenCount = 0
        var scrollTopCount = 0
        var scrollBottomCount = 0

        composeTestRule.setContent {
            FalHafezTheme {
                FalBottomNavigationBar(
                    activeTab = AppTab.FAL,
                    favoritesCount = 2,
                    showSettingsAction = showSettings,
                    isExpanded = isExpanded,
                    onToggleExpanded = { isExpanded = !isExpanded },
                    onSetExpanded = { isExpanded = it },
                    onSelectTab = {},
                    onOpenSettings = { settingsOpenCount++ },
                    onScrollToTop = { scrollTopCount++ },
                    onScrollToBottom = { scrollBottomCount++ },
                )
            }
        }

        // Open state: handle, nav tabs, and both scroll arrows visible (down arrow rightmost on right side)
        composeTestRule.onNodeWithTag("bottom_bar_drawer_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").assertIsDisplayed()
        val downBounds = composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").getUnclippedBoundsInRoot()
        val upBounds = composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").getUnclippedBoundsInRoot()
        assertTrue(
            "Scroll-down arrow should sit to the right of scroll-up arrow",
            downBounds.left >= upBounds.left,
        )
        composeTestRule.onNodeWithTag("nav_tab_fal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_button").assertDoesNotExist()

        // On poem screen (showSettings = true): settings icon appears at the bottom-left corner (left of Favorites in RTL)
        composeTestRule.runOnUiThread { showSettings = true }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_button").assertIsDisplayed()
        val settingsBounds = composeTestRule.onNodeWithTag("settings_button").getUnclippedBoundsInRoot()
        val favoritesBounds = composeTestRule.onNodeWithTag("nav_tab_favorites").getUnclippedBoundsInRoot()
        assertTrue(
            "Settings icon should sit at the left corner (smaller X than Favorites in RTL)",
            settingsBounds.left < favoritesBounds.left,
        )
        composeTestRule.onNodeWithTag("settings_button").performClick()
        assertEquals(1, settingsOpenCount)

        // Tap sliding handle -> collapses bottom bar smoothly while BOTH scroll arrows stay visible & clickable
        composeTestRule.onNodeWithTag("bottom_bar_drawer_handle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_bar_drawer_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_fal").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").performClick()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").performClick()
        assertEquals(1, scrollBottomCount)
        assertEquals(1, scrollTopCount)

        // Tap handle again -> expands bottom bar back open with scroll arrows still visible
        composeTestRule.onNodeWithTag("bottom_bar_drawer_handle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_fal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_top_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_bar_scroll_to_bottom_button").assertIsDisplayed()
    }

    @Test
    fun longPressOnAnyIndividualBeytRevealsShareAndCopyBarDirectlyAboveIt() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val allGhazals = runBlocking { HafezLocalRepository(context).getAllGhazals() }
        val sampleGhazal: Ghazal = allGhazals.first()

        val copiedBeytIndices = mutableListOf<Int>()
        val sharedBeytIndices = mutableListOf<Int>()

        composeTestRule.setContent {
            FalHafezTheme {
                FalReadingScreen(
                    state = FalHafezUiState(
                        isLoadingDivan = false,
                        allGhazals = allGhazals,
                        currentGhazal = sampleGhazal,
                    ),
                    onDrawNewFal = {},
                    onOpenBrowse = {},
                    onShareAll = {},
                    onCopyAll = {},
                    onCopyBeyt = { idx -> copiedBeytIndices.add(idx) },
                    onShareBeyt = { idx -> sharedBeytIndices.add(idx) },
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

        composeTestRule.onNodeWithTag("fal_reading_list")
            .performScrollToNode(hasTestTag("ghazal_poem_card"))
        composeTestRule.waitForIdle()

        // Initially no couplet action bar is open
        composeTestRule.onNodeWithTag("beyt_action_bar_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("beyt_action_bar_1").assertDoesNotExist()

        // Long-press couplet 0 -> reveals Share & Copy bar directly above couplet 0
        composeTestRule.onNodeWithTag("beyt_item_0").performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("beyt_action_bar_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beyt_share_button_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beyt_copy_button_0").assertIsDisplayed()
        val bar0Bounds = composeTestRule.onNodeWithTag("beyt_action_bar_0").getUnclippedBoundsInRoot()
        val beyt0Bounds = composeTestRule.onNodeWithTag("beyt_item_0").getUnclippedBoundsInRoot()
        assertTrue(
            "Couplet 0 action bar should appear directly above couplet 0",
            bar0Bounds.bottom.value <= beyt0Bounds.top.value + 4f,
        )

        // Tap Copy on couplet 0 -> invokes onCopyBeyt(0) and closes the bar
        composeTestRule.onNodeWithTag("beyt_copy_button_0").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(0), copiedBeytIndices)
        composeTestRule.onNodeWithTag("beyt_action_bar_0").assertDoesNotExist()

        // Long-press couplet 1 -> reveals Share & Copy bar directly above couplet 1
        composeTestRule.onNodeWithTag("beyt_item_1").performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("beyt_action_bar_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beyt_action_bar_0").assertDoesNotExist()
        val bar1Bounds = composeTestRule.onNodeWithTag("beyt_action_bar_1").getUnclippedBoundsInRoot()
        val beyt1Bounds = composeTestRule.onNodeWithTag("beyt_item_1").getUnclippedBoundsInRoot()
        assertTrue(
            "Couplet 1 action bar should appear directly above couplet 1",
            bar1Bounds.bottom.value <= beyt1Bounds.top.value + 4f,
        )

        // Tap Share on couplet 1 -> invokes onShareBeyt(1) and closes the bar
        composeTestRule.onNodeWithTag("beyt_share_button_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(1), sharedBeytIndices)
        composeTestRule.onNodeWithTag("beyt_action_bar_1").assertDoesNotExist()
    }
}
