package com.personallife.app.feature.journal

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.designsystem.LifeChip
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.designsystem.Spacing
import com.personallife.app.core.designsystem.RoundCheckbox
import com.personallife.app.feature.journal.RichText.Block
import com.personallife.app.feature.journal.RichText.Document
import com.personallife.app.core.ui.Destination
import com.personallife.app.core.ui.TestTags
import kotlinx.coroutines.launch

private val tagNames = com.personallife.app.core.data.journal.initialJournalTags

@Composable
fun EditorScreen(
    id: Long,
    pillars: com.personallife.app.feature.focus.PillarViewModel,
    showTask: (Long) -> Unit,
    back: () -> Unit,
    model: EditorViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    var editing by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(id <= 0) }
    val progress by pillars.state.collectAsStateWithLifecycle()
    val links by pillars.links.collectAsStateWithLifecycle()
    val linked = links.find { it.noteId == state.note.id }
    LaunchedEffect(id, state.tags) {
        if (id in -3L..-1L && state.note.body.isEmpty() && state.tags.isNotEmpty()) {
            val kind = -id.toInt()
            val book = progress.books.find { it.active }
            val first = if (kind == 3 && book != null) "${book.title}, hal. ${book.page}, Bab " else ""
            val tag = listOf("", "Coding", "Akademik", "Baca")[kind]
            model.onEvent(EditorEvent.Change(state.note.copy(
                title = "${templateTitles[kind]}, ${com.personallife.app.feature.focus.shortDate(progress.today)}",
                tagId = state.tags.find { it.name.equals(tag, true) }?.id,
                body = Template(kind, listOf(first, "", "")).encode())))
        }
    }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.onEvent(EditorEvent.Attach(uri.toString()))
    }
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var showTags by remember { mutableStateOf(false) }
    var customTag by remember { mutableStateOf("") }
    val leave: () -> Unit = {
        scope.launch {
            model.flush()
            back()
        }
    }
    BackHandler(onBack = leave)

    LaunchedEffect(state.deleted) {
        if (state.deleted) back()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) model.onEvent(EditorEvent.Flush)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(Modifier.fillMaxSize().testTag(TestTags.link(Destination.NOTE) + "_screen")
        .padding(horizontal = Spacing.margin).padding(top = Spacing.unit), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ParityBack(leave, "Jurnal", TestTags.EDITOR_BACK)
            Spacer(Modifier.weight(1f))
            Box(Modifier.testTag(TestTags.EDITOR_PIN)) {
                androidx.compose.material3.IconToggleButton(state.note.pinned, { model.onEvent(EditorEvent.Pin(it)) },
                    Modifier.size(Spacing.touch).testTag("journal_pin")) { SymbolIcon(Symbol.PUSH_PIN, description = "Sematkan", filled = state.note.pinned) }
            }
            androidx.compose.material3.FilledIconButton(
                { scope.launch { model.flush(); editing = !editing } },
                Modifier.size(Spacing.touch).testTag(if (editing) "journal_finish" else "journal_edit"),
            ) {
                SymbolIcon(if (editing) Symbol.CHECK else Symbol.EDIT, description = if (editing) "Selesai" else "Edit")
            }
            if (state.note.id != 0L) Box {
                androidx.compose.material3.IconButton({ menu = true }, Modifier.testTag("journal_more")) {
                    SymbolIcon(Symbol.MORE_HORIZ, description = "Menu catatan")
                }
                androidx.compose.material3.DropdownMenu(menu, { menu = false },
                    modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Hapus catatan", color = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; model.onEvent(EditorEvent.Delete) },
                        modifier = Modifier.testTag(TestTags.EDITOR_DELETE),
                    )
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).imePadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.loading) {
                if (state.error == null) androidx.compose.material3.CircularProgressIndicator()
                return@Column
            }
            if (state.note.insightId != null) Text("Sumber: Insight", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
            ) {
                if (!editing) {
                    val tag = state.tags.firstOrNull { it.id == state.note.tagId }
                    if (tag != null) Text(tag.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(java.time.Instant.ofEpochMilli(state.note.updatedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        .format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.forLanguageTag("id-ID"))),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (editing) OutlinedButton(
                    onClick = { showTags = true },
                    modifier = Modifier.testTag(TestTags.EDITOR_TAG),
                    contentPadding = PaddingValues(horizontal = Spacing.gap, vertical = Spacing.half),
                ) {
                    Text(state.tags.firstOrNull { it.id == state.note.tagId }?.name ?: "Tanpa tag", style = MaterialTheme.typography.labelSmall)
                }
            }
            val template = remember(state.note.body) { Template.parse(state.note.body) }
            if (!editing) Text(state.note.title.ifBlank { "Tanpa judul" }, style = MaterialTheme.typography.titleLarge)
            else BasicTextField(
                value = state.note.title,
                onValueChange = { model.onEvent(EditorEvent.Change(state.note.copy(title = it))) },
                modifier = Modifier.fillMaxWidth().testTag(TestTags.EDITOR_TITLE),
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = Spacing.touch), contentAlignment = Alignment.CenterStart) {
                        if (state.note.title.isEmpty()) Text("Judul", style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        inner()
                    }
                },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            if (!editing || template != null) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                    if (template != null) {
                        TemplateBlocks(template, editing, linked != null, { next ->
                            model.onEvent(EditorEvent.Change(state.note.copy(body = next.encode())))
                        }) {
                            if (linked != null) showTask(linked.taskId)
                            else scope.launch {
                                model.flush()
                                val saved = model.state.value
                                if (saved.note.id > 0 && saved.error == null) pillars.follow(saved.note, template.fields[2])
                            }
                        }
                    } else {
                        val doc = remember(state.note.body) { RichText.decode(state.note.body) }
                        Text(buildAnnotatedString {
                            var at = 0
                            doc.text.split('\n').forEachIndexed { index, line ->
                                val block = doc.blocks[index]
                                if (block.checklist) append(if (block == Block.DONE) "☑ " else "☐ ")
                                val base = length
                                append(line)
                                if (block == Block.HEADING) addStyle(SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold), base, length)
                                doc.bold.filter { it.first in at until at+line.length }.forEach {
                                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), base+it.first-at, minOf(length, base+it.last-at+1))
                                }
                                append("\n")
                                at += line.length+1
                            }
                        })
                    }
                    if (state.attachments.isNotEmpty()) PhotoStrip(state.attachments, model.photos, editable = editing) { model.detach(it) }
                }
                if (editing) TextButton({ picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    Modifier.testTag("journal_format_photo")) { Text("Lampirkan gambar") }
            } else BodyEditor(
                body = state.note.body,
                autoFocus = id == 0L,
                onChange = { model.onEvent(EditorEvent.Change(state.note.copy(body = it))) },
                pickPhoto = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                photos = {
                    if (state.attachments.isNotEmpty()) {
                        PhotoStrip(state.attachments, model.photos) { model.detach(it) }
                    }
                },
            )
        }
    }

    if (showTags) {
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { showTags = false },
            title = { Text("Pilih tag") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    (tagNames + state.tags.map { it.name }).distinctBy { it.lowercase() }.forEach { name ->
                        val selected = state.note.tagId != null && state.tags.firstOrNull {
                            it.name.equals(name, ignoreCase = true)
                        }?.id == state.note.tagId
                        TextButton(
                            {
                                showTags = false
                                model.onEvent(EditorEvent.Tag(name))
                            },
                            Modifier.fillMaxWidth().testTag(TestTags.editorTag(name)),
                        ) {
                            Text(name + if (selected) " ✓" else "")
                        }
                    }
                    OutlinedTextField(customTag, { customTag = it.take(40) }, Modifier.testTag("editor_tag_custom"),
                        label = { Text("Tag baru") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton({ model.onEvent(EditorEvent.Tag(customTag)); customTag = ""; showTags = false }, enabled = customTag.isNotBlank()) { Text("Tambah tag") }
            },
        )
    }

    if (state.confirmDelete) {
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { model.onEvent(EditorEvent.CancelDelete) },
            title = { Text("Hapus catatan?") },
            text = { Text("Catatan yang dihapus tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(
                    { model.onEvent(EditorEvent.ConfirmDelete) },
                    Modifier.testTag(TestTags.EDITOR_CONFIRM),
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    { model.onEvent(EditorEvent.CancelDelete) },
                    Modifier.testTag(TestTags.EDITOR_CANCEL),
                ) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun PhotoStrip(items: List<Attachment>, store: PhotoStore, editable: Boolean = true, remove: (Attachment) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
        items(items, key = { it.id }) { item ->
            val bitmap by produceState<android.graphics.Bitmap?>(null, item.relativePath) {
                value = store.preview(item.relativePath)
            }
            Box(Modifier.size(144.dp, 96.dp).testTag(TestTags.editorAttachment(item.id))) {
                bitmap?.let { Image(it.asImageBitmap(), "Foto catatan", Modifier.fillMaxSize()) }
                    ?: Text("Foto", Modifier.align(Alignment.Center))
                if (editable) androidx.compose.material3.FilledTonalIconButton(
                    onClick = { remove(item) },
                    modifier = Modifier.align(Alignment.TopEnd).testTag(TestTags.editorRemovePhoto(item.id))
                        .semantics { contentDescription = "Lepas foto" },
                ) { Text("×", fontSize = 20.sp) }
            }
        }
    }
}

@Composable
private fun ColumnScope.BodyEditor(
    body: String,
    autoFocus: Boolean,
    onChange: (String) -> Unit,
    pickPhoto: () -> Unit,
    photos: @Composable () -> Unit,
) {
    val document = remember(body) { RichText.decode(body) }
    var input by remember { mutableStateOf(TextFieldValue(document.text)) }
    val value = if (input.text == document.text) input else TextFieldValue(document.text)
    val selection = value.selection
    val start = selection.min
    val end = selection.max
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focusRequested by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoFocus) {
        if (autoFocus && !focusRequested) {
            focusRequested = true
            focus.requestFocus()
            keyboard?.show()
        }
    }
    var typingBold by remember { mutableStateOf<Boolean?>(null) }
    var layout by remember(document.text) { mutableStateOf<TextLayoutResult?>(null) }
    val checks = document.blocks.withIndex().filter { it.value.checklist }
    val colors = MaterialTheme.colorScheme
    val offsets = remember(document.text) {
        buildList {
            add(0)
            document.text.forEachIndexed { i, c -> if (c == '\n') add(i + 1) }
        }
    }
    val styled = remember(document) {
        buildAnnotatedString {
            append(document.text)
            document.blocks.forEachIndexed { line, block ->
                if (block == Block.HEADING) {
                    val limit = offsets.getOrNull(line + 1)?.minus(1) ?: length
                    addStyle(SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold), offsets[line], limit)
                }
            }
            document.bold.forEach {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), it.first, it.last + 1)
            }
        }
    }

    fun applyFormat(next: Document) {
        onChange(next.encode())
        focus.requestFocus()
        keyboard?.show()
    }

    Text("Catatan", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().background(colors.onSurface.copy(alpha = .045f), MaterialTheme.shapes.extraSmall)
            .padding(Spacing.gap)) {
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    input = next
                    if (next.text != value.text) {
                        onChange(document.edit(next.text, start, typingBold, next.selection.min).encode())
                    } else if (next.selection != selection) {
                        typingBold = null
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp)
                    .padding(start = if (checks.isEmpty()) 0.dp else Spacing.touch)
                    .focusRequester(focus).testTag(TestTags.EDITOR_BODY),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.onSurface, lineHeight = if (checks.isEmpty()) 30.sp else 48.sp,
                ),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                visualTransformation = { source ->
                    TransformedText(if (source.text == styled.text) styled else source, OffsetMapping.Identity)
                },
                onTextLayout = { layout = it },
                decorationBox = { inner ->
                    Box {
                        if (value.text.isEmpty()) Text("Tulis catatan", color = colors.onSurfaceVariant)
                        inner()
                    }
                },
            )
            val size = with(LocalDensity.current) { Spacing.touch.roundToPx() }
            layout?.let { result ->
                checks.forEachIndexed { index, (line, block) ->
                    val row = result.getLineForOffset(offsets[line])
                    val top = (result.getLineTop(row) + result.getLineBottom(row) - size) / 2
                    RoundCheckbox(
                        block == Block.DONE, "Selesai", TestTags.editorCheck(index),
                        modifier = Modifier.offset { IntOffset(0, top.toInt().coerceAtLeast(0)) },
                    ) { onChange(document.check(line).encode()) }
                }
            }
        }
    }
    photos()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        val block = document.blocks[document.line(start)]
        FormatTool("Aa", "Judul bagian", TestTags.EDITOR_HEADING, block == Block.HEADING) {
            applyFormat(document.style(start, end, Block.HEADING))
        }
        val strong = typingBold ?: document.bold.any { (if (selection.collapsed) start - 1 else start) in it }
        FormatTool("B", "Tebal", TestTags.EDITOR_BOLD, strong) {
            if (selection.collapsed) {
                typingBold = !strong
                focus.requestFocus()
                keyboard?.show()
            } else {
                applyFormat(document.toggleBold(start, end))
            }
        }
        FormatTool("☑", "Daftar centang", TestTags.EDITOR_CHECKLIST, block.checklist) {
            if (selection.collapsed && !block.checklist && start > 0 && value.text[start - 1] != '\n') {
                val next = value.text.substring(0, start) + "\n" + value.text.substring(start)
                input = TextFieldValue(next, TextRange(start + 1))
                applyFormat(document.edit(next, start, false).style(start + 1, start + 1, Block.OPEN))
            } else {
                applyFormat(document.style(start, end, Block.OPEN))
            }
        }
        FormatTool("▧", "Tambahkan foto", TestTags.EDITOR_PHOTO, false, pickPhoto)
        FormatTool("⌄", "Tutup papan ketik", TestTags.EDITOR_HIDE_KEYS, false) { keyboard?.hide() }
    }
}

@Composable
private fun FormatTool(icon: String, label: String, tag: String, active: Boolean, action: () -> Unit) {
    androidx.compose.material3.IconButton(
        onClick = action,
        modifier = Modifier.testTag(tag).semantics { contentDescription = label },
        colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
            containerColor = if (active) MaterialTheme.colorScheme.primaryContainer
                else androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
        ),
    ) { Text(icon, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}
