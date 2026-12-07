package com.ecosnap.app

import com.ecosnap.app.core.util.DistanceCalculator
import com.ecosnap.app.core.util.EcoScoreAndAnalyticsCalculator
import com.ecosnap.app.core.util.RecyclingKnowledgeBase
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.domain.model.WasteItem
import org.junit.Assert.*
import org.junit.Test

class EcoScoreAndDistanceTest {

    @Test
    fun `calculatePoints matches reference category weights`() {
        assertEquals(10, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.PLASTIC))
        assertEquals(5, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.PAPER))
        assertEquals(15, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.GLASS))
        assertEquals(20, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.METAL))
        assertEquals(5, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.ORGANIC))
        assertEquals(50, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.E_WASTE))
        assertEquals(0, EcoScoreAndAnalyticsCalculator.calculatePoints(WasteCategory.UNKNOWN))
    }

    @Test
    fun `buildUserImpactReport and trends compute valid streaks and scores`() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_700_000_000_000L
        val scans = listOf(
            WasteItem("1", "u1", WasteCategory.PLASTIC, 0.9f, null, now - 2 * dayMs, 10),
            WasteItem("2", "u1", WasteCategory.E_WASTE, 0.85f, null, now - 1 * dayMs, 50),
            WasteItem("3", "u1", WasteCategory.METAL, 0.95f, null, now, 20)
        )

        val report = EcoScoreAndAnalyticsCalculator.buildUserImpactReport(scans)
        val trend = EcoScoreAndAnalyticsCalculator.analyzeTrends(scans, now)
        val badges = EcoScoreAndAnalyticsCalculator.evaluateBadges(scans, 80)

        assertEquals(3, report.totalItemsProcessed)
        assertTrue(report.co2SavedKg > 0.5)
        assertTrue(report.sustainabilityScore in 1..100)
        assertEquals(3, trend.currentStreak)
        assertEquals(3, trend.longestStreak)
        assertTrue(badges.first { it.id == "first-scan" }.isUnlocked)
    }

    @Test
    fun `DistanceCalculator calculates accurate Bengaluru Brookfield to Marathahalli distance`() {
        val distMeters = DistanceCalculator.calculateDistanceMeters(
            12.9715, 77.7170, // Brookfield
            12.9553, 77.6984  // Marathahalli
        )
        assertTrue("Expected ~2.7 km, got $distMeters m", distMeters in 2000.0..3500.0)
        assertEquals("850 m", DistanceCalculator.formatDistance(850.0))
        assertEquals("2.7 km", DistanceCalculator.formatDistance(2700.0))
        assertFalse(DistanceCalculator.isValidCoordinate(95.0, 77.0))
    }

    @Test
    fun `RecyclingKnowledgeBase provides complete guidance for every waste category`() {
        WasteCategory.entries.forEach { cat ->
            val knowledge = RecyclingKnowledgeBase.getKnowledge(cat)
            assertTrue(knowledge.displayName.isNotBlank())
            assertTrue(knowledge.disposalMethod.isNotBlank())
            assertTrue(knowledge.recyclingInstructions.isNotEmpty())
        }
    }
}
