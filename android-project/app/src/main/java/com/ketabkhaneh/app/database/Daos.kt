package com.ketabkhaneh.app.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profiles ORDER BY createdAt ASC")
    fun observeAllProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE id = :id")
    suspend fun getById(id: Long): UserProfileEntity?

    @Query("SELECT * FROM user_profiles WHERE LOWER(TRIM(displayName)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByDisplayName(name: String): UserProfileEntity?

    @Insert
    suspend fun insert(profile: UserProfileEntity): Long

    @Update
    suspend fun update(profile: UserProfileEntity)

    @Delete
    suspend fun delete(profile: UserProfileEntity)
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM libraries WHERE profileId = :profileId ORDER BY createdAt ASC")
    fun observeLibraries(profileId: Long): Flow<List<LibraryEntity>>

    @Insert
    suspend fun insert(library: LibraryEntity): Long

    @Update
    suspend fun update(library: LibraryEntity)

    @Delete
    suspend fun delete(library: LibraryEntity)

    @Query("SELECT * FROM shelves WHERE libraryId = :libraryId ORDER BY createdAt ASC")
    fun observeShelves(libraryId: Long): Flow<List<ShelfEntity>>

    @Insert
    suspend fun insertShelf(shelf: ShelfEntity): Long

    @Delete
    suspend fun deleteShelf(shelf: ShelfEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkBookToShelf(crossRef: BookShelfCrossRef)

    @Delete
    suspend fun unlinkBookFromShelf(crossRef: BookShelfCrossRef)
}

@Dao
interface BookDao {
    @Query("SELECT * FROM books WHERE profileId = :profileId AND isHidden = 0 ORDER BY updatedAt DESC")
    fun observeBooksForProfile(profileId: Long): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE profileId = :profileId AND libraryId = :libraryId AND isHidden = 0 ORDER BY updatedAt DESC")
    fun observeBooksForLibrary(profileId: Long, libraryId: Long): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: Long): BookEntity?

    @Query("SELECT * FROM books WHERE profileId = :profileId AND isbn = :isbn LIMIT 1")
    suspend fun findDuplicateByIsbn(profileId: Long, isbn: String): BookEntity?

    @Query("SELECT * FROM books WHERE profileId = :profileId AND pdfContentHash = :hash AND pdfContentHash != '' LIMIT 1")
    suspend fun findDuplicateByPdfHash(profileId: Long, hash: String): BookEntity?

    @Query("SELECT COALESCE(SUM(pdfFileSizeBytes), 0) FROM books WHERE profileId = :profileId AND format = 'PDF'")
    fun observePdfStorageBytes(profileId: Long): Flow<Long>

    @Query("SELECT * FROM books WHERE profileId = :profileId AND (title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' OR genre LIKE '%' || :query || '%')")
    suspend fun searchBooks(profileId: Long, query: String): List<BookEntity>

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Delete
    suspend fun delete(book: BookEntity)
}

@Dao
interface ReadingSessionDao {
    @Query("SELECT * FROM reading_sessions WHERE profileId = :profileId ORDER BY startedAt DESC")
    fun observeSessions(profileId: Long): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions WHERE profileId = :profileId AND bookId = :bookId ORDER BY startedAt DESC")
    fun observeSessionsForBook(profileId: Long, bookId: Long): Flow<List<ReadingSessionEntity>>

    @Insert
    suspend fun insert(session: ReadingSessionEntity): Long

    @Delete
    suspend fun delete(session: ReadingSessionEntity)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE profileId = :profileId AND isTrashed = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActiveNotes(profileId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE profileId = :profileId AND isTrashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashedNotes(profileId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE profileId = :profileId AND bookId = :bookId AND isTrashed = 0 ORDER BY updatedAt DESC")
    fun observeNotesForBook(profileId: Long, bookId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE profileId = :profileId AND isTrashed = 0 AND (content LIKE '%' || :query || '%' OR bookTitle LIKE '%' || :query || '%' OR authorName LIKE '%' || :query || '%' OR tagsCsv LIKE '%' || :query || '%')")
    suspend fun searchNotes(profileId: Long, query: String): List<NoteEntity>

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun deletePermanently(note: NoteEntity)
}

@Dao
interface GoalAndChallengeDao {
    @Query("SELECT * FROM goals WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeGoals(profileId: Long): Flow<List<GoalEntity>>

    @Insert
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Query("SELECT * FROM challenges WHERE profileId = :profileId ORDER BY startAt DESC")
    fun observeChallenges(profileId: Long): Flow<List<ChallengeEntity>>

    @Insert
    suspend fun insertChallenge(challenge: ChallengeEntity): Long

    @Update
    suspend fun updateChallenge(challenge: ChallengeEntity)

    @Query("SELECT * FROM achievements WHERE profileId = :profileId")
    fun observeAchievements(profileId: Long): Flow<List<AchievementUnlockEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockAchievement(unlock: AchievementUnlockEntity)
}

@Dao
interface DiaryAndExtraDao {
    @Query("SELECT * FROM reading_diary_entries WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeDiary(profileId: Long): Flow<List<ReadingDiaryEntity>>

    @Insert
    suspend fun insertDiary(entry: ReadingDiaryEntity): Long

    @Delete
    suspend fun deleteDiary(entry: ReadingDiaryEntity)

    @Query("SELECT * FROM lending_records WHERE profileId = :profileId ORDER BY lentAt DESC")
    fun observeLendings(profileId: Long): Flow<List<LendingRecordEntity>>

    @Insert
    suspend fun insertLending(record: LendingRecordEntity): Long

    @Update
    suspend fun updateLending(record: LendingRecordEntity)

    @Query("SELECT * FROM aurelius_memories WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observeAureliusMemories(profileId: Long): Flow<List<AureliusMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: AureliusMemoryEntity): Long

    @Delete
    suspend fun deleteMemory(memory: AureliusMemoryEntity)

    @Query("DELETE FROM aurelius_memories WHERE profileId = :profileId")
    suspend fun clearMemories(profileId: Long)

    @Query("SELECT * FROM study_rooms WHERE profileId = :profileId ORDER BY createdAt ASC")
    fun observeStudyRooms(profileId: Long): Flow<List<StudyRoomEntity>>

    @Insert
    suspend fun insertStudyRoom(room: StudyRoomEntity): Long
}
