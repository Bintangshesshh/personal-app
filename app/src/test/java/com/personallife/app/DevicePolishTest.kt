package com.personallife.app

import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.data.you.Messenger
import com.personallife.app.feature.focus.PillarUiState
import com.personallife.app.feature.focus.PillarValues
import com.personallife.app.feature.focus.suggestedPillar
import com.personallife.app.feature.you.contactAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DevicePolishTest {
    @Test fun firstMorningAndAllTargetsMet() {
        assertEquals(Pillar.AKADEMIK, PillarUiState().suggestedPillar())
        val full = PillarValues(academicSeconds = 3600, codingSeconds = 7200, pages = 15, workoutSets = 10)
        assertNull(PillarUiState(values = full).suggestedPillar())
    }

    @Test fun closestTargetIgnoresCompletedPillarsAndUsesRelativeProgress() {
        val progress = PillarValues(academicSeconds = 3600, codingSeconds = 3000, pages = 12, workoutSets = 6)
        assertEquals(Pillar.CODING, PillarUiState(values = progress).suggestedPillar())
        assertEquals(Pillar.BACA, PillarUiState(values = progress.copy(codingSeconds = 3600)).suggestedPillar())
    }

    @Test fun normalizeOnlyFormattingAllowedByTheService() {
        assertEquals("62800000000", contactAddress(Messenger.WHATSAPP, "+62 (800) 000-000"))
        assertEquals("kelas_1", contactAddress(Messenger.TELEGRAM, " @kelas_1 "))
        assertNull(contactAddress(Messenger.WHATSAPP, "@62800000000"))
        assertNull(contactAddress(Messenger.TELEGRAM, "+kelas_1"))
        assertNull(contactAddress(Messenger.WHATSAPP, "12"))
        assertNull(contactAddress(Messenger.TELEGRAM, "nama/tautan"))
    }
}
