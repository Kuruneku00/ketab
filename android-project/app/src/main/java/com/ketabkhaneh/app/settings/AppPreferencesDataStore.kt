package com.ketabkhaneh.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.ketabkhaneh.app.database.AmbientSoundId
import com.ketabkhaneh.app.database.AnimationIntensity
import com.ketabkhaneh.app.database.AppThemeMode
import com.ketabkhaneh.app.database.AureliusMode
import com.ketabkhaneh.app.database.AureliusPersonality
import com.ketabkhaneh.app.database.EnvironmentTimePhase
import com.ketabkhaneh.app.database.ReadingWorld
import com.ketabkhaneh.app.designsystem.ReadingWorldCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ketabkhaneh_settings")

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val activeReadingWorld: ReadingWorld? = null,
    val lastEnvironmentTimePhase: EnvironmentTimePhase = EnvironmentTimePhase.NIGHT,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val worldAnimationsEnabled: Boolean = true,
    val particlesEnabled: Boolean = true,
    val lightingEffectsEnabled: Boolean = true,
    val rainIntensity: Float = 0.72f,
    val rainLightningEnabled: Boolean = false,
    val ambientAudioPlaying: Boolean = false,
    val ambientAudioMuted: Boolean = false,
    val ambientMasterVolume: Float = 0.7f,
    val soundChannelEnabled: Map<AmbientSoundId, Boolean> = defaultEnabledMapFor(ReadingWorld.MAGICAL_LIBRARY),
    val soundChannelVolume: Map<AmbientSoundId, Float> = defaultVolumeMapFor(ReadingWorld.MAGICAL_LIBRARY),
    val usePersianDigits: Boolean = true,
    val use24HourClock: Boolean = true,
    val fontScale: Float = 1.0f,
    val activeProfileId: Long? = null,
    val activeLibraryId: Long? = null,
    val onboardingCompleted: Boolean = false,
    val dailyReadingReminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val autoBackupEnabled: Boolean = false,
    val lastBackupAt: Long? = null,
    val appLockPinHash: String? = null,
    val appLockBiometric: Boolean = false,
    val appLockDelaySeconds: Int = 0,
    val aureliusMode: AureliusMode = AureliusMode.ON_DEMAND,
    val aureliusPersonality: AureliusPersonality = AureliusPersonality.WISE,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val hiddenHomeSectionsCsv: String = ""
) {
    val isImmersiveWorldActive: Boolean get() = activeReadingWorld != null
    val isThemeLocked: Boolean get() = activeReadingWorld != null
    val soundscapeWorld: ReadingWorld get() = activeReadingWorld ?: ReadingWorld.MAGICAL_LIBRARY
}

fun defaultEnabledMapFor(world: ReadingWorld): Map<AmbientSoundId, Boolean> {
    val preset = ReadingWorldCatalog.defaultSoundscapeFor(world).associateBy { it.soundId }
    return AmbientSoundId.entries.associateWith { id -> preset[id]?.enabledByDefault ?: false }
}

fun defaultVolumeMapFor(world: ReadingWorld): Map<AmbientSoundId, Float> {
    val preset = ReadingWorldCatalog.defaultSoundscapeFor(world).associateBy { it.soundId }
    return AmbientSoundId.entries.associateWith { id -> preset[id]?.defaultVolume ?: 0.25f }
}

class AppPreferencesDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_READING_WORLD = stringPreferencesKey("active_reading_world")
        val LAST_ENV_TIME_PHASE = stringPreferencesKey("last_env_time_phase")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val WORLD_ANIMATIONS = booleanPreferencesKey("world_animations_enabled")
        val PARTICLES_ENABLED = booleanPreferencesKey("particles_enabled")
        val LIGHTING_EFFECTS_ENABLED = booleanPreferencesKey("lighting_effects_enabled")
        val RAIN_INTENSITY = floatPreferencesKey("rain_intensity")
        val RAIN_LIGHTNING = booleanPreferencesKey("rain_lightning_enabled")
        val AMBIENT_MUTED = booleanPreferencesKey("ambient_audio_muted")
        val AMBIENT_MASTER_VOLUME = floatPreferencesKey("ambient_master_volume")
        val SOUND_CHANNEL_ENABLED = stringPreferencesKey("sound_channel_enabled_csv")
        val SOUND_CHANNEL_VOLUME = stringPreferencesKey("sound_channel_volume_csv")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val ACTIVE_LIBRARY_ID = longPreferencesKey("active_library_id")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val APP_LOCK_BIOMETRIC = booleanPreferencesKey("app_lock_biometric")
        val APP_LOCK_DELAY = intPreferencesKey("app_lock_delay")
        val AURELIUS_MODE = stringPreferencesKey("aurelius_mode")
        val AURELIUS_PERSONALITY = stringPreferencesKey("aurelius_personality")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val HIDDEN_HOME_SECTIONS = stringPreferencesKey("hidden_home_sections")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val rawWorld = prefs[Keys.ACTIVE_READING_WORLD]
        val activeWorld: ReadingWorld? = if (rawWorld.isNullOrBlank() || rawWorld == "NONE") {
            null
        } else {
            runCatching { ReadingWorld.valueOf(rawWorld) }.getOrNull()
        }
        val soundWorld = activeWorld ?: ReadingWorld.MAGICAL_LIBRARY

        val legacyAnimations = prefs[Keys.WORLD_ANIMATIONS] ?: true
        val intensity = runCatching {
            AnimationIntensity.valueOf(
                prefs[Keys.ANIMATION_INTENSITY]
                    ?: if (legacyAnimations) AnimationIntensity.FULL.name else AnimationIntensity.OFF.name
            )
        }.getOrDefault(if (legacyAnimations) AnimationIntensity.FULL else AnimationIntensity.OFF)

        val envTimePhase = runCatching {
            EnvironmentTimePhase.valueOf(prefs[Keys.LAST_ENV_TIME_PHASE] ?: EnvironmentTimePhase.NIGHT.name)
        }.getOrDefault(EnvironmentTimePhase.NIGHT)

        AppPreferences(
            themeMode = runCatching { AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(AppThemeMode.DARK),
            activeReadingWorld = activeWorld,
            lastEnvironmentTimePhase = envTimePhase,
            animationIntensity = intensity,
            worldAnimationsEnabled = intensity != AnimationIntensity.OFF,
            particlesEnabled = prefs[Keys.PARTICLES_ENABLED] ?: true,
            lightingEffectsEnabled = prefs[Keys.LIGHTING_EFFECTS_ENABLED] ?: true,
            rainIntensity = (prefs[Keys.RAIN_INTENSITY] ?: 0.72f).coerceIn(0.25f, 1.0f),
            rainLightningEnabled = prefs[Keys.RAIN_LIGHTNING] ?: false,
            ambientAudioPlaying = false,
            ambientAudioMuted = prefs[Keys.AMBIENT_MUTED] ?: false,
            ambientMasterVolume = (prefs[Keys.AMBIENT_MASTER_VOLUME] ?: 0.7f).coerceIn(0f, 1f),
            soundChannelEnabled = decodeEnabledMap(prefs[Keys.SOUND_CHANNEL_ENABLED], soundWorld),
            soundChannelVolume = decodeVolumeMap(prefs[Keys.SOUND_CHANNEL_VOLUME], soundWorld),
            usePersianDigits = prefs[Keys.PERSIAN_DIGITS] ?: true,
            use24HourClock = prefs[Keys.CLOCK_24H] ?: true,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID],
            activeLibraryId = prefs[Keys.ACTIVE_LIBRARY_ID],
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            dailyReadingReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 21,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP] ?: false,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT],
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH],
            appLockBiometric = prefs[Keys.APP_LOCK_BIOMETRIC] ?: false,
            appLockDelaySeconds = prefs[Keys.APP_LOCK_DELAY] ?: 0,
            aureliusMode = runCatching { AureliusMode.valueOf(prefs[Keys.AURELIUS_MODE] ?: "ON_DEMAND") }.getOrDefault(AureliusMode.ON_DEMAND),
            aureliusPersonality = runCatching { AureliusPersonality.valueOf(prefs[Keys.AURELIUS_PERSONALITY] ?: "WISE") }.getOrDefault(AureliusPersonality.WISE),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            hiddenHomeSectionsCsv = prefs[Keys.HIDDEN_HOME_SECTIONS] ?: ""
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            val rawWorld = prefs[Keys.ACTIVE_READING_WORLD]
            val hasActiveWorld = !rawWorld.isNullOrBlank() && rawWorld != "NONE" &&
                runCatching { ReadingWorld.valueOf(rawWorld) }.isSuccess
            if (!hasActiveWorld) {
                prefs[Keys.THEME_MODE] = mode.name
            }
        }
    }

    suspend fun setReadingWorldWithPreset(world: ReadingWorld?) {
        if (world == null) {
            context.dataStore.edit {
                it[Keys.ACTIVE_READING_WORLD] = "NONE"
            }
            return
        }
        val enabledMap = defaultEnabledMapFor(world)
        val volumeMap = defaultVolumeMapFor(world)
        context.dataStore.edit {
            it[Keys.ACTIVE_READING_WORLD] = world.name
            it[Keys.SOUND_CHANNEL_ENABLED] = encodeEnabledMap(enabledMap)
            it[Keys.SOUND_CHANNEL_VOLUME] = encodeVolumeMap(volumeMap)
        }
    }

    suspend fun setEnvironmentTimePhase(phase: EnvironmentTimePhase) {
        context.dataStore.edit { it[Keys.LAST_ENV_TIME_PHASE] = phase.name }
    }

    suspend fun setAnimationIntensity(intensity: AnimationIntensity) {
        context.dataStore.edit {
            it[Keys.ANIMATION_INTENSITY] = intensity.name
            it[Keys.WORLD_ANIMATIONS] = intensity != AnimationIntensity.OFF
        }
    }

    suspend fun setWorldAnimationsEnabled(enabled: Boolean) {
        setAnimationIntensity(if (enabled) AnimationIntensity.FULL else AnimationIntensity.OFF)
    }

    suspend fun setParticlesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PARTICLES_ENABLED] = enabled }
    }

    suspend fun setLightingEffectsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIGHTING_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setRainIntensity(intensity: Float) {
        context.dataStore.edit { it[Keys.RAIN_INTENSITY] = intensity.coerceIn(0.25f, 1.0f) }
    }

    suspend fun setRainLightningEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RAIN_LIGHTNING] = enabled }
    }

    suspend fun setAmbientMuted(muted: Boolean) {
        context.dataStore.edit { it[Keys.AMBIENT_MUTED] = muted }
    }

    suspend fun setAmbientMasterVolume(volume: Float) {
        context.dataStore.edit { it[Keys.AMBIENT_MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSoundChannelEnabled(world: ReadingWorld, soundId: AmbientSoundId, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = decodeEnabledMap(prefs[Keys.SOUND_CHANNEL_ENABLED], world).toMutableMap()
            current[soundId] = enabled
            prefs[Keys.SOUND_CHANNEL_ENABLED] = encodeEnabledMap(current)
        }
    }

    suspend fun setSoundChannelVolume(world: ReadingWorld, soundId: AmbientSoundId, volume: Float) {
        context.dataStore.edit { prefs ->
            val current = decodeVolumeMap(prefs[Keys.SOUND_CHANNEL_VOLUME], world).toMutableMap()
            current[soundId] = volume.coerceIn(0f, 1f)
            prefs[Keys.SOUND_CHANNEL_VOLUME] = encodeVolumeMap(current)
        }
    }

    suspend fun setPersianDigits(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSIAN_DIGITS] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setActiveProfile(profileId: Long?) {
        context.dataStore.edit {
            if (profileId == null) it.remove(Keys.ACTIVE_PROFILE_ID)
            else it[Keys.ACTIVE_PROFILE_ID] = profileId
        }
    }

    suspend fun setActiveLibrary(libraryId: Long?) {
        context.dataStore.edit {
            if (libraryId == null) it.remove(Keys.ACTIVE_LIBRARY_ID)
            else it[Keys.ACTIVE_LIBRARY_ID] = libraryId
        }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int = 21, minute: Int = 0) {
        context.dataStore.edit {
            it[Keys.DAILY_REMINDER] = enabled
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setAureliusSettings(mode: AureliusMode, personality: AureliusPersonality) {
        context.dataStore.edit {
            it[Keys.AURELIUS_MODE] = mode.name
            it[Keys.AURELIUS_PERSONALITY] = personality.name
        }
    }

    suspend fun setAppLockPinHash(hash: String?) {
        context.dataStore.edit {
            if (hash.isNullOrBlank()) it.remove(Keys.APP_LOCK_PIN_HASH)
            else it[Keys.APP_LOCK_PIN_HASH] = hash
        }
    }

    suspend fun setLastBackupAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    private fun encodeEnabledMap(map: Map<AmbientSoundId, Boolean>): String =
        AmbientSoundId.entries.joinToString(",") { id -> "${id.name}=${if (map[id] == true) 1 else 0}" }

    private fun decodeEnabledMap(raw: String?, fallbackWorld: ReadingWorld): Map<AmbientSoundId, Boolean> {
        val base = defaultEnabledMapFor(fallbackWorld).toMutableMap()
        if (raw.isNullOrBlank()) return base
        raw.split(",").forEach { token ->
            val parts = token.split("=")
            if (parts.size == 2) {
                val id = runCatching { AmbientSoundId.valueOf(parts[0].trim()) }.getOrNull() ?: return@forEach
                base[id] = parts[1].trim() == "1"
            }
        }
        return base
    }

    private fun encodeVolumeMap(map: Map<AmbientSoundId, Float>): String =
        AmbientSoundId.entries.joinToString(",") { id -> "${id.name}=${((map[id] ?: 0.25f) * 100f).toInt()}" }

    private fun decodeVolumeMap(raw: String?, fallbackWorld: ReadingWorld): Map<AmbientSoundId, Float> {
        val base = defaultVolumeMapFor(fallbackWorld).toMutableMap()
        if (raw.isNullOrBlank()) return base
        raw.split(",").forEach { token ->
            val parts = token.split("=")
            if (parts.size == 2) {
                val id = runCatching { AmbientSoundId.valueOf(parts[0].trim()) }.getOrNull() ?: return@forEach
                val pct = parts[1].trim().toIntOrNull() ?: return@forEach
                base[id] = (pct / 100f).coerceIn(0f, 1f)
            }
        }
        return base
    }
}

