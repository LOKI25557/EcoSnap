package com.ecosnap.app

import android.content.Context
import com.ecosnap.app.core.util.ExportBackupHelper
import com.ecosnap.app.domain.model.EcoPointsSummary
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.domain.model.WasteItem
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Test

class BackupAndPullSyncTest {

    private val helper = ExportBackupHelper(mockk<Context>(relaxed = true))

    @Test
    fun `buildJsonExport and parseBackupJson round-trip preserves waste scans`() {
        val profile = UserProfile(id = "user-42", email = "eco@app.test", displayName = "Lokesh")
        val scans = listOf(
            WasteItem("scan-a", "user-42", WasteCategory.E_WASTE, 0.91f, null, 1700000100000L, 50),
            WasteItem("scan-b", "user-42", WasteCategory.PLASTIC, 0.88f, null, 1700000200000L, 10)
        )
        val summary = EcoPointsSummary(totalPoints = 60, currentStreak = 2, history = emptyList())

        val json = helper.buildJsonExport(profile, scans, summary)
        val parsed = helper.parseBackupJson(json)

        assertEquals(2, parsed.size)
        assertEquals("scan-a", parsed[0].id)
        assertEquals(WasteCategory.E_WASTE, parsed[0].category)
        assertEquals(50, parsed[0].pointsAwarded)
        assertEquals("scan-b", parsed[1].id)
        assertEquals(WasteCategory.PLASTIC, parsed[1].category)
    }

    @Test
    fun `buildCsvExport formats expected CSV columns cleanly`() {
        val scans = listOf(
            WasteItem("s1", "u1", WasteCategory.METAL, 0.95f, null, 1700000000000L, 20)
        )
        val csv = helper.buildCsvExport(scans)
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertEquals("ID,Date,Category,Confidence,Points", lines[0])
        assertTrue(lines[1].startsWith("s1,"))
        assertTrue(lines[1].contains(",Metal,0.95,20"))
    }
}
