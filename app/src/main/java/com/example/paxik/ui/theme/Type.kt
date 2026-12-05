package com.example.paxik.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val PaxFont = FontFamily.SansSerif

// A consistent typographic scale: stable line heights and restrained tracking
// keep labels, card titles and editor text aligned across the interface.
val Typography = Typography(
    displayLarge = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 43.sp, letterSpacing = (-0.8).sp),
    displayMedium = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 39.sp, letterSpacing = (-0.6).sp),
    displaySmall = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 35.sp, letterSpacing = (-0.4).sp),
    headlineLarge = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 35.sp, letterSpacing = (-0.55).sp),
    headlineMedium = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 31.sp, letterSpacing = (-0.35).sp),
    headlineSmall = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp, letterSpacing = (-0.15).sp),
    titleMedium = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 23.sp, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.05.sp),
    bodyLarge = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 25.sp, letterSpacing = 0.sp),
    bodyMedium = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    bodySmall = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 0.05.sp),
    labelLarge = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
    labelSmall = TextStyle(fontFamily = PaxFont, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.15.sp)
)
