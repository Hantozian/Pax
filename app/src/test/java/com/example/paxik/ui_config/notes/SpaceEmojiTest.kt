package com.example.paxik.ui_config.notes

import org.junit.Assert.assertEquals
import org.junit.Test

class SpaceEmojiTest {
    @Test
    fun keepsOnlyFirstEmoji() {
        assertEquals("🚀", firstEmojiGrapheme("🚀📁"))
    }

    @Test
    fun keepsRegionalIndicatorFlagTogether() {
        assertEquals("🇫🇮", firstEmojiGrapheme("🇫🇮🚀"))
    }

    @Test
    fun keepsSkinToneModifierTogether() {
        assertEquals("👍🏽", firstEmojiGrapheme("👍🏽📁"))
    }

    @Test
    fun keepsZeroWidthJoinerFamilyTogether() {
        assertEquals("👨‍👩‍👧‍👦", firstEmojiGrapheme("👨‍👩‍👧‍👦📁"))
    }

    @Test
    fun usesDefaultEmojiForEmptyInput() {
        assertEquals("📁", normalizedSpaceEmoji("   "))
    }
}
