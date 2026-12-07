package com.ecosnap.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.SustainabilityGoalPreferences

@Composable
fun UserAvatarImage(
    photoUrl: String?,
    displayName: String,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val cleanUrl = photoUrl?.trim().orEmpty()
    val fallbackInitial = displayName.firstOrNull()?.uppercase() ?: "E"
    val fontSize = (size.value * 0.40f).sp

    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, EcoColors.PrimaryGreen.copy(alpha = 0.25f), CircleShape),
        shape = CircleShape,
        color = EcoColors.PrimaryGreen
    ) {
        if (cleanUrl.isNotEmpty()) {
            SubcomposeAsyncImage(
                model = cleanUrl,
                contentDescription = "$displayName profile avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(size * 0.35f),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    }
                },
                error = {
                    DefaultInitialAvatar(initial = fallbackInitial, fontSize = fontSize)
                }
            )
        } else {
            DefaultInitialAvatar(initial = fallbackInitial, fontSize = fontSize)
        }
    }
}

@Composable
private fun DefaultInitialAvatar(initial: String, fontSize: androidx.compose.ui.unit.TextUnit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColors.PrimaryGreen)
    ) {
        Text(
            text = initial,
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AvatarPreviewDialog(
    displayName: String,
    currentPhotoUrl: String,
    selectedUri: String?,
    isUploading: Boolean,
    errorMessage: String?,
    onPickAnother: () -> Unit,
    onConfirmSave: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onDismiss: () -> Unit
) {
    val previewSource = selectedUri ?: currentPhotoUrl.takeIf { it.isNotBlank() }
    val hasExistingOrSelected = !previewSource.isNullOrBlank()

    AlertDialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        title = { Text("Profile Photo", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatarImage(
                    photoUrl = previewSource,
                    displayName = displayName,
                    size = 112.dp
                )

                Text(
                    text = when {
                        selectedUri != null -> "Previewing new selection. Tap Save Photo to apply."
                        currentPhotoUrl.isNotBlank() -> "Your current profile photo is shown above."
                        else -> "No custom avatar set. Pick an image from your gallery."
                    },
                    fontSize = 13.sp,
                    color = EcoColors.TextSecondary
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = EcoColors.RedError.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = EcoColors.RedError,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPickAnother,
                    enabled = !isUploading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedUri == null) "Choose from Gallery" else "Choose Different Image")
                }

                if (hasExistingOrSelected) {
                    TextButton(
                        onClick = onRemoveAvatar,
                        enabled = !isUploading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = EcoColors.RedError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Remove Current Avatar", color = EcoColors.RedError)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSave,
                enabled = !isUploading && selectedUri != null,
                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
            ) {
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text("Save Photo")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isUploading) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun GoalEditDialog(
    initialGoals: SustainabilityGoalPreferences,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (
        dailyRaw: String,
        weeklyRaw: String,
        monthlyRaw: String,
        plasticRaw: String,
        paperRaw: String,
        weeklyDivertRaw: String
    ) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    var dailyText by remember(initialGoals) { mutableStateOf(initialGoals.dailyScanTarget.toString()) }
    var weeklyText by remember(initialGoals) { mutableStateOf(initialGoals.weeklyScanTarget.toString()) }
    var monthlyText by remember(initialGoals) { mutableStateOf(initialGoals.monthlyScanTarget.toString()) }
    var plasticText by remember(initialGoals) { mutableStateOf(initialGoals.plasticGoalTarget.toString()) }
    var paperText by remember(initialGoals) { mutableStateOf(initialGoals.paperGoalTarget.toString()) }
    var weeklyDivertText by remember(initialGoals) { mutableStateOf(initialGoals.weeklyDivertTarget.toString()) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Edit Sustainability Goals", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Set targets between ${SustainabilityGoalPreferences.MIN_TARGET} and ${SustainabilityGoalPreferences.MAX_TARGET} items.",
                    fontSize = 12.sp,
                    color = EcoColors.TextMuted
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = EcoColors.RedError.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = EcoColors.RedError,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                GoalNumberField("Daily Scan Target", dailyText, !isSaving) { dailyText = it }
                GoalNumberField("Weekly Scan Target", weeklyText, !isSaving) { weeklyText = it }
                GoalNumberField("Monthly Scan Target", monthlyText, !isSaving) { monthlyText = it }
                GoalNumberField("Plastic Hero Goal", plasticText, !isSaving) { plasticText = it }
                GoalNumberField("Paper Saver Goal", paperText, !isSaving) { paperText = it }
                GoalNumberField("Weekly Divert Starter", weeklyDivertText, !isSaving) { weeklyDivertText = it }

                TextButton(
                    onClick = onResetDefaults,
                    enabled = !isSaving,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Reset to Defaults", color = EcoColors.TealAccent)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        dailyText,
                        weeklyText,
                        monthlyText,
                        plasticText,
                        paperText,
                        weeklyDivertText
                    )
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text("Save Goals")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GoalNumberField(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }) },
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}
