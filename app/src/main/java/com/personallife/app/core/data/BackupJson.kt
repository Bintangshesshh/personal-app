package com.personallife.app.core.data

import android.database.Cursor
import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import com.personallife.app.core.data.focus.FocusSource
import com.personallife.app.core.data.focus.validFocusSession
import com.personallife.app.core.data.task.Pillar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.io.File
import java.io.ByteArrayInputStream
import java.util.UUID
import androidx.sqlite.db.SupportSQLiteDatabase
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

const val BACKUP_VERSION = 13

/** Internal database layer. Only restore files selected and confirmed by the owner. */
class BackupJson private constructor(private val database: LifeDatabase, private val filesDir: File?) {
    @Inject constructor(database: LifeDatabase, @ApplicationContext context: Context) : this(database, context.filesDir)
    constructor(database: LifeDatabase) : this(database, null)
    // Parent tables first. No identifiers or SQL are accepted from the file.
    private val growthTables = listOf("habits", "habit_logs", "books", "reading_logs", "movement_breaks", "follow_ups", "personal_insights")
    private val drafts = listOf("active_focus", "live_workout")
    private val tables = listOf(
        "tasks", "tags", "notes", "attachments", "meals", "foods",
        "workouts", "exercises", "steps_daily", "location_points", "quick_apps", "favorite_contacts",
        "focus_sessions", "pillar_day_targets", "insight_states", "water_logs", "food_favorites",
    ) + growthTables + drafts

    suspend fun export(settings: JSONObject? = null): String = withContext(Dispatchers.IO) {
        val root = JSONObject().put("format", 1).put("schema", BACKUP_VERSION).put("schemaVersion", BACKUP_VERSION)
        settings?.let { root.put("settings", it) }
        database.runInTransaction {
            val db = database.openHelper.writableDatabase
            for (table in tables) {
                val rows = JSONArray()
                db.query("SELECT * FROM $table").use { cursor ->
                    val columns = cursor.columnNames
                    while (cursor.moveToNext()) {
                        val row = JSONObject()
                        columns.forEachIndexed { index, column ->
                            row.put(column, when (cursor.getType(index)) {
                                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                                Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
                                else -> error("Tipe kolom tidak didukung")
                            })
                        }
                        rows.put(row)
                    }
                }
                root.put(table, rows)
            }
        }
        val imageFiles = JSONObject()
        val attachmentRows = root.getJSONArray("attachments")
        if (attachmentRows.length() > 0 && filesDir != null) {
            for (index in 0 until attachmentRows.length()) {
                val path = attachmentRows.getJSONObject(index).getString("relativePath")
                val file = resolvePhoto(path) ?: error("Berkas lampiran tidak tersedia")
                require(file.isFile && file.length() in 1..(32L * 1024 * 1024))
                imageFiles.put(path, Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
            }
            root.put("attachmentFiles", imageFiles)
        }
        root.toString()
    }

    suspend fun restore(json: String): JSONObject? = withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        require(!root.has("settings") || root.isNull("settings") || root.optJSONObject("settings") != null)
        require(!root.has("attachmentFiles") || root.isNull("attachmentFiles") || root.optJSONObject("attachmentFiles") != null)
        val schema = root.getInt("schema")
        require(root.getInt("format") == 1 && schema in 3..BACKUP_VERSION)
        require(root.has("schemaVersion") && root.getInt("schemaVersion") == schema)
        if (schema < 6) {
            root.put("focus_sessions", JSONArray())
            root.put("pillar_day_targets", JSONArray())
        }
        if (schema < 8) root.put("insight_states", JSONArray())
        if (schema < 10) {
            root.put("water_logs", JSONArray()).put("food_favorites", JSONArray())
            val meals = root.getJSONArray("meals")
            val minutes = (0 until meals.length()).associate { index ->
                val meal = meals.getJSONObject(index); meal.getLong("id") to meal.getInt("minute")
            }
            val foods = root.getJSONArray("foods")
            for (index in 0 until foods.length()) {
                val food = foods.getJSONObject(index)
                require(!food.has("minute") && !food.has("tags") && !food.has("portion"))
                food.put("minute", requireNotNull(minutes[food.getLong("mealId")]))
                    .put("tags", com.personallife.app.core.data.fitness.suggestFoodTags(food.getString("description")))
                    .put("portion", JSONObject.NULL)
            }
        }
        if (schema < 13) drafts.forEach { root.put(it, JSONArray()) }
        if (schema < 12) growthTables.forEach { root.put(it, JSONArray()) }
        require(tables.all { root.optJSONArray(it) != null })
        require(root.getJSONArray("habits").length() <= 5)
        val personal = root.getJSONArray("personal_insights")
        val ids = (0 until personal.length()).map { personal.getJSONObject(it).getInt("id") }.toSet()
        for (table in listOf("notes", "tasks", "insight_states")) {
            val rows = root.getJSONArray(table)
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                if (!row.isNull("insightId")) {
                    val id = row.getInt("insightId")
                    require(id in 0..39 || id in ids)
                }
            }
        }
        val books = root.getJSONArray("books")
        require((0 until books.length()).count { books.getJSONObject(it).getInt("active") == 1 } <= 1)
        val attachments = root.getJSONArray("attachments")
        val staged = mutableListOf<Pair<File, File>>()
        val files = root.optJSONObject("attachmentFiles")
        require(attachments.length() == 0 || (files != null && filesDir != null))
        if (attachments.length() > 0) {
            requireNotNull(files)
            requireNotNull(filesDir)
            require(files.length() == attachments.length())
            val expected = (0 until attachments.length()).map { attachments.getJSONObject(it).getString("relativePath") }.toSet()
            require(expected.size == attachments.length() && expected == files.keys().asSequence().toSet())
            val stageDir = File(filesDir, ".backup-stage-${UUID.randomUUID()}").apply { check(mkdirs()) }
            try {
                files.keys().forEach { path ->
                    val destination = resolvePhoto(path) ?: error("Jalur lampiran tidak valid")
                    val bytes = Base64.decode(files.getString(path), Base64.DEFAULT)
                    require(bytes.size in 1..(32 * 1024 * 1024) && isImage(bytes))
                    val stage = File(stageDir, destination.name)
                    stage.writeBytes(bytes)
                    staged += stage to destination
                }
            } catch (error: Throwable) {
                stageDir.deleteRecursively()
                throw error
            }
        } else if (files != null) {
            require(files.length() == 0)
        }
        try {
            validateRowKeys(root, schema)
            prevalidateRows(root, schema)
            database.runInTransaction {
            val db = database.openHelper.writableDatabase
            tables.asReversed().forEach { db.execSQL("DELETE FROM $it") }
            tables.forEach { insertRows(db, it, root.getJSONArray(it), schema) }
            if (schema < 13) {
                backfillPillarTargets(db)
                com.personallife.app.core.data.journal.seedJournalTags(db)
            }
            db.query("""SELECT s.insightId FROM insight_states s JOIN notes n ON n.id=s.savedNoteId
                WHERE n.insightId IS NULL OR n.insightId != s.insightId""").use { require(!it.moveToFirst()) }
            db.query("""SELECT n.id FROM notes n LEFT JOIN insight_states s ON s.savedNoteId=n.id AND s.insightId=n.insightId
                WHERE n.insightId IS NOT NULL AND s.insightId IS NULL""").use { require(!it.moveToFirst()) }
            db.query("PRAGMA foreign_key_check").use { require(!it.moveToFirst()) }
            }
            val replaced = mutableListOf<Pair<File, File?>>()
            try {
                staged.forEach { (stage, destination) ->
                    destination.parentFile?.mkdirs()
                    val previous = if (destination.exists()) File(stage.parentFile, "old-${destination.name}") else null
                    if (previous != null) check(destination.renameTo(previous))
                    try {
                        check(stage.renameTo(destination))
                        replaced += destination to previous
                    } catch (failure: Throwable) {
                        if (previous != null) check(previous.renameTo(destination))
                        throw failure
                    }
                }
            } catch (failure: Throwable) {
                replaced.asReversed().forEach { (destination, previous) ->
                    destination.delete()
                    if (previous != null) check(previous.renameTo(destination))
                }
                throw failure
            }
            val retained = (0 until attachments.length()).map { attachments.getJSONObject(it).getString("relativePath") }.toSet()
            filesDir?.let { directory ->
                File(directory, "journal").listFiles()?.filter { it.name.matches(Regex("[a-f0-9-]{36}\\.img")) }
                    ?.filterNot { "journal/${it.name}" in retained }?.forEach { it.delete() }
            }
        } finally {
            staged.firstOrNull()?.first?.parentFile?.deleteRecursively()
        }
        root.optJSONObject("settings")
    }

    /** Reject unknown/missing columns before any existing row is deleted. */
    private fun validateRowKeys(root: JSONObject, schema: Int) {
        val db = database.openHelper.readableDatabase
        for (table in tables) {
            val columns = db.query("SELECT * FROM $table LIMIT 0").use { it.columnNames.toSet() }
            val rows = root.getJSONArray(table)
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val expected = columns.toMutableSet()
                if (table == "tasks" && schema < 5) { expected.remove("isMit"); expected.remove("pillar") }
                if ((table == "notes" || table == "tasks") && schema < 8) expected.remove("insightId")
                if (table == "workouts" && schema < 7) expected.remove("day")
                if (table == "workouts" && schema < 11) expected.remove("durationSec")
                if (table == "exercises" && schema < 11) { expected.remove("type"); expected.remove("durationSec") }
                if (table == "quick_apps" && schema < 9) expected.remove("category")
                require(row.keys().asSequence().toSet() == expected) { "Kolom backup $table tidak cocok" }
            }
        }
    }

    /** Run the complete row parser against TEMP shadow tables before replacing real data. */
    private fun prevalidateRows(root: JSONObject, schema: Int) {
        database.runInTransaction {
            val db = database.openHelper.writableDatabase
            try {
                tables.forEach { table ->
                    db.execSQL("CREATE TEMP TABLE `$table` AS SELECT * FROM main.`$table` WHERE 0")
                }
                tables.forEach { table ->
                    val source = root.getJSONArray(table)
                    val copy = JSONArray()
                    for (index in 0 until source.length()) copy.put(JSONObject(source.getJSONObject(index).toString()))
                    insertRows(db, table, copy, schema)
                }
                db.query("""SELECT 1 FROM follow_ups l LEFT JOIN notes n ON l.noteId=n.id
                    LEFT JOIN tasks t ON l.taskId=t.id WHERE n.id IS NULL OR t.id IS NULL""").use {
                    require(!it.moveToFirst()) { "Tindak lanjut tanpa catatan atau tugas." }
                }
                db.query("SELECT sessionId FROM reading_logs WHERE sessionId IS NOT NULL GROUP BY sessionId HAVING COUNT(*)>1").use {
                    require(!it.moveToFirst()) { "Sesi baca ganda." }
                }
                db.query("""SELECT 1 FROM reading_logs l LEFT JOIN books b ON l.bookId=b.id
                    LEFT JOIN focus_sessions f ON l.sessionId=f.id WHERE b.id IS NULL
                    OR (l.sessionId IS NOT NULL AND (f.id IS NULL OR f.pillar!='BACA'
                    OR f.durationSec!=l.seconds OR f.pages!=l.pages OR f.day!=l.day))""").use { require(!it.moveToFirst()) }
                db.query("""SELECT 1 FROM books b JOIN reading_logs l ON b.id=l.bookId
                    GROUP BY b.id HAVING SUM(l.pages)>b.page""").use { require(!it.moveToFirst()) }
                db.query("""SELECT 1 FROM habit_logs l LEFT JOIN habits h ON h.id=l.habitId
                    WHERE h.id IS NULL OR (h.pillar!='NONE' AND l.day>=h.since)""").use { require(!it.moveToFirst()) }
            } finally {
                tables.asReversed().forEach { table -> db.execSQL("DROP TABLE IF EXISTS temp.`$table`") }
            }
        }
    }

    private fun resolvePhoto(path: String): File? {
        if (!path.matches(Regex("journal/[a-f0-9-]{36}\\.img"))) return null
        return filesDir?.let { File(it, path) }
    }

    private fun isImage(bytes: ByteArray): Boolean = runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(ByteArrayInputStream(bytes), null, options)
        options.outWidth in 1..8192 && options.outHeight in 1..8192 &&
            options.outWidth.toLong() * options.outHeight <= 40_000_000L &&
            options.outMimeType in setOf("image/png", "image/jpeg", "image/webp")
    }.getOrDefault(false)

    private fun insertRows(db: SupportSQLiteDatabase, table: String, rows: JSONArray, schema: Int) {
        val columns = db.query("SELECT * FROM $table LIMIT 0").use { it.columnNames }
        val marks = columns.joinToString { "?" }
        val fields = columns.joinToString { "`$it`" }
        for (index in 0 until rows.length()) {
            val row = rows.getJSONObject(index)
            if (table == "tasks" && schema < 5) {
                require(!row.has("isMit") && !row.has("pillar"))
                row.put("isMit", 0).put("pillar", "NONE")
            }
            if (table == "workouts" && schema < 7) {
                require(!row.has("day"))
                row.put("day", Instant.ofEpochMilli(row.getLong("startedAt")).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay())
            }
            if ((table == "notes" || table == "tasks") && schema < 8) {
                require(!row.has("insightId"))
                row.put("insightId", JSONObject.NULL)
            }
            if (table == "personal_insights") {
                require(row.getInt("id") in 40 until Int.MAX_VALUE && row.getInt("deleted") in 0..1)
                com.personallife.app.core.data.insight.InsightCategory.valueOf(row.getString("category"))
                require(row.getString("title").length <= 70 && row.getString("body").length <= 400 && row.getString("action").length <= 30)
                if (row.getInt("deleted") == 0) require(row.getString("title").isNotBlank() && row.getString("body").isNotBlank())
            }
            if (table == "insight_states") {
                require(!row.isNull("insightId") && row.getInt("favorite") in 0..1)
                if (!row.isNull("lastShownDate")) LocalDate.ofEpochDay(row.getLong("lastShownDate"))
            }
            if (table == "quick_apps") {
                if (schema < 9) {
                    require(!row.has("category"))
                    row.put("category", "UTILITAS")
                }
                com.personallife.app.core.data.you.QuickAppCategory.valueOf(row.getString("category"))
            }
            if (table == "workouts") {
                if (schema < 11) {
                    require(!row.has("durationSec")); row.put("durationSec", JSONObject.NULL)
                }
                require(row.isNull("durationSec") || row.getLong("durationSec") in 0L..86400L)
            }
            if (table == "exercises") {
                if (schema < 11) {
                    require(!row.has("type") && !row.has("durationSec"))
                    row.put("type", "REPETISI").put("durationSec", 0)
                }
                val exercise = com.personallife.app.core.data.fitness.WorkoutExercise(
                    sessionId = row.getLong("sessionId"), name = row.getString("name"), sets = row.getInt("sets"), reps = row.getInt("reps"),
                    weightKg = if (row.isNull("weightKg")) null else row.getDouble("weightKg"),
                    type = com.personallife.app.core.data.fitness.ExerciseType.valueOf(row.getString("type")), durationSec = row.getInt("durationSec"),
                )
                require(com.personallife.app.core.data.fitness.validExercise(exercise))
            }
            require(row.length() == columns.size)
            if (table == "attachments") {
                val path = row.getString("relativePath")
                require(resolvePhoto(path) != null)
            }
            if (table == "tasks") {
                require(row.isNull("anchorDay") || row.getInt("anchorDay") in 1..31)
                require(row.getString("title").isNotBlank() && row.getString("title").length <= 150)
                require(row.getInt("minute") in 0..1439)
                require(row.isNull("reminderMinutes") || row.getInt("reminderMinutes") in listOf(0, 10, 15, 60))
                require(row.getInt("isMit") in 0..1)
                com.personallife.app.core.data.task.Pillar.valueOf(row.getString("pillar"))
                com.personallife.app.core.data.task.Category.valueOf(row.getString("category"))
                com.personallife.app.core.data.task.Priority.valueOf(row.getString("priority"))
                com.personallife.app.core.data.task.Recurrence.valueOf(row.getString("recurrence"))
            }
            if (table == "meals") {
                val slot = com.personallife.app.core.data.fitness.MealSlot.valueOf(row.getString("slot"))
                require(row.getInt("minute") in 0..1439 && row.getInt("skipped") in 0..1)
                require(slot != com.personallife.app.core.data.fitness.MealSlot.SNACK || row.getInt("skipped") == 0)
                LocalDate.ofEpochDay(row.getLong("day"))
            }
            if (table == "foods" || table == "food_favorites") {
                require(row.getString("description").isNotBlank() && row.getInt("tags") in 0..7)
                require(row.isNull("calories") || row.getInt("calories") >= 0)
                require(row.isNull("portion") || row.getString("portion").length <= 80)
                if (table == "foods") require(row.getInt("minute") in 0..1439)
                else require(row.getString("nameKey") == row.getString("description").trim().lowercase(java.util.Locale.ROOT))
            }
            when (table) {
                "live_workout" -> {
                    require(row.getInt("slot") == 0)
                    com.personallife.app.core.data.fitness.decodeTraining(row.getString("payload"))
                }
                "active_focus" -> {
                    require(row.getInt("slot") == 0 && row.getString("token").isNotBlank())
                    require(Pillar.valueOf(row.getString("pillar")) in com.personallife.app.core.data.focus.focusPillars)
                    FocusSource.valueOf(row.getString("source"))
                    require(row.getLong("limitSec") in 0..86400 && row.getLong("accumulatedMillis") in 0..86400000)
                    require(row.getInt("pages") in -1..9999 && row.getInt("inputMinutes") in -1..999)
                    require(row.getInt("custom") in 0..1 && row.getInt("completeTask") in 0..1)
                    if (!row.isNull("startDay")) LocalDate.ofEpochDay(row.getLong("startDay"))
                }
                "habits" -> {
                    require(row.getString("name").isNotBlank() && row.getInt("target") in 1..9999)
                    Pillar.valueOf(row.getString("pillar"))
                    LocalDate.ofEpochDay(row.getLong("since"))
                }
                "books" -> {
                    val total = row.getInt("total")
                    val page = row.getInt("page")
                    require(row.getString("title").isNotBlank() && total in 1..99999 && page in 0..total)
                    require(row.getInt("done") == (if (page == total) 1 else 0))
                    require(row.getInt("active") in 0..(if (page == total) 0 else 1))
                }
                "reading_logs" -> {
                    LocalDate.ofEpochDay(row.getLong("day"))
                    val seconds = row.getLong("seconds")
                    val pages = row.getInt("pages")
                    require(pages in 0..99999 && seconds in 0..86400 && (pages > 0 || seconds > 0))
                }
                "habit_logs" -> LocalDate.ofEpochDay(row.getLong("day"))
                "movement_breaks" -> {
                    LocalDate.ofEpochDay(row.getLong("day"))
                    require(row.getInt("minutes") in listOf(3, 5))
                }
            }
            if (table == "water_logs") {
                LocalDate.ofEpochDay(row.getLong("day"))
                require(row.getInt("glasses") >= 0)
            }
            if (table == "focus_sessions") {
                require(row.getString("id").isNotBlank())
                require(validFocusSession(Pillar.valueOf(row.getString("pillar")), FocusSource.valueOf(row.getString("source")),
                    row.getLong("durationSec"), row.getInt("pages")))
                LocalDate.ofEpochDay(row.getLong("day"))
            }
            if (table == "workouts" || table == "pillar_day_targets") LocalDate.ofEpochDay(row.getLong("day"))
            if (table == "pillar_day_targets") {
                com.personallife.app.core.data.focus.PillarTargets(
                    row.getInt("academic"), row.getInt("coding"), row.getInt("reading"), row.getInt("workout"),
                )
            }
            if (table == "steps_daily") {
                com.personallife.app.core.data.fitness.StepSource.valueOf(row.getString("source"))
                LocalDate.ofEpochDay(row.getLong("day"))
                require(row.getLong("steps") >= 0 && row.getLong("syncedAt") >= 0)
                require(row.isNull("distanceMeters") || row.getDouble("distanceMeters").let { it.isFinite() && it >= 0.0 })
            }
            if (table == "location_points") {
                require(row.getLong("timestamp") >= 0)
                require(row.getDouble("lat").let { it.isFinite() && it in -90.0..90.0 })
                require(row.getDouble("lng").let { it.isFinite() && it in -180.0..180.0 })
                require(row.getDouble("accuracyMeters").let { it.isFinite() && it >= 0.0 })
            }
            if (table == "favorite_contacts") com.personallife.app.core.data.you.Messenger.valueOf(row.getString("messenger"))
            val values = columns.map { key -> row.get(key).takeUnless { it === JSONObject.NULL } }
            db.execSQL("INSERT INTO $table ($fields) VALUES ($marks)", values.toTypedArray())
        }
    }
}
