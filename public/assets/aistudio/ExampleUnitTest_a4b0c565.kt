package com.example

import com.example.audio.BatchDownloadStatus
import com.example.audio.BatchDownloadUiState
import com.example.audio.GhazalAudioController
import com.example.audio.GhazalAudioRepository
import com.example.audio.GhazalAudioUiState
import com.example.audio.GhazalBatchDownloader
import com.example.audio.RecitationPlaybackStatus
import java.io.IOException
import com.example.data.AppThemeMode
import com.example.data.OfflineIntentionRuleEngine
import com.example.data.OptionalAiResult
import com.example.data.OptionalGeminiService
import com.example.model.Beyt
import com.example.model.Ghazal
import com.example.model.GhazalInterpretation
import com.example.model.IntentionTopic
import com.example.model.VerseInterpretationSection
import com.example.util.PersianHighlight
import com.example.util.PersianNumbers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun persianDigitsAndSearchNormalizationWork() {
        assertEquals("۱۸۴", PersianNumbers.toPersian(184))
        assertEquals("غزل ۴۱", PersianNumbers.toPersian("غزل 41"))
        assertEquals(
            PersianNumbers.normalizePersianForSearch("یوسف"),
            PersianNumbers.normalizePersianForSearch("يوسف"),
        )
        assertEquals("184", PersianNumbers.normalizePersianForSearch("۱۸۴"))
    }

    @Test
    fun persianHighlightMapsNormalizedMatchesBackToOriginalIndices() {
        val verse = "یوسف گم‌گشته بازآید به کنعان غم مخور"
        // Arabic yeh should still highlight Persian یوسف at index 0..3
        val yusufRanges = PersianHighlight.findNormalizedMatchRanges(verse, "يوسف")
        assertEquals(1, yusufRanges.size)
        assertEquals("یوسف", verse.substring(yusufRanges.first()))

        // Space in query should match ZWNJ in گم‌گشته
        val lostRanges = PersianHighlight.findNormalizedMatchRanges(verse, "گم گشته")
        assertEquals(1, lostRanges.size)
        assertEquals("گم‌گشته", verse.substring(lostRanges.first()))

        // Multiple occurrences
        val repeated = "غم مخور ای دل، غم مخور"
        val ghamRanges = PersianHighlight.findNormalizedMatchRanges(repeated, "غم مخور")
        assertEquals(2, ghamRanges.size)
        assertEquals("غم مخور", repeated.substring(ghamRanges[0]))
        assertEquals("غم مخور", repeated.substring(ghamRanges[1]))

        // Adjacent two-word phrase matches across punctuation, does NOT match separated words
        val sufiAdjacent = "صوفی، بیا که آینه صافیست جام را"
        val sufiAdjacentRanges = PersianHighlight.findNormalizedMatchRanges(sufiAdjacent, "صوفی بیا")
        assertEquals(1, sufiAdjacentRanges.size)
        assertEquals("صوفی، بیا", sufiAdjacent.substring(sufiAdjacentRanges.first()))

        val sufiSeparated = "صوفی ز کنج صومعه برآمد، ای دل بیا"
        assertTrue(PersianHighlight.findNormalizedMatchRanges(sufiSeparated, "صوفی بیا").isEmpty())
    }

    @Test
    fun appThemeModeParsesPersistedIdsSafely() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromId("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId("dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId("system"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId("unknown"))
    }

    @Test
    fun offlineIntentionRuleEngineCoversAllFourTopics() {
        val sample = Ghazal(
            id = 1,
            number = 184,
            title = "یوسف گم‌گشته بازآید به کنعان غم مخور",
            matla = "یوسف گم‌گشته بازآید به کنعان غم مخور",
            moodCategory = "بشارت و بازگشت امید",
            themeKey = "hope_renewal",
            beyts = listOf(Beyt("یوسف گم‌گشته بازآید به کنعان غم مخور", "کلبه احزان شود روزی گلستان غم مخور")),
            interpretation = GhazalInterpretation(
                openingMeaning = "امید بازمی‌گردد.",
                verseSections = emptyList(),
                summaryHeadline = "غم مخور.",
                summaryBullets = listOf("صبر", "استقامت", "اصالت"),
                personalReflection = "آرامش در راه است.",
            ),
        )

        IntentionTopic.entries.forEach { topic ->
            val note = OfflineIntentionRuleEngine.buildIntentionNote(sample, topic)
            assertTrue("Expected non-blank offline note for ${topic.id}", note.isNotBlank())
        }
    }

    @Test
    fun audioHelpersEnforceStrictTimeoutsHttpsUpgradeAndSafeSliderState() {
        assertEquals("۰۰:۰۰", GhazalAudioRepository.formatDurationPersian(0L))
        assertEquals("۰۲:۰۵", GhazalAudioRepository.formatDurationPersian(125_000L))
        assertEquals("۵۱۲ کیلوبایت", GhazalAudioRepository.formatFileSizePersian(512 * 1024L))
        assertEquals(
            "https://cdn.example.com/garmaroudi/ghazal_042.mp3",
            GhazalAudioRepository.buildUrlFromTemplate(
                "https://cdn.example.com/garmaroudi/ghazal_{number3}.mp3",
                42,
            ),
        )
        assertEquals(
            "https://i.ganjoor.net/a2/1001.mp3",
            GhazalAudioRepository.normalizeAudioUrl("http://i.ganjoor.net/a2/1001.mp3"),
        )
        assertNull(GhazalAudioRepository.buildUrlFromTemplate("", 1))

        // Verify strict bounded timeouts
        assertTrue(GhazalAudioRepository.PER_ATTEMPT_TIMEOUT_MS <= 10_000L)
        assertTrue(GhazalAudioRepository.TOTAL_RESOLVE_TIMEOUT_MS <= 10_000L)
        assertTrue(GhazalAudioController.PLAYER_PREPARE_TIMEOUT_MS <= 10_000L)
        assertTrue(GhazalAudioRepository.DOWNLOAD_TIMEOUT_MS <= 25_000L)

        // Verify slider/duration remain safely inactive when idle, loading, or error
        val idle = GhazalAudioUiState()
        assertFalse(idle.hasLoadedTrack)
        assertFalse(idle.isBusy)
        assertEquals(0f, idle.progressFraction, 0.001f)

        val errorState = GhazalAudioUiState(
            playbackStatus = RecitationPlaybackStatus.ERROR,
            durationMs = 0L,
            errorMessage = "خطا",
        )
        assertFalse(errorState.hasLoadedTrack)
        assertFalse(errorState.isBusy)

        val playingState = GhazalAudioUiState(
            playbackStatus = RecitationPlaybackStatus.PLAYING,
            positionMs = 30_000L,
            durationMs = 120_000L,
        )
        assertTrue(playingState.hasLoadedTrack)
        assertEquals(0.25f, playingState.progressFraction, 0.001f)
    }

    @Test
    fun batchDownloadStateAndStorageSafetyHelpersWorkCorrectly() {
        val partial = BatchDownloadUiState(
            status = BatchDownloadStatus.PAUSED,
            totalCount = 495,
            downloadedCount = 99,
            totalBytesOnDisk = 25_000_000L,
        )
        assertEquals(0.2f, partial.overallProgressFraction, 0.001f)
        assertFalse(partial.isCompleteOnDisk)
        assertTrue(partial.hasRemainingToDownload)

        val complete = partial.copy(
            status = BatchDownloadStatus.COMPLETED,
            downloadedCount = 495,
        )
        assertEquals(1.0f, complete.overallProgressFraction, 0.001f)
        assertTrue(complete.isCompleteOnDisk)
        assertFalse(complete.hasRemainingToDownload)

        // Storage error detection
        assertTrue(GhazalAudioRepository.isLikelyStorageException(IOException("write failed: ENOSPC (No space left on device)")))
        assertTrue(GhazalAudioRepository.isLikelyStorageException(IOException("Disk full while writing")))
        assertFalse(GhazalAudioRepository.isLikelyStorageException(IOException("Connection reset by peer")))

        // Polite delay and bounded per-ghazal timeout invariants
        assertTrue(GhazalBatchDownloader.INTER_REQUEST_DELAY_MS in 200L..2_000L)
        assertTrue(GhazalBatchDownloader.PER_GHAZAL_TOTAL_TIMEOUT_MS in 10_000L..45_000L)
    }

    @Test
    fun resolveBeytMeaningPrioritizesDirectMeaningThenSectionThenSafeFallback() {
        val sample = Ghazal(
            id = 999,
            number = 999,
            title = "غزل آزمایشی",
            matla = "مصرع اول / مصرع دوم",
            moodCategory = "امید و آرامش",
            themeKey = "hope_renewal",
            beyts = listOf(
                Beyt("مصرع اول", "مصرع دوم", meaning = "معنی اختصاصی بیت نخست"),
                Beyt("بیت کلیدی اول", "بیت کلیدی دوم", meaning = ""),
                Beyt("بیت بدون معنی اول", "بیت بدون معنی دوم", meaning = ""),
            ),
            interpretation = GhazalInterpretation(
                openingMeaning = "توضیح آغازین غزل.",
                verseSections = listOf(
                    VerseInterpretationSection(
                        number = 1,
                        title = "بخش کلیدی",
                        quotedFirst = "بیت کلیدی اول",
                        quotedSecond = "بیت کلیدی دوم",
                        explanation = "توضیح متناظر از بخش کلیدی غزل.",
                    ),
                ),
                summaryHeadline = "جمع‌بندی",
                summaryBullets = listOf("یک", "دو", "سه"),
                personalReflection = "برداشت شخصی",
            ),
        )

        val first = sample.resolveBeytMeaning(0)
        assertTrue(first.isDetailed)
        assertEquals("معنی اختصاصی بیت نخست", first.text)

        val second = sample.resolveBeytMeaning(1)
        assertTrue(second.isDetailed)
        assertEquals("توضیح متناظر از بخش کلیدی غزل.", second.text)

        val third = sample.resolveBeytMeaning(2)
        assertFalse(third.isDetailed)
        assertTrue(third.text.contains("امید و آرامش"))

        val outOfBounds = sample.resolveBeytMeaning(99)
        assertFalse(outOfBounds.isDetailed)
        assertEquals("توضیح آغازین غزل.", outOfBounds.text)
    }

    @Test
    fun optionalGeminiServiceFailsSafelyWithoutKeyAndNormalizationCollapsesSpaces() = runTest {
        assertEquals(
            "گم گشته 184",
            PersianNumbers.normalizePersianForSearch("  گم‌گشته   ۱۸۴\t"),
        )

        val service = OptionalGeminiService()
        val sample = Ghazal(
            id = 1,
            number = 1,
            title = "الا یا ایها الساقی",
            matla = "الا یا ایها الساقی",
            moodCategory = "عشق",
            themeKey = "hope_renewal",
            beyts = listOf(Beyt("الا یا ایها الساقی", "ادر کاسا و ناولها", "معنی")),
            interpretation = GhazalInterpretation("آغاز", emptyList(), "خلاصه", listOf("۱", "۲", "۳"), "برداشت"),
        )
        val result = service.generateFreshInterpretation(
            apiKey = "   ",
            ghazal = sample,
            selectedTopic = IntentionTopic.SPIRITUAL,
            customIntention = "",
        )
        assertTrue(result is OptionalAiResult.Error)
    }

    @Test
    fun backupTransferUiStateCalculatesProgressAndBusyStateCorrectly() {
        val idle = com.example.viewmodel.BackupTransferUiState()
        assertFalse(idle.isInProgress)
        assertNull(idle.progressFraction)
        assertTrue(idle.includeAudioFiles)
        assertTrue(idle.includeAppSettings)

        val running = idle.copy(
            operation = com.example.viewmodel.BackupOperationType.BACKING_UP,
            processedFiles = 25,
            totalFiles = 100,
        )
        assertTrue(running.isInProgress)
        assertEquals(0.25f, running.progressFraction ?: 0f, 0.001f)

        val restoringManifestOnly = idle.copy(
            operation = com.example.viewmodel.BackupOperationType.RESTORING,
            processedFiles = 0,
            totalFiles = 0,
        )
        assertTrue(restoringManifestOnly.isInProgress)
        assertNull(restoringManifestOnly.progressFraction)
    }

    @Test
    fun scrollToTopThresholdLogicHandlesTopShortAndScrolledStates() {
        // At very top or on non-scrollable short lists: never show
        assertFalse(
            com.example.ui.components.shouldShowScrollToTop(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                canScrollBackward = false,
                minItemIndex = 2,
                fallbackAtPrevIndexOffsetPx = 150,
            ),
        )
        assertFalse(
            com.example.ui.components.shouldShowScrollToTop(
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 80,
                canScrollBackward = true,
                minItemIndex = 2,
                fallbackAtPrevIndexOffsetPx = 150,
            ),
        )
        // Crossed fallback offset on previous item -> show
        assertTrue(
            com.example.ui.components.shouldShowScrollToTop(
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 150,
                canScrollBackward = true,
                minItemIndex = 2,
                fallbackAtPrevIndexOffsetPx = 150,
            ),
        )
        // Crossed minItemIndex -> show
        assertTrue(
            com.example.ui.components.shouldShowScrollToTop(
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0,
                canScrollBackward = true,
                minItemIndex = 2,
                fallbackAtPrevIndexOffsetPx = 150,
            ),
        )
        // ScrollState helper
        assertFalse(
            com.example.ui.components.shouldShowScrollToTopForOffset(
                scrollValuePx = 0,
                canScrollBackward = false,
                minScrollOffsetPx = 300,
            ),
        )
        assertTrue(
            com.example.ui.components.shouldShowScrollToTopForOffset(
                scrollValuePx = 320,
                canScrollBackward = true,
                minScrollOffsetPx = 300,
            ),
        )
    }
}
