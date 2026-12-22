package com.personallife.app.core.data.journal

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

val initialJournalTags = listOf("Akademik", "Coding", "Baca", "Insight")

internal fun seedJournalTags(db: SupportSQLiteDatabase) {
    for (name in initialJournalTags) {
        db.execSQL("INSERT OR IGNORE INTO tags(name) SELECT ? WHERE NOT EXISTS (SELECT 1 FROM tags WHERE lower(name)=lower(?))", arrayOf(name, name))
    }
}

object JournalDefaults : RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) = seedJournalTags(db)
}
