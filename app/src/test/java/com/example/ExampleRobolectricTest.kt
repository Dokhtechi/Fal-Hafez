package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioSourceType
import com.example.audio.BatchDownloadStatus
import com.example.audio.GhazalAudioRepository
import com.example.audio.GhazalBatchDownloader
import com.example.data.HafezLocalRepository
import com.example.data.NetworkChecker
import com.example.data.OfflineIntentionRuleEngine
import com.example.model.IntentionTopic
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Persian label`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("فال حافظ", appName)
        assertEquals(4, IntentionTopic.entries.size)
        assertEquals("spiritual", IntentionTopic.SPIRITUAL.id)
        assertEquals("عشق و پیوند با خدا", IntentionTopic.SPIRITUAL.persianTitle)
        assertEquals("عشق و پیوند با خدا", IntentionTopic.SPIRITUAL.shortLabel)
        assertEquals("عشق و پیوند با خدا", context.getString(R.string.intention_spiritual))
    }

    @Test
    fun `offline divan loads all 495 ghazals with unique ids and complete 4-part interpretations`() = runTest(timeout = 60.seconds) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = HafezLocalRepository(context)
        val ghazals = repo.getAllGhazals()

        assertEquals(495, ghazals.size)
        assertEquals(495, ghazals.map { it.id }.toSet().size)
        assertEquals(495, ghazals.map { it.number }.toSet().size)

        var totalBeyts = 0
        ghazals.forEach { ghazal ->
            assertTrue("Ghazal ${ghazal.number} must have beyts", ghazal.beyts.isNotEmpty())
            ghazal.beyts.forEachIndexed { idx, beyt ->
                totalBeyts++
                assertTrue(
                    "Ghazal ${ghazal.id} beyt $idx must have direct non-blank meaning",
                    beyt.meaning.isNotBlank(),
                )
                val resolved = ghazal.resolveBeytMeaning(idx)
                assertTrue("Ghazal ${ghazal.number} beyt $idx resolved meaning", resolved.text.isNotBlank())
                assertTrue("Ghazal ${ghazal.id} beyt $idx must have detailed meaning", resolved.isDetailed)
            }
            assertTrue("Ghazal ${ghazal.number} openingMeaning", ghazal.interpretation.openingMeaning.isNotBlank())
            assertTrue("Ghazal ${ghazal.number} verseSections", ghazal.interpretation.verseSections.size >= 3)
            ghazal.interpretation.verseSections.forEachIndexed { secIdx, sec ->
                assertTrue("Ghazal ${ghazal.number} section $secIdx title", sec.title.isNotBlank())
                assertTrue("Ghazal ${ghazal.number} section $secIdx quotedFirst", sec.quotedFirst.isNotBlank())
                assertTrue("Ghazal ${ghazal.number} section $secIdx quotedSecond", sec.quotedSecond.isNotBlank())
                assertTrue("Ghazal ${ghazal.number} section $secIdx allQuotedBeyts", sec.allQuotedBeyts.isNotEmpty())
                assertTrue("Ghazal ${ghazal.number} section $secIdx explanation", sec.explanation.isNotBlank())
            }
            assertTrue("Ghazal ${ghazal.number} summaryHeadline", ghazal.interpretation.summaryHeadline.isNotBlank())
            assertEquals("Ghazal ${ghazal.number} summaryBullets", 3, ghazal.interpretation.summaryBullets.size)
            assertTrue("Ghazal ${ghazal.number} personalReflection", ghazal.interpretation.personalReflection.isNotBlank())

            IntentionTopic.entries.forEach { topic ->
                val note = OfflineIntentionRuleEngine.buildIntentionNote(ghazal, topic)
                assertTrue("Ghazal ${ghazal.number} intention ${topic.id}", note.isNotBlank())
            }
        }
        assertEquals(4079, totalBeyts)

        // Verify Ghazal 65 loads all 7 beyts and valid verse sections (including multi-beyt quotes when present)
        val g65 = ghazals.first { it.number == 65 }
        assertEquals(7, g65.beyts.size)
        assertTrue(g65.interpretation.verseSections.size >= 3)
        assertTrue(g65.interpretation.verseSections.all { it.allQuotedBeyts.isNotEmpty() })
        if (g65.interpretation.verseSections.any { it.quotedBeyts.isNotEmpty() }) {
            assertEquals(7, g65.interpretation.verseSections.sumOf { it.allQuotedBeyts.size })
        }

        // Verify in-memory cache returns exact cached list on repeat calls
        assertTrue(repo.getAllGhazals() === ghazals)

        // Verify recent history avoids immediate repeats
        val history = mutableListOf<Int>()
        repeat(15) {
            val drawn = repo.pickRandomGhazal(ghazals, history)
            assertTrue("Should not repeat recent ghazals", drawn.id !in history)
            history.add(drawn.id)
        }

        // Verify normalized Persian search works with Arabic yeh/kaf, Persian digits, and beyt meanings
        val foundYusuf = repo.searchGhazals(ghazals, "يوسف")
        assertTrue(foundYusuf.any { it.number == 184 })

        val foundByPersianNumber = repo.searchGhazals(ghazals, "۴۷۰")
        assertTrue(foundByPersianNumber.any { it.number == 470 })

        val foundInMeaning = repo.searchGhazals(ghazals, "آرامش")
        assertTrue(foundInMeaning.isNotEmpty())

        // Verify adjacent two-word phrase search ("صوفی بیا") ONLY matches adjacent pair, not separate occurrences
        val foundSufiBia = repo.searchGhazals(ghazals, "صوفی بیا")
        assertTrue("Expected at least one ghazal with adjacent 'صوفی بیا'", foundSufiBia.isNotEmpty())
        assertTrue(
            "All results for 'صوفی بیا' must contain the exact adjacent pair",
            foundSufiBia.all { g ->
                val allLines = listOf(g.title, g.moodCategory) +
                    g.beyts.flatMap { listOf(it.first, it.second, it.meaning) }
                allLines.any { line ->
                    val norm = com.example.util.PersianNumbers.normalizePersianForSearch(line)
                    Regex("(^| )صوفی بیا($| )").containsMatchIn(norm)
                }
            },
        )
    }

    @Test
    fun `audio repository rejects mismatched Ganjoor numbering and verifies exact matla match`() = runTest(timeout = 60.seconds) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localRepo = HafezLocalRepository(context)
        val ghazals = localRepo.getAllGhazals()
        val yusufGhazal = ghazals.first { it.number == 184 } // یوسف گم‌گشته بازآید به کنعان غم مخور

        // Ganjoor sh184 is a DIFFERENT ghazal (دوش دیدم که ملایک در میخانه زدند) — MUST BE REJECTED!
        val wrongGanjoorSh184 = JSONObject(
            """
            {
              "id": 2314,
              "fullUrl": "/hafez/ghazal/sh184",
              "plainText": "دوش دیدم که ملایک در میخانه زدند\nگل آدم بسرشتند و به پیمانه زدند",
              "recitations": [
                {
                  "audioArtist": "علی موسوی گرمارودی",
                  "mp3Url": "http://i.ganjoor.net/a2/wrong184.mp3"
                }
              ]
            }
            """.trimIndent(),
        )
        assertFalse(GhazalAudioRepository.doesGanjoorPoemMatchGhazal(yusufGhazal, wrongGanjoorSh184))

        // Ganjoor sh255 is the EXACT matching ghazal (یوسف گمگشته...) — MUST BE ACCEPTED!
        val correctGanjoorSh255 = JSONObject(
            """
            {
              "id": 2385,
              "fullUrl": "/hafez/ghazal/sh255",
              "plainText": "یوسف گمگشته بازآید به کنعان غم مخور\nکلبه احزان شود روزی گلستان غم مخور",
              "recitations": [
                {
                  "audioArtist": "فریدون فرح‌اندوز",
                  "audioTitle": "غزل ۲۵۵",
                  "mp3Url": "http://i.ganjoor.net/a2/1001.mp3"
                },
                {
                  "audioArtist": "علی موسوی گرمارودی",
                  "audioTitle": "خوانش غزل ۲۵۵",
                  "mp3Url": "http://i.ganjoor.net/a2/2001.mp3"
                }
              ]
            }
            """.trimIndent(),
        )
        assertTrue(GhazalAudioRepository.doesGanjoorPoemMatchGhazal(yusufGhazal, correctGanjoorSh255))

        val resolved = GhazalAudioRepository.extractBestRecitationFromGanjoorPoem(yusufGhazal, correctGanjoorSh255)
        assertNotNull(resolved)
        assertEquals(AudioSourceType.GANJOOR_GARMAROUDI, resolved!!.sourceType)
        assertTrue(resolved.isGarmaroudiVoice)
        assertEquals("https://i.ganjoor.net/a2/2001.mp3", resolved.uriOrPath)

        // Verify search result matching picks exact candidate and ignores unrelated poems
        val searchJson = """
            [
              {
                "id": 2314,
                "fullUrl": "/hafez/ghazal/sh184",
                "plainText": "دوش دیدم که ملایک در میخانه زدند\nگل آدم بسرشتند و به پیمانه زدند"
              },
              {
                "id": 2385,
                "fullUrl": "/hafez/ghazal/sh255",
                "plainText": "یوسف گمگشته بازآید به کنعان غم مخور\nکلبه احزان شود روزی گلستان غم مخور"
              }
            ]
        """.trimIndent()
        val candidate = GhazalAudioRepository.findVerifiedPoemCandidateInSearchJson(yusufGhazal, searchJson)
        assertNotNull(candidate)
        assertEquals(2385, candidate!!.poemId)
        assertEquals("/hafez/ghazal/sh255", candidate.fullUrl)

        // Verify isolated offline storage rejects corrupted/unverified files and supports delete/clear
        val audioRepo = GhazalAudioRepository(context, NetworkChecker(context))
        val offlineDir = File(context.filesDir, "hafez_audio_offline").apply { mkdirs() }
        val tinyCorruptFile = File(offlineDir, "ghazal_184.mp3")
        tinyCorruptFile.writeBytes(ByteArray(100)) // Too small -> rejected
        assertNull(audioRepo.findVerifiedOfflineAudio(yusufGhazal))

        // Write valid size + matching metadata -> verified offline!
        tinyCorruptFile.writeBytes(ByteArray(16_384) { 1 })
        val metaFile = File(offlineDir, "ghazal_184.meta.json")
        metaFile.writeText(
            JSONObject().apply {
                put("ghazalId", yusufGhazal.id)
                put("ghazalNumber", yusufGhazal.number)
                put("matlaKey", GhazalAudioRepository.computeMatlaKey(yusufGhazal))
                put("narratorName", "استاد علی موسوی گرمارودی")
                put("sourceLabel", "گنجور · استاد گرمارودی")
                put("isGarmaroudiVoice", true)
            }.toString(),
            Charsets.UTF_8,
        )
        val offlineFound = audioRepo.findVerifiedOfflineAudio(yusufGhazal)
        assertNotNull(offlineFound)
        assertTrue(offlineFound!!.isLocalOfflineFile)
        assertEquals(1, audioRepo.getOfflineCacheStats().downloadedCount)

        // Different ghazal must NOT receive ghazal 184's file
        val otherGhazal = ghazals.first { it.number == 1 }
        assertNull(audioRepo.findVerifiedOfflineAudio(otherGhazal))

        // Delete & verify clean removal
        assertTrue(audioRepo.deleteOfflineAudio(yusufGhazal))
        assertNull(audioRepo.findVerifiedOfflineAudio(yusufGhazal))
        assertEquals(0, audioRepo.getOfflineCacheStats().downloadedCount)
    }

    @Test
    fun `batch downloader tracks pre-cached verified files and detects completion cleanly`() = runTest(timeout = 60.seconds) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localRepo = HafezLocalRepository(context)
        val ghazals = localRepo.getAllGhazals()
        val firstTwo = ghazals.sortedBy { it.number }.take(2)

        val networkChecker = NetworkChecker(context)
        val audioRepo = GhazalAudioRepository(context, networkChecker)
        context.filesDir.mkdirs()
        audioRepo.clearAllOfflineAudio()
        assertTrue(audioRepo.hasSufficientFreeStorage(minRequiredBytes = 1024L))

        val offlineDir = File(context.filesDir, "hafez_audio_offline").apply { mkdirs() }
        firstTwo.forEach { g ->
            File(offlineDir, "ghazal_${g.number}.mp3").writeBytes(ByteArray(16_384) { 2 })
            File(offlineDir, "ghazal_${g.number}.meta.json").writeText(
                JSONObject().apply {
                    put("ghazalId", g.id)
                    put("ghazalNumber", g.number)
                    put("matlaKey", GhazalAudioRepository.computeMatlaKey(g))
                    put("narratorName", "استاد علی موسوی گرمارودی")
                    put("sourceLabel", "گنجور · استاد گرمارودی")
                    put("isGarmaroudiVoice", true)
                }.toString(),
                Charsets.UTF_8,
            )
        }

        val batchDownloader = GhazalBatchDownloader(
            repository = audioRepo,
            networkChecker = networkChecker,
            scope = this,
        )

        // Refresh stats against full 495 divan -> 2 downloaded, IDLE
        batchDownloader.refreshStats(totalGhazalsCount = 495)
        awaitCondition(timeoutMs = 10_000L) {
            batchDownloader.state.value.downloadedCount == 2 &&
                batchDownloader.state.value.totalCount == 495
        }
        assertEquals(2, batchDownloader.state.value.downloadedCount)
        assertEquals(495, batchDownloader.state.value.totalCount)
        assertEquals(BatchDownloadStatus.IDLE, batchDownloader.state.value.status)

        // Refresh stats against subset of 2 -> transitions cleanly to COMPLETED
        batchDownloader.refreshStats(totalGhazalsCount = 2)
        awaitCondition(timeoutMs = 10_000L) {
            batchDownloader.state.value.status == BatchDownloadStatus.COMPLETED
        }
        assertEquals(BatchDownloadStatus.COMPLETED, batchDownloader.state.value.status)
        assertTrue(batchDownloader.state.value.isCompleteOnDisk)

        // Cleanup
        audioRepo.clearAllOfflineAudio()
    }

    @Test
    fun backupManifestRoundTripPreservesPreferencesAndAudioStats() {
        val originalPrefs = com.example.data.UserLocalPreferences(
            favoriteGhazalIds = setOf(1, 42, 184),
            optionalGeminiApiKey = "test-key-123",
            fontScaleMultiplier = 1.20f,
            recentDrawnIds = listOf(10, 42, 184),
            themeMode = com.example.data.AppThemeMode.DARK,
        )
        val json = com.example.data.UserPreferencesRepository.serializeBackupManifestJson(
            prefs = originalPrefs,
            audioCount = 12,
            audioTotalBytes = 4_500_000L,
            createdAtMillis = 1_765_000_000_000L,
        )
        val parsed = com.example.data.UserPreferencesRepository.parseBackupManifestJson(json)
        assertNotNull("Parsed backup manifest must not be null", parsed)
        assertEquals(12, parsed!!.audioCount)
        assertEquals(4_500_000L, parsed.audioTotalBytes)
        assertEquals(setOf(1, 42, 184), parsed.preferences.favoriteGhazalIds)
        assertEquals(com.example.data.AppThemeMode.DARK, parsed.preferences.themeMode)
        assertEquals(1.20f, parsed.preferences.fontScaleMultiplier, 0.001f)
        assertEquals(listOf(10, 42, 184), parsed.preferences.recentDrawnIds)
        assertEquals("test-key-123", parsed.preferences.optionalGeminiApiKey)
    }

    private fun TestScope.awaitCondition(
        timeoutMs: Long = 10_000L,
        pollIntervalMs: Long = 25L,
        condition: () -> Boolean,
    ) {
        val deadline = System.nanoTime() + timeoutMs * 1_000_000L
        while (true) {
            testScheduler.advanceUntilIdle()
            if (condition() || System.nanoTime() >= deadline) {
                break
            }
            Thread.sleep(pollIntervalMs)
        }
        testScheduler.advanceUntilIdle()
    }
}
