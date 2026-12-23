package com.personallife.app.feature.journal

/** Offsets use UTF-16 code units, like Compose TextRange. One block per logical line. */
internal object RichText {
    private const val VERSION = "<!-- personal-life:md1 -->\n"

    enum class Block(val marker: String) {
        HEADING("## "), OPEN("- [ ] "), DONE("- [x] "), PARAGRAPH("");

        val checklist get() = this == OPEN || this == DONE
    }

    data class Document(
        val text: String,
        val blocks: List<Block> = List(text.count { it == '\n' } + 1) { Block.PARAGRAPH },
        val bold: List<IntRange> = emptyList(),
    ) {
        fun line(offset: Int) = text.take(offset).count { it == '\n' }

        private fun flags() = BooleanArray(text.length).also { flags ->
            bold.forEach { range ->
                if (!range.isEmpty() && range.first >= 0 && range.last < text.length) {
                    flags.fill(true, range.first, range.last + 1)
                }
            }
        }

        fun toggleBold(start: Int, end: Int): Document {
            val flags = flags()
            val enable = (start until end).any { text[it] != '\n' && !flags[it] }
            flags.fill(enable, start, end)
            return copy(bold = ranges(text, flags))
        }

        fun style(start: Int, end: Int, target: Block): Document {
            val lines = line(start)..line(maxOf(start, end - 1))
            val clear = lines.all { blocks[it] == target || (target.checklist && blocks[it].checklist) }
            return copy(blocks = blocks.mapIndexed { index, block ->
                when {
                    index !in lines -> block
                    clear -> Block.PARAGRAPH
                    else -> target
                }
            })
        }

        fun check(index: Int) = copy(blocks = blocks.toMutableList().apply {
            this[index] = if (this[index] == Block.DONE) Block.OPEN else Block.DONE
        })

        /** Retain styles on either side of an IME replacement, even for repeated letters. */
        fun edit(
            next: String,
            cursor: Int,
            typingBold: Boolean?,
            nextCursor: Int = cursor + (next.length - text.length).coerceAtMost(0),
        ): Document {
            if (text == next) return this
            var first = 0
            val limit = minOf(text.length, next.length, cursor, nextCursor)
            while (first < limit && text[first] == next[first]) first++
            var oldEnd = text.length
            var newEnd = next.length
            while (oldEnd > first && newEnd > first && text[oldEnd - 1] == next[newEnd - 1]) {
                oldEnd--
                newEnd--
            }
            val old = flags()
            val updated = BooleanArray(next.length)
            old.copyInto(updated, endIndex = first)
            updated.fill(typingBold ?: (first > 0 && old[first - 1]), first, newEnd)
            old.copyInto(updated, newEnd, oldEnd)
            val current = line(first)
            val added = next.substring(first, newEnd).count { it == '\n' }
            val continuation = if (blocks[current].checklist) Block.OPEN else Block.PARAGRAPH
            return Document(
                next,
                blocks.take(current + 1) + List(added) { continuation } + blocks.drop(line(oldEnd) + 1),
                ranges(next, updated),
            )
        }

        fun encode(): String {
            if (bold.isEmpty() && blocks.all { it == Block.PARAGRAPH } && !text.startsWith(VERSION)) {
                return text
            }
            val flags = flags()
            return buildString {
                append(VERSION)
                var line = 0
                append(blocks[line].marker)
                var active = false
                text.forEachIndexed { index, char ->
                    val strong = flags[index] && char != '\n'
                    if (active != strong) append("**")
                    active = strong
                    if (char in "\\*#-") append('\\')
                    append(char)
                    if (char == '\n') append(blocks[++line].marker)
                }
                if (active) append("**")
            }
        }
    }

    private fun ranges(text: String, flags: BooleanArray) = buildList {
        var start = -1
        for (index in 0..text.length) {
            if (index < text.length && text[index] != '\n' && flags[index]) {
                if (start == -1) start = index
            } else if (start != -1) {
                add(start until index)
                start = -1
            }
        }
    }

    fun decode(body: String): Document {
        if (!body.startsWith(VERSION)) return Document(body)
        val text = StringBuilder()
        val blocks = mutableListOf<Block>()
        val bold = mutableListOf<IntRange>()
        for (line in body.substring(VERSION.length).split('\n')) {
            if (blocks.isNotEmpty()) text.append('\n')
            val block = Block.entries.first { line.startsWith(it.marker) }
            blocks += block
            var pos = block.marker.length
            var start = -1
            while (pos < line.length) {
                when {
                    line.startsWith("**", pos) -> {
                        if (start == -1) start = text.length else {
                            if (start == text.length) return Document(body)
                            bold += start until text.length
                            start = -1
                        }
                        pos += 2
                    }
                    line[pos] == '\\' -> {
                        if (++pos >= line.length || line[pos] !in "\\*#-") return Document(body)
                        text.append(line[pos++])
                    }
                    line[pos] == '*' -> return Document(body)
                    else -> text.append(line[pos++])
                }
            }
            if (start != -1) return Document(body)
        }
        return Document(text.toString(), blocks, bold)
    }

    fun plainText(body: String) = Template.parse(body)?.plain() ?: if (body.startsWith(VERSION)) decode(body).text else body
}
