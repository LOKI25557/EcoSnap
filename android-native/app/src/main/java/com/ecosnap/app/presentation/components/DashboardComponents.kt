package com.ecosnap.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

@Composable
fun EcoPointsBanner(points: EcoPointsSummary) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = EcoColors.AccentGreen,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Eco Points", color = EcoColors.SoftGreenBg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text("${points.totalPoints}", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("You are making a real difference!", color = EcoColors.SoftGreenBg, fontSize = 14.sp)
        }
    }
}

@Composable
fun StreakCard(currentStreak: Int, longestStreak: Int) {
    EcoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🔥 $currentStreak Days", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD84315))
                Text("Current Streak", fontSize = 12.sp, color = EcoColors.TextMuted)
            }
            VerticalDivider(modifier = Modifier.height(40.dp), color = EcoColors.BorderLight)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🏆 $longestStreak Days", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = EcoColors.PrimaryGreen)
                Text("Longest Streak", fontSize = 12.sp, color = EcoColors.TextMuted)
            }
        }
    }
}

@Composable
fun InsightCarouselSection(insight: PersonalizedInsight) {
    val cards = listOf(
        Triple("💡", "Daily Tip", insight.dailyTip),
        Triple("📈", "Habit Analysis", insight.habitAnalysis),
        Triple("💪", "Your Strength", insight.strength),
        Triple("🎯", "Area to Improve", insight.improvementArea),
        Triple("🌍", "Yearly Estimate", insight.yearlyImpactEstimate)
    )
    val pagerState = rememberPagerState(pageCount = { cards.size })

    Column {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(end = 24.dp)
        ) { idx ->
            val (emoji, title, body) = cards[idx]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color(0xFF2196F3)))
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(emoji, fontSize = 22.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(cards.size) { i ->
                val active = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (active) Color(0xFF2196F3) else Color(0xFFCCCCCC))
                )
            }
        }
    }
}

@Composable
fun SustainabilityScoreCard(score: Int) {
    EcoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Sustainability Score", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Based on frequency, diversity & impact", fontSize = 12.sp, color = EcoColors.TextMuted)
            }
            Text("$score / 100", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = EcoColors.PrimaryGreen)
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = EcoColors.PrimaryGreen,
            trackColor = Color(0xFFE0ECE0)
        )
    }
}

@Composable
fun DailyBarChartCard(dailyStats: List<DailyStat>) {
    EcoCard {
        Text("Recent Activity", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(12.dp))
        if (dailyStats.isEmpty()) {
            Text(
                "No data available yet. Start scanning!",
                color = EcoColors.TextMuted,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                textAlign = TextAlign.Center
            )
        } else {
            val recent = dailyStats.takeLast(7)
            val maxItems = max(recent.maxOfOrNull { it.itemsProcessed } ?: 1, 1)
            Row(
                modifier = Modifier.fillMaxWidth().height(130.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.Bottom
            ) {
                recent.forEach { stat ->
                    val frac = stat.itemsProcessed.toFloat() / maxItems.toFloat()
                    val label = stat.date.takeLast(5)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stat.itemsProcessed}", fontSize = 11.sp, color = EcoColors.TextMuted)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height((80f * frac).dp.coerceAtLeast(8.dp))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(Color(0xFF3B82F6))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(label, fontSize = 10.sp, color = EcoColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownCard(breakdown: List<CategoryImpactStats>) {
    EcoCard {
        Text("Waste Categories", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        if (breakdown.isEmpty()) {
            Text("No category data yet.", color = EcoColors.TextMuted)
        } else {
            breakdown.forEach { stats ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stats.category.displayName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("${stats.count} items", fontSize = 12.sp, color = EcoColors.TextMuted)
                    }
                    LinearProgressIndicator(
                        progress = { (stats.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1.4f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = stats.category.badgeColor,
                        trackColor = Color(0xFFEDEDED)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("${stats.percentage.toInt()}%", fontSize = 12.sp, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
fun ChallengeCardView(challenge: ChallengeItem) {
    val progress = (challenge.progress.toFloat() / challenge.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    EcoCard(borderColor = if (challenge.isCompleted) EcoColors.AccentGreen else Color(0xFF2196F3)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(challenge.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("+${challenge.rewardPoints} pts", fontWeight = FontWeight.Bold, color = EcoColors.OrangeWarning)
        }
        Spacer(Modifier.height(4.dp))
        Text(challenge.description, fontSize = 13.sp, color = EcoColors.TextSecondary)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = if (challenge.isCompleted) EcoColors.AccentGreen else Color(0xFF2196F3)
            )
            Spacer(Modifier.width(10.dp))
            Text("${challenge.progress} / ${challenge.target}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun BadgesRowSection(badges: List<BadgeItem>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(badges) { badge ->
            Surface(
                modifier = Modifier.width(120.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (badge.isUnlocked) EcoColors.SoftGreenBg else MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(badge.emoji, fontSize = 28.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(badge.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (badge.isUnlocked) "Unlocked" else badge.description,
                        fontSize = 11.sp,
                        color = if (badge.isUnlocked) EcoColors.PrimaryGreen else EcoColors.TextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineSectionCard(entries: List<EcoPointsHistoryEntry>) {
    val dateFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    EcoCard {
        if (entries.isEmpty()) {
            Text("No activity recorded yet.", color = EcoColors.TextMuted)
        } else {
            entries.take(5).forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.source.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EcoColors.PrimaryGreen)
                        Text(entry.description, fontSize = 14.sp)
                        Text(dateFmt.format(Date(entry.timestamp)), fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                    Text("+${entry.points} pts", fontWeight = FontWeight.Bold, color = EcoColors.PointsAmberText)
                }
                if (index < minOf(entries.size, 5) - 1) {
                    HorizontalDivider(color = EcoColors.BorderLight)
                }
            }
        }
    }
}
