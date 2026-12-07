package com.ecosnap.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.core.util.RecyclingKnowledgeBase
import com.ecosnap.app.domain.model.DetectionResponse
import com.ecosnap.app.domain.model.RecyclingCenter
import java.util.Locale

@Composable
fun EcoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = EcoColors.BorderLight,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun ConfidenceProgressBar(
    confidencePercent: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    val clamped = confidencePercent.coerceIn(0f, 100f)
    val barColor = when {
        clamped >= 75f -> EcoColors.AccentGreen
        clamped >= 45f -> EcoColors.OrangeWarning
        else -> EcoColors.RedError
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${String.format(Locale.US, "%.1f", clamped)}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { clamped / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = Color(0xFFE6EAE6)
        )
    }
}

@Composable
fun DetectionResultSection(
    response: DetectionResponse,
    recommendedCenters: List<RecyclingCenter>,
    onNavigateCenter: (RecyclingCenter) -> Unit,
    onSchedulePickup: () -> Unit,
    onScanAnother: () -> Unit
) {
    val result = response.result
    val knowledge = RecyclingKnowledgeBase.getKnowledge(result.primaryCategory)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EcoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(result.primaryCategory.badgeColor)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        knowledge.displayName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Model: ${response.metadata.modelVersion} • ${response.metadata.totalLatencyMs}ms",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            ConfidenceProgressBar(
                confidencePercent = result.confidencePercent,
                label = "Primary Confidence"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = EcoColors.BorderLight)
            Text("Disposal Method", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(knowledge.disposalMethod, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (knowledge.recyclingInstructions.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("How to Prepare", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                knowledge.recyclingInstructions.forEach { step ->
                    Text("• $step", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }

        // Environmental Impact Card
        EcoCard(containerColor = EcoColors.SoftGreenBg.copy(alpha = 0.7f)) {
            Text(
                "Environmental Impact",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = EcoColors.PrimaryGreen
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Recyclable", fontSize = 12.sp, color = EcoColors.TextMuted)
                        Text(
                            if (knowledge.recyclable) "Yes" else "No",
                            fontWeight = FontWeight.Bold,
                            color = if (knowledge.recyclable) EcoColors.AccentGreen else EcoColors.RedError
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Decomposition", fontSize = 12.sp, color = EcoColors.TextMuted)
                        Text(
                            knowledge.decompositionTime,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(knowledge.landfillImpact, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Top Predictions Breakdown
        if (result.topPredictions.isNotEmpty()) {
            EcoCard {
                Text("Top Predictions", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                result.topPredictions.forEach { pred ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(pred.category.badgeColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            pred.category.displayName,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ConfidenceProgressBar(
                        confidencePercent = pred.confidencePercent,
                        label = pred.rawLabel
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // Recommended Drop-offs
        if (recommendedCenters.isNotEmpty()) {
            Text(
                "Recommended Drop-offs",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            recommendedCenters.forEach { center ->
                RecommendedCenterCard(
                    center = center,
                    onNavigate = { onNavigateCenter(center) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSchedulePickup,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
            ) {
                Text("Schedule Pickup")
            }
            OutlinedButton(
                onClick = onScanAnother,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.5.dp, EcoColors.PrimaryGreen)
            ) {
                Text("Scan Another", color = EcoColors.PrimaryGreen)
            }
        }
    }
}

@Composable
fun RecommendedCenterCard(
    center: RecyclingCenter,
    onNavigate: () -> Unit
) {
    EcoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                center.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = EcoColors.SoftGreenBg
            ) {
                Text(
                    "${String.format(Locale.US, "%.1f", center.distanceKm)} km",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    color = EcoColors.PrimaryGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(center.address, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            center.acceptedMaterials.take(3).forEach { mat ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        mat.replaceFirstChar { it.uppercase() },
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(String.format(Locale.US, "%.1f", center.rating), fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onNavigate,
                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.AccentGreen),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Navigate")
            }
        }
    }
}
