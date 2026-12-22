package com.personallife.app.core.data.insight

import android.content.Context
import androidx.room.*
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.Tag
import com.personallife.app.core.data.task.Category
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.data.task.Task
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

enum class InsightCategory(val label: String, val taskCategory: Category, val pillar: Pillar) {
    CODING("Coding", Category.CODING, Pillar.CODING),
    AKADEMIK("Akademik", Category.AKADEMIK, Pillar.AKADEMIK),
    BACA("Baca", Category.BACA, Pillar.BACA),
    MINDSET("Mindset", Category.PERSONAL, Pillar.NONE),
}

data class Insight(val id: Int, val category: InsightCategory, val title: String, val body: String, val headline: String, val action: String)

@Entity(tableName = "insight_states", indices = [Index("savedNoteId", unique = true)],
    foreignKeys = [ForeignKey(Note::class, ["id"], ["savedNoteId"], onDelete = ForeignKey.SET_NULL)])
data class InsightState(
    @PrimaryKey val insightId: Int,
    val favorite: Boolean = false,
    val savedNoteId: Long? = null,
    val lastShownDate: Long? = null,
)

@Dao
interface InsightDao {
    @Query("SELECT * FROM insight_states")
    fun observe(): Flow<List<InsightState>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensure(state: InsightState)

    @Query("UPDATE insight_states SET favorite=NOT favorite WHERE insightId=:id")
    suspend fun toggle(id: Int)

    @Query("UPDATE insight_states SET savedNoteId=:noteId WHERE insightId=:id")
    suspend fun link(id: Int, noteId: Long)

    @Query("UPDATE insight_states SET lastShownDate=:day WHERE insightId=:id")
    suspend fun shown(id: Int, day: Long)
}

interface InsightRepository {
    val library: List<Insight>
    fun states(): Flow<List<InsightState>>
    suspend fun toggleFavorite(id: Int)
    suspend fun markShown(id: Int, day: Long)
    suspend fun saveNote(id: Int): Long
    suspend fun makeTask(id: Int, now: LocalDateTime): Long
}

class RoomInsights @Inject constructor(
    @ApplicationContext context: Context,
    private val database: LifeDatabase,
) : InsightRepository {
    override val library: List<Insight> = context.assets.open("insights.json").bufferedReader().use { reader ->
        val array = JSONArray(reader.readText())
        List(array.length()) { index ->
            val row = array.getJSONObject(index)
            Insight(row.getInt("id"), InsightCategory.valueOf(row.getString("category")), row.getString("title"),
                row.getString("body"), row.getString("headline"), row.getString("action"))
        }.also { require(it.map(Insight::id) == (0..39).toList()) }
    }
    private val dao = database.insights()
    override fun states() = dao.observe()

    override suspend fun toggleFavorite(id: Int) = database.withTransaction {
        require(id in library.indices)
        dao.ensure(InsightState(id))
        dao.toggle(id)
    }

    override suspend fun markShown(id: Int, day: Long) = database.withTransaction {
        require(id in library.indices)
        dao.ensure(InsightState(id))
        dao.shown(id, day)
    }

    override suspend fun saveNote(id: Int): Long = database.withTransaction {
        val insight = library[id]
        val notes = database.notes()
        val existing = notes.byInsight(id)
        val noteId = existing?.id ?: run {
            val tagId = notes.tagByName("Insight")?.id ?: notes.saveTag(Tag(name = "Insight"))
            notes.save(Note(title = insight.title, body = insight.body, updatedAt = System.currentTimeMillis(), tagId = tagId, insightId = id))
        }
        dao.ensure(InsightState(id))
        dao.link(id, noteId)
        noteId
    }

    override suspend fun makeTask(id: Int, now: LocalDateTime): Long = database.withTransaction {
        val insight = library[id]
        val tasks = database.tasks()
        val day = now.toLocalDate().toEpochDay()
        tasks.byInsight(id, day)?.id ?: tasks.save(Task(title = insight.action, dueDay = day,
            minute = (now.hour * 60 + now.minute + 60).coerceAtMost(1439), category = insight.category.taskCategory,
            pillar = insight.category.pillar, notes = insight.title, insightId = id))
    }
}
