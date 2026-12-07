package com.ecosnap.app.presentation.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.presentation.components.EcoCard
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickupRequestsScreen(
    pickups: List<PickupRequest>,
    initialWasteRecordId: String,
    initialCategory: WasteCategory,
    onCreatePickup: (String, WasteCategory, String, String, PickupTimeSlot, String) -> Unit,
    onCancelPickup: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var quantity by remember { mutableStateOf("2 kg") }
    var address by remember { mutableStateOf("Brookfield, Bengaluru") }
    var timeSlot by remember { mutableStateOf(PickupTimeSlot.MORNING) }
    var notes by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(initialWasteRecordId.isNotBlank()) }
    val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pickup Requests") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { showForm = !showForm }) {
                        Icon(Icons.Default.Add, contentDescription = "New Pickup")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showForm) {
                item {
                    EcoCard {
                        Text("Schedule Waste Pickup", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("Category: ${selectedCategory.displayName}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(WasteCategory.PLASTIC, WasteCategory.E_WASTE, WasteCategory.PAPER, WasteCategory.METAL).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.displayName, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("Estimated Quantity") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Pickup Address") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PickupTimeSlot.entries.forEach { slot ->
                                FilterChip(
                                    selected = timeSlot == slot,
                                    onClick = { timeSlot = slot },
                                    label = { Text(slot.firestoreValue.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (address.isNotBlank() && quantity.isNotBlank()) {
                                    onCreatePickup(initialWasteRecordId, selectedCategory, quantity, address, timeSlot, notes)
                                    showForm = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
                        ) { Text("Submit Pickup Request") }
                    }
                }
            }

            if (pickups.isEmpty()) {
                item { EcoCard { Text("No pickup requests scheduled yet.", color = EcoColors.TextMuted) } }
            } else {
                items(pickups, key = { it.id }) { req ->
                    EcoCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${req.wasteCategory.displayName} • ${req.quantity}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Surface(shape = RoundedCornerShape(10.dp), color = EcoColors.SoftGreenBg) {
                                Text(req.status.label, color = EcoColors.PrimaryGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(req.pickupAddress, fontSize = 13.sp, color = EcoColors.TextSecondary)
                        Text("${dateFmt.format(Date(req.preferredDateMillis))} • ${req.preferredTimeSlot.displayLabel}", fontSize = 12.sp, color = EcoColors.TextMuted)
                        if (req.status == PickupStatus.PENDING || req.status == PickupStatus.SCHEDULED) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { onCancelPickup(req.id) }) {
                                Text("Cancel Request", color = EcoColors.RedError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityReportsScreen(
    reports: List<CommunityReport>,
    onSubmitReport: (CommunityReportType, String, String?, Uri?, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var showForm by remember { mutableStateOf(true) }
    var type by remember { mutableStateOf(CommunityReportType.OVERFLOWING_BIN) }
    var description by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        photoUri = it
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Community Reports") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showForm) {
                item {
                    EcoCard {
                        Text("Submit Environmental Issue", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(CommunityReportType.OVERFLOWING_BIN, CommunityReportType.ILLEGAL_DUMPING, CommunityReportType.DAMAGED_BIN).forEach { t ->
                                FilterChip(
                                    selected = type == t,
                                    onClick = { type = t },
                                    label = { Text(t.displayName.split(" ").first(), fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Describe the issue") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Landmark / Address (blank = auto GPS)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Text(if (photoUri == null) "Attach Photo" else "Photo Attached ✓")
                            }
                            Button(
                                onClick = {
                                    if (description.isNotBlank()) {
                                        onSubmitReport(type, description, address.takeIf { it.isNotBlank() }, photoUri, true)
                                        description = ""
                                        address = ""
                                        photoUri = null
                                        showForm = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
                            ) { Text("Submit Report") }
                        }
                    }
                }
            }

            items(reports, key = { it.id }) { r ->
                EcoCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(r.type.displayName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(r.status.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EcoColors.OrangeWarning)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(r.description, fontSize = 14.sp)
                    if (!r.address.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("📍 ${r.address}", fontSize = 12.sp, color = EcoColors.TextMuted)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<EcoNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = onMarkAllRead) { Icon(Icons.Default.DoneAll, contentDescription = "Mark All Read") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    EcoCard {
                        Text("You're all caught up! No notifications yet.", color = EcoColors.TextMuted)
                    }
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    EcoCard(
                        containerColor = if (notif.read) MaterialTheme.colorScheme.surface else EcoColors.SoftGreenBg
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(notif.body, fontSize = 13.sp, color = EcoColors.TextSecondary)
                            }
                            if (!notif.read) {
                                IconButton(onClick = { onMarkRead(notif.id) }) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Mark Read", tint = EcoColors.PrimaryGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
