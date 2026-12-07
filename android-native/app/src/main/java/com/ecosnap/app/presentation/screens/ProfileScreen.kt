package com.ecosnap.app.presentation.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.presentation.components.AvatarPreviewDialog
import com.ecosnap.app.presentation.components.EcoCard
import com.ecosnap.app.presentation.components.GoalEditDialog
import com.ecosnap.app.presentation.components.UserAvatarImage
import com.ecosnap.app.presentation.viewmodel.ProfileUiState
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileScreen(
    user: UserProfile,
    state: ProfileUiState,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onSaveAvatar: (String, () -> Unit) -> Unit,
    onRemoveAvatar: (() -> Unit) -> Unit,
    onClearAvatarError: () -> Unit,
    onSaveGoals: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onResetGoals: (() -> Unit) -> Unit,
    onClearGoalError: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onSyncNow: () -> Unit,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onOpenPickups: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    var showAvatarDialog by remember { mutableStateOf(false) }
    var pendingAvatarUri by remember { mutableStateOf<String?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAvatarUri = uri.toString()
            onClearAvatarError()
            showAvatarDialog = true
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    if (showAvatarDialog) {
        AvatarPreviewDialog(
            displayName = user.displayName,
            currentPhotoUrl = user.photoUrl,
            selectedUri = pendingAvatarUri,
            isUploading = state.isUploadingAvatar,
            errorMessage = state.avatarError,
            onPickAnother = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onConfirmSave = {
                val chosen = pendingAvatarUri ?: return@AvatarPreviewDialog
                onSaveAvatar(chosen) {
                    pendingAvatarUri = null
                    showAvatarDialog = false
                }
            },
            onRemoveAvatar = {
                onRemoveAvatar {
                    pendingAvatarUri = null
                    showAvatarDialog = false
                }
            },
            onDismiss = {
                pendingAvatarUri = null
                onClearAvatarError()
                showAvatarDialog = false
            }
        )
    }

    if (showGoalDialog) {
        GoalEditDialog(
            initialGoals = state.goalSettings,
            isSaving = state.isSavingGoals,
            errorMessage = state.goalError,
            onSave = { daily, weekly, monthly, plastic, paper, weeklyDivert ->
                onSaveGoals(daily, weekly, monthly, plastic, paper, weeklyDivert) {
                    showGoalDialog = false
                }
            },
            onResetDefaults = {
                onResetGoals { showGoalDialog = false }
            },
            onDismiss = {
                onClearGoalError()
                showGoalDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            EcoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clickable {
                                onClearAvatarError()
                                showAvatarDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatarImage(
                            photoUrl = user.photoUrl,
                            displayName = user.displayName,
                            size = 68.dp
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp),
                            shape = CircleShape,
                            color = EcoColors.PrimaryGreen,
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = "Edit profile photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(user.email, fontSize = 13.sp, color = EcoColors.TextMuted)
                        Text("Joined ${dateFmt.format(Date(user.joinedDateMillis))}", fontSize = 12.sp, color = EcoColors.TextMuted)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (user.photoUrl.isBlank()) "Add Avatar" else "Change Avatar", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Sync & Account Card
        item {
            EcoCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (user.isGuest) "Offline / Guest Session" else "Firebase Cloud Sync Active",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            if (state.pendingSyncCount == 0) "All records synced locally"
                            else "${state.pendingSyncCount} items queued for cloud sync",
                            fontSize = 12.sp,
                            color = EcoColors.TextMuted
                        )
                    }
                    OutlinedButton(onClick = onSyncNow) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sync")
                    }
                }
                if (!state.statusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(state.statusMessage, color = EcoColors.PrimaryGreen, fontSize = 12.sp)
                }
            }
        }

        // Operations Shortcuts
        item {
            Text("EcoSnap Services", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileNavRow("Pickup Requests", "Manage doorstep waste collection schedules", Icons.Default.LocalShipping, onOpenPickups)
                ProfileNavRow("Community Reports", "View or submit local waste issue reports", Icons.Default.ReportProblem, onOpenReports)
                ProfileNavRow("Notifications & Alerts", "View pickup updates & recycling reminders", Icons.Default.Notifications, onOpenNotifications)
            }
        }

        // Sustainability Goals Card
        item {
            EcoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sustainability Goals", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Customize your scan and recycling targets", fontSize = 12.sp, color = EcoColors.TextMuted)
                    }
                    OutlinedButton(onClick = {
                        onClearGoalError()
                        showGoalDialog = true
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit Goals")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.goalSettings.dailyScanTarget}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.PrimaryGreen)
                        Text("Daily Scans", fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.goalSettings.weeklyScanTarget}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.BlueInfo)
                        Text("Weekly Scans", fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.goalSettings.monthlyScanTarget}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.TealAccent)
                        Text("Monthly Scans", fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = EcoColors.BorderLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Plastic Hero: ${state.goalSettings.plasticGoalTarget}", fontSize = 12.sp, color = EcoColors.TextSecondary)
                    Text("Paper Saver: ${state.goalSettings.paperGoalTarget}", fontSize = 12.sp, color = EcoColors.TextSecondary)
                    Text("Weekly Divert: ${state.goalSettings.weeklyDivertTarget}", fontSize = 12.sp, color = EcoColors.TextSecondary)
                }
            }
        }

        // Location Visits Analytics Summary
        item {
            EcoCard {
                Text("Location Analytics", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.locationAnalytics.visits}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.PrimaryGreen)
                        Text("Centers Viewed", fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.locationAnalytics.navigationClicks}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.BlueInfo)
                        Text("Routes Launched", fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.locationAnalytics.searches}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EcoColors.TealAccent)
                        Text("Map Searches", fontSize = 11.sp, color = EcoColors.TextMuted)
                    }
                }
            }
        }

        // Appearance & Reminders
        item {
            Text("Settings & Reminders", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            EcoCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Dark Theme", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("Switch between light & dark Material 3 UI", fontSize = 12.sp, color = EcoColors.TextMuted)
                    }
                    Switch(checked = isDarkTheme, onCheckedChange = onToggleTheme)
                }
                state.reminders.forEach { reminder ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = EcoColors.BorderLight)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reminder.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${reminder.body} (${reminder.time})", fontSize = 12.sp, color = EcoColors.TextMuted)
                        }
                        Switch(
                            checked = reminder.isEnabled,
                            onCheckedChange = { enabled -> onToggleReminder(reminder.id, enabled) }
                        )
                    }
                }
            }
        }

        // Data Management
        item {
            Text("Data Management", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            EcoCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text("Export JSON") }
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) { Text("Export CSV") }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCreateBackup,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EcoColors.TealAccent)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Backup")
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // Auth Action
        item {
            if (user.isGuest) {
                Button(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
                ) {
                    Text("Sign In / Create Cloud Account")
                }
            } else {
                Button(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EcoColors.RedError)
                ) {
                    Text("Log Out")
                }
            }
        }
    }
}

@Composable
private fun ProfileNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    EcoCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = EcoColors.PrimaryGreen)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = EcoColors.TextMuted)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = EcoColors.TextMuted)
        }
    }
}
