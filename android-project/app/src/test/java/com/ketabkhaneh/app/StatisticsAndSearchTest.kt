package com.ketabkhaneh.app

import com.ketabkhaneh.app.aurelius.AureliusOfflineEngine
import com.ketabkhaneh.app.core.JalaliCalendar
import com.ketabkhaneh.app.core.PersianDigits
import com.ketabkhaneh.app.core.StatisticsCalculator
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.search.OfflineSearchEngine
import com.ketabkhaneh.app.ui.screens.LibraryFilter
import com.ketabkhaneh.app.ui.screens.filterLibraryBooks
import com.ketabkhaneh.app.ui.screens.filterNotebookNotes
import org.junit.Assert.*
import org.junit.Test

class StatisticsAndSearchTest {

    @Test
    fun emptyDatabaseProducesStrictZeros() {
        val summary = StatisticsCalculator.compute(emptyList(), emptyList())
        assertEquals(0, summary.totalBooks)
        assertEquals(0, summary.completedBooks)
        assertEquals(0, summary.totalPagesRead)
        assertEquals(0, summary.totalReadingMinutes)
        assertEquals(0, summary.currentStreakDays)
        assertNull(summary.favoriteGenre)
    }

    @Test
    fun jalaliCalendarConvertsKnownDateAccurately() {
        val (jy, jm, jd) = JalaliCalendar.gregorianToJalali(2025, 3, 21)
        assertEquals(1404, jy)
        assertEquals(1, jm)
        assertEquals(1, jd)
    }

    @Test
    fun naturalLanguageSearchMatchesUnreadFantasyBooks() {
        val books = listOf(
            BookEntity(id = 1, profileId = 1, libraryId = 1, title = "هابیت", genre = "فانتزی", status = ReadingStatus.NOT_STARTED),
            BookEntity(id = 2, profileId = 1, libraryId = 1, title = "۱۹۸۴", genre = "رمان", status = ReadingStatus.COMPLETED)
        )
        val result = OfflineSearchEngine.search(
            query = "کتاب‌های فانتزی که هنوز نخوانده‌ام",
            books = books,
            notes = emptyList(),
            goals = emptyList(),
            challenges = emptyList()
        )
        assertEquals(1, result.books.size)
        assertEquals("هابیت", result.books.first().title)
    }

    @Test
    fun aureliusRespectsEmptyLibraryWithoutFabricatingStats() {
        val reply = AureliusOfflineEngine.respond(
            prompt = "آمار من چقدر است؟",
            personality = AureliusPersonality.WISE,
            books = emptyList(),
            stats = StatisticsCalculator.compute(emptyList(), emptyList()),
            notes = emptyList()
        )
        assertTrue(reply.contains("نخستین کتاب"))
    }

    @Test
    fun persianDigitsFormatsClockCorrectly() {
        assertEquals("۰۰:۰۰", PersianDigits.formatTimerClock(0L, true))
        assertEquals("05:09", PersianDigits.formatTimerClock(309L, false))
    }

    @Test
    fun persianDigitsFormatsDecimalsCorrectly() {
        assertEquals("۲.۵", PersianDigits.formatDecimal(2.46f, 1, true))
        assertEquals("2.5", PersianDigits.formatDecimal(2.46f, 1, false))
    }

    @Test
    fun libraryFiltersReturnExactSubsetsForAllOptions() {
        val books = listOf(
            BookEntity(id = 1, profileId = 1, libraryId = 1, title = "بوف کور", status = ReadingStatus.CURRENTLY_READING),
            BookEntity(id = 2, profileId = 1, libraryId = 1, title = "شازده کوچولو", status = ReadingStatus.COMPLETED, isFavorite = true),
            BookEntity(id = 3, profileId = 1, libraryId = 1, title = "رساله منطق", format = BookFormat.PDF, status = ReadingStatus.NOT_STARTED)
        )
        assertEquals(3, filterLibraryBooks(books, LibraryFilter.ALL).size)
        assertEquals(listOf(1L), filterLibraryBooks(books, LibraryFilter.READING).map { it.id })
        assertEquals(listOf(2L), filterLibraryBooks(books, LibraryFilter.COMPLETED).map { it.id })
        assertEquals(listOf(3L), filterLibraryBooks(books, LibraryFilter.PDF).map { it.id })
        assertEquals(listOf(2L), filterLibraryBooks(books, LibraryFilter.FAVORITES).map { it.id })
    }

    @Test
    fun notebookFiltersReturnExactSubsetsForAllNoteTypes() {
        val notes = listOf(
            NoteEntity(id = 1, profileId = 1, type = NoteType.PERSONAL_NOTE, content = "یادداشت اول"),
            NoteEntity(id = 2, profileId = 1, type = NoteType.FAVORITE_QUOTATION, content = "نقل‌قول اول"),
            NoteEntity(id = 3, profileId = 1, type = NoteType.IDEA_REFLECTION, content = "ایده اول"),
            NoteEntity(id = 4, profileId = 1, type = NoteType.REVIEW, content = "نقد اول")
        )
        assertEquals(4, filterNotebookNotes(notes, null).size)
        assertEquals(listOf(1L), filterNotebookNotes(notes, NoteType.PERSONAL_NOTE).map { it.id })
        assertEquals(listOf(2L), filterNotebookNotes(notes, NoteType.FAVORITE_QUOTATION).map { it.id })
        assertEquals(listOf(3L), filterNotebookNotes(notes, NoteType.IDEA_REFLECTION).map { it.id })
        assertEquals(listOf(4L), filterNotebookNotes(notes, NoteType.REVIEW).map { it.id })
    }
}
