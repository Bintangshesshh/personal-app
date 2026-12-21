package com.personallife.app

import com.personallife.app.feature.journal.RichText
import com.personallife.app.feature.journal.RichText.Block
import com.personallife.app.feature.journal.RichText.Document
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextTest {
    @Test fun unicodeAndLiteralMarkersSurviveRoundTrip() {
        val original = Document(
            "Buku 📚\n**é** e\u0301 \\ ##\n- [x] 明日\n",
            listOf(Block.HEADING, Block.OPEN, Block.DONE, Block.PARAGRAPH),
            listOf(0..6, 8..12),
        )
        assertEquals(original, RichText.decode(original.encode()))
        assertEquals(original.text, RichText.plainText(original.encode()))
    }

    @Test fun overlappingBoldSelectionsMergeAndCanBeSplit() {
        val merged = Document("abcdef").toggleBold(0, 4).toggleBold(2, 6)
        assertEquals(listOf(0..5), merged.bold)
        val split = merged.toggleBold(1, 5)
        assertEquals(listOf(0..0, 5..5), split.bold)
        assertEquals(split, RichText.decode(split.encode()))
    }

    @Test fun insertChecklistAfterHeadingAndCheckIt() {
        val heading = Document("").style(0, 0, Block.HEADING).edit("Judul", 0, null)
        val item = heading.edit("Judul\n", 5, false).style(6, 6, Block.OPEN)
            .edit("Judul\nBaca", 6, true)
        assertEquals(listOf(Block.HEADING, Block.OPEN), item.blocks)
        assertTrue(item.encode().endsWith("## Judul\n- [ ] **Baca**"))
        val done = RichText.decode(item.check(1).encode())
        assertEquals(Block.DONE, done.blocks.last())
        assertEquals(item, done.check(1))
    }

    @Test fun editsShiftExistingRangesAndKeepFollowingBlocks() {
        val base = Document("aaa\nend", listOf(Block.HEADING, Block.DONE), listOf(1..2))
        val inserted = base.edit("aaaa\nend", 1, false)
        assertEquals(listOf(2..3), inserted.bold)
        assertEquals(base, inserted.edit(base.text, 2, null))
        assertEquals(listOf(Block.HEADING), base.edit("aaend", 2, null).blocks)
    }

    @Test fun corruptedUnknownAndLegacyDocumentsStayLiteral() {
        val version = "<!-- personal-life:md1 -->\n"
        listOf("**lama**", "# teks\n- [x] asli", version + "**terbuka", version + "a\\",
            version + "x\\y", "<!-- personal-life:md2 -->\n## Baru").forEach { text ->
            assertEquals(Document(text), RichText.decode(text))
            assertEquals(text, RichText.plainText(Document(text).encode()))
        }
    }
}
