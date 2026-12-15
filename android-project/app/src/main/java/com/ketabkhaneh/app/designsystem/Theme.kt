package com.ketabkhaneh.app.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.ketabkhaneh.app.R
import com.ketabkhaneh.app.database.AppThemeMode
import com.ketabkhaneh.app.database.EnvironmentTimePhase
import com.ketabkhaneh.app.database.ProfilePresentationStyle
import com.ketabkhaneh.app.database.ReadingWorld

val LocalProfileStyle = staticCompositionLocalOf { ProfilePresentationStyle.MAGICAL }

val VazirmatnFontFamily = FontFamily(
    Font(resId = R.font.vazirmatn_regular, weight = FontWeight.Normal),
    Font(resId = R.font.vazirmatn_medium, weight = FontWeight.Medium),
    Font(resId = R.font.vazirmatn_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.vazirmatn_bold, weight = FontWeight.Bold)
)

fun buildKetabkhanehTypography(scale: Float = 1.0f): Typography {
    return Typography(
        headlineMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (22 * scale).sp,
            lineHeight = (32 * scale).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (19 * scale).sp,
            lineHeight = (28 * scale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18 * scale).sp,
            lineHeight = (26 * scale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (16 * scale).sp,
            lineHeight = (24 * scale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14 * scale).sp,
            lineHeight = (20 * scale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15 * scale).sp,
            lineHeight = (24 * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13 * scale).sp,
            lineHeight = (20 * scale).sp
        ),
        bodySmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12 * scale).sp,
            lineHeight = (18 * scale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13 * scale).sp,
            lineHeight = (18 * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12 * scale).sp,
            lineHeight = (16 * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11 * scale).sp,
            lineHeight = (15 * scale).sp
        )
    )
}

@Composable
fun KetabkhanehTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    readingWorld: ReadingWorld? = null,
    timePhase: EnvironmentTimePhase = EnvironmentTimePhase.NIGHT,
    profileStyle: ProfilePresentationStyle = ProfilePresentationStyle.MAGICAL,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val rawWorldConfig = ReadingWorldCatalog.resolve(readingWorld, themeMode, timePhase)
    val rawPalette = rawWorldConfig.colors
    val rawEnv = rawWorldConfig.envColors
    val colorSpec = tween<Color>(durationMillis = 460, easing = FastOutSlowInEasing)

    val animBg by animateColorAsState(rawPalette.background, colorSpec, label = "theme_bg")
    val animSurface by animateColorAsState(rawPalette.surface, colorSpec, label = "theme_surface")
    val animElevated by animateColorAsState(rawPalette.elevatedSurface, colorSpec, label = "theme_elevated")
    val animGold by animateColorAsState(rawPalette.primaryGold, colorSpec, label = "theme_gold")
    val animSoftGold by animateColorAsState(rawPalette.softGold, colorSpec, label = "theme_soft_gold")
    val animLavender by animateColorAsState(rawPalette.mutedLavender, colorSpec, label = "theme_lavender")
    val animPrimaryText by animateColorAsState(rawPalette.primaryText, colorSpec, label = "theme_text_p")
    val animSecondaryText by animateColorAsState(rawPalette.secondaryText, colorSpec, label = "theme_text_s")
    val animHairline by animateColorAsState(rawPalette.hairlineBorder, colorSpec, label = "theme_hairline")

    val animEnvBg by animateColorAsState(rawEnv.background, colorSpec, label = "env_bg")
    val animEnvSurface by animateColorAsState(rawEnv.surface, colorSpec, label = "env_surface")
    val animEnvElevated by animateColorAsState(rawEnv.elevatedSurface, colorSpec, label = "env_elevated")
    val animEnvGold by animateColorAsState(rawEnv.primaryGold, colorSpec, label = "env_gold")
    val animEnvSoftGold by animateColorAsState(rawEnv.softGold, colorSpec, label = "env_soft_gold")
    val animEnvTextP by animateColorAsState(rawEnv.primaryText, colorSpec, label = "env_text_p")
    val animEnvTextS by animateColorAsState(rawEnv.secondaryText, colorSpec, label = "env_text_s")
    val animEnvHairline by animateColorAsState(rawEnv.hairlineBorder, colorSpec, label = "env_hairline")

    val animGlow by animateColorAsState(rawWorldConfig.ambientGlowColor, colorSpec, label = "world_glow")
    val animSecondaryGlow by animateColorAsState(rawWorldConfig.secondaryGlowColor, colorSpec, label = "world_glow_2")

    val palette = rawPalette.copy(
        background = animBg,
        surface = animSurface,
        elevatedSurface = animElevated,
        primaryGold = animGold,
        softGold = animSoftGold,
        mutedLavender = animLavender,
        primaryText = animPrimaryText,
        secondaryText = animSecondaryText,
        hairlineBorder = animHairline
    )
    val envPalette = rawEnv.copy(
        background = animEnvBg,
        surface = animEnvSurface,
        elevatedSurface = animEnvElevated,
        primaryGold = animEnvGold,
        softGold = animEnvSoftGold,
        primaryText = animEnvTextP,
        secondaryText = animEnvTextS,
        hairlineBorder = animEnvHairline
    )
    val worldConfig = rawWorldConfig.copy(
        colors = palette,
        envColors = envPalette,
        ambientGlowColor = animGlow,
        secondaryGlowColor = animSecondaryGlow
    )

    val m3Scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primaryGold,
            onPrimary = palette.background,
            primaryContainer = palette.elevatedSurface,
            onPrimaryContainer = palette.primaryGold,
            secondary = palette.mutedLavender,
            onSecondary = palette.background,
            secondaryContainer = palette.elevatedSurface,
            onSecondaryContainer = palette.primaryText,
            tertiary = palette.softGold,
            onTertiary = palette.background,
            tertiaryContainer = palette.elevatedSurface,
            onTertiaryContainer = palette.primaryText,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.elevatedSurface,
            onSurfaceVariant = palette.secondaryText,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surface,
            surfaceContainerHighest = palette.elevatedSurface,
            surfaceTint = Color.Transparent,
            outline = palette.hairlineBorder,
            outlineVariant = palette.hairlineBorder,
            scrim = Color.Black,
            error = palette.danger,
            onError = palette.background,
            errorContainer = palette.elevatedSurface,
            onErrorContainer = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.primaryGold,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = palette.elevatedSurface,
            onPrimaryContainer = palette.primaryGold,
            secondary = palette.mutedLavender,
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = palette.elevatedSurface,
            onSecondaryContainer = palette.primaryText,
            tertiary = palette.softGold,
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = palette.elevatedSurface,
            onTertiaryContainer = palette.primaryText,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.elevatedSurface,
            onSurfaceVariant = palette.secondaryText,
            surfaceContainerLowest = palette.elevatedSurface,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surface,
            surfaceContainerHighest = palette.elevatedSurface,
            surfaceTint = Color.Transparent,
            outline = palette.hairlineBorder,
            outlineVariant = palette.hairlineBorder,
            scrim = Color.Black,
            error = palette.danger,
            onError = Color(0xFFFFFFFF),
            errorContainer = palette.elevatedSurface,
            onErrorContainer = palette.danger
        )
    }

    CompositionLocalProvider(
        LocalKetabkhanehColors provides palette,
        LocalReadingWorldConfig provides worldConfig,
        LocalProfileStyle provides profileStyle,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = buildKetabkhanehTypography(fontScale),
            content = content
        )
    }
}
