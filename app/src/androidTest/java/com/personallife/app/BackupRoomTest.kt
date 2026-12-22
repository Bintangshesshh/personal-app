package com.personallife.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.Note
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BackupRoomTest {
    @Test fun exportRestoreIncludesSettingsAndPrivatePhotos(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, LifeDatabase::class.java).build()
        val path = "journal/${UUID.randomUUID()}.img"
        val photo = File(context.filesDir, path).apply { parentFile?.mkdirs() }
        try {
            val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
            try {
                photo.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally { bitmap.recycle() }
            val noteId = db.notes().save(Note(title = "Foto", body = "lokal", updatedAt = 100))
            db.notes().attach(Attachment(noteId = noteId, relativePath = path))
            val backup = BackupJson(db, context)
            val settings = JSONObject().put("profileName", "Nara").put("material", "TINTED")
            val exported = JSONObject(backup.export(settings))
            assertEquals(11, exported.getInt("schemaVersion"))
            assertEquals("Nara", exported.getJSONObject("settings").getString("profileName"))
            assertTrue(exported.getJSONObject("attachmentFiles").has(path))

            assertTrue(photo.delete())
            db.notes().delete(noteId)
            val restoredSettings = backup.restore(exported.toString())
            assertEquals("TINTED", restoredSettings?.getString("material"))
            assertEquals(listOf(path), db.notes().attachments(noteId).first().map { it.relativePath })
            val restoredPhoto = BitmapFactory.decodeFile(photo.absolutePath)
            assertNotNull(restoredPhoto)
            restoredPhoto?.recycle()
        } finally {
            photo.delete()
            db.close()
        }
    }
}
