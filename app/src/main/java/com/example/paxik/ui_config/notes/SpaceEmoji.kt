package com.example.paxik.ui_config.notes

import com.example.paxik.data.DEFAULT_SPACE_EMOJI

/** Returns the first Unicode grapheme used by an emoji, including common ZWJ sequences. */
internal fun firstEmojiGrapheme(value: String): String {
    if (value.isEmpty()) return ""

    var end = Character.charCount(value.codePointAt(0))

    fun consumeExtensions(start: Int): Int {
        var index = start
        while (index < value.length) {
            val codePoint = value.codePointAt(index)
            if (!codePoint.isEmojiExtension()) break
            index += Character.charCount(codePoint)
        }
        return index
    }

    val firstCodePoint = value.codePointAt(0)
    if (firstCodePoint.isRegionalIndicator() && end < value.length) {
        val nextCodePoint = value.codePointAt(end)
        if (nextCodePoint.isRegionalIndicator()) {
            end += Character.charCount(nextCodePoint)
        }
    }
    end = consumeExtensions(end)

    while (end < value.length && value.codePointAt(end) == ZERO_WIDTH_JOINER) {
        val nextStart = end + Character.charCount(ZERO_WIDTH_JOINER)
        if (nextStart >= value.length) break

        val nextCodePoint = value.codePointAt(nextStart)
        end = nextStart + Character.charCount(nextCodePoint)
        end = consumeExtensions(end)
    }

    return value.substring(0, end)
}

internal fun normalizedSpaceEmoji(value: String): String =
    firstEmojiGrapheme(value.trim()).ifBlank { DEFAULT_SPACE_EMOJI }

private fun Int.isRegionalIndicator(): Boolean = this in REGIONAL_INDICATOR_START..REGIONAL_INDICATOR_END

private fun Int.isEmojiExtension(): Boolean {
    if (this == TEXT_VARIATION_SELECTOR || this == EMOJI_VARIATION_SELECTOR) return true
    if (this in SKIN_TONE_MODIFIER_START..SKIN_TONE_MODIFIER_END) return true
    if (this in TAG_CHARACTER_START..TAG_CHARACTER_END) return true
    if (this in VARIATION_SELECTOR_SUPPLEMENT_START..VARIATION_SELECTOR_SUPPLEMENT_END) return true

    return when (Character.getType(this)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }
}

private const val ZERO_WIDTH_JOINER = 0x200D
private const val TEXT_VARIATION_SELECTOR = 0xFE0E
private const val EMOJI_VARIATION_SELECTOR = 0xFE0F
private const val SKIN_TONE_MODIFIER_START = 0x1F3FB
private const val SKIN_TONE_MODIFIER_END = 0x1F3FF
private const val REGIONAL_INDICATOR_START = 0x1F1E6
private const val REGIONAL_INDICATOR_END = 0x1F1FF
private const val TAG_CHARACTER_START = 0xE0020
private const val TAG_CHARACTER_END = 0xE007F
private const val VARIATION_SELECTOR_SUPPLEMENT_START = 0xE0100
private const val VARIATION_SELECTOR_SUPPLEMENT_END = 0xE01EF
