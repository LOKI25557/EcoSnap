package com.ecosnap.app.presentation.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import com.ecosnap.app.core.util.DistanceCalculator
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.presentation.viewmodel.MapFilterType
import com.ecosnap.app.presentation.viewmodel.MapUiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MapCentersScreen(
    state: MapUiState,
    onFilterChange: (MapFilterType) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFacility: (Facility?) -> Unit,
    onSelectReport: (CommunityReport?) -> Unit,
    onNavigateTo: (Double, Double) -> Unit,
    onRefreshLocation: () -> Unit,
    onSubmitReview: (String, Int, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userLoc = state.userLocation
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onRefreshLocation() }

    LaunchedEffect(Unit) {
        if (userLoc?.isLiveGps == false) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    if (state.isLoading || userLoc == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = EcoColors.PrimaryGreen)
                Spacer(Modifier.height(10.dp))
                Text("Locating nearest recycling centers...", color = EcoColors.TextSecondary)
            }
        }
        return
    }

    val startPos = LatLng(userLoc.latitude, userLoc.longitude)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startPos, 12.6f)
    }

    val filteredFacilities = state.filteredFacilities
    val filteredReports = state.filteredReports

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = userLoc.isLiveGps),
            uiSettings = MapUiSettings(myLocationButtonEnabled = userLoc.isLiveGps, zoomControlsEnabled = false)
        ) {
            filteredFacilities.forEach { facility ->
                key(facility.id) {
                    val hue = when (facility.type) {
                        FacilityType.RECYCLING_CENTER -> BitmapDescriptorFactory.HUE_GREEN
                        FacilityType.EWASTE_FACILITY -> BitmapDescriptorFactory.HUE_ORANGE
                        FacilityType.DONATION_CENTER -> BitmapDescriptorFactory.HUE_VIOLET
                    }
                    Marker(
                        state = rememberUpdatedMarkerState(position = LatLng(facility.latitude, facility.longitude)),
                        title = facility.name,
                        snippet = facility.address,
                        icon = BitmapDescriptorFactory.defaultMarker(hue),
                        onClick = {
                            onSelectFacility(facility)
                            true
                        }
                    )
                }
            }

            filteredReports.forEach { report ->
                val lat = report.latitude ?: return@forEach
                val lon = report.longitude ?: return@forEach
                key(report.id) {
                    Marker(
                        state = rememberUpdatedMarkerState(position = LatLng(lat, lon)),
                        title = report.type.displayName,
                        snippet = report.description,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                        onClick = {
                            onSelectReport(report)
                            true
                        }
                    )
                }
            }
        }

        // Top Floating Search Bar + Filter Chips
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 12.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = EcoColors.TextMuted)
                    Spacer(Modifier.width(8.dp))
                    TextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search nearest centers or materials...", fontSize = 14.sp) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MapFilterType.entries) { item ->
                    val selected = state.filter == item
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(item) },
                        label = { Text(item.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EcoColors.PrimaryGreen,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
        }

        if (filteredFacilities.isEmpty() && filteredReports.isEmpty()) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.78f)
            ) {
                Text(
                    "No facilities or reports match your search.",
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }

        // Bottom Carousel when nothing actively selected
        if (state.selectedFacility == null && state.selectedReport == null && filteredFacilities.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.94f))
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Nearest Centers (${filteredFacilities.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EcoColors.TextPrimary)
                    Text("Tap for route", fontSize = 12.sp, color = EcoColors.TextMuted)
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredFacilities.take(10), key = { it.id }) { facility ->
                        Surface(
                            modifier = Modifier
                                .width(235.dp)
                                .clickable {
                                    onSelectFacility(facility)
                                    scope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(LatLng(facility.latitude, facility.longitude), 14.5f)
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            shadowElevation = 4.dp
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = EcoColors.SoftGreenBg) {
                                        Text(
                                            facility.type.displayLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EcoColors.PrimaryGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        facility.distanceMeters?.let { DistanceCalculator.formatDistance(it) } ?: "Nearby",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EcoColors.PrimaryGreen
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(facility.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(facility.address, fontSize = 11.sp, color = EcoColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Accepts: ${facility.acceptedMaterials.take(3).joinToString(", ")}",
                                    fontSize = 11.sp,
                                    color = EcoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Facility Sheet
        state.selectedFacility?.let { facility ->
            FacilityDetailsCardSheet(
                facility = facility,
                reviews = state.selectedFacilityReviews,
                reviewMessage = state.reviewSubmitMessage,
                onClose = { onSelectFacility(null) },
                onNavigate = { onNavigateTo(facility.latitude, facility.longitude) },
                onCall = {
                    if (facility.phone.isNotBlank()) {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${facility.phone}")))
                    }
                },
                onSubmitReview = { rating, comment ->
                    onSubmitReview(facility.id, rating, comment)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Selected Report Sheet
        state.selectedReport?.let { report ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(report.type.displayName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        IconButton(onClick = { onSelectReport(null) }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = EcoColors.OrangeWarning.copy(alpha = 0.2f)) {
                        Text(
                            report.status.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(report.description, fontSize = 14.sp)
                    if (!report.address.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(report.address, fontSize = 12.sp, color = EcoColors.TextMuted)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (report.latitude != null && report.longitude != null) {
                        Button(
                            onClick = { onNavigateTo(report.latitude, report.longitude) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
                        ) {
                            Text("Navigate to Report Location")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FacilityDetailsCardSheet(
    facility: Facility,
    reviews: List<FacilityReview>,
    reviewMessage: String?,
    onClose: () -> Unit,
    onNavigate: () -> Unit,
    onCall: () -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showReviewForm by remember { mutableStateOf(false) }
    var ratingInput by remember { mutableStateOf(5) }
    var commentInput by remember { mutableStateOf("") }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(facility.name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    if (facility.verified) {
                        Text("✓ Verified Drop-off Center", color = EcoColors.PrimaryGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(10.dp), color = EcoColors.SoftGreenBg) {
                    Text(
                        facility.type.displayLabel,
                        color = EcoColors.PrimaryGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                facility.distanceMeters?.let {
                    Text("📍 ${DistanceCalculator.formatDistance(it)}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Text("⭐ ${String.format(Locale.US, "%.1f", facility.rating)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Text(facility.address, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (facility.openingHours.isNotBlank()) {
                Text("Hours: ${facility.openingHours}", fontSize = 13.sp, color = EcoColors.TextSecondary)
            }
            if (facility.acceptedMaterials.isNotEmpty()) {
                Text("Accepted: ${facility.acceptedMaterials.joinToString(", ")}", fontSize = 13.sp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onNavigate,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
                ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Navigate")
                }
                if (facility.phone.isNotBlank()) {
                    OutlinedButton(onClick = onCall) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call")
                    }
                }
                OutlinedButton(onClick = { showReviewForm = !showReviewForm }) {
                    Text("Review")
                }
            }

            if (!reviewMessage.isNullOrBlank()) {
                Text(reviewMessage, color = EcoColors.PrimaryGreen, fontSize = 12.sp)
            }

            if (showReviewForm) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Rating: ", fontSize = 13.sp)
                        (1..5).forEach { star ->
                            IconButton(onClick = { ratingInput = star }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= ratingInput) Color(0xFFFFB300) else Color.LightGray
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        label = { Text("Write a review (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSubmitReview(ratingInput, commentInput)
                            showReviewForm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EcoColors.AccentGreen)
                    ) {
                        Text("Submit Review")
                    }
                }
            }

            if (reviews.isNotEmpty()) {
                Text("Community Reviews (${reviews.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                reviews.take(3).forEach { r ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text("${r.userDisplayName} • ${"⭐".repeat(r.rating)}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            if (r.comment.isNotBlank()) {
                                Text(r.comment, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
