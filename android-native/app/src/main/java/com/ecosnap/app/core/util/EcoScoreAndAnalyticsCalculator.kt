package com.ecosnap.app.core.util

import com.ecosnap.app.domain.model.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

object EcoScoreAndAnalyticsCalculator {

    private data class ImpactCoeff(
        val co2SavedKg: Double,
        val weightKg: Double,
        val analyticsScoreMultiplier: Double
    )

    private val impactMap = mapOf(
        WasteCategory.PLASTIC to ImpactCoeff(0.15, 0.025, 10.0),
        WasteCategory.PAPER to ImpactCoeff(0.08, 0.010, 5.0),
        WasteCategory.GLASS to ImpactCoeff(0.05, 0.400, 8.0),
        WasteCategory.METAL to ImpactCoeff(0.12, 0.010, 12.0),
        WasteCategory.ORGANIC to ImpactCoeff(0.20, 0.150, 15.0),
        WasteCategory.E_WASTE to ImpactCoeff(0.50, 0.200, 50.0),
        WasteCategory.UNKNOWN to ImpactCoeff(0.05, 0.050, 1.0)
    )

    fun calculatePoints(category: WasteCategory): Int = when (category) {
        WasteCategory.PLASTIC -> 10
        WasteCategory.PAPER -> 5
        WasteCategory.GLASS -> 15
        WasteCategory.METAL -> 20
        WasteCategory.ORGANIC -> 5
        WasteCategory.E_WASTE -> 50
        WasteCategory.UNKNOWN -> 0
    }

    fun calculateCo2SavedKg(items: List<WasteItem>): Double =
        items.sumOf { item ->
            val coeff = impactMap[item.category] ?: impactMap.getValue(WasteCategory.UNKNOWN)
            val weight = if (item.confidenceScore > 0f) item.confidenceScore.toDouble() else 1.0
            coeff.co2SavedKg * weight
        }

    fun calculateWasteDivertedKg(items: List<WasteItem>): Double =
        items.sumOf { item ->
            (impactMap[item.category] ?: impactMap.getValue(WasteCategory.UNKNOWN)).weightKg
        }

    fun calculateSustainabilityScore(items: List<WasteItem>): Int {
        if (items.isEmpty()) return 0
        val frequencyScore = min(items.size * 1.0, 30.0)
        val uniqueCategories = items.map { it.category }.toSet().size
        val diversityBonus = min(uniqueCategories * 3.33, 20.0)

        val wastePoints = items.sumOf { item ->
            val mult = (impactMap[item.category] ?: impactMap.getValue(WasteCategory.UNKNOWN)).analyticsScoreMultiplier
            val conf = if (item.confidenceScore > 0f) item.confidenceScore.toDouble() else 1.0
            mult * conf
        }
        val normalizedWastePoints = min((wastePoints / (items.size * 5.0)) * 50.0, 50.0)
        return min((frequencyScore + diversityBonus + normalizedWastePoints).roundToInt(), 100)
    }

    fun buildUserImpactReport(items: List<WasteItem>): UserImpactReport {
        val total = items.size
        val co2 = calculateCo2SavedKg(items)
        val diverted = calculateWasteDivertedKg(items)
        val pointsEarned = items.sumOf { it.pointsAwarded }
        val recyclableCount = items.count { it.category != WasteCategory.UNKNOWN }
        val recyclingRate = if (total > 0) (recyclableCount.toDouble() / total) * 100.0 else 0.0
        val score = calculateSustainabilityScore(items)

        val breakdown = WasteCategory.entries.mapNotNull { cat ->
            val catItems = items.filter { it.category == cat }
            if (catItems.isEmpty()) null else CategoryImpactStats(
                category = cat,
                count = catItems.size,
                percentage = ((catItems.size.toDouble() / total) * 100.0 * 10.0).roundToInt() / 10.0,
                co2SavedKg = calculateCo2SavedKg(catItems)
            )
        }.sortedByDescending { it.count }

        val recommendations = buildList {
            if (items.count { it.category == WasteCategory.PLASTIC } >= 3) {
                add("Try switching to reusable bottles and steel containers to curb plastic waste.")
            }
            if (items.count { it.category == WasteCategory.E_WASTE } >= 1) {
                add("Great catch on e-waste! Drop hazardous electronics at certified Bengaluru hubs.")
            }
            if (items.count { it.category == WasteCategory.ORGANIC } >= 1) {
                add("Composting organic scraps cuts methane emissions significantly.")
            }
            if (isEmpty()) {
                add("Scan items daily with EcoSnap AI to unlock personalized sustainability tips.")
            }
        }

        return UserImpactReport(
            totalItemsProcessed = total,
            wasteDivertedKg = diverted,
            co2SavedKg = co2,
            totalPointsEarned = pointsEarned,
            recyclingRatePercent = recyclingRate,
            sustainabilityScore = score,
            categoryBreakdown = breakdown,
            treesPlantedEquivalent = co2 / 21.77,
            recommendations = recommendations
        )
    }

    fun analyzeTrends(items: List<WasteItem>, nowMillis: Long = System.currentTimeMillis()): TrendData {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dailyGroups = items.groupBy { dateFormat.format(Date(it.detectedAtMillis)) }

        val dailyStats = dailyGroups.entries.map { (dateStr, dayItems) ->
            DailyStat(
                date = dateStr,
                itemsProcessed = dayItems.size,
                pointsEarned = dayItems.sumOf { it.pointsAwarded },
                co2SavedKg = calculateCo2SavedKg(dayItems)
            )
        }.sortedBy { it.date }

        var longestStreak = 0
        var tempStreak = 0
        var currentStreak = 0

        if (dailyStats.isNotEmpty()) {
            tempStreak = 1
            longestStreak = 1
            var prevTime = dateFormat.parse(dailyStats.first().date)?.time ?: 0L
            for (i in 1 until dailyStats.size) {
                val currTime = dateFormat.parse(dailyStats[i].date)?.time ?: 0L
                val diffDays = ((abs(currTime - prevTime)) / (24L * 60L * 60L * 1000L)).toInt()
                if (diffDays == 1) {
                    tempStreak++
                    if (tempStreak > longestStreak) longestStreak = tempStreak
                } else if (diffDays > 1) {
                    tempStreak = 1
                }
                prevTime = currTime
            }
            val lastTime = dateFormat.parse(dailyStats.last().date)?.time ?: 0L
            val daysSinceLast = ((abs(nowMillis - lastTime)) / (24L * 60L * 60L * 1000L)).toInt()
            if (daysSinceLast <= 1) {
                currentStreak = tempStreak
            }
        }

        val oneWeek = 7L * 24L * 60L * 60L * 1000L
        val oneMonth = 30L * 24L * 60L * 60L * 1000L
        val thisWeek = items.count { nowMillis - it.detectedAtMillis <= oneWeek }
        val lastWeek = items.count { (nowMillis - it.detectedAtMillis) in (oneWeek + 1)..(oneWeek * 2) }
        val thisMonth = items.count { nowMillis - it.detectedAtMillis <= oneMonth }
        val lastMonth = items.count { (nowMillis - it.detectedAtMillis) in (oneMonth + 1)..(oneMonth * 2) }

        fun growth(cur: Int, prev: Int): Double = when {
            prev > 0 -> ((cur - prev).toDouble() / prev) * 100.0
            cur > 0 -> 100.0
            else -> 0.0
        }

        val avgPerDay = if (dailyStats.isNotEmpty()) items.size.toDouble() / dailyStats.size else 0.0

        return TrendData(
            dailyStats = dailyStats,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            averageItemsPerDay = avgPerDay,
            weeklyGrowthPercentage = growth(thisWeek, lastWeek),
            monthlyGrowthPercentage = growth(thisMonth, lastMonth)
        )
    }

    fun evaluateChallenges(items: List<WasteItem>, nowMillis: Long = System.currentTimeMillis()): List<ChallengeItem> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val weekStart = cal.timeInMillis

        val todayItems = items.filter { it.detectedAtMillis >= todayStart }
        val weekItems = items.filter { it.detectedAtMillis >= weekStart }

        val dailyPlasticProgress = min(todayItems.count { it.category == WasteCategory.PLASTIC }, 5)
        val weeklyEwasteProgress = min(weekItems.count { it.category == WasteCategory.E_WASTE }, 1)

        return listOf(
            ChallengeItem(
                id = "daily-5-bottles",
                title = "Daily Recycler",
                description = "Recycle 5 plastic bottles today",
                difficulty = "easy",
                rewardPoints = 50,
                type = "daily",
                target = 5,
                progress = dailyPlasticProgress,
                category = WasteCategory.PLASTIC,
                isCompleted = dailyPlasticProgress >= 5
            ),
            ChallengeItem(
                id = "weekly-e-waste",
                title = "E-Waste Warrior",
                description = "Safely recycle 1 electronic item this week",
                difficulty = "hard",
                rewardPoints = 500,
                type = "weekly",
                target = 1,
                progress = weeklyEwasteProgress,
                category = WasteCategory.E_WASTE,
                isCompleted = weeklyEwasteProgress >= 1
            )
        )
    }

    fun evaluateBadges(items: List<WasteItem>, totalPoints: Int): List<BadgeItem> {
        val counts = items.groupingBy { it.category }.eachCount()
        val co2 = calculateCo2SavedKg(items)
        val total = items.size
        return listOf(
            BadgeItem("first-scan", "First Scan", "Complete your first scan", "📸", total >= 1),
            BadgeItem("plastic-hero", "Plastic Hero", "Recycle 50 plastic items", "🥤", (counts[WasteCategory.PLASTIC] ?: 0) >= 50),
            BadgeItem("paper-master", "Paper Master", "Recycle 50 paper items", "📄", (counts[WasteCategory.PAPER] ?: 0) >= 50),
            BadgeItem("glass-guardian", "Glass Guardian", "Recycle 25 glass items", "🍾", (counts[WasteCategory.GLASS] ?: 0) >= 25),
            BadgeItem("metal-recycler", "Metal Recycler", "Recycle 25 metal items", "🥫", (counts[WasteCategory.METAL] ?: 0) >= 25),
            BadgeItem("eco-warrior", "Eco Warrior", "Reach 10,000 Eco Points", "🦸", totalPoints >= 10000),
            BadgeItem("100-scans", "100 Scans", "Reach 100 total scans", "💯", total >= 100),
            BadgeItem("1000kg-co2", "Climate Saver", "Save 1000kg of CO₂", "🌍", co2 >= 1000.0)
        )
    }

    fun evaluateGoals(
        items: List<WasteItem>,
        nowMillis: Long = System.currentTimeMillis(),
        goalPrefs: SustainabilityGoalPreferences = SustainabilityGoalPreferences()
    ): List<GoalItem> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val oneWeekAgo = nowMillis - 7L * 24L * 60L * 60L * 1000L
        val oneMonthAgo = nowMillis - 30L * 24L * 60L * 60L * 1000L
        val counts = items.groupingBy { it.category }.eachCount()

        val todayCount = items.count { it.detectedAtMillis >= todayStart }
        val weekCount = items.count { it.detectedAtMillis >= oneWeekAgo }
        val monthCount = items.count { it.detectedAtMillis >= oneMonthAgo }

        val dailyProgress = min(todayCount, goalPrefs.dailyScanTarget)
        val weeklyScanProgress = min(weekCount, goalPrefs.weeklyScanTarget)
        val monthlyScanProgress = min(monthCount, goalPrefs.monthlyScanTarget)
        val plastic = min(counts[WasteCategory.PLASTIC] ?: 0, goalPrefs.plasticGoalTarget)
        val paper = min(counts[WasteCategory.PAPER] ?: 0, goalPrefs.paperGoalTarget)
        val weeklyDivert = min(weekCount, goalPrefs.weeklyDivertTarget)

        return listOf(
            GoalItem(
                id = "daily-scan-goal",
                title = "Daily Scan Target",
                description = "Scan ${goalPrefs.dailyScanTarget} waste items today",
                target = goalPrefs.dailyScanTarget,
                currentProgress = dailyProgress,
                type = "daily",
                category = null,
                isCompleted = dailyProgress >= goalPrefs.dailyScanTarget,
                rewardPoints = 25
            ),
            GoalItem(
                id = "weekly-scan-goal",
                title = "Weekly Scan Target",
                description = "Scan ${goalPrefs.weeklyScanTarget} waste items this week",
                target = goalPrefs.weeklyScanTarget,
                currentProgress = weeklyScanProgress,
                type = "weekly",
                category = null,
                isCompleted = weeklyScanProgress >= goalPrefs.weeklyScanTarget,
                rewardPoints = 75
            ),
            GoalItem(
                id = "monthly-scan-goal",
                title = "Monthly Scan Target",
                description = "Scan ${goalPrefs.monthlyScanTarget} waste items this month",
                target = goalPrefs.monthlyScanTarget,
                currentProgress = monthlyScanProgress,
                type = "monthly",
                category = null,
                isCompleted = monthlyScanProgress >= goalPrefs.monthlyScanTarget,
                rewardPoints = 200
            ),
            GoalItem(
                id = "recycle-10-bottles",
                title = "Plastic Hero",
                description = "Recycle ${goalPrefs.plasticGoalTarget} plastic bottles",
                target = goalPrefs.plasticGoalTarget,
                currentProgress = plastic,
                type = "lifetime",
                category = WasteCategory.PLASTIC,
                isCompleted = plastic >= goalPrefs.plasticGoalTarget,
                rewardPoints = 100
            ),
            GoalItem(
                id = "recycle-20-papers",
                title = "Paper Saver",
                description = "Recycle ${goalPrefs.paperGoalTarget} pieces of paper",
                target = goalPrefs.paperGoalTarget,
                currentProgress = paper,
                type = "lifetime",
                category = WasteCategory.PAPER,
                isCompleted = paper >= goalPrefs.paperGoalTarget,
                rewardPoints = 150
            ),
            GoalItem(
                id = "weekly-divert-5",
                title = "Weekly Starter",
                description = "Divert ${goalPrefs.weeklyDivertTarget} items this week",
                target = goalPrefs.weeklyDivertTarget,
                currentProgress = weeklyDivert,
                type = "weekly",
                category = null,
                isCompleted = weeklyDivert >= goalPrefs.weeklyDivertTarget,
                rewardPoints = 50
            )
        )
    }

    fun evaluateAchievements(items: List<WasteItem>): List<AchievementItem> {
        val counts = items.groupingBy { it.category }.eachCount()
        val total = items.size
        return listOf(
            AchievementItem("eco-beginner", "Eco Beginner", "Complete your first scan", "🌱", total >= 1, min(total, 1), 1, 50),
            AchievementItem("100-scans", "Recycling Legend", "Reach 100 total scans", "👑", total >= 100, min(total, 100), 100, 1000),
            AchievementItem("plastic-hero", "Plastic Hero", "Recycle 50 plastic items", "🥤", (counts[WasteCategory.PLASTIC] ?: 0) >= 50, min(counts[WasteCategory.PLASTIC] ?: 0, 50), 50, 200),
            AchievementItem("metal-master", "Metal Master", "Recycle 25 metal items", "🥫", (counts[WasteCategory.METAL] ?: 0) >= 25, min(counts[WasteCategory.METAL] ?: 0, 25), 25, 150),
            AchievementItem("paper-champion", "Paper Champion", "Recycle 50 paper items", "📄", (counts[WasteCategory.PAPER] ?: 0) >= 50, min(counts[WasteCategory.PAPER] ?: 0, 50), 50, 200)
        )
    }

    fun generateInsights(items: List<WasteItem>, trend: TrendData): PersonalizedInsight {
        val counts = items.groupingBy { it.category }.eachCount().filterKeys { it != WasteCategory.UNKNOWN }
        val top = counts.maxByOrNull { it.value }
        val low = counts.minByOrNull { it.value }

        val strength = if (top != null) {
            "You excel at recycling ${top.key.displayName} (${top.value} items)"
        } else {
            "Start scanning to discover your strengths!"
        }
        val improvementArea = if (low != null) {
            "Try focusing more on sorting ${low.key.displayName} items"
        } else {
            "Consistency is key to building an eco habit!"
        }
        val habitAnalysis = when {
            trend.currentStreak >= 3 -> "You have a strong habit forming with a ${trend.currentStreak}-day streak!"
            items.size > 10 && trend.averageItemsPerDay < 1.0 -> "You scan items in batches. Try scanning 1 item daily!"
            else -> "Keep building momentum—every sorted item reduces landfill load."
        }
        val yearlyItems = (trend.averageItemsPerDay * 365.0).roundToInt()
        val yearlyEstimate = if (items.isNotEmpty()) {
            "At your current rate, you'll recycle ~$yearlyItems items this year!"
        } else {
            "Scan your first item to see your yearly projection."
        }
        val weeklyRec = when {
            trend.weeklyGrowthPercentage < 0 -> "Your activity dipped slightly this week—scan one bottle today!"
            trend.weeklyGrowthPercentage > 0 -> "Great growth this week! Maintain your recycling streak."
            else -> "Try increasing your daily recycling scans this week."
        }
        val tips = listOf(
            "Rinse containers before recycling to avoid contamination.",
            "Check resin numbers (1-7) on plastics for local recycling.",
            "Flatten cardboard boxes to save collection bin space.",
            "Keep batteries and electronics separate for certified e-waste hubs."
        )
        val tip = tips[items.size % tips.size]
        return PersonalizedInsight(
            dailyTip = tip,
            weeklyRecommendation = weeklyRec,
            habitAnalysis = habitAnalysis,
            strength = strength,
            improvementArea = improvementArea,
            yearlyImpactEstimate = yearlyEstimate
        )
    }
}
