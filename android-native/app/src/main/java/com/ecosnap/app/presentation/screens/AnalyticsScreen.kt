package com.ecosnap.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.presentation.components.*
import com.ecosnap.app.presentation.viewmodel.AnalyticsUiState
import java.util.Locale

@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    onSaveGoals: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onResetGoals: (() -> Unit) -> Unit,
    onClearGoalError: () -> Unit,
    onClearHistory: () -> Unit
) {
    val report = state.impactReport
    val trend = state.trendData
    val insight = state.insight

    if (report == null || trend == null || insight == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = EcoColors.PrimaryGreen)
        }
        return
    }

    var showConfirmClear by remember { mutableStateOf(false) }
    var showEditGoalsDialog by remember { mutableStateOf(false) }

    if (showEditGoalsDialog) {
        GoalEditDialog(
            initialGoals = state.goalSettings,
            isSaving = state.isSavingGoals,
            errorMessage = state.goalError,
            onSave = { daily, weekly, monthly, plastic, paper, weeklyDivert ->
                onSaveGoals(daily, weekly, monthly, plastic, paper, weeklyDivert) {
                    showEditGoalsDialog = false
                }
            },
            onResetDefaults = {
                onResetGoals { showEditGoalsDialog = false }
            },
            onDismiss = {
                onClearGoalError()
                showEditGoalsDialog = false
            }
        )
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("Clear scan history?") },
            text = { Text("This clears locally recorded scans and EcoPoints history.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showConfirmClear = false
                }) { Text("Clear", color = EcoColors.RedError) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColors.WarmSandBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Dashboard", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ColorDarkBrown)
            Text("Your smart sustainability assistant.", fontSize = 14.sp, color = ColorMutedBrown)
        }

        item { EcoPointsBanner(points = state.pointsSummary) }
        item { StreakCard(currentStreak = trend.currentStreak, longestStreak = trend.longestStreak) }
        item { InsightCarouselSection(insight = insight) }
        item { SustainabilityScoreCard(score = report.sustainabilityScore) }

        // Impact Summary Card
        item {
            EcoCard {
                Text("Environmental Impact Summary", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCol("Items Sorted", "${report.totalItemsProcessed}")
                    MetricCol("CO₂ Saved", "${String.format(Locale.US, "%.2f", report.co2SavedKg)} kg")
                    MetricCol("Diverted", "${String.format(Locale.US, "%.2f", report.wasteDivertedKg)} kg")
                }
            }
        }

        // Smart Challenges
        item { Text("Smart Challenges", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColorDarkBrown) }
        state.challenges.forEach { ch ->
            item(key = ch.id) { ChallengeCardView(challenge = ch) }
        }

        // Badges
        item {
            Text("Badges", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColorDarkBrown)
            Spacer(Modifier.height(8.dp))
            BadgesRowSection(badges = state.badges)
        }

        // Recent Activity Timeline
        item {
            Text("Recent Activity", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColorDarkBrown)
            Spacer(Modifier.height(6.dp))
            TimelineSectionCard(entries = state.pointsSummary.history)
        }

        item { DailyBarChartCard(dailyStats = trend.dailyStats) }
        item { CategoryBreakdownCard(breakdown = report.categoryBreakdown) }

        // Goals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Goals", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColorDarkBrown)
                OutlinedButton(
                    onClick = {
                        onClearGoalError()
                        showEditGoalsDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Goals", fontSize = 12.sp)
                }
            }
            if (!state.goalStatusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(state.goalStatusMessage, fontSize = 12.sp, color = EcoColors.PrimaryGreen)
            }
        }
        state.goals.forEach { goal ->
            item(key = goal.id) {
                val frac = (goal.currentProgress.toFloat() / goal.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                EcoCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            if (goal.isCompleted) "Completed ✓" else "${goal.currentProgress}/${goal.target}",
                            color = EcoColors.PrimaryGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Text(goal.description, fontSize = 13.sp, color = EcoColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = EcoColors.PrimaryGreen
                    )
                }
            }
        }

        // Achievements
        item {
            Text("Achievements", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColorDarkBrown)
            Spacer(Modifier.height(6.dp))
            EcoCard {
                state.achievements.forEachIndexed { idx, ach ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ach.emoji, fontSize = 24.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ach.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(ach.description, fontSize = 12.sp, color = EcoColors.TextMuted)
                        }
                        Text(
                            if (ach.isUnlocked) "Unlocked!" else "${ach.progress}/${ach.target}",
                            color = if (ach.isUnlocked) EcoColors.PrimaryGreen else EcoColors.TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    if (idx < state.achievements.lastIndex) HorizontalDivider(color = EcoColors.BorderLight)
                }
            }
        }

        item {
            TextButton(
                onClick = { showConfirmClear = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Clear scan history",
                    color = EcoColors.RedError,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.PrimaryGreen)
        Text(label, fontSize = 12.sp, color = EcoColors.TextMuted)
    }
}

private val ColorDarkBrown = androidx.compose.ui.graphics.Color(0xFF3A2F22)
private val ColorMutedBrown = androidx.compose.ui.graphics.Color(0xFF6A5B47)
