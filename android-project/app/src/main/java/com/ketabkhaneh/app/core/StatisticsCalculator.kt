package com.ketabkhaneh.app.core

import com.ketabkhaneh.app.database.*
import java.util.Calendar
import kotlin.math.max

data class AchievementDefinition(
    val key: String,
    val title: String,
    val description: String,
    val isHidden: Boolean = false
)

object AchievementCatalog {
    val all = listOf(
        AchievementDefinition("first_book", "نخستین کتاب تمام‌شده", "اولین کتاب خود را به پایان برسانید"),
        AchievementDefinition("pages_100", "صد صفحه نخست", "در مجموع ۱۰۰ صفحه مطالعه کنید"),
        AchievementDefinition("pages_500", "پانصد صفحه دانش", "در مجموع ۵۰۰ صفحه مطالعه کنید"),
        AchievementDefinition("pages_1000", "هزار صفحه افتخار", "در مجموع ۱۰۰۰ صفحه مطالعه کنید"),
        AchievementDefinition("hours_10", "ده ساعت هم‌نشینی", "۱۰ ساعت زمان مطالعه ثبت کنید"),
        AchievementDefinition("hours_50", "پنجاه ساعت تامل", "۵۰ ساعت زمان مطالعه ثبت کنید"),
        AchievementDefinition("hours_100", "صد ساعت پژوهشگر", "۱۰۰ ساعت زمان مطالعه ثبت کنید"),
        AchievementDefinition("streak_7", "هفت روز پیوسته", "۷ روز متوالی مطالعه کنید"),
        AchievementDefinition("streak_30", "یک ماه مداومت", "۳۰ روز متوالی مطالعه کنید"),
        AchievementDefinition("streak_100", "صد روز جاودان", "۱۰۰ روز متوالی مطالعه کنید"),
        AchievementDefinition("genres_3", "تنوع ذائقه", "کتاب‌هایی در ۳ ژانر متفاوت بخوانید"),
        AchievementDefinition("first_note", "نویسنده حاشیه‌ها", "اولین یادداشت خود را ثبت کنید"),
        AchievementDefinition("quotes_5", "گنجینه نقل‌قول‌ها", "۵ نقل‌قول محبوب ذخیره کنید"),
        AchievementDefinition("night_owl", "جغد شب‌خوان", "در سکوت نیمه‌شب مطالعه کنید", isHidden = true)
    )
}

data class ReadingStatsSummary(
    val totalBooks: Int = 0,
    val completedBooks: Int = 0,
    val currentlyReadingBooks: Int = 0,
    val totalPagesRead: Int = 0,
    val totalReadingMinutes: Int = 0,
    val pagesToday: Int = 0,
    val minutesToday: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val favoriteGenre: String? = null
)

object StatisticsCalculator {

    fun compute(
        books: List<BookEntity>,
        sessions: List<ReadingSessionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): ReadingStatsSummary {
        val totalPages = sessions.sumOf { it.pagesRead }
        val totalMinutes = sessions.sumOf { it.durationMinutes }

        val todayKey = dayKey(nowMillis)
        val todaySessions = sessions.filter { dayKey(it.startedAt) == todayKey }
        val pagesToday = todaySessions.sumOf { it.pagesRead }
        val minutesToday = todaySessions.sumOf { it.durationMinutes }

        val activeDayIndices = sessions.map { epochDay(it.startedAt) }.distinct().sorted()
        val (currentStreak, bestStreak) = calculateStreaks(activeDayIndices, epochDay(nowMillis))

        val topGenre = books
            .filter { it.genre.isNotBlank() }
            .groupingBy { it.genre }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        return ReadingStatsSummary(
            totalBooks = books.size,
            completedBooks = books.count { it.status == ReadingStatus.COMPLETED },
            currentlyReadingBooks = books.count { it.status == ReadingStatus.CURRENTLY_READING },
            totalPagesRead = totalPages,
            totalReadingMinutes = totalMinutes,
            pagesToday = pagesToday,
            minutesToday = minutesToday,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            favoriteGenre = topGenre
        )
    }

    private fun dayKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun epochDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    fun calculateStreaks(sortedUniqueDays: List<Long>, todayEpochDay: Long): Pair<Int, Int> {
        if (sortedUniqueDays.isEmpty()) return 0 to 0

        var best = 1
        var run = 1
        for (i in 1 until sortedUniqueDays.size) {
            if (sortedUniqueDays[i] == sortedUniqueDays[i - 1] + 1L) {
                run++
                best = max(best, run)
            } else {
                run = 1
            }
        }

        val lastDay = sortedUniqueDays.last()
        val current = if (lastDay == todayEpochDay || lastDay == todayEpochDay - 1L) {
            var c = 1
            for (i in sortedUniqueDays.size - 1 downTo 1) {
                if (sortedUniqueDays[i] == sortedUniqueDays[i - 1] + 1L) c++ else break
            }
            c
        } else {
            0
        }
        return current to best
    }
}
