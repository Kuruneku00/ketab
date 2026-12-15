package com.ketabkhaneh.app.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Production Room database.
 * Starts completely empty with ZERO pre-populated user data.
 * Never uses fallbackToDestructiveMigration so user reading history is never lost.
 */
@Database(
    entities = [
        UserProfileEntity::class,
        LibraryEntity::class,
        BookEntity::class,
        ShelfEntity::class,
        BookShelfCrossRef::class,
        ReadingSessionEntity::class,
        NoteEntity::class,
        GoalEntity::class,
        ChallengeEntity::class,
        AchievementUnlockEntity::class,
        LendingRecordEntity::class,
        ReadingDiaryEntity::class,
        AureliusMemoryEntity::class,
        StudyRoomEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(KetabkhanehConverters::class)
abstract class KetabkhanehDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun libraryDao(): LibraryDao
    abstract fun bookDao(): BookDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun noteDao(): NoteDao
    abstract fun goalAndChallengeDao(): GoalAndChallengeDao
    abstract fun diaryAndExtraDao(): DiaryAndExtraDao

    companion object {
        @Volatile
        private var INSTANCE: KetabkhanehDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN pdfFilePath TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE books ADD COLUMN pdfFileSizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE books ADD COLUMN pdfOriginalFileName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE books ADD COLUMN pdfScrollOffset REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE books ADD COLUMN pdfContentHash TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): KetabkhanehDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KetabkhanehDatabase::class.java,
                    "ketabkhaneh_production.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
