package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.model.Ghazal
import com.example.ui.theme.AmiriPoemFontFamily

/**
 * Result of measuring a Persian poetic hemistich (مصرع) so it always fits strictly on a single line.
 * [spaceRatio] scales only inter-word spaces (leaving Persian cursive letter joining intact) so
 * larger font sizes remain crisp and readable on one line even at Large / Extra Large text scales.
 */
data class HemistichFit(
    val fontSizeSp: Float,
    val spaceRatio: Float,
)

object SingleLineHemistich {

    private const val COMFORTABLE_SPACE_RATIO = 0.68f
    private const val COMPACT_SPACE_RATIO = 0.56f
    private const val TIGHT_SPACE_RATIO = 0.46f

    /**
     * Preserves the exact underlying text and any existing highlight spans while tightening only
     * space characters (' ') according to [spaceRatio].
     */
    fun applyCompactWordSpacing(
        annotated: AnnotatedString,
        fontSizeSp: Float,
        spaceRatio: Float,
    ): AnnotatedString {
        if (annotated.isEmpty() || spaceRatio >= 0.99f) return annotated
        val spaceStyle = SpanStyle(fontSize = (fontSizeSp * spaceRatio).coerceAtLeast(4f).sp)
        return buildAnnotatedString {
            append(annotated)
            val raw = annotated.text
            var i = 0
            while (i < raw.length) {
                if (raw[i] == ' ') {
                    val start = i
                    while (i < raw.length && raw[i] == ' ') i++
                    addStyle(spaceStyle, start = start, end = i)
                } else {
                    i++
                }
            }
        }
    }

    /**
     * Computes a uniform single-line font size and compact word spacing across all hemistichs of
     * [ghazal] so the poem keeps harmonious rhythm while never wrapping to 2 lines.
     */
    fun computeUniformGhazalFit(
        ghazal: Ghazal,
        maxFontSp: Float,
        minFontSp: Float,
        availableWidthPx: Int,
        textMeasurer: TextMeasurer,
        fontWeight: FontWeight = FontWeight.Bold,
    ): HemistichFit {
        var bestFontSp = maxFontSp
        var bestSpaceRatio = COMFORTABLE_SPACE_RATIO
        for (beyt in ghazal.beyts) {
            val fit1 = fitSingleLine(
                text = beyt.first,
                startFontSp = bestFontSp,
                minFontSp = minFontSp,
                preferredSpaceRatio = bestSpaceRatio,
                fontWeight = fontWeight,
                availableWidthPx = availableWidthPx,
                textMeasurer = textMeasurer,
            )
            bestFontSp = minOf(bestFontSp, fit1.fontSizeSp)
            bestSpaceRatio = minOf(bestSpaceRatio, fit1.spaceRatio)

            val fit2 = fitSingleLine(
                text = beyt.second,
                startFontSp = bestFontSp,
                minFontSp = minFontSp,
                preferredSpaceRatio = bestSpaceRatio,
                fontWeight = fontWeight,
                availableWidthPx = availableWidthPx,
                textMeasurer = textMeasurer,
            )
            bestFontSp = minOf(bestFontSp, fit2.fontSizeSp)
            bestSpaceRatio = minOf(bestSpaceRatio, fit2.spaceRatio)
            if (bestFontSp <= minFontSp && bestSpaceRatio <= TIGHT_SPACE_RATIO) break
        }
        return HemistichFit(fontSizeSp = bestFontSp, spaceRatio = bestSpaceRatio)
    }

    /**
     * Measures [text] and returns the largest font size (<= [startFontSp]) and cleanest inter-word
     * space ratio that strictly fits on ONE line inside [availableWidthPx] with zero wrapping or
     * clipping. Tightens inter-word spacing first so Large font stays genuinely large on one line.
     */
    fun fitSingleLine(
        text: String,
        startFontSp: Float,
        minFontSp: Float,
        preferredSpaceRatio: Float = COMFORTABLE_SPACE_RATIO,
        fontWeight: FontWeight = FontWeight.Bold,
        availableWidthPx: Int,
        textMeasurer: TextMeasurer,
    ): HemistichFit {
        if (text.isBlank()) {
            return HemistichFit(fontSizeSp = startFontSp, spaceRatio = preferredSpaceRatio)
        }
        val safeWidthPx = (availableWidthPx - 6).coerceAtLeast(1)
        val rawAnnotated = AnnotatedString(text)

        // First try keeping full startFontSp by progressively tightening inter-word spaces.
        val ratiosToTry = buildList {
            add(preferredSpaceRatio.coerceIn(TIGHT_SPACE_RATIO, COMFORTABLE_SPACE_RATIO))
            if (preferredSpaceRatio > COMPACT_SPACE_RATIO) add(COMPACT_SPACE_RATIO)
            if (preferredSpaceRatio > TIGHT_SPACE_RATIO) add(TIGHT_SPACE_RATIO)
        }
        for (ratio in ratiosToTry) {
            if (fitsOnOneLine(rawAnnotated, startFontSp, ratio, fontWeight, safeWidthPx, textMeasurer)) {
                return HemistichFit(fontSizeSp = startFontSp, spaceRatio = ratio)
            }
        }

        // If still wider than one line at tight word spacing, gently step down font size until it fits.
        var candidate = (startFontSp - 0.5f).coerceAtLeast(minFontSp)
        while (candidate > minFontSp) {
            if (fitsOnOneLine(rawAnnotated, candidate, TIGHT_SPACE_RATIO, fontWeight, safeWidthPx, textMeasurer)) {
                return HemistichFit(fontSizeSp = candidate, spaceRatio = TIGHT_SPACE_RATIO)
            }
            candidate = (candidate - 0.5f).coerceAtLeast(minFontSp)
        }
        return HemistichFit(fontSizeSp = minFontSp, spaceRatio = TIGHT_SPACE_RATIO)
    }

    private fun fitsOnOneLine(
        rawAnnotated: AnnotatedString,
        fontSp: Float,
        spaceRatio: Float,
        fontWeight: FontWeight,
        safeWidthPx: Int,
        textMeasurer: TextMeasurer,
    ): Boolean {
        val compact = applyCompactWordSpacing(rawAnnotated, fontSp, spaceRatio)
        val layout = textMeasurer.measure(
            text = compact,
            style = TextStyle(
                fontFamily = AmiriPoemFontFamily,
                fontSize = fontSp.sp,
                fontWeight = fontWeight,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
        return layout.size.width <= safeWidthPx && !layout.hasVisualOverflow
    }
}
