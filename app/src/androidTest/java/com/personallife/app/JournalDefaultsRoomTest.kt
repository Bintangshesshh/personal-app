package com.personallife.app

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.journal.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class JournalDefaultsRoomTest {
    @Test fun defaultsPreserveCustomTagsAndAttachmentPreview() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java).build()
        try {
            val notes = db.notes()
            val oldTag = notes.saveTag(Tag(name = "Ide"))
            val coding = notes.saveTag(Tag(name = "coding"))
            val note = notes.save(Note(title = "Lama", body = "Isi", updatedAt = 100, pinned = true, tagId = oldTag))
            db.withTransaction {
                seedJournalTags(db.openHelper.writableDatabase)
                seedJournalTags(db.openHelper.writableDatabase)
            }
            val tags = notes.tags().first()
            assertEquals(setOf("Ide", "coding", "Akademik", "Baca", "Insight"), tags.map { it.name }.toSet())
            assertEquals(coding, tags.single { it.name == "coding" }.id)
            assertEquals(oldTag, notes.find(note)?.tagId)
            assertTrue(notes.find(note)?.pinned == true)
            val first = notes.attach(Attachment(noteId = note, relativePath = "journal/first.img"))
            notes.attach(Attachment(noteId = note, relativePath = "journal/second.img"))
            assertEquals(first, notes.attachmentPreviews().first().single().id)
        } finally { db.close() }
    }
}
