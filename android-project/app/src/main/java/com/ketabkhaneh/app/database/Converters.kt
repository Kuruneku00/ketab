package com.ketabkhaneh.app.database

import androidx.room.TypeConverter

class KetabkhanehConverters {
    @TypeConverter fun fromBookFormat(v: BookFormat): String = v.name
    @TypeConverter fun toBookFormat(v: String): BookFormat = BookFormat.valueOf(v)

    @TypeConverter fun fromReadingStatus(v: ReadingStatus): String = v.name
    @TypeConverter fun toReadingStatus(v: String): ReadingStatus = ReadingStatus.valueOf(v)

    @TypeConverter fun fromNoteType(v: NoteType): String = v.name
    @TypeConverter fun toNoteType(v: String): NoteType = NoteType.valueOf(v)

    @TypeConverter fun fromGoalType(v: GoalType): String = v.name
    @TypeConverter fun toGoalType(v: String): GoalType = GoalType.valueOf(v)

    @TypeConverter fun fromProfileStyle(v: ProfilePresentationStyle): String = v.name
    @TypeConverter fun toProfileStyle(v: String): ProfilePresentationStyle = ProfilePresentationStyle.valueOf(v)
}
