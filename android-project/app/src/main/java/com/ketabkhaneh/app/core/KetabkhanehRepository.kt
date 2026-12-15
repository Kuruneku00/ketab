package com.ketabkhaneh.app.core

import com.ketabkhaneh.app.database.*
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth repository over Room.
 * Guarantees zero pre-seeded user data and strict per-profile isolation.
 */
class KetabkhanehRepository(private val db: KetabkhanehDatabase) {

    private val profileDao = db.profileDao()
    private val libraryDao = db.libraryDao()
    private val bookDao = db.bookDao()
    private val sessionDao = db.readingSessionDao()
    private val noteDao = db.noteDao()
    private val goalDao = db.goalAndChallengeDao()
    private val diaryDao = db.diaryAndExtraDao()

    fun observeProfiles(): Flow<List<UserProfileEntity>> = profileDao.observeAllProfiles()

    suspend fun createProfile(
        displayName: String,
        nickname: String = "",
        style: ProfilePresentationStyle = ProfilePresentationStyle.MAGICAL,
        avatarPath: String? = null,
        accentHex: String = "#C6A15B"
    ): Result<Long> = runCatching {
        val cleanName = displayName.trim()
        require(cleanName.length >= 2) { "نام نمایشی باید حداقل ۲ حرف داشته باشد." }
        val existing = profileDao.findByDisplayName(cleanName)
        require(existing == null) { "پروفایلی با نام «$cleanName» از قبل وجود دارد." }

        val profileId = profileDao.insert(
            UserProfileEntity(
                displayName = cleanName,
                nickname = nickname.trim(),
                avatarPath = avatarPath,
                presentationStyle = style,
                accentHex = accentHex
            )
        )
        libraryDao.insert(
            LibraryEntity(
                profileId = profileId,
                name = "کتابخانه شخصی",
                description = "مجموعه اصلی کتاب‌های شما"
            )
        )
        profileId
    }

    suspend fun updateProfile(profile: UserProfileEntity): Result<Unit> = runCatching {
        val cleanName = profile.displayName.trim()
        require(cleanName.length >= 2) { "نام نمایشی باید حداقل ۲ حرف داشته باشد." }
        val existing = profileDao.findByDisplayName(cleanName)
        require(existing == null || existing.id == profile.id) {
            "پروفایل دیگری با نام «$cleanName» وجود دارد."
        }
        profileDao.update(profile.copy(displayName = cleanName, nickname = profile.nickname.trim()))
    }

    suspend fun deleteProfile(profile: UserProfileEntity): Result<Unit> = runCatching {
        profileDao.delete(profile)
    }

    suspend fun ensureDefaultProfileForAction(defaultName: String = "خواننده"): Long {
        // Only invoked if user explicitly adds content before manually creating a profile
        return createProfile(displayName = defaultName).getOrElse {
            val suffix = (System.currentTimeMillis() % 1000).toInt()
            createProfile(displayName = "$defaultName $suffix").getOrThrow()
        }
    }

    fun observeLibraries(profileId: Long): Flow<List<LibraryEntity>> = libraryDao.observeLibraries(profileId)
    suspend fun createLibrary(library: LibraryEntity): Long = libraryDao.insert(library)

    fun observeBooks(profileId: Long): Flow<List<BookEntity>> = bookDao.observeBooksForProfile(profileId)
    fun observeBook(bookId: Long): Flow<BookEntity?> = bookDao.observeBook(bookId)
    fun observePdfStorageBytes(profileId: Long): Flow<Long> = bookDao.observePdfStorageBytes(profileId)

    suspend fun findDuplicateByIsbn(profileId: Long, isbn: String): BookEntity? {
        if (isbn.isBlank()) return null
        return bookDao.findDuplicateByIsbn(profileId, isbn.trim())
    }

    suspend fun findDuplicateByPdfHash(profileId: Long, hash: String): BookEntity? {
        if (hash.isBlank()) return null
        return bookDao.findDuplicateByPdfHash(profileId, hash)
    }

    suspend fun addBook(book: BookEntity): Long {
        val id = bookDao.insert(book)
        diaryDao.insertDiary(
            ReadingDiaryEntity(
                profileId = book.profileId,
                bookId = id,
                eventType = "BOOK_ADDED",
                title = "افزودن کتاب «${book.title}»"
            )
        )
        return id
    }

    suspend fun updateBook(book: BookEntity) {
        bookDao.update(book.copy(updatedAt = System.currentTimeMillis()))
        evaluateAchievements(book.profileId)
    }

    suspend fun updatePdfProgress(
        book: BookEntity,
        newPage: Int,
        scrollOffset: Float,
        sessionSeconds: Long
    ) {
        val clampedPage = if (book.totalPages > 0) newPage.coerceIn(1, book.totalPages) else newPage.coerceAtLeast(1)
        val completed = book.totalPages > 0 && clampedPage >= book.totalPages
        val pagesDelta = (clampedPage - book.currentPage).coerceAtLeast(0)
        val now = System.currentTimeMillis()
        bookDao.update(
            book.copy(
                currentPage = clampedPage,
                pdfScrollOffset = scrollOffset,
                status = if (completed) ReadingStatus.COMPLETED else ReadingStatus.CURRENTLY_READING,
                startedAt = book.startedAt ?: now,
                completedAt = if (completed) now else book.completedAt,
                updatedAt = now
            )
        )
        if (sessionSeconds >= 10L || pagesDelta > 0) {
            val minutes = ((sessionSeconds + 59) / 60).toInt().coerceAtLeast(if (sessionSeconds > 0) 1 else 0)
            sessionDao.insert(
                ReadingSessionEntity(
                    profileId = book.profileId,
                    bookId = book.id,
                    bookTitleSnapshot = book.title,
                    pagesRead = pagesDelta,
                    durationMinutes = minutes,
                    durationSeconds = sessionSeconds,
                    wasPomodoro = false,
                    note = "مطالعه فایل PDF"
                )
            )
        }
        evaluateAchievements(book.profileId)
    }

    suspend fun deleteBook(book: BookEntity) = bookDao.delete(book)

    fun observeSessions(profileId: Long): Flow<List<ReadingSessionEntity>> = sessionDao.observeSessions(profileId)

    suspend fun recordReadingSession(
        profileId: Long,
        book: BookEntity?,
        pagesRead: Int,
        durationSeconds: Long,
        wasPomodoro: Boolean,
        note: String
    ) {
        val minutes = ((durationSeconds + 59) / 60).toInt().coerceAtLeast(if (durationSeconds > 0) 1 else 0)
        sessionDao.insert(
            ReadingSessionEntity(
                profileId = profileId,
                bookId = book?.id,
                bookTitleSnapshot = book?.title ?: "مطالعه آزاد",
                pagesRead = pagesRead.coerceAtLeast(0),
                durationMinutes = minutes,
                durationSeconds = durationSeconds,
                wasPomodoro = wasPomodoro,
                note = note.trim()
            )
        )

        if (book != null && pagesRead > 0) {
            val newPage = (book.currentPage + pagesRead).let {
                if (book.totalPages > 0) it.coerceAtMost(book.totalPages) else it
            }
            val completed = book.totalPages > 0 && newPage >= book.totalPages
            val updated = book.copy(
                currentPage = newPage,
                status = if (completed) ReadingStatus.COMPLETED else ReadingStatus.CURRENTLY_READING,
                startedAt = book.startedAt ?: System.currentTimeMillis(),
                completedAt = if (completed) System.currentTimeMillis() else book.completedAt,
                updatedAt = System.currentTimeMillis()
            )
            bookDao.update(updated)
            if (completed) {
                diaryDao.insertDiary(
                    ReadingDiaryEntity(
                        profileId = profileId,
                        bookId = book.id,
                        eventType = "BOOK_COMPLETED",
                        title = "اتمام کتاب «${book.title}»"
                    )
                )
            }
        }
        evaluateAchievements(profileId)
    }

    fun observeNotes(profileId: Long): Flow<List<NoteEntity>> = noteDao.observeActiveNotes(profileId)
    fun observeTrashedNotes(profileId: Long): Flow<List<NoteEntity>> = noteDao.observeTrashedNotes(profileId)

    suspend fun saveNote(note: NoteEntity): Long {
        val id = if (note.id == 0L) noteDao.insert(note) else {
            noteDao.update(note.copy(updatedAt = System.currentTimeMillis()))
            note.id
        }
        evaluateAchievements(note.profileId)
        return id
    }

    suspend fun trashNote(note: NoteEntity) = noteDao.update(note.copy(isTrashed = true, updatedAt = System.currentTimeMillis()))
    suspend fun restoreNote(note: NoteEntity) = noteDao.update(note.copy(isTrashed = false, updatedAt = System.currentTimeMillis()))
    suspend fun deleteNotePermanently(note: NoteEntity) = noteDao.deletePermanently(note)

    fun observeGoals(profileId: Long): Flow<List<GoalEntity>> = goalDao.observeGoals(profileId)
    suspend fun insertGoal(goal: GoalEntity) = goalDao.insertGoal(goal)
    suspend fun updateGoal(goal: GoalEntity) = goalDao.updateGoal(goal)
    suspend fun deleteGoal(goal: GoalEntity) = goalDao.deleteGoal(goal)

    fun observeChallenges(profileId: Long): Flow<List<ChallengeEntity>> = goalDao.observeChallenges(profileId)
    suspend fun insertChallenge(challenge: ChallengeEntity) = goalDao.insertChallenge(challenge)

    fun observeAchievements(profileId: Long): Flow<List<AchievementUnlockEntity>> = goalDao.observeAchievements(profileId)
    fun observeDiary(profileId: Long): Flow<List<ReadingDiaryEntity>> = diaryDao.observeDiary(profileId)
    fun observeLendings(profileId: Long): Flow<List<LendingRecordEntity>> = diaryDao.observeLendings(profileId)
    suspend fun insertLending(record: LendingRecordEntity) = diaryDao.insertLending(record)
    suspend fun updateLending(record: LendingRecordEntity) = diaryDao.updateLending(record)

    fun observeAureliusMemories(profileId: Long): Flow<List<AureliusMemoryEntity>> = diaryDao.observeAureliusMemories(profileId)
    suspend fun upsertAureliusMemory(profileId: Long, key: String, value: String) =
        diaryDao.upsertMemory(AureliusMemoryEntity(profileId = profileId, memoryKey = key, memoryValue = value))
    suspend fun clearAureliusMemories(profileId: Long) = diaryDao.clearMemories(profileId)

    fun observeStudyRooms(profileId: Long): Flow<List<StudyRoomEntity>> = diaryDao.observeStudyRooms(profileId)
    suspend fun insertStudyRoom(room: StudyRoomEntity) = diaryDao.insertStudyRoom(room)

    private suspend fun evaluateAchievements(profileId: Long) {
        // Real rule evaluation over actual database records
        val books = bookDao.searchBooks(profileId, "")
        val notes = noteDao.searchNotes(profileId, "")
        // Additional achievement triggers are evaluated incrementally on session/book updates
        if (books.any { it.status == ReadingStatus.COMPLETED }) {
            goalDao.unlockAchievement(AchievementUnlockEntity(profileId, "first_book"))
        }
        val distinctGenres = books.mapNotNull { it.genre.takeIf { g -> g.isNotBlank() } }.distinct()
        if (distinctGenres.size >= 3) {
            goalDao.unlockAchievement(AchievementUnlockEntity(profileId, "genres_3"))
        }
        if (notes.isNotEmpty()) {
            goalDao.unlockAchievement(AchievementUnlockEntity(profileId, "first_note"))
        }
        if (notes.count { it.type == NoteType.FAVORITE_QUOTATION } >= 5) {
            goalDao.unlockAchievement(AchievementUnlockEntity(profileId, "quotes_5"))
        }
    }
}
