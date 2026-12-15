package com.ketabkhaneh.app.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class KetabkhanehColors(
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val primaryGold: Color,
    val softGold: Color,
    val mutedLavender: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val hairlineBorder: Color,
    val success: Color,
    val danger: Color,
    val isDark: Boolean
)

val DarkAcademiaColors = KetabkhanehColors(
    background = Color(0xFF17151B),
    surface = Color(0xFF211D27),
    elevatedSurface = Color(0xFF2A2431),
    primaryGold = Color(0xFFC6A15B),
    softGold = Color(0xFFA9864D),
    mutedLavender = Color(0xFF8E819F),
    primaryText = Color(0xFFF3EDE4),
    secondaryText = Color(0xFFB9AFB2),
    hairlineBorder = Color(0x26C6A15B),
    success = Color(0xFF6B9E78),
    danger = Color(0xFFC76D6D),
    isDark = true
)

val LightParchmentColors = KetabkhanehColors(
    background = Color(0xFFF3EBDD),
    surface = Color(0xFFFFF9EF),
    elevatedSurface = Color(0xFFFFFFFF),
    primaryGold = Color(0xFF9A7540),
    softGold = Color(0xFFB58E54),
    mutedLavender = Color(0xFF7D6E85),
    primaryText = Color(0xFF30251F),
    secondaryText = Color(0xFF75685F),
    hairlineBorder = Color(0x2430251F),
    success = Color(0xFF477854),
    danger = Color(0xFFA84248),
    isDark = false
)

val LocalKetabkhanehColors = staticCompositionLocalOf { DarkAcademiaColors }
