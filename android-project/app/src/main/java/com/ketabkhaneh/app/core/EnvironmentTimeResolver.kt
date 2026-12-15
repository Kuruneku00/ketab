package com.ketabkhaneh.app.core

import com.ketabkhaneh.app.database.EnvironmentTimePhase
import com.ketabkhaneh.app.database.ReadingWorld
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos

/**
 * Fully offline deterministic resolver for local environmental time state.
 * Estimates seasonal sunrise/sunset locally from day-of-year and falls back cleanly
 * to sensible local-clock boundaries without requiring network or location permissions.
 */
object EnvironmentTimeResolver {

    fun currentPhase(nowMillis: Long = System.currentTimeMillis()): EnvironmentTimePhase {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR).coerceIn(1, 366)
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return resolveForMinuteOfDay(dayOfYear = dayOfYear, minuteOfDay = minuteOfDay)
    }

    /**
     * Resolves DAY, EVENING, or NIGHT from local day-of-year and minute-of-day (0..1439).
     * Mid-latitude seasonal curve varies sunrise between ~05:30 (summer) and ~07:00 (winter)
     * and sunset between ~17:05 (winter) and ~19:35 (summer).
     */
    fun resolveForMinuteOfDay(dayOfYear: Int, minuteOfDay: Int): EnvironmentTimePhase {
        val clampedDay = dayOfYear.coerceIn(1, 366)
        val clampedMin = minuteOfDay.coerceIn(0, 1439)

        // Seasonal offset: -1 in late June (longest day), +1 in late December (shortest day)
        val winterFactor = cos(2.0 * PI * (clampedDay + 10) / 365.0).toFloat()
        val sunriseMin = (375 + (winterFactor * 45f)).toInt() // ~05:30 to ~07:00
        val sunsetMin = (1100 - (winterFactor * 75f)).toInt() // ~17:05 to ~19:35
        val eveningStartMin = sunsetMin - 65
        val nightStartMin = sunsetMin + 35

        return when {
            clampedMin < sunriseMin -> EnvironmentTimePhase.NIGHT
            clampedMin < eveningStartMin -> EnvironmentTimePhase.DAY
            clampedMin < nightStartMin -> EnvironmentTimePhase.EVENING
            else -> EnvironmentTimePhase.NIGHT
        }
    }

    fun isRainyNight(phase: EnvironmentTimePhase): Boolean = phase == EnvironmentTimePhase.NIGHT

    fun describeWorldTimeStateFa(world: ReadingWorld, phase: EnvironmentTimePhase): String = when (world) {
        ReadingWorld.MAGICAL_LIBRARY -> "گرگ‌ومیش جادویی همیشگی"
        ReadingWorld.RAINY_READING_ROOM -> when (phase) {
            EnvironmentTimePhase.DAY -> "حالت خودکار روز بارانی"
            EnvironmentTimePhase.EVENING -> "غروب ابری و بارانی"
            EnvironmentTimePhase.NIGHT -> "حالت خودکار شب بارانی"
        }
        ReadingWorld.CLASSIC_STUDY -> when (phase) {
            EnvironmentTimePhase.DAY -> "نور ملایم پنجره روز"
            EnvironmentTimePhase.EVENING -> "نور گرم چراغ مطالعه عصر"
            EnvironmentTimePhase.NIGHT -> "نور آرام و کهربایی شب"
        }
        ReadingWorld.NIGHT_OBSERVATORY -> "شب همیشگی رصدخانه"
    }
}
