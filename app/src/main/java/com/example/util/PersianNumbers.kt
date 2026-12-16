package com.example.util

/**
 * Utility for formatting Latin digits into Persian (Eastern Arabic-Indic) digits
 * for authentic Persian typography across ghazal numbers, section counters, and badges.
 */
object PersianNumbers {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersian(input: Int): String = toPersian(input.toString())

    fun toPersian(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes Arabic/Persian variants (ي/ی, ك/ک, zero-width non-joiner, diacritics)
     * so local offline search finds ghazals reliably regardless of keyboard layout.
     */
    fun normalizePersianForSearch(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input) {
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
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(mapped)
                lastWasSpace = false
            }
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
            sb.deleteCharAt(sb.length - 1)
        }
        return sb.toString()
    }
}
