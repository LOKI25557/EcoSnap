package com.ecosnap.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.presentation.components.EcoCard
import com.ecosnap.app.presentation.viewmodel.HomeUiState
import java.text.SimpleDateFormat
import java.util.*

private data class GuideItem(
    val name: String,
    val icon: ImageVector,
    val bgColor: Color,
    val accentColor: Color,
    val tip: String
)

private val SEGREGATION_GUIDE = listOf(
    GuideItem("Plastic", Icons.Default.WaterDrop, Color(0xFFE3F2FD), Color(0xFF1565C0), "Rinse & dry bottles"),
    GuideItem("Paper", Icons.Default.Description, Color(0xFFFFF8E1), Color(0xFFF57F17), "Keep dry, flatten"),
    GuideItem("Glass", Icons.Default.LocalBar, Color(0xFFE8F5E9), Color(0xFF2E7D32), "Remove caps, rinse"),
    GuideItem("Metal", Icons.Default.Build, Color(0xFFECEFF1), Color(0xFF37474F), "Crush soda cans"),
    GuideItem("Cardboard", Icons.Default.Inventory2, Color(0xFFEFEBE9), Color(0xFF4E342E), "Remove tape, flatten"),
    GuideItem("Organic", Icons.Default.Eco, Color(0xFFF1F8E9), Color(0xFF33691E), "Ideal for compost"),
    GuideItem("Battery", Icons.Default.BatteryChargingFull, Color(0xFFFFEBEE), Color(0xFFC62828), "Hazardous drop-off"),
    GuideItem("E-waste", Icons.Default.Laptop, Color(0xFFEDE7F6), Color(0xFF4527A0), "Drop at e-waste hubs")
)

@Composable
fun HomeScreen(
    user: UserProfile,
    state: HomeUiState,
    onOpenScanner: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenPickups: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val timeFormat = SimpleDateFormat("MMM dd • hh:mm a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Welcome Back", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        user.displayName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onOpenNotifications) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationsCount > 0) {
                                    Badge { Text("${state.unreadNotificationsCount}") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = EcoColors.PointsAmberBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = EcoColors.PointsAmberText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${state.totalPoints} pts", fontWeight = FontWeight.Bold, color = EcoColors.PointsAmberText, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Hero AI Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenScanner),
                shape = RoundedCornerShape(20.dp),
                color = EcoColors.PrimaryGreen,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            "AI POWERED • LITERT",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Snap & Identify Waste", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Point your camera or pick a photo for instant on-device segregation guidance.",
                        color = Color(0xFFE8F5E9),
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = EcoColors.PrimaryGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Scanner", color = EcoColors.PrimaryGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Quick Stats Grid (4 cards in a row / 2x2)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickStatCard(
                    icon = Icons.Default.QrCodeScanner,
                    iconBg = Color(0xFFE8F5E9),
                    iconColor = EcoColors.PrimaryGreen,
                    value = "${state.totalScansCount}",
                    label = "Scans\nRecorded",
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    icon = Icons.Default.Eco,
                    iconBg = EcoColors.BlueInfoBg,
                    iconColor = EcoColors.BlueInfo,
                    value = "${String.format(Locale.US, "%.1f", state.co2SavedKg)} kg",
                    label = "CO₂\nDiverted",
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    icon = Icons.Default.LocationOn,
                    iconBg = EcoColors.TealBg,
                    iconColor = EcoColors.TealAccent,
                    value = "Nearby",
                    label = "Centers",
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenMap)
                )
                QuickStatCard(
                    icon = Icons.Default.LocalFireDepartment,
                    iconBg = Color(0xFFFBE9E7),
                    iconColor = Color(0xFFD84315),
                    value = "${state.streakDays} Days",
                    label = "Eco Streak",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Explore EcoSnap Navigation Rows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Explore EcoSnap", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                ExploreNavRow("Find Recycling Centers", "Explore verified drop-off hubs near you", Icons.Default.Map, Color(0xFFE8F5E9), EcoColors.PrimaryGreen, onOpenMap)
                ExploreNavRow("Sustainability Dashboard", "Carbon footprint trends, badges & goals", Icons.Default.BarChart, EcoColors.PurpleBg, Color(0xFF6A1B9A), onOpenAnalytics)
                ExploreNavRow("Schedule Pickup Request", "Request doorstep pickup for sorted waste", Icons.Default.LocalShipping, EcoColors.BlueInfoBg, EcoColors.BlueInfo, onOpenPickups)
                ExploreNavRow("Community Issue Reports", "Report overflowing bins or illegal dumping", Icons.Default.ReportProblem, Color(0xFFFFF3E0), EcoColors.OrangeWarning, onOpenReports)
            }
        }

        // 8-Class Segregation Guide
        item {
            Column {
                Text("Segregation Guide (8 Classes)", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Tap the camera to classify any of these materials", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(SEGREGATION_GUIDE) { item ->
                        Surface(
                            modifier = Modifier.width(126.dp).clickable(onClick = onOpenScanner),
                            shape = RoundedCornerShape(16.dp),
                            color = item.bgColor
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(item.icon, contentDescription = item.name, tint = item.accentColor)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(item.name, fontWeight = FontWeight.Bold, color = item.accentColor, fontSize = 14.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(item.tip, fontSize = 11.sp, color = EcoColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Recent AI Scans
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent AI Scans", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenAnalytics) {
                    Text("View All", color = EcoColors.PrimaryGreen)
                }
            }
        }

        if (state.recentScans.isEmpty()) {
            item {
                EcoCard {
                    Text("No scans recorded yet. Tap Scan below to begin!", color = EcoColors.TextMuted)
                }
            }
        } else {
            items(state.recentScans, key = { it.id }) { scan ->
                EcoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = EcoColors.SoftGreenBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = EcoColors.PrimaryGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(scan.category.displayName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(timeFormat.format(Date(scan.detectedAtMillis)), fontSize = 12.sp, color = EcoColors.TextMuted)
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = EcoColors.SoftGreenBg) {
                            Text(
                                "${(scan.confidenceScore * 100f).toInt()}%",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = EcoColors.PrimaryGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatCard(
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(modifier = Modifier.size(34.dp), shape = CircleShape, color = iconBg) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(label, fontSize = 11.sp, color = EcoColors.TextMuted, lineHeight = 13.sp)
        }
    }
}

@Composable
private fun ExploreNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    EcoCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(42.dp), shape = RoundedCornerShape(12.dp), color = iconBg) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconColor)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = EcoColors.TextMuted)
        }
    }
}
