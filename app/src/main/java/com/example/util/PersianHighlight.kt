package com.example.util

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.model.Ghazal
import com.example.ui.theme.SearchHighlightBgDark
import com.example.ui.theme.SearchHighlightBgLight
import com.example.ui.theme.SearchHighlightFgDark
import com.example.ui.theme.SearchHighlightFgLight

/**
 * Persian-aware search highlighter that normalizes Arabic/Persian letter variants (ي/ی, ك/ک, آ/ا, ة/ه),
 * diacritics, ZWNJ, and Persian/Latin digits while mapping matched spans accurately back onto the
 * original Persian string indices.
 */
object PersianHighlight {

    fun findNormalizedMatchRanges(original: String, query: String): List<IntRange> {
        val normalizedQuery = PersianNumbers.normalizePersianForSearch(query)
        if (normalizedQuery.isEmpty() || original.isEmpty()) return emptyList()

        val normBuilder = StringBuilder(original.length)
        val origIndexMap = ArrayList<Int>(original.length)
        var lastWasSpace = true // collapse leading whitespace like .trim()

        for (i in original.indices) {
            val ch = original[i]
            // Skip Arabic diacritics and tatweel
            if (ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640') continue

            val mapped: Char = when (ch) {
                'ي', 'ئ', 'ى' -> 'ی'
                'ك' -> 'ک'
                'ة', 'ۀ' -> 'ه'
                'أ', 'إ', 'آ' -> 'ا'
                '\u200C', '\u200D',
                '،', ',', '؛', ';', ':', '!', '؟', '?', '.', '…',
                '«', '»', '"', '\'', '(', ')', '[', ']', '-', '–', '—', '/' -> ' '
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                else -> ch.lowercaseChar()
            }

            if (mapped.isWhitespace()) {
                if (!lastWasSpace) {
                    normBuilder.append(' ')
                    origIndexMap.add(i)
                    lastWasSpace = true
                }
            } else {
                normBuilder.append(mapped)
                origIndexMap.add(i)
                lastWasSpace = false
            }
        }

        // Remove single trailing space if present
        if (normBuilder.isNotEmpty() && normBuilder[normBuilder.length - 1] == ' ') {
            normBuilder.deleteCharAt(normBuilder.length - 1)
            origIndexMap.removeAt(origIndexMap.size - 1)
        }

        val normalizedText = normBuilder.toString()
        if (normalizedText.length < normalizedQuery.length) return emptyList()

        val isMultiWordPhrase = normalizedQuery.contains(' ')
        val ranges = ArrayList<IntRange>()
        var searchFrom = 0
        while (searchFrom <= normalizedText.length - normalizedQuery.length) {
            val idx = normalizedText.indexOf(normalizedQuery, startIndex = searchFrom)
            if (idx < 0) break
            val endNormExclusive = idx + normalizedQuery.length
            val startBoundaryOk = !isMultiWordPhrase || idx == 0 || normalizedText[idx - 1] == ' '
            val endBoundaryOk = !isMultiWordPhrase ||
                endNormExclusive == normalizedText.length ||
                normalizedText[endNormExclusive] == ' '
            if (startBoundaryOk && endBoundaryOk) {
                val origStart = origIndexMap[idx]
                var origEnd = origIndexMap[endNormExclusive - 1]
                // Extend end to include trailing combining diacritics attached to the last matched letter
                while (origEnd + 1 < original.length &&
                    (original[origEnd + 1] in '\u064B'..'\u065F' || original[origEnd + 1] == '\u0670')
                ) {
                    origEnd++
                }
                ranges.add(origStart..origEnd)
                searchFrom = endNormExclusive
            } else {
                searchFrom = idx + 1
            }
        }
        return ranges
    }

    fun buildHighlightedText(
        text: String,
        query: String,
        highlightBackground: Color,
        highlightForeground: Color,
    ): AnnotatedString {
        val ranges = findNormalizedMatchRanges(text, query)
        if (ranges.isEmpty()) return AnnotatedString(text)

        return buildAnnotatedString {
            append(text)
            val style = SpanStyle(
                background = highlightBackground,
                color = highlightForeground,
                fontWeight = FontWeight.Bold,
            )
            ranges.forEach { range ->
                val endExclusive = (range.last + 1).coerceAtMost(text.length)
                if (range.first in 0 until endExclusive) {
                    addStyle(style, start = range.first, end = endExclusive)
                }
            }
        }
    }

    fun countMatchesInGhazal(ghazal: Ghazal, query: String): Int {
        if (query.isBlank()) return 0
        var total = 0
        ghazal.beyts.forEach { beyt ->
            total += findNormalizedMatchRanges(beyt.first, query).size
            total += findNormalizedMatchRanges(beyt.second, query).size
            if (beyt.meaning.isNotBlank()) {
                total += findNormalizedMatchRanges(beyt.meaning, query).size
            }
        }
        val interp = ghazal.interpretation
        total += findNormalizedMatchRanges(interp.openingMeaning, query).size
        interp.verseSections.forEach { sec ->
            total += findNormalizedMatchRanges(sec.title, query).size
            sec.allQuotedBeyts.forEach { qb ->
                total += findNormalizedMatchRanges(qb.first, query).size
                total += findNormalizedMatchRanges(qb.second, query).size
            }
            total += findNormalizedMatchRanges(sec.explanation, query).size
        }
        total += findNormalizedMatchRanges(interp.summaryHeadline, query).size
        interp.summaryBullets.forEach { bullet ->
            total += findNormalizedMatchRanges(bullet, query).size
        }
        total += findNormalizedMatchRanges(interp.personalReflection, query).size
        return total
    }
}

@Composable
fun rememberHighlightedPersianText(
    text: String,
    query: String,
): AnnotatedString {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bg = if (isDark) SearchHighlightBgDark else SearchHighlightBgLight
    val fg = if (isDark) SearchHighlightFgDark else SearchHighlightFgLight
    return remember(text, query, isDark) {
        PersianHighlight.buildHighlightedText(
            text = text,
            query = query,
            highlightBackground = bg,
            highlightForeground = fg,
        )
    }
}
