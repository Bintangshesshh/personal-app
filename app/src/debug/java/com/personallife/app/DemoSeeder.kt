package com.personallife.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.room.withTransaction
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.fitness.suggestFoodTags
import com.personallife.app.core.data.you.SettingsRepository
import com.personallife.app.core.data.you.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.*

/** Explicit adb broadcast in the isolated -Pshots debug APK only. */
@AndroidEntryPoint
class DemoSeeder : BroadcastReceiver() {
    @Inject lateinit var room: LifeDatabase
    @Inject lateinit var settings: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (context.packageName != "com.personallife.app.debug.shots") return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                settings.setTheme(ThemeMode.valueOf(requireNotNull(intent.getStringExtra("theme"))))
                room.withTransaction {
                    seed(context)
                    if (intent.getBooleanExtra("emptyLists", false)) {
                        room.openHelper.writableDatabase.execSQL("DELETE FROM tasks")
                        room.openHelper.writableDatabase.execSQL("DELETE FROM notes")
                    }
                }
                pending.resultCode = 42
            } catch (e: Exception) {
                Log.e("DemoSeeder", "Seed failed", e)
                pending.resultCode = 1
            } finally {
                pending.finish()
            }
        }
    }

    // Mirrors studentExamples() in personal-life-v3.html. Never clear an existing database.
    private fun seed(context: Context) {
        val db = room.openHelper.writableDatabase
        if (db.query("SELECT 1 FROM tasks LIMIT 1").use { it.moveToFirst() }) return
        fun add(table: String, vararg values: Any?) {
            db.execSQL("INSERT INTO $table VALUES (" + values.joinToString { "?" } + ")", values)
        }
        val now = LocalDateTime.now()
        val day = now.toLocalDate().toEpochDay()
        val minute = now.hour * 60 + now.minute
        fun at(offset: Int, minutes: Int) = now.toLocalDate().plusDays(offset.toLong()).atStartOfDay()
            .plusMinutes((minute + minutes).coerceIn(0, 1439).toLong()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        fun task(id: Int, title: String, d: Int, delta: Int, category: String, priority: String, mit: Int = 0, done: Int = 0) {
            val shift = if (delta > 0) (delta * minOf(1.0, (1439 - minute) / 190.0)).roundToInt() else delta
            val pillar = if (category in listOf("PROYEK", "RUMAH")) "NONE" else category
            add("tasks", id, title, day + d, Math.floorMod(minute + shift, 1440), category, priority,
                "", "NONE", done, null, null, null, mit, pillar, null)
        }
        task(1, "Ulangi kartu biologi", 0, -50, "AKADEMIK", "LOW", done = 1)
        task(2, "Latihan persamaan kuadrat", 0, 60, "AKADEMIK", "HIGH", 1)
        task(3, "Perbaiki fungsi pencarian", 0, 120, "CODING", "MEDIUM", 1)
        task(4, "Baca bab tentang kebiasaan", 0, 180, "BACA", "LOW")
        task(5, "Rapikan meja belajar", -2, 100, "RUMAH", "LOW", done = 1)
        task(6, "Kuis bahasa Inggris", 1, 90, "AKADEMIK", "HIGH")
        task(7, "Kirim prototipe aplikasi", 3, 130, "PROYEK", "HIGH")
        task(8, "Susun bahan presentasi", 2, 60, "PROYEK", "MEDIUM", done = 1)
        task(9, "Catat kosakata", -1, 30, "AKADEMIK", "MEDIUM", done = 1)
        listOf(
            "Cara kerja pencarian biner" to "Bandingkan nilai tengah dengan target. Ulangi pencarian di bagian yang masih mungkin.",
            "Membangun rutinitas kecil" to "Letakkan buku di atas meja setelah sarapan. Mulai dari satu halaman setiap pagi.",
            "Persamaan kuadrat" to "Coba faktorisasi sebelum memakai rumus umum. Periksa kedua akar dengan substitusi.",
            "Catatan proyek pertama" to "Buat prototipe, lalu minta teman menguji alur pencarian.",
            "Jeda setelah belajar" to "Makan siang sambil mencatat satu pertanyaan untuk sesi berikutnya.",
        ).forEachIndexed { i, (title, body) ->
            add("notes", i + 1, title, body, at(-i, 0), if (i == 0) 1 else 0, listOf(2,3,1,2,1)[i], null)
        }
        // The two illustrations are rendered from photo(1) and photo(2) in the local HTML.
        listOf(2, 5).forEachIndexed { i, noteId ->
            val path = "journal/00000000-0000-4000-8000-00000000000$noteId.img"
            val file = java.io.File(context.filesDir, path)
            file.parentFile?.mkdirs()
            context.assets.open("note-${i+1}.jpg").use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            add("attachments", i+1, noteId, path)
        }
        listOf("Coding 30 mnt", "Baca 15 hal", "Active recall 20 mnt", "Olahraga ringan").forEachIndexed { i, name ->
            // upgrade(studentExamples()) links these to activity, discarding stale manual checks.
            val pillar = listOf("CODING", "BACA", "AKADEMIK", "OLAHRAGA")[i]
            add("habits", i + 1, name, pillar, listOf(30,15,20,10)[i], day - 6)
        }
        add("books", 1, "Atomic Habits", 320, 85, 1, 0)
        listOf(5,12,18,6,9,3,7).forEachIndexed { i, pages ->
            add("reading_logs", i + 1, 1, day - i, at(-i, 0), pages, 0, null)
        }
        listOf(35,25,65,10,30,40,60,35).forEachIndexed { i, duration ->
            val d = listOf(0,0,-1,-1,-2,-3,-4,-6)[i]
            val pillar = listOf("AKADEMIK","CODING","BACA")[listOf(0,1,0,2,1,0,1,0)[i]]
            add("focus_sessions", "demo-$i", pillar, null, at(d, -35-i*25), day+d, duration*60, "TIMER", 0)
        }
        listOf(18,22,16).forEachIndexed { i, duration ->
            add("workouts", i+1, at(-2*i, -30-30*i), day-2*i, duration*60)
        }
        listOf("Squat","Push-up","Plank","Glute Bridge","Lunges","Superman").forEachIndexed { i, name ->
            add("exercises", i+1, i/2+1, name, if (i in 2..3) 3 else 2, listOf(10,6,0,10,8,8)[i],
                0.0, if (i == 2) "DURASI" else "REPETISI", if (i == 2) 20 else 0)
        }
        listOf("Bubur ayam","Nasi ayam","Telur","Kopi").forEachIndexed { i, name ->
            add("food_favorites", name.lowercase(), name, suggestFoodTags(name), if (i < 3) "Normal" else null, null, at(0, 0)-i)
        }
        add("water_logs", day, 3)
        add("water_logs", day-1, 6)
        var foodId = 0
        fun meal(id: Int, time: Int, vararg names: String) {
            add("meals", id, if (id <= 2) day else day-1, if (id%2 == 1) "MORNING" else "MIDDAY", time, 0)
            names.forEach { add("foods", ++foodId, id, it, null, time, suggestFoodTags(it), null) }
        }
        meal(1, 450, "Bubur ayam", "Pisang")
        meal(2, 735, "Nasi ayam bakar", "Tempe")
        meal(3, Math.floorMod(minute-240, 1440), "Roti telur")
        meal(4, Math.floorMod(minute-120, 1440), "Soto ayam")
        add("steps_daily", day, 6820, 5100.0, "PHONE_SENSOR", at(0, 0))
        listOf("Dina Putri", "Raka Pratama", "Nadia Utami", "Adi Wijaya").forEachIndexed { i, name ->
            add("favorite_contacts", i + 1, name, if (i % 2 == 0) "WHATSAPP" else "TELEGRAM",
                if (i % 2 == 0) "0000000000$i" else "demo_personal_life_$i")
        }
        listOf("Editor","PDF","Anki","Catatan","Browser","Kamus","WhatsApp","Telegram",
            "YouTube","Game","Spotify","Kamera","Jam","Kalender").forEachIndexed { i, name ->
            val category = when (i) {
                0,1,2,3,5 -> "BELAJAR"
                6,7 -> "KOMUNIKASI"
                8,9,10 -> "HIBURAN"
                else -> "UTILITAS"
            }
            add("quick_apps", i+1, name, "demo.app$i", i, null, null, category)
        }
    }
}
