package com.ketabkhaneh.app.database

import androidx.room.*

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val nickname: String = "",
    val avatarPath: String? = null,
    val accentHex: String = "#C6A15B",
    val symbolKey: String = "book",
    val presentationStyle: ProfilePresentationStyle = ProfilePresentationStyle.MAGICAL,
    val pinHash: String? = null,
    val biometricEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "libraries",
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class LibraryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val description: String = "",
    val colorHex: String = "#C6A15B",
    val iconKey: String = "library",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LibraryEntity::class,
            parentColumns = ["id"],
            childColumns = ["libraryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("libraryId"), Index("isbn")]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val libraryId: Long,
    val title: String,
    val author: String = "",
    val translator: String = "",
    val publisher: String = "",
    val language: String = "فارسی",
    val description: String = "",
    val format: BookFormat = BookFormat.PRINTED,
    val isbn: String = "",
    val totalPages: Int = 0,
    val currentPage: Int = 0,
    val totalAudioMinutes: Int = 0,
    val listenedAudioMinutes: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val genre: String = "",
    val publicationYear: String = "",
    val coverPath: String? = null,
    val pdfFilePath: String? = null,
    val pdfFileSizeBytes: Long = 0L,
    val pdfOriginalFileName: String = "",
    val pdfScrollOffset: Float = 0f,
    val pdfContentHash: String = "",
    val personalRating: Float = 0f,
    val status: ReadingStatus = ReadingStatus.NOT_STARTED,
    val personalReview: String = "",
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val startedAt: Long? = null,
    val pausedAt: Long? = null,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = when (format) {
            BookFormat.AUDIOBOOK -> if (totalAudioMinutes > 0) (listenedAudioMinutes.toFloat() / totalAudioMinutes).coerceIn(0f, 1f) else 0f
            else -> if (totalPages > 0) (currentPage.toFloat() / totalPages).coerceIn(0f, 1f) else 0f
        }
}

@Entity(
    tableName = "shelves",
    foreignKeys = [
        ForeignKey(
            entity = LibraryEntity::class,
            parentColumns = ["id"],
            childColumns = ["libraryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("libraryId")]
)
data class ShelfEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val libraryId: Long,
    val name: String,
    val colorHex: String = "#8E819F",
    val iconKey: String = "shelf",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "book_shelf_cross_ref",
    primaryKeys = ["bookId", "shelfId"],
    foreignKeys = [
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ShelfEntity::class, parentColumns = ["id"], childColumns = ["shelfId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("shelfId")]
)
data class BookShelfCrossRef(
    val bookId: Long,
    val shelfId: Long
)

@Entity(
    tableName = "reading_sessions",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("profileId"), Index("bookId"), Index("startedAt")]
)
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val bookId: Long?,
    val bookTitleSnapshot: String = "",
    val pagesRead: Int = 0,
    val durationMinutes: Int = 0,
    val durationSeconds: Long = 0L,
    val wasPomodoro: Boolean = false,
    val note: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("profileId"), Index("bookId")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val bookId: Long? = null,
    val type: NoteType,
    val content: String,
    val bookTitle: String = "",
    val authorName: String = "",
    val pageNumber: Int? = null,
    val speakerOrCharacter: String = "",
    val personalInterpretation: String = "",
    val category: String = "",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isPrivateLocked: Boolean = false,
    val isTrashed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goals",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("profileId")]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val title: String,
    val type: GoalType,
    val targetValue: Int,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "challenges",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("profileId")]
)
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val title: String,
    val description: String = "",
    val targetBooks: Int,
    val completedBooks: Int = 0,
    val startAt: Long = System.currentTimeMillis(),
    val endAt: Long,
    val rewardBadge: String = "نشان ویژه مطالعه",
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "achievements",
    primaryKeys = ["profileId", "achievementKey"],
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class AchievementUnlockEntity(
    val profileId: Long,
    val achievementKey: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lending_records",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("profileId"), Index("bookId")]
)
data class LendingRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val bookId: Long,
    val personName: String,
    val contactInfo: String = "",
    val lentAt: Long = System.currentTimeMillis(),
    val expectedReturnAt: Long? = null,
    val returnedAt: Long? = null,
    val isReturned: Boolean = false,
    val notes: String = ""
)

@Entity(
    tableName = "reading_diary_entries",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("profileId"), Index("createdAt")]
)
data class ReadingDiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val bookId: Long? = null,
    val eventType: String,
    val title: String,
    val reflection: String = "",
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "aurelius_memories",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("profileId")]
)
data class AureliusMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val memoryKey: String,
    val memoryValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "study_rooms",
    foreignKeys = [
        ForeignKey(entity = UserProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("profileId")]
)
data class StudyRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val themePreset: String = "magical_library",
    val windowScenery: String = "starry_night",
    val deskStyle: String = "antique_oak",
    val lampWarmth: Float = 0.7f,
    val ambientSoundKey: String = "silence",
    val createdAt: Long = System.currentTimeMillis()
)
