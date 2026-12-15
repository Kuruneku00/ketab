package com.ketabkhaneh.app.core

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Kotlin Jalali (Solar Hijri) calendar converter & Persian formatting utilities.
 * Works completely offline with zero third-party dependencies.
 */
object JalaliCalendar {

    private val persianMonths = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val persianWeekDays = arrayOf(
        "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"
    )

    data class JalaliDate(
        val year: Int,
        val month: Int,
        val day: Int,
        val weekDayName: String
    ) {
        fun formatFull(usePersianDigits: Boolean = true): String {
            val raw = "$weekDayName، $day ${persianMonths[month - 1]} $year"
            return if (usePersianDigits) PersianDigits.toPersian(raw) else raw
        }

        fun formatShort(usePersianDigits: Boolean = true): String {
            val raw = "$year/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"
            return if (usePersianDigits) PersianDigits.toPersian(raw) else raw
        }
    }

    fun fromEpochMillis(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val weekDay = persianWeekDays[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        return JalaliDate(jy, jm, jd, weekDay)
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }
}

object PersianDigits {
    private val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersian(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persian[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(value: Number, usePersianDigits: Boolean = true): String {
        val str = value.toString()
        return if (usePersianDigits) toPersian(str) else str
    }

    fun formatDecimal(value: Number, decimals: Int = 1, usePersianDigits: Boolean = true): String {
        val raw = String.format(Locale.US, "%.${decimals.coerceAtLeast(0)}f", value.toDouble())
        return if (usePersianDigits) toPersian(raw) else raw
    }

    fun formatDuration(totalMinutes: Int, usePersianDigits: Boolean = true): String {
        if (totalMinutes <= 0) {
            return if (usePersianDigits) "۰ دقیقه" else "0 دقیقه"
        }
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        val text = when {
            hours > 0 && mins > 0 -> "$hours ساعت و $mins دقیقه"
            hours > 0 -> "$hours ساعت"
            else -> "$mins دقیقه"
        }
        return if (usePersianDigits) toPersian(text) else text
    }

    fun formatTimerClock(totalSeconds: Long, usePersianDigits: Boolean = true): String {
        val mins = (totalSeconds / 60).toString().padStart(2, '0')
        val secs = (totalSeconds % 60).toString().padStart(2, '0')
        val raw = "$mins:$secs"
        return if (usePersianDigits) toPersian(raw) else raw
    }
}
