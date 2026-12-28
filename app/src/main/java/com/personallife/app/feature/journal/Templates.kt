package com.personallife.app.feature.journal

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.personallife.app.core.designsystem.*

internal val templateTitles = listOf("Catatan Kosong", "TIL", "Review Harian", "Ringkasan Baca")
private val prompts = listOf(emptyList(),
    listOf("Topik", "Inti pelajaran / solusi bug", "Rencana tindak lanjut"),
    listOf("1 ilmu baru", "Distraksi terbesar", "Prioritas besok"),
    listOf("Buku & bab", "Poin ide utama", "1 penerapan nyata"))
private val energyLabels = listOf("Habis", "Rendah", "Cukup", "Baik", "Penuh")
private const val PREFIX = "<!-- personal-life:template1 -->\n"

// Length-prefixed fields allow arbitrary user text, including newlines and delimiters.
internal data class Template(val kind: Int, val fields: List<String>, val energy: Int = -1) {
    fun encode() = PREFIX + "$kind:$energy:" + fields.joinToString("") { "${it.length}:$it" }
    fun plain() = fields.joinToString("\n")
    companion object {
        fun parse(body: String): Template? {
            if (!body.startsWith(PREFIX)) return null
            return runCatching {
                var at = PREFIX.length
                fun number(): Int {
                    val end = body.indexOf(':', at)
                    return body.substring(at, end).toInt().also { at = end + 1 }
                }
                val kind = number()
                val energy = number()
                require(kind in 1..3 && energy in -1..4)
                val fields = List(3) {
                    val size = number()
                    body.substring(at, at+size).also { at += size }
                }
                require(at == body.length)
                Template(kind, fields, energy)
            }.getOrNull()
        }
    }
}

@Composable
internal fun TemplateBlocks(template: Template, editing: Boolean, linked: Boolean, change: (Template) -> Unit, follow: () -> Unit) {
    val kind = template.kind
    prompts[kind].forEachIndexed { i, label ->
        fun set(value: String) = change(template.copy(fields = template.fields.toMutableList().apply { set(i, value.take(30000)) }))
        Text(label, style = MaterialTheme.typography.labelSmall)
        if (editing) {
            if (kind == 2 && i == 1) ChipGroup {
                listOf("Sosmed", "Game", "Ngantuk").forEachIndexed { n, text ->
                    LifeChip(text, text == template.fields[i], "distraction_$n") { set(text) }
                }
            }
            androidx.compose.material3.TextField(template.fields[i], { set(it) }, Modifier.fillMaxWidth().testTag("journal_block_$i"),
                shape = MaterialTheme.shapes.extraSmall,
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
                minLines = if (i == 1 && kind != 2) 4 else 2, placeholder = { Text("Tulis di sini…") })
        } else Text(template.fields[i].ifBlank { "Belum diisi" })
    }
    if (kind == 2) {
        Text("Energi hari ini", style = MaterialTheme.typography.titleMedium)
        if (editing) ChipGroup {
            energyLabels.forEachIndexed { i, label ->
                LifeChip(label, template.energy == i, "energy_$i") { change(template.copy(energy = i)) }
            }
        } else Text(energyLabels.getOrNull(template.energy) ?: "Belum diisi")
    }
    if (kind == 1 && template.fields[2].isNotBlank()) TextButton(follow, Modifier.testTag("journal_make_task")) {
        Text(if (linked) "Lihat tugas" else "Jadikan tugas")
    }
}
