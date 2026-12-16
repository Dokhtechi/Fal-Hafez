package com.example.model

enum class IntentionTopic(
    val id: String,
    val persianTitle: String,
    val shortLabel: String,
) {
    CAREER(
        id = "career",
        persianTitle = "آینده شغلی و دوران بازنشستگی",
        shortLabel = "شغلی و بازنشستگی",
    ),
    FINANCE(
        id = "finance",
        persianTitle = "وضعیت مالی و تصمیم‌های اقتصادی",
        shortLabel = "مالی و اقتصادی",
    ),
    FAMILY(
        id = "family",
        persianTitle = "مسائل خانوادگی و عاطفی",
        shortLabel = "خانوادگی و عاطفی",
    ),
    SPIRITUAL(
        id = "spiritual",
        persianTitle = "عشق و پیوند با خدا",
        shortLabel = "عشق و پیوند با خدا",
    ),
}

data class Beyt(
    val first: String,
    val second: String,
    val meaning: String = "",
)

data class ResolvedBeytMeaning(
    val text: String,
    val isDetailed: Boolean,
)

data class QuotedBeyt(
    val first: String,
    val second: String,
)

data class VerseInterpretationSection(
    val number: Int,
    val title: String,
    val quotedFirst: String,
    val quotedSecond: String,
    val explanation: String,
    val quotedBeyts: List<QuotedBeyt> = emptyList(),
) {
    val allQuotedBeyts: List<QuotedBeyt>
        get() = when {
            quotedBeyts.isNotEmpty() -> quotedBeyts
            quotedFirst.isNotBlank() || quotedSecond.isNotBlank() ->
                listOf(QuotedBeyt(first = quotedFirst, second = quotedSecond))
            else -> emptyList()
        }
}

data class GhazalInterpretation(
    val openingMeaning: String,
    val verseSections: List<VerseInterpretationSection>,
    val summaryHeadline: String,
    val summaryBullets: List<String>,
    val personalReflection: String,
)

data class Ghazal(
    val id: Int,
    val number: Int,
    val title: String,
    val matla: String,
    val moodCategory: String,
    val themeKey: String,
    val beyts: List<Beyt>,
    val interpretation: GhazalInterpretation,
    val intentionNotes: Map<String, String> = emptyMap(),
) {
    fun resolveBeytMeaning(beytIndex: Int): ResolvedBeytMeaning {
        val beyt = beyts.getOrNull(beytIndex)
            ?: return ResolvedBeytMeaning(
                text = interpretation.openingMeaning.ifBlank {
                    "برای درک پیام این غزل، بخش «تعبیر و پیام غزل» در پایین را مطالعه کنید."
                },
                isDetailed = false,
            )

        if (beyt.meaning.isNotBlank()) {
            return ResolvedBeytMeaning(text = beyt.meaning.trim(), isDetailed = true)
        }

        val normFirst = normalizeForVerseMatch(beyt.first)
        val normSecond = normalizeForVerseMatch(beyt.second)
        val matchedSection = interpretation.verseSections.firstOrNull { sec ->
            sec.allQuotedBeyts.any { q ->
                normalizeForVerseMatch(q.first) == normFirst &&
                    normalizeForVerseMatch(q.second) == normSecond
            }
        }
        if (matchedSection != null && matchedSection.explanation.isNotBlank()) {
            return ResolvedBeytMeaning(text = matchedSection.explanation.trim(), isDetailed = true)
        }

        val fallbackMood = moodCategory.ifBlank { "امید و آرامش" }
        return ResolvedBeytMeaning(
            text = "معنی تفصیلی این بیت در مرحلهٔ تکمیل بعدی افزوده می‌شود. مضمون کلی این غزل پیرامون «$fallbackMood» است؛ برای خواندن پیام کامل آن می‌توانید بخش «تعبیر و پیام غزل» در پایین را ببینید.",
            isDetailed = false,
        )
    }
}

private fun normalizeForVerseMatch(raw: String): String {
    if (raw.isBlank()) return ""
    val sb = StringBuilder(raw.length)
    var lastWasSpace = true
    for (ch in raw) {
        if (ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640' || ch == '\u200C') continue
        val mapped = when (ch) {
            'ي', 'ئ', 'ى' -> 'ی'
            'ك' -> 'ک'
            'ة', 'ۀ' -> 'ه'
            'أ', 'إ', 'آ' -> 'ا'
            else -> ch
        }
        if (mapped.isWhitespace()) {
            if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        } else {
            sb.append(mapped)
            lastWasSpace = false
        }
    }
    return sb.toString().trim()
}
