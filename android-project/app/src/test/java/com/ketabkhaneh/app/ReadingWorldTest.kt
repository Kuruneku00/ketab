package com.ketabkhaneh.app

import com.ketabkhaneh.app.core.EnvironmentTimeResolver
import com.ketabkhaneh.app.database.AmbientSoundId
import com.ketabkhaneh.app.database.AnimationIntensity
import com.ketabkhaneh.app.database.AppThemeMode
import com.ketabkhaneh.app.database.EnvironmentTimePhase
import com.ketabkhaneh.app.database.ReadingWorld
import com.ketabkhaneh.app.designsystem.ClassicStudyDayEnvColors
import com.ketabkhaneh.app.designsystem.ClassicStudyNightEnvColors
import com.ketabkhaneh.app.designsystem.DarkAcademiaColors
import com.ketabkhaneh.app.designsystem.LightParchmentColors
import com.ketabkhaneh.app.designsystem.MagicalEnvironmentColors
import com.ketabkhaneh.app.designsystem.ObservatoryPermanentNightColors
import com.ketabkhaneh.app.designsystem.RainyDayEnvironmentColors
import com.ketabkhaneh.app.designsystem.RainyNightEnvironmentColors
import com.ketabkhaneh.app.designsystem.ReadingWorldCatalog
import com.ketabkhaneh.app.settings.AppPreferences
import com.ketabkhaneh.app.settings.defaultEnabledMapFor
import com.ketabkhaneh.app.settings.defaultVolumeMapFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingWorldTest {

    @Test
    fun freshInstallDefaultsToUnlockedDarkThemeWithNoActiveWorld() {
        val defaults = AppPreferences()
        assertEquals(AppThemeMode.DARK, defaults.themeMode)
        assertNull(defaults.activeReadingWorld)
        assertFalse(defaults.isImmersiveWorldActive)
        assertFalse(defaults.isThemeLocked)
        assertEquals(ReadingWorld.MAGICAL_LIBRARY, defaults.soundscapeWorld)
        assertFalse(defaults.onboardingCompleted)
    }

    @Test
    fun ordinaryModeFollowsSavedDarkOrLightThemeAndRestoresWhenLeavingWorld() {
        val ordinaryDark = ReadingWorldCatalog.resolve(null, AppThemeMode.DARK, EnvironmentTimePhase.NIGHT)
        val ordinaryLight = ReadingWorldCatalog.resolve(null, AppThemeMode.LIGHT, EnvironmentTimePhase.DAY)

        assertFalse(ordinaryDark.isImmersiveWorldActive)
        assertFalse(ordinaryDark.isThemeLocked)
        assertTrue(ordinaryDark.colors.isDark)
        assertEquals(DarkAcademiaColors, ordinaryDark.colors)
        assertEquals(R.drawable.hero_grand_library, ordinaryDark.heroDrawableRes)

        assertFalse(ordinaryLight.isImmersiveWorldActive)
        assertFalse(ordinaryLight.isThemeLocked)
        assertFalse(ordinaryLight.colors.isDark)
        assertEquals(LightParchmentColors, ordinaryLight.colors)
        assertEquals(R.drawable.hero_grand_library_light, ordinaryLight.heroDrawableRes)
    }

    @Test
    fun everyImmersiveWorldLocksGlobalAndEnvColorsToDedicatedFixedDarkThemeEvenUnderLightMode() {
        for (world in ReadingWorld.entries) {
            for (phase in EnvironmentTimePhase.entries) {
                val withDark = ReadingWorldCatalog.resolve(world, AppThemeMode.DARK, phase)
                val withLight = ReadingWorldCatalog.resolve(world, AppThemeMode.LIGHT, phase)

                assertTrue(withDark.isImmersiveWorldActive)
                assertTrue(withDark.isThemeLocked)
                assertTrue(withLight.isImmersiveWorldActive)
                assertTrue(withLight.isThemeLocked)

                // Light Theme MUST NEVER leak into any immersive world
                assertTrue(withDark.colors.isDark)
                assertTrue(withLight.colors.isDark)
                assertNotEquals(LightParchmentColors, withLight.colors)
                assertEquals(withDark.colors, withLight.colors)
                assertEquals(withDark.envColors, withLight.envColors)
                assertEquals(withDark.colors, withDark.envColors)
                assertEquals(withDark.heroDrawableRes, withLight.heroDrawableRes)
            }
        }
    }

    @Test
    fun magicalLibraryLocksToDeepMagicalBrownPalette() {
        val cfg = ReadingWorldCatalog.resolve(ReadingWorld.MAGICAL_LIBRARY, AppThemeMode.LIGHT, EnvironmentTimePhase.DAY)
        assertEquals(MagicalEnvironmentColors, cfg.colors)
        assertEquals(MagicalEnvironmentColors, cfg.envColors)
        assertEquals(R.drawable.hero_grand_library, cfg.heroDrawableRes)
        assertTrue(cfg.colors.isDark)
    }

    @Test
    fun rainyReadingRoomSwitchesDayAndNightLightingWhileStayingDarkBlueGray() {
        val rainyDay = ReadingWorldCatalog.resolve(
            ReadingWorld.RAINY_READING_ROOM,
            AppThemeMode.LIGHT,
            EnvironmentTimePhase.DAY
        )
        val rainyNight = ReadingWorldCatalog.resolve(
            ReadingWorld.RAINY_READING_ROOM,
            AppThemeMode.LIGHT,
            EnvironmentTimePhase.NIGHT
        )

        assertTrue(rainyDay.colors.isDark)
        assertTrue(rainyNight.colors.isDark)
        assertEquals(RainyDayEnvironmentColors, rainyDay.colors)
        assertEquals(RainyNightEnvironmentColors, rainyNight.colors)
        assertNotEquals(rainyDay.colors, rainyNight.colors)
        assertEquals(R.drawable.hero_rainy_library_light, rainyDay.heroDrawableRes)
        assertEquals(R.drawable.hero_rainy_library_dark, rainyNight.heroDrawableRes)
    }

    @Test
    fun classicStudyMaintainsRichDarkWoodIdentityAcrossDayAndNight() {
        val classicDay = ReadingWorldCatalog.resolve(
            ReadingWorld.CLASSIC_STUDY,
            AppThemeMode.LIGHT,
            EnvironmentTimePhase.DAY
        )
        val classicNight = ReadingWorldCatalog.resolve(
            ReadingWorld.CLASSIC_STUDY,
            AppThemeMode.DARK,
            EnvironmentTimePhase.NIGHT
        )

        assertTrue(classicDay.colors.isDark)
        assertTrue(classicNight.colors.isDark)
        assertEquals(ClassicStudyDayEnvColors, classicDay.colors)
        assertEquals(ClassicStudyNightEnvColors, classicNight.colors)
        assertEquals(R.drawable.hero_classic_study_dark, classicDay.heroDrawableRes)
    }

    @Test
    fun nightObservatoryIsPermanentlyMidnightBlueAcrossAllClocksAndGlobalThemes() {
        val obsDayLight = ReadingWorldCatalog.resolve(
            ReadingWorld.NIGHT_OBSERVATORY,
            AppThemeMode.LIGHT,
            EnvironmentTimePhase.DAY
        )
        val obsNightDark = ReadingWorldCatalog.resolve(
            ReadingWorld.NIGHT_OBSERVATORY,
            AppThemeMode.DARK,
            EnvironmentTimePhase.NIGHT
        )

        assertEquals(EnvironmentTimePhase.NIGHT, obsDayLight.timePhase)
        assertEquals(EnvironmentTimePhase.NIGHT, obsNightDark.timePhase)
        assertEquals(ObservatoryPermanentNightColors, obsDayLight.colors)
        assertEquals(ObservatoryPermanentNightColors, obsNightDark.colors)
        assertEquals(R.drawable.hero_observatory_dark, obsDayLight.heroDrawableRes)
        assertTrue(obsDayLight.colors.isDark)
    }

    @Test
    fun offlineEnvironmentTimeResolverCoversDayEveningAndNightAcrossSeasons() {
        assertEquals(EnvironmentTimePhase.DAY, EnvironmentTimeResolver.resolveForMinuteOfDay(10, 12 * 60))
        assertEquals(EnvironmentTimePhase.DAY, EnvironmentTimeResolver.resolveForMinuteOfDay(175, 12 * 60))
        assertEquals(EnvironmentTimePhase.NIGHT, EnvironmentTimeResolver.resolveForMinuteOfDay(10, 2 * 60))
        assertEquals(EnvironmentTimePhase.NIGHT, EnvironmentTimeResolver.resolveForMinuteOfDay(175, 23 * 60))
        assertEquals(EnvironmentTimePhase.EVENING, EnvironmentTimeResolver.resolveForMinuteOfDay(355, 16 * 60 + 50))
    }

    @Test
    fun everyWorldHasDistinctPaletteAndDefaultSoundscape() {
        val lockedBackgrounds = ReadingWorld.entries.map {
            ReadingWorldCatalog.resolve(it, AppThemeMode.LIGHT, EnvironmentTimePhase.DAY).colors.background
        }.toSet()
        assertEquals(4, lockedBackgrounds.size)

        for (world in ReadingWorld.entries) {
            val preview = ReadingWorldCatalog.resolveWorldPreview(world, EnvironmentTimePhase.NIGHT)
            assertTrue(preview.colors.isDark)
            val preset = ReadingWorldCatalog.defaultSoundscapeFor(world)
            assertTrue(preset.isNotEmpty())
            assertTrue(preset.any { it.enabledByDefault })
            preset.forEach { channel ->
                assertTrue(channel.defaultVolume in 0.0f..1.0f)
            }
            val enabledMap = defaultEnabledMapFor(world)
            val volumeMap = defaultVolumeMapFor(world)
            assertEquals(AmbientSoundId.entries.size, enabledMap.size)
            assertEquals(AmbientSoundId.entries.size, volumeMap.size)
        }
    }

    @Test
    fun safeDefaultsDoNotAutoPlayOrEnableLightningFlash() {
        val defaults = AppPreferences()
        assertEquals(AnimationIntensity.FULL, defaults.animationIntensity)
        assertTrue(defaults.particlesEnabled)
        assertTrue(defaults.lightingEffectsEnabled)
        assertTrue(defaults.rainIntensity in 0.25f..1.0f)
        assertFalse(defaults.ambientAudioPlaying)
        assertFalse(defaults.rainLightningEnabled)
        assertTrue(defaults.worldAnimationsEnabled)
        assertNotEquals(0f, defaults.ambientMasterVolume)
    }

    @Test
    fun animationIntensityLevelsAreMonotonicallyOrdered() {
        assertEquals(0f, AnimationIntensity.OFF.scale, 0.001f)
        assertTrue(AnimationIntensity.SUBTLE.scale > AnimationIntensity.OFF.scale)
        assertTrue(AnimationIntensity.FULL.scale > AnimationIntensity.SUBTLE.scale)
        assertEquals(1f, AnimationIntensity.FULL.scale, 0.001f)
    }
}
