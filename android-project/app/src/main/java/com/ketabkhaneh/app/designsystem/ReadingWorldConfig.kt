package com.ketabkhaneh.app.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ketabkhaneh.app.R
import com.ketabkhaneh.app.core.EnvironmentTimeResolver
import com.ketabkhaneh.app.database.AmbientSoundId
import com.ketabkhaneh.app.database.AppThemeMode
import com.ketabkhaneh.app.database.EnvironmentTimePhase
import com.ketabkhaneh.app.database.ReadingWorld

@Immutable
data class SoundPresetChannel(
    val soundId: AmbientSoundId,
    val enabledByDefault: Boolean,
    val defaultVolume: Float
)

/**
 * Unified environment-aware theme configuration:
 * - When [world] is null (ordinary application interface), [colors] and [envColors] follow the
 *   saved global [AppThemeMode] (`DarkAcademiaColors` by default or `LightParchmentColors`).
 * - When [world] is non-null (any of the 4 immersive reading worlds), [colors] and [envColors] are
 *   both locked strictly to that world's dedicated fixed dark identity. The global Light/Dark
 *   preference cannot override or alter the active immersive world.
 */
@Immutable
data class ReadingWorldVisualConfig(
    val world: ReadingWorld?,
    val isImmersiveWorldActive: Boolean,
    val isThemeLocked: Boolean,
    val timePhase: EnvironmentTimePhase,
    val effectiveTimeLabelFa: String,
    val colors: KetabkhanehColors,
    val envColors: KetabkhanehColors,
    @DrawableRes val heroDrawableRes: Int,
    val ambientGlowColor: Color,
    val secondaryGlowColor: Color,
    val defaultSoundscape: List<SoundPresetChannel>
)

// --- Dedicated Fixed Dark Themes for Each Immersive Reading World ---

val MagicalEnvironmentColors = KetabkhanehColors(
    background = Color(0xFF191315),
    surface = Color(0xFF231B1E),
    elevatedSurface = Color(0xFF2E2327),
    primaryGold = Color(0xFFD4AB60),
    softGold = Color(0xFFB58A49),
    mutedLavender = Color(0xFF9C7B63),
    primaryText = Color(0xFFF6EFE4),
    secondaryText = Color(0xFFCBBBA8),
    hairlineBorder = Color(0x33D4AB60),
    success = Color(0xFF6B9E78),
    danger = Color(0xFFC76D6D),
    isDark = true
)

val RainyDayEnvironmentColors = KetabkhanehColors(
    background = Color(0xFF192431),
    surface = Color(0xFF223041),
    elevatedSurface = Color(0xFF2C3D52),
    primaryGold = Color(0xFFE0A960),
    softGold = Color(0xFF9FB8D1),
    mutedLavender = Color(0xFF7D9BB8),
    primaryText = Color(0xFFF1F5FA),
    secondaryText = Color(0xFFBBD0E3),
    hairlineBorder = Color(0x339FB8D1),
    success = Color(0xFF73B091),
    danger = Color(0xFFD67A7A),
    isDark = true
)

val RainyNightEnvironmentColors = KetabkhanehColors(
    background = Color(0xFF101722),
    surface = Color(0xFF182231),
    elevatedSurface = Color(0xFF212F42),
    primaryGold = Color(0xFFD69F58),
    softGold = Color(0xFF8EA7C2),
    mutedLavender = Color(0xFF69839E),
    primaryText = Color(0xFFEDF2F7),
    secondaryText = Color(0xFFA7B8CA),
    hairlineBorder = Color(0x2B8EA7C2),
    success = Color(0xFF6BA387),
    danger = Color(0xFFC96F6F),
    isDark = true
)

val ClassicStudyDayEnvColors = KetabkhanehColors(
    background = Color(0xFF211A14),
    surface = Color(0xFF2D241C),
    elevatedSurface = Color(0xFF3A2E24),
    primaryGold = Color(0xFFD6AF6B),
    softGold = Color(0xFFE3D5BE),
    mutedLavender = Color(0xFF9E8368),
    primaryText = Color(0xFFF7EFE4),
    secondaryText = Color(0xFFD2C3AC),
    hairlineBorder = Color(0x30D6AF6B),
    success = Color(0xFF75A37B),
    danger = Color(0xFFC9736B),
    isDark = true
)

val ClassicStudyNightEnvColors = KetabkhanehColors(
    background = Color(0xFF191410),
    surface = Color(0xFF241D17),
    elevatedSurface = Color(0xFF30261E),
    primaryGold = Color(0xFFCCA35E),
    softGold = Color(0xFFD7C8B0),
    mutedLavender = Color(0xFF8C735B),
    primaryText = Color(0xFFF5ECE0),
    secondaryText = Color(0xFFC4B4A0),
    hairlineBorder = Color(0x2ACCA35E),
    success = Color(0xFF709C75),
    danger = Color(0xFFC46C65),
    isDark = true
)

val ObservatoryPermanentNightColors = KetabkhanehColors(
    background = Color(0xFF0B1020),
    surface = Color(0xFF131A31),
    elevatedSurface = Color(0xFF1C2645),
    primaryGold = Color(0xFFD9BA73),
    softGold = Color(0xFF9E8CE0),
    mutedLavender = Color(0xFF8172BE),
    primaryText = Color(0xFFEEF2FF),
    secondaryText = Color(0xFFA9B4D4),
    hairlineBorder = Color(0x2E9E8CE0),
    success = Color(0xFF6AA493),
    danger = Color(0xFFCB6E7A),
    isDark = true
)

object ReadingWorldCatalog {

    fun defaultSoundscapeFor(world: ReadingWorld): List<SoundPresetChannel> = when (world) {
        ReadingWorld.MAGICAL_LIBRARY -> listOf(
            SoundPresetChannel(AmbientSoundId.LIBRARY_QUIET, true, 0.45f),
            SoundPresetChannel(AmbientSoundId.FIREPLACE, true, 0.30f),
            SoundPresetChannel(AmbientSoundId.PAGE_TURN, false, 0.22f),
            SoundPresetChannel(AmbientSoundId.INSTRUMENTAL, false, 0.25f)
        )
        ReadingWorld.RAINY_READING_ROOM -> listOf(
            SoundPresetChannel(AmbientSoundId.RAIN, true, 0.55f),
            SoundPresetChannel(AmbientSoundId.FIREPLACE, true, 0.35f),
            SoundPresetChannel(AmbientSoundId.WIND, true, 0.22f),
            SoundPresetChannel(AmbientSoundId.THUNDER, false, 0.22f),
            SoundPresetChannel(AmbientSoundId.PAGE_TURN, false, 0.18f)
        )
        ReadingWorld.CLASSIC_STUDY -> listOf(
            SoundPresetChannel(AmbientSoundId.LIBRARY_QUIET, true, 0.40f),
            SoundPresetChannel(AmbientSoundId.CLOCK_TICK, true, 0.32f),
            SoundPresetChannel(AmbientSoundId.PAGE_TURN, false, 0.25f),
            SoundPresetChannel(AmbientSoundId.FIREPLACE, false, 0.25f),
            SoundPresetChannel(AmbientSoundId.INSTRUMENTAL, false, 0.22f)
        )
        ReadingWorld.NIGHT_OBSERVATORY -> listOf(
            SoundPresetChannel(AmbientSoundId.WIND, true, 0.42f),
            SoundPresetChannel(AmbientSoundId.LIBRARY_QUIET, true, 0.32f),
            SoundPresetChannel(AmbientSoundId.INSTRUMENTAL, false, 0.28f),
            SoundPresetChannel(AmbientSoundId.PAGE_TURN, false, 0.18f)
        )
    }

    fun resolve(
        world: ReadingWorld?,
        themeMode: AppThemeMode,
        timePhase: EnvironmentTimePhase = EnvironmentTimePhase.NIGHT
    ): ReadingWorldVisualConfig {
        if (world == null) {
            val ordinaryColors = if (themeMode == AppThemeMode.DARK) DarkAcademiaColors else LightParchmentColors
            return ReadingWorldVisualConfig(
                world = null,
                isImmersiveWorldActive = false,
                isThemeLocked = false,
                timePhase = timePhase,
                effectiveTimeLabelFa = "حالت عادی برنامه (${themeMode.labelFa})",
                colors = ordinaryColors,
                envColors = ordinaryColors,
                heroDrawableRes = if (themeMode == AppThemeMode.DARK) R.drawable.hero_grand_library else R.drawable.hero_grand_library_light,
                ambientGlowColor = ordinaryColors.primaryGold,
                secondaryGlowColor = ordinaryColors.mutedLavender,
                defaultSoundscape = defaultSoundscapeFor(ReadingWorld.MAGICAL_LIBRARY)
            )
        }

        val timeLabel = EnvironmentTimeResolver.describeWorldTimeStateFa(world, timePhase)

        return when (world) {
            // World A — Locked deep magical brown + antique gold + warm amber candlelight
            ReadingWorld.MAGICAL_LIBRARY -> ReadingWorldVisualConfig(
                world = world,
                isImmersiveWorldActive = true,
                isThemeLocked = true,
                timePhase = timePhase,
                effectiveTimeLabelFa = timeLabel,
                colors = MagicalEnvironmentColors,
                envColors = MagicalEnvironmentColors,
                heroDrawableRes = R.drawable.hero_grand_library,
                ambientGlowColor = Color(0xFFE0A954),
                secondaryGlowColor = Color(0xFF9C7B63),
                defaultSoundscape = defaultSoundscapeFor(world)
            )
            // World B — Locked deep blue-gray rainy dark UI with Day/Night exterior lighting & sky
            ReadingWorld.RAINY_READING_ROOM -> {
                val isNight = EnvironmentTimeResolver.isRainyNight(timePhase)
                val fixedColors = if (isNight) RainyNightEnvironmentColors else RainyDayEnvironmentColors
                ReadingWorldVisualConfig(
                    world = world,
                    isImmersiveWorldActive = true,
                    isThemeLocked = true,
                    timePhase = timePhase,
                    effectiveTimeLabelFa = timeLabel,
                    colors = fixedColors,
                    envColors = fixedColors,
                    heroDrawableRes = if (isNight) R.drawable.hero_rainy_library_dark else R.drawable.hero_rainy_library_light,
                    ambientGlowColor = if (isNight) Color(0xFF6B92B8) else Color(0xFF93B3D0),
                    secondaryGlowColor = if (isNight) Color(0xFFD69F58) else Color(0xFFE0A960),
                    defaultSoundscape = defaultSoundscapeFor(world)
                )
            }
            // World C — Locked rich dark wood + antique brown + muted parchment + desk lamp lighting
            ReadingWorld.CLASSIC_STUDY -> {
                val fixedColors = if (timePhase == EnvironmentTimePhase.DAY) {
                    ClassicStudyDayEnvColors
                } else {
                    ClassicStudyNightEnvColors
                }
                val glow = when (timePhase) {
                    EnvironmentTimePhase.DAY -> Color(0xFFDDC8A2)
                    EnvironmentTimePhase.EVENING -> Color(0xFFD8A054)
                    EnvironmentTimePhase.NIGHT -> Color(0xFFBE8D4B)
                }
                ReadingWorldVisualConfig(
                    world = world,
                    isImmersiveWorldActive = true,
                    isThemeLocked = true,
                    timePhase = timePhase,
                    effectiveTimeLabelFa = timeLabel,
                    colors = fixedColors,
                    envColors = fixedColors,
                    heroDrawableRes = R.drawable.hero_classic_study_dark,
                    ambientGlowColor = glow,
                    secondaryGlowColor = Color(0xFF8C735B),
                    defaultSoundscape = defaultSoundscapeFor(world)
                )
            }
            // World D — Permanently midnight blue + violet accents + cosmic stars (never Light / never Day)
            ReadingWorld.NIGHT_OBSERVATORY -> ReadingWorldVisualConfig(
                world = world,
                isImmersiveWorldActive = true,
                isThemeLocked = true,
                timePhase = EnvironmentTimePhase.NIGHT,
                effectiveTimeLabelFa = timeLabel,
                colors = ObservatoryPermanentNightColors,
                envColors = ObservatoryPermanentNightColors,
                heroDrawableRes = R.drawable.hero_observatory_dark,
                ambientGlowColor = Color(0xFF9E8CE0),
                secondaryGlowColor = Color(0xFFD9BA73),
                defaultSoundscape = defaultSoundscapeFor(world)
            )
        }
    }

    fun resolveWorldPreview(
        world: ReadingWorld,
        timePhase: EnvironmentTimePhase = EnvironmentTimePhase.NIGHT
    ): ReadingWorldVisualConfig = resolve(world = world, themeMode = AppThemeMode.DARK, timePhase = timePhase)
}

val LocalReadingWorldConfig = staticCompositionLocalOf {
    ReadingWorldCatalog.resolve(world = null, themeMode = AppThemeMode.DARK, timePhase = EnvironmentTimePhase.NIGHT)
}
