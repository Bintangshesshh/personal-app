package com.personallife.app

import com.personallife.app.core.data.journal.Note
import com.personallife.app.feature.journal.RichText.Block
import com.personallife.app.feature.journal.RichText.Document
import com.personallife.app.feature.journal.matches
import com.personallife.app.feature.journal.notePreview
import com.personallife.app.feature.journal.visibleNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewTest {
    private val formatted = Document(
        "Kertas\nBaca buku", listOf(Block.HEADING, Block.DONE), listOf(0..2, 7..10),
    )
    private val note = Note(4, "Belanja", formatted.encode(), 100, pinned = true)

    @Test fun searchCrossesFormattingBoundariesAndKeepsRepositoryOrder() {
        val another = Note(5, "Kertas", "", 200)
        val notes = listOf(note, another)
        assertEquals(notes, visibleNotes(notes, emptyMap(), "  KERTAS ", null))
        assertTrue(matches(note, "", "baca buku"))
        assertEquals(formatted.text, notePreview(note))
    }

    @Test fun formatAndVersionMarkersAreNotSearchable() {
        for (marker in listOf("personal-life", "md1", "<!--", "##", "**", "- [x]", "x")) {
            assertFalse(marker, matches(note, "", marker))
            assertFalse(notePreview(note).contains(marker))
        }
    }

    @Test fun literalMarkdownRemainsSearchableAndOnlyPhotoNotesUseFallback() {
        val plain = note.copy(body = "**lama**")
        assertTrue(matches(plain, "", "**"))
        assertEquals(plain.body, notePreview(plain))
        assertEquals("", notePreview(note.copy(body = "")))
        assertEquals("Foto", notePreview(note.copy(title = "", body = "")))
    }
}
