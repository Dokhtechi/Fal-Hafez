package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.Beyt
import com.example.model.Ghazal
import com.example.model.GhazalInterpretation
import com.example.model.QuotedBeyt
import com.example.model.VerseInterpretationSection
import com.example.util.PersianNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "HafezLocalRepository"
private val DIVAN_ASSET_FILES = listOf("hafez_divan_all.json")

class HafezLocalRepository(
    private val context: Context,
) {
    private val loadMutex = Mutex()

    @Volatile
    private var cachedGhazals: List<Ghazal>? = null

    @Volatile
    private var cachedSearchIndex: Map<Int, String> = emptyMap()

    suspend fun getAllGhazals(): List<Ghazal> {
        cachedGhazals?.let { return it }
        return loadMutex.withLock {
            cachedGhazals?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val seenIds = HashSet<Int>()
                val seenNumbers = HashSet<Int>()
                val merged = ArrayList<Ghazal>(500)

                for (assetName in DIVAN_ASSET_FILES) {
                    val batch = runCatching {
                        val jsonText = context.assets.open(assetName)
                            .bufferedReader(Charsets.UTF_8)
                            .use { it.readText() }
                        parseGhazalsJson(jsonText)
                    }.onFailure { err ->
                        Log.e(TAG, "Failed to read local Divan asset $assetName", err)
                    }.getOrNull().orEmpty()

                    for (ghazal in batch) {
                        if (ghazal.id > 0 && seenIds.add(ghazal.id) && seenNumbers.add(ghazal.number)) {
                            merged.add(ghazal)
                        }
                    }
                }

                val result = if (merged.isNotEmpty()) {
                    merged.sortedBy { it.number }
                } else {
                    listOf(emergencyFallbackGhazal())
                }
                cachedSearchIndex = buildSearchIndex(result)
                cachedGhazals = result
                result
            }
        }
    }

    /**
     * Picks a random ghazal while avoiding recently drawn ghazals in [recentIds].
     * Guarantees no immediate repetition when more than one ghazal exists.
     */
    fun pickRandomGhazal(
        allGhazals: List<Ghazal>,
        recentIds: List<Int> = emptyList(),
    ): Ghazal {
        if (allGhazals.isEmpty()) return emergencyFallbackGhazal()
        if (allGhazals.size == 1) return allGhazals.first()

        val recentSet = recentIds.toSet()
        val unseenCandidates = allGhazals.filter { it.id !in recentSet }
        if (unseenCandidates.isNotEmpty()) {
            return unseenCandidates.random()
        }

        // Fallback if recent history covers all ghazals: avoid at least the most recent few,
        // and strictly never repeat the immediately previous ghazal.
        val lastId = recentIds.lastOrNull()
        val tailExclude = recentIds.takeLast((allGhazals.size / 3).coerceAtLeast(1)).toSet()
        val softerCandidates = allGhazals.filter { it.id !in tailExclude }
        if (softerCandidates.isNotEmpty()) {
            return softerCandidates.random()
        }

        val nonImmediate = allGhazals.filter { it.id != lastId }
        return (nonImmediate.ifEmpty { allGhazals }).random()
    }

    fun searchGhazals(allGhazals: List<Ghazal>, query: String): List<Ghazal> {
        val normalizedQuery = PersianNumbers.normalizePersianForSearch(query)
        if (normalizedQuery.isEmpty()) return allGhazals
        val isMultiWord = normalizedQuery.contains(' ')
        val index = cachedSearchIndex

        val matched = allGhazals.filter { ghazal ->
            val blob = index[ghazal.id] ?: buildNormalizedSearchBlob(ghazal)
            containsQuery(blob, normalizedQuery, isMultiWord)
        }

        if (!isMultiWord) return matched

        // Rank ghazals where the exact adjacent phrase appears in the poem verses ahead of meaning-only matches
        return matched.sortedByDescending { ghazal ->
            val poemBlob = buildPoemOnlyBlob(ghazal)
            if (containsQuery(poemBlob, normalizedQuery, isMultiWord = true)) 1 else 0
        }
    }

    private fun containsQuery(blob: String, normalizedQuery: String, isMultiWord: Boolean): Boolean {
        if (!isMultiWord) return blob.contains(normalizedQuery)
        var searchFrom = 0
        while (searchFrom <= blob.length - normalizedQuery.length) {
            val idx = blob.indexOf(normalizedQuery, startIndex = searchFrom)
            if (idx < 0) return false
            val endExclusive = idx + normalizedQuery.length
            val startBoundaryOk = idx == 0 || blob[idx - 1] == ' ' || blob[idx - 1] == '\n'
            val endBoundaryOk = endExclusive == blob.length ||
                blob[endExclusive] == ' ' ||
                blob[endExclusive] == '\n'
            if (startBoundaryOk && endBoundaryOk) return true
            searchFrom = idx + 1
        }
        return false
    }

    private fun buildPoemOnlyBlob(ghazal: Ghazal): String = buildString {
        append(PersianNumbers.normalizePersianForSearch(ghazal.title))
        for (beyt in ghazal.beyts) {
            append('\n')
            append(PersianNumbers.normalizePersianForSearch(beyt.first))
            append('\n')
            append(PersianNumbers.normalizePersianForSearch(beyt.second))
        }
    }

    private fun buildSearchIndex(ghazals: List<Ghazal>): Map<Int, String> {
        val index = HashMap<Int, String>(ghazals.size)
        for (ghazal in ghazals) {
            index[ghazal.id] = buildNormalizedSearchBlob(ghazal)
        }
        return index
    }

    private fun buildNormalizedSearchBlob(ghazal: Ghazal): String = buildString {
        append(ghazal.number)
        append('\n')
        append(PersianNumbers.normalizePersianForSearch(ghazal.title))
        append('\n')
        append(PersianNumbers.normalizePersianForSearch(ghazal.moodCategory))
        for (beyt in ghazal.beyts) {
            append('\n')
            append(PersianNumbers.normalizePersianForSearch(beyt.first))
            append('\n')
            append(PersianNumbers.normalizePersianForSearch(beyt.second))
            if (beyt.meaning.isNotBlank()) {
                append('\n')
                append(PersianNumbers.normalizePersianForSearch(beyt.meaning))
            }
        }
    }

    private fun parseGhazalsJson(jsonText: String): List<Ghazal> {
        val rootArray = JSONArray(jsonText)
        val result = ArrayList<Ghazal>(rootArray.length())
        for (i in 0 until rootArray.length()) {
            val item = rootArray.optJSONObject(i) ?: continue
            result.add(parseSingleGhazal(item))
        }
        return result
    }

    private fun parseSingleGhazal(obj: JSONObject): Ghazal {
        val beytsArray = obj.optJSONArray("beyts") ?: JSONArray()
        val beyts = buildList {
            for (i in 0 until beytsArray.length()) {
                val b = beytsArray.optJSONObject(i) ?: continue
                add(
                    Beyt(
                        first = b.optString("first", "").trim(),
                        second = b.optString("second", "").trim(),
                        meaning = b.optString("meaning", "").trim(),
                    ),
                )
            }
        }

        val interpObj = obj.optJSONObject("interpretation") ?: JSONObject()
        val sectionsArray = interpObj.optJSONArray("verseSections") ?: JSONArray()
        val sections = buildList {
            for (i in 0 until sectionsArray.length()) {
                val sec = sectionsArray.optJSONObject(i) ?: continue
                val quotedBeytsArray = sec.optJSONArray("quotedBeyts")
                val parsedQuotedBeyts = buildList {
                    if (quotedBeytsArray != null) {
                        for (qIdx in 0 until quotedBeytsArray.length()) {
                            val qb = quotedBeytsArray.optJSONObject(qIdx) ?: continue
                            val first = qb.optString("first", "").trim()
                            val second = qb.optString("second", "").trim()
                            if (first.isNotEmpty() || second.isNotEmpty()) {
                                add(QuotedBeyt(first = first, second = second))
                            }
                        }
                    }
                }
                val combinedQuote = sec.optString("quote", "").trim()
                    .ifEmpty { sec.optString("verses", "").trim() }
                val quoteParts = if (combinedQuote.isNotEmpty()) {
                    combinedQuote.split("/", limit = 2).map { it.trim() }
                } else {
                    emptyList()
                }
                val quotedFirst = sec.optString("quotedFirst", "").trim()
                    .ifEmpty { parsedQuotedBeyts.firstOrNull()?.first.orEmpty() }
                    .ifEmpty { quoteParts.getOrNull(0).orEmpty() }
                val quotedSecond = sec.optString("quotedSecond", "").trim()
                    .ifEmpty { parsedQuotedBeyts.firstOrNull()?.second.orEmpty() }
                    .ifEmpty { quoteParts.getOrNull(1).orEmpty() }
                val explanation = sec.optString("explanation", "").trim()
                    .ifEmpty { sec.optString("meaning", "").trim() }
                val title = sec.optString("title", "").trim()
                    .ifEmpty { "تعبیر بیت کلیدی" }
                add(
                    VerseInterpretationSection(
                        number = sec.optInt("number", i + 1),
                        title = title,
                        quotedFirst = quotedFirst,
                        quotedSecond = quotedSecond,
                        explanation = explanation,
                        quotedBeyts = parsedQuotedBeyts,
                    ),
                )
            }
        }

        val bulletsArray = interpObj.optJSONArray("summaryBullets") ?: JSONArray()
        val bullets = buildList {
            for (i in 0 until bulletsArray.length()) {
                val line = bulletsArray.optString(i, "").trim()
                if (line.isNotEmpty()) add(line)
            }
        }

        val notesObj = obj.optJSONObject("intentionNotes")
        val intentionNotes = buildMap {
            if (notesObj != null) {
                val keys = notesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = notesObj.optString(key, "").trim()
                    if (value.isNotEmpty()) put(key, value)
                }
            }
        }

        return Ghazal(
            id = obj.optInt("id", 0),
            number = obj.optInt("number", 0),
            title = obj.optString("title", "").trim(),
            matla = obj.optString("matla", "").trim(),
            moodCategory = obj.optString("moodCategory", "امید و آرامش").trim(),
            themeKey = obj.optString("themeKey", "hope_renewal").trim(),
            beyts = beyts,
            interpretation = GhazalInterpretation(
                openingMeaning = interpObj.optString("openingMeaning", "").trim(),
                verseSections = sections,
                summaryHeadline = interpObj.optString("summaryHeadline", "").trim(),
                summaryBullets = bullets,
                personalReflection = interpObj.optString("personalReflection", "").trim(),
            ),
            intentionNotes = intentionNotes,
        )
    }

    private fun emergencyFallbackGhazal(): Ghazal = Ghazal(
        id = 184,
        number = 184,
        title = "یوسف گم‌گشته بازآید به کنعان غم مخور",
        matla = "یوسف گم‌گشته بازآید به کنعان غم مخور / کلبه احزان شود روزی گلستان غم مخور",
        moodCategory = "بشارت و بازگشت امید",
        themeKey = "hope_renewal",
        beyts = listOf(
            Beyt(
                first = "یوسف گم‌گشته بازآید به کنعان غم مخور",
                second = "کلبه احزان شود روزی گلستان غم مخور",
                meaning = "یوسف گم‌گشته سرانجام به کنعان بازمی‌گردد و کلبهٔ اندوه روزی دوباره گلستان می‌شود؛ پس غم به دل راه مده.",
            ),
            Beyt(
                first = "ای دل غمدیده حالت به شود دل بد مکن",
                second = "وین سر شوریده بازآید به سامان غم مخور",
                meaning = "ای دل غمدیده، حالت بهتر خواهد شد و این آشفتگی دوباره به نظم و آرامش بازمی‌گردد؛ بد به دل راه مده.",
            ),
            Beyt(
                first = "دور گردون گر دو روزی بر مراد ما نرفت",
                second = "دائما یکسان نباشد حال دوران غم مخور",
                meaning = "اگر روزگار مدتی بر وفق مراد ما نگذشت نگران نباش، زیرا اوضاع زمانه هرگز یکسان نمی‌ماند.",
            ),
            Beyt(
                first = "گرچه منزل بس خطرناک است و مقصد بس بعید",
                second = "هیچ راهی نیست کان را نیست پایان غم مخور",
                meaning = "هرچند مسیر دشوار و مقصد دور می‌نماید، اما هیچ راهی بی‌انتها نیست و این سختی نیز به پایان می‌رسد.",
            ),
            Beyt(
                first = "حافظا در کنج فقر و خلوت شب‌های تار",
                second = "تا بود وردت دعا و درس قرآن غم مخور",
                meaning = "ای حافظ، در گوشهٔ قناعت و شب‌های تاریک، تا وقتی با دعا و قرآن مأنوسی هیچ غمی به دل راه مده.",
            ),
        ),
        interpretation = GhazalInterpretation(
            openingMeaning = "این غزل مژدهٔ بازگشت امید، پایان سختی و گشایش پس از صبر است؛ آنچه نگرانش هستی به سامان می‌رسد.",
            verseSections = listOf(
                VerseInterpretationSection(
                    number = 1,
                    title = "بازگشت امید و آرامش",
                    quotedFirst = "ای دل غمدیده حالت به شود دل بد مکن",
                    quotedSecond = "وین سر شوریده بازآید به سامان غم مخور",
                    explanation = "پریشانی این روزها گذراست و نظم و آرامش دوباره به زندگی‌ات بازمی‌گردد.",
                ),
            ),
            summaryHeadline = "غم به دل راه نده؛ روزهای سخت رو به پایان است و گشایش در راه است.",
            summaryBullets = listOf(
                "با صبر و تدبیر منتظر چرخش خوشایند روزگار باش.",
                "از تصمیم مهم خود صرفاً به خاطر سختی راه دست نکش.",
                "اصالت، دعا و آرامش درونی را بر حاشیه‌ها و مادیات مقدم بدار.",
            ),
            personalReflection = "این غزل دلگرمی روشنی است که به تو می‌گوید هیچ راه سختی بی‌انتها نیست و امید تو به ثمر خواهد نشست.",
        ),
    )
}
