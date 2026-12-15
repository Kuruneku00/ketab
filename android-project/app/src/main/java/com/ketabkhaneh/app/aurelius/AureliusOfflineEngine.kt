package com.ketabkhaneh.app.aurelius

import com.ketabkhaneh.app.core.PersianDigits
import com.ketabkhaneh.app.core.ReadingStatsSummary
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.search.OfflineSearchEngine

/**
 * Aurelius: Offline wise librarian & reading companion.
 * Operates strictly on genuine local Room statistics without fabricating data.
 */
object AureliusOfflineEngine {

    fun respond(
        prompt: String,
        personality: AureliusPersonality,
        books: List<BookEntity>,
        stats: ReadingStatsSummary,
        notes: List<NoteEntity>,
        usePersianDigits: Boolean = true
    ): String {
        val q = OfflineSearchEngine.normalizePersian(prompt)
        val prefix = when (personality) {
            AureliusPersonality.WISE -> "«همنشین خردمند کتاب‌ها می‌گوید:» "
            AureliusPersonality.FRIENDLY -> "دوست کتاب‌خوان من! "
            AureliusPersonality.PROFESSIONAL -> "گزارش تحلیلی مطالعه: "
            AureliusPersonality.MOTIVATIONAL -> "هر صفحه گامی به سوی دانایی است! "
            AureliusPersonality.ADAPTIVE -> ""
        }

        if (books.isEmpty() && notes.isEmpty()) {
            return prefix + "کتابخانه شما هنوز در انتظار نخستین کتاب است. اولین کتاب خود را اضافه کنید تا بتوانم عادت‌های مطالعه، ژانرهای محبوب و زمان‌های پربازده شما را تحلیل کنم."
        }

        return when {
            q.contains("آمار") || q.contains("چقدر") || q.contains("صفحه") -> {
                val pages = PersianDigits.formatNumber(stats.totalPagesRead, usePersianDigits)
                val mins = PersianDigits.formatDuration(stats.totalReadingMinutes, usePersianDigits)
                val completed = PersianDigits.formatNumber(stats.completedBooks, usePersianDigits)
                prefix + "تا این لحظه در مجموع $pages صفحه خوانده‌اید، $mins زمان مطالعه ثبت کرده‌اید و $completed کتاب را به پایان رسانده‌اید."
            }
            q.contains("نیمه") || q.contains("متوقف") || q.contains("ادامه") -> {
                val unfinished = books.filter {
                    it.status == ReadingStatus.PAUSED || it.status == ReadingStatus.CURRENTLY_READING
                }
                if (unfinished.isEmpty()) {
                    prefix + "در حال حاضر هیچ کتاب نیمه‌تمام یا متوقف‌شده‌ای ندارید."
                } else {
                    val titles = unfinished.take(3).joinToString("، ") { "«${it.title}»" }
                    prefix + "کتاب‌های پیش روی شما برای ادامه: $titles. پیشنهاد می‌کنم امروز حتی ۱۰ دقیقه با یکی از آن‌ها خلوت کنید."
                }
            }
            q.contains("ژانر") || q.contains("علاقه") || q.contains("پیشنهاد") -> {
                val fav = stats.favoriteGenre
                val unread = books.filter { it.status == ReadingStatus.NOT_STARTED }
                if (unread.isNotEmpty()) {
                    val pick = unread.first()
                    prefix + "بر اساس کتاب‌های موجود در کتابخانه‌تان، خواندن «${pick.title}» را پیشنهاد می‌کنم" +
                        (if (fav != null) " (ژانر پرتکرار شما: $fav)." else ".")
                } else if (fav != null) {
                    prefix + "ژانر غالب کتابخانه شما «$fav» است. می‌توانید کتاب تازه‌ای در همین فضا یا ژانری مکمل به قفسه‌هایتان بیفزایید."
                } else {
                    prefix + "برای پیشنهاد دقیق‌تر، ژانر و امتیاز کتاب‌هایتان را ثبت کنید."
                }
            }
            else -> {
                val bookCount = PersianDigits.formatNumber(stats.totalBooks, usePersianDigits)
                val noteCount = PersianDigits.formatNumber(notes.size, usePersianDigits)
                prefix + "در کتابخانه شما $bookCount کتاب و $noteCount یادداشت ثبت شده است. می‌توانید درباره آمار مطالعه، کتاب‌های نیمه‌تمام، یا پیشنهاد کتاب از من بپرسید."
            }
        }
    }
}
