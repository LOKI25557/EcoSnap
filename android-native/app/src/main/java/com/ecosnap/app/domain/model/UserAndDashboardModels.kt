package com.ecosnap.app.domain.model

data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String,
    val photoUrl: String = "",
    val score: Int = 0,
    val isGuest: Boolean = false,
    val preferredLanguage: String = "en",
    val themePreference: String = "light",
    val dailyRemindersEnabled: Boolean = true,
    val streakAlertsEnabled: Boolean = true,
    val challengesEnabled: Boolean = true,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "08:00",
    val dailyGoal: Int = 5,
    val weeklyGoal: Int = 30,
    val monthlyGoal: Int = 120,
    val joinedDateMillis: Long = System.currentTimeMillis()
)

data class EcoNotification(
    val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val body: String,
    val read: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val actionUrl: String? = null
)

data class ReminderConfig(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val time: String,
    val isEnabled: Boolean
)

data class EcoPointsHistoryEntry(
    val id: String,
    val source: String, // scan, challenge, achievement, streak_bonus, badge
    val points: Int,
    val timestamp: Long,
    val description: String
)

data class EcoPointsSummary(
    val totalPoints: Int,
    val currentStreak: Int,
    val history: List<EcoPointsHistoryEntry>
)

data class DailyStat(
    val date: String, // yyyy-MM-dd
    val itemsProcessed: Int,
    val pointsEarned: Int,
    val co2SavedKg: Double
)

data class TrendData(
    val dailyStats: List<DailyStat>,
    val currentStreak: Int,
    val longestStreak: Int,
    val averageItemsPerDay: Double,
    val weeklyGrowthPercentage: Double,
    val monthlyGrowthPercentage: Double
)

data class CategoryImpactStats(
    val category: WasteCategory,
    val count: Int,
    val percentage: Double,
    val co2SavedKg: Double
)

data class UserImpactReport(
    val totalItemsProcessed: Int,
    val wasteDivertedKg: Double,
    val co2SavedKg: Double,
    val totalPointsEarned: Int,
    val recyclingRatePercent: Double,
    val sustainabilityScore: Int,
    val categoryBreakdown: List<CategoryImpactStats>,
    val treesPlantedEquivalent: Double,
    val recommendations: List<String>
)

data class ChallengeItem(
    val id: String,
    val title: String,
    val description: String,
    val difficulty: String,
    val rewardPoints: Int,
    val type: String,
    val target: Int,
    val progress: Int,
    val category: WasteCategory?,
    val isCompleted: Boolean
)

data class BadgeItem(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val isUnlocked: Boolean
)

data class GoalItem(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val currentProgress: Int,
    val type: String,
    val category: WasteCategory?,
    val isCompleted: Boolean,
    val rewardPoints: Int
)

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val isUnlocked: Boolean,
    val progress: Int,
    val target: Int,
    val rewardPoints: Int
)

data class PersonalizedInsight(
    val dailyTip: String,
    val weeklyRecommendation: String,
    val habitAnalysis: String,
    val strength: String,
    val improvementArea: String,
    val yearlyImpactEstimate: String
)

data class LocationAnalyticsSummary(
    val visits: Int = 0,
    val navigationClicks: Int = 0,
    val searches: Int = 0,
    val totalTravelDistanceKm: Double = 0.0,
    val averageTravelDistanceKm: Double = 0.0
)

data class SustainabilityGoalPreferences(
    val dailyScanTarget: Int = 5,
    val weeklyScanTarget: Int = 30,
    val monthlyScanTarget: Int = 120,
    val plasticGoalTarget: Int = 10,
    val paperGoalTarget: Int = 20,
    val weeklyDivertTarget: Int = 5
) {
    companion object {
        const val MIN_TARGET = 1
        const val MAX_TARGET = 1000

        fun validateTarget(raw: String, label: String): Result<Int> {
            val parsed = raw.trim().toIntOrNull()
                ?: return Result.failure(IllegalArgumentException("$label must be a whole number."))
            if (parsed !in MIN_TARGET..MAX_TARGET) {
                return Result.failure(
                    IllegalArgumentException("$label must be between $MIN_TARGET and $MAX_TARGET.")
                )
            }
            return Result.success(parsed)
        }

        fun validateAll(
            dailyRaw: String,
            weeklyRaw: String,
            monthlyRaw: String,
            plasticRaw: String,
            paperRaw: String,
            weeklyDivertRaw: String
        ): Result<SustainabilityGoalPreferences> = runCatching {
            val daily = validateTarget(dailyRaw, "Daily scan goal").getOrThrow()
            val weekly = validateTarget(weeklyRaw, "Weekly scan goal").getOrThrow()
            val monthly = validateTarget(monthlyRaw, "Monthly scan goal").getOrThrow()
            val plastic = validateTarget(plasticRaw, "Plastic bottle goal").getOrThrow()
            val paper = validateTarget(paperRaw, "Paper saver goal").getOrThrow()
            val weeklyDivert = validateTarget(weeklyDivertRaw, "Weekly divert goal").getOrThrow()
            SustainabilityGoalPreferences(
                dailyScanTarget = daily,
                weeklyScanTarget = weekly,
                monthlyScanTarget = monthly,
                plasticGoalTarget = plastic,
                paperGoalTarget = paper,
                weeklyDivertTarget = weeklyDivert
            )
        }
    }
}
