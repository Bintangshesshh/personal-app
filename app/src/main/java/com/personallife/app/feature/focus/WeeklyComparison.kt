package com.personallife.app.feature.focus

import com.personallife.app.core.data.task.Pillar

/** Two adjacent local seven-day windows, using the same history as the chart. */
internal fun weeklyComparison(history: Map<Long, PillarValues>, today: Long, pillar: Pillar): String {
    fun total(end: Long): Long {
        val days = (end - 6..end).mapNotNull(history::get)
        return when (pillar) {
            Pillar.AKADEMIK -> days.sumOf { it.academicSeconds } / 60
            Pillar.CODING -> days.sumOf { it.codingSeconds } / 60
            Pillar.BACA -> days.sumOf { it.pages }
            Pillar.OLAHRAGA -> days.sumOf { it.workoutSets }
            Pillar.NONE -> error("Pilih salah satu pilar")
        }
    }
    val recent = total(today)
    val previous = total(today - 7)
    val label = pillar.label
    val unit = pillarUnit(pillar)
    return when {
        recent == 0L && previous == 0L -> "Belum ada progres $label dalam 14 hari terakhir."
        previous == 0L -> "$label tercatat $recent $unit dalam 7 hari terakhir. Sebelumnya 0 $unit."
        recent == previous -> "$label tetap $recent $unit, sama dengan 7 hari sebelumnya."
        else -> {
            val difference = kotlin.math.abs(recent - previous)
            val direction = if (recent > previous) "lebih banyak" else "lebih sedikit"
            "$label $recent $unit, $difference $unit $direction dari 7 hari sebelumnya."
        }
    }
}
