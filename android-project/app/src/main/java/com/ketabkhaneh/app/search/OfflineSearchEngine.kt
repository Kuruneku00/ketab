package com.ketabkhaneh.app.search

import com.ketabkhaneh.app.database.*

data class SearchResultsBundle(
    val books: List<BookEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val challenges: List<ChallengeEntity> = emptyList(),
    val naturalLanguageSummary: String? = null
) {
    val isEmpty: Boolean
        get() = books.isEmpty() && notes.isEmpty() && goals.isEmpty() && challenges.isEmpty()
}

/**
 * Offline global & Persian natural-language search engine.
 * Supports typo-tolerant normalization (ی/ي، ک/ك، zero-width spaces) and intent rules.
 */
object OfflineSearchEngine {

    fun normalizePersian(text: String): String {
        return text
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('\u200C', ' ')
            .replace("\\s+".toRegex(), " ")
            .trim()
            .lowercase()
    }

    fun search(
        query: String,
        books: List<BookEntity>,
        notes: List<NoteEntity>,
        goals: List<GoalEntity>,
        challenges: List<ChallengeEntity>
    ): SearchResultsBundle {
        val q = normalizePersian(query)
        if (q.isBlank()) return SearchResultsBundle()

        // Natural language rules in Persian
        if (q.contains("هنوز نخوانده") || q.contains("نخوانده")) {
            val matched = books.filter {
                it.status == ReadingStatus.NOT_STARTED &&
                    (!q.contains("فانتزی") || normalizePersian(it.genre).contains("فانتزی"))
            }
            return SearchResultsBundle(
                books = matched,
                naturalLanguageSummary = "کتاب‌های شروع‌نشده بر اساس جستجوی شما"
            )
        }

        if (q.contains("چهار ستاره") || q.contains("4 ستاره") || q.contains("۴ ستاره")) {
            val matched = books.filter { it.personalRating >= 4.0f }
            return SearchResultsBundle(
                books = matched,
                naturalLanguageSummary = "کتاب‌هایی با امتیاز ۴ ستاره و بالاتر"
            )
        }

        if (q.contains("نیمه‌تمام") || q.contains("نیمه تمام") || q.contains("رها کرده")) {
            val matched = books.filter {
                it.status == ReadingStatus.PAUSED ||
                    it.status == ReadingStatus.ABANDONED ||
                    it.status == ReadingStatus.WAITING_TO_RESUME
            }
            return SearchResultsBundle(
                books = matched,
                naturalLanguageSummary = "کتاب‌های متوقف‌شده یا نیمه‌تمام"
            )
        }

        if (q.contains("نقل قول") || q.contains("نقل‌قول")) {
            val topic = q.replace("نقل قول‌های مربوط به", "")
                .replace("نقل‌قول‌های مربوط به", "")
                .replace("نقل قول", "")
                .replace("نقل‌قول", "")
                .trim()
            val matchedNotes = notes.filter {
                it.type == NoteType.FAVORITE_QUOTATION &&
                    (topic.isBlank() || normalizePersian(it.content).contains(topic) || normalizePersian(it.tagsCsv).contains(topic))
            }
            return SearchResultsBundle(
                notes = matchedNotes,
                naturalLanguageSummary = if (topic.isBlank()) "همه نقل‌قول‌های ذخیره شده" else "نقل‌قول‌های مرتبط با «$topic»"
            )
        }

        // Standard multi-entity search with fuzzy token inclusion
        val matchedBooks = books.filter {
            listOf(it.title, it.author, it.genre, it.isbn, it.publisher)
                .any { field -> fuzzyContains(normalizePersian(field), q) }
        }
        val matchedNotes = notes.filter {
            listOf(it.content, it.bookTitle, it.authorName, it.tagsCsv)
                .any { field -> fuzzyContains(normalizePersian(field), q) }
        }
        val matchedGoals = goals.filter { fuzzyContains(normalizePersian(it.title), q) }
        val matchedChallenges = challenges.filter { fuzzyContains(normalizePersian(it.title), q) }

        return SearchResultsBundle(
            books = matchedBooks,
            notes = matchedNotes,
            goals = matchedGoals,
            challenges = matchedChallenges
        )
    }

    private fun fuzzyContains(haystack: String, needle: String): Boolean {
        if (haystack.contains(needle)) return true
        val tokens = needle.split(' ').filter { it.length >= 2 }
        return tokens.isNotEmpty() && tokens.all { haystack.contains(it) }
    }
}
