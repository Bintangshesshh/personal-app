package com.personallife.app.feature.journal

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.growth.*
import com.personallife.app.core.designsystem.*
import com.personallife.app.feature.focus.PillarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReadingTracker(model: PillarViewModel, timer: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val book = state.books.find { it.active }
    val context = LocalContext.current
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val active = book
        if (uri != null && active != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            model.setBookCover(active.id, uri.toString())
        }
    }
    AppCard(hero = true, tinted = true, padding = PaddingValues(horizontal = Spacing.gap, vertical = Spacing.unit), testTag = "reading_tracker") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SymbolIcon(Symbol.AUTO_STORIES)
            Text("Reading Tracker", Modifier.weight(1f).padding(start = Spacing.unit), style = MaterialTheme.typography.labelMedium)
            if (state.books.isNotEmpty()) TextButton({ sheet = "books" }, Modifier.testTag("reading_manage")) { Text("Kelola") }
        }
        if (book == null) {
            Text("Pilih buku berikutnya")
            TextButton({ sheet = "new" }, Modifier.testTag("reading_new")) { Text("+ Tambah buku") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                BookCover(state.bookCovers[book.id]) { coverPicker.launch(arrayOf("image/*")) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium)
                    Text("${book.page} / ${book.total} halaman", style = MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator({ book.page.toFloat() / book.total }, Modifier.fillMaxWidth().height(4.dp),
                        trackColor = LocalContentColor.current.copy(alpha = .14f), drawStopIndicator = {})
                }
            }
            Spacer(Modifier.height(Spacing.half))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(timer, Modifier.weight(1.2f).testTag("reading_timer"), contentPadding = PaddingValues(Spacing.unit),
                    colors = ButtonDefaults.buttonColors(containerColor = lifePalette.action, contentColor = lifePalette.onAction)) {
                    SymbolIcon(Symbol.TIMER, size = 16.dp)
                    Text(" Mulai Fokus Baca", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.width(Spacing.unit))
                TextButton({ sheet = "log" }, Modifier.weight(1f).testTag("reading_log"), colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface)) { Text("Update halaman", style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
    sheet?.let { ReadingSheet(model, it, { sheet = null }, { sheet = null; timer() }) }
}

@Composable
private fun BookCover(uri: String?, onClick: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val bitmap = produceState<Bitmap?>(null, uri) {
        value = uri?.let { source ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val imageUri = Uri.parse(source)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(imageUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = (largest / 512).coerceAtLeast(1)
                    }
                    context.contentResolver.openInputStream(imageUri)?.use { BitmapFactory.decodeStream(it, null, options) }
                }.getOrNull()
            }
        }
    }.value
    Surface(
        Modifier.size(44.dp, 58.dp).testTag("reading_cover").clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.primaryContainer,
    ) {
        if (bitmap == null) Box(contentAlignment = Alignment.Center) {
            SymbolIcon(Symbol.AUTO_STORIES, description = "Tambah cover buku", size = Spacing.iconSmall)
        } else Image(bitmap.asImageBitmap(), "Cover buku", contentScale = ContentScale.Crop)
    }
}

@Composable
fun ReadingSheet(model: PillarViewModel, initial: String, close: () -> Unit, timer: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(initial) }
    // The same sheet always submits the same negative ID, outside Room's auto-ID range.
    val eventId = rememberSaveable { kotlin.random.Random.nextLong(Long.MIN_VALUE, 0L) }
    val b = state.books.find { it.active }
    when {
        screen == "new" -> FormSheet("Tambah buku", close) {
            var title by rememberSaveable { mutableStateOf("") }
            var total by rememberSaveable { mutableStateOf("") }
            var page by rememberSaveable { mutableStateOf("0") }
            OutlinedTextField(title, { title = it.take(90) }, Modifier.fillMaxWidth().testTag("book_name"),
                label = { Text("Judul buku") }, singleLine = true)
            NumberInput("Total halaman", "book_count", total) { total = it }
            NumberInput("Sudah dibaca", "book_page", page) { page = it }
            val size = total.toIntOrNull() ?: 0
            val at = page.toIntOrNull() ?: 0
            LifeCta("Mulai membaca", "book_save", enabled = title.isNotBlank() && at < size) {
                model.add(Book(title = title.trim(), total = size, page = at), close)
            }
        }
        screen == "finish" && b != null -> FormSheet("Selesaikan buku?", close) {
            Text("Catat ${b.total-b.page} halaman tersisa ke log hari ini dan tandai buku selesai.")
            LifeCta("Catat dan selesaikan", "book_confirm_finish") { model.read(b, b.total-b.page, eventId = eventId, onSaved = close) }
            TextButton(close) { Text("Batal") }
        }
        screen == "log" && b != null -> key(b.id, b.page) {
            FormSheet("Update halaman", close) {
                var pages by rememberSaveable { mutableStateOf("") }
                var end by rememberSaveable { mutableStateOf("") }
                var minutes by rememberSaveable { mutableStateOf("") }
                var note by rememberSaveable { mutableStateOf("") }
                val left = b.total-b.page
                fun update(value: String) {
                    pages = value
                    end = value.toIntOrNull()?.takeIf { it <= left }?.let { (it+b.page).toString() }.orEmpty()
                }
                AppCard(tinted = true, padding = PaddingValues(Spacing.margin)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                        SymbolIcon(Symbol.AUTO_STORIES, size = Spacing.iconSmall)
                        Text(b.title, style = MaterialTheme.typography.titleLarge)
                    }
                    Text("Mulai di hal. ${b.page}", style = MaterialTheme.typography.bodyMedium)
                    val preview = end.toIntOrNull()?.takeIf { it in b.page..b.total } ?: b.page
                    Spacer(Modifier.height(Spacing.unit))
                    LinearProgressIndicator({ preview.toFloat() / b.total }, Modifier.fillMaxWidth().height(8.dp),
                        color = lifePalette.action, trackColor = LocalContentColor.current.copy(alpha = .14f), drawStopIndicator = {})
                    Text("$preview / ${b.total} hal", style = MaterialTheme.typography.labelMedium)
                }
                NumberInput("Sampai halaman berapa?", "read_end", end, hint = b.page.toString()) { value ->
                    end = value
                    pages = value.toIntOrNull()?.takeIf { it in b.page..b.total }?.let { (it-b.page).toString() }.orEmpty()
                }
                NumberInput("Jumlah halaman", "read_pages", pages, hint = "+ halaman", change = ::update)
                ChipGroup { listOf(5,10).forEach { n ->
                    LifeChip("+$n hal", false, "log_$n") { update(minOf(left, (pages.toIntOrNull() ?: 0)+n).toString()) }
                } }
                NumberInput("Perkiraan menit baca (opsional)", "read_minutes", minutes, 4) { minutes = it }
                FormInput("Catatan cepat ke Jurnal (opsional)", "read_note", note, "Apa yang kamu temukan?", multiline = true) {
                    note = it.take(400)
                }
                val amount = pages.toIntOrNull() ?: 0
                val duration = minutes.toIntOrNull() ?: 0
                val valid = amount in 0..left && (end.isBlank() || end.toIntOrNull() == amount+b.page)
                if (!valid || duration > 1440) Text("Batas ${b.page} sampai ${b.total} halaman dan 1.440 menit.", color = MaterialTheme.colorScheme.error)
                LifeCta("Simpan", "read_save", enabled = valid && duration <= 1440 && (amount > 0 || duration > 0)) {
                    model.read(b, amount, duration, note, eventId, close)
                }
                TextButton(timer, Modifier.align(Alignment.CenterHorizontally).testTag("read_timer")) {
                    SymbolIcon(Symbol.TIMER, size = Spacing.iconSmall)
                    Text(" Mulai Fokus Baca", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        else -> FormSheet("Kelola buku", close) {
            LifeCta("Tambah buku", "book_new") { screen = "new" }
            state.books.forEach { book ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(book.title, style = MaterialTheme.typography.titleMedium)
                        Text("${book.page} / ${book.total} hal" + if (book.active) ", Dibaca" else "")
                    }
                    when {
                        book.done -> Text("Selesai")
                        book.active -> TextButton({ screen = "finish" }, Modifier.testTag("book_finish")) { Text("Selesaikan") }
                        else -> TextButton({ model.select(book, close) }, Modifier.testTag("book_select_${book.id}")) { Text("Pilih") }
                    }
                }
            }
            Text("Log baca hari ini", style = MaterialTheme.typography.titleMedium)
            val logs = state.reading.filter { it.day == state.today }
            if (logs.isEmpty()) Text("Belum ada halaman.")
            logs.forEach { entry ->
                Text("${state.books.find { it.id == entry.bookId}?.title}, +${entry.pages} hal, ${entry.seconds/60} mnt")
            }
        }
    }
}
