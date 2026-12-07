package com.ecosnap.app.presentation.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecosnap.app.ai.WasteClassifierEngine
import com.ecosnap.app.camera.BarcodeScanOutcome
import com.ecosnap.app.camera.BarcodeScannerHelper
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.data.repository.FacilityRepository
import com.ecosnap.app.data.repository.OperationsRepository
import com.ecosnap.app.data.repository.WasteAndGamificationRepository
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.ecosnap.app.maps.LocationHelper
import com.ecosnap.app.maps.UserCoordinate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val capturedUri: Uri? = null,
    val isAnalyzing: Boolean = false,
    val detectionResponse: DetectionResponse? = null,
    val recordedItemId: String? = null,
    val barcodeResult: BarcodeScanOutcome? = null,
    val recommendedCenters: List<RecyclingCenter> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val classifierEngine: WasteClassifierEngine,
    private val barcodeScanner: BarcodeScannerHelper,
    private val wasteRepo: WasteAndGamificationRepository,
    private val facilityRepo: FacilityRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun analyzeImageUri(uri: Uri) {
        if (_uiState.value.isAnalyzing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    capturedUri = uri,
                    isAnalyzing = true,
                    detectionResponse = null,
                    errorMessage = null
                )
            }

            try {
                val detection = classifierEngine.classifyUri(uri)
                val barcode = barcodeScanner.scanFromUri(uri)
                val savedItem = wasteRepo.recordDetection(
                    detection = detection,
                    imageUri = uri.toString(),
                    barcodeData = barcode?.rawValue
                )
                val loc = locationHelper.getCurrentOrFallbackLocation()
                val dropOffs = facilityRepo.getRecommendedDropOffs(
                    category = detection.result.primaryCategory,
                    userLat = loc.latitude,
                    userLon = loc.longitude
                )

                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        detectionResponse = detection,
                        recordedItemId = savedItem.id,
                        barcodeResult = barcode,
                        recommendedCenters = dropOffs
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.message ?: "Waste analysis failed. Please try another photo."
                    )
                }
            }
        }
    }

    fun onLiveBarcodeDetected(outcome: BarcodeScanOutcome) {
        _uiState.update { it.copy(barcodeResult = outcome) }
    }

    fun clearBarcodeBanner() {
        _uiState.update { it.copy(barcodeResult = null) }
    }

    fun resetScan() {
        _uiState.value = ScannerUiState()
    }

    fun launchCenterNavigation(center: RecyclingCenter) {
        locationHelper.launchTurnByTurnNavigation(center.latitude, center.longitude)
    }

    override fun onCleared() {
        classifierEngine.close()
        super.onCleared()
    }
}

enum class MapFilterType(val label: String) {
    ALL("All"),
    RECYCLING("Recycling"),
    EWASTE("E-Waste"),
    DONATION("Donation"),
    REPORTS("Reports")
}

data class MapUiState(
    val userLocation: UserCoordinate? = null,
    val facilities: List<Facility> = emptyList(),
    val reports: List<CommunityReport> = emptyList(),
    val filter: MapFilterType = MapFilterType.ALL,
    val searchQuery: String = "",
    val selectedFacility: Facility? = null,
    val selectedFacilityReviews: List<FacilityReview> = emptyList(),
    val selectedReport: CommunityReport? = null,
    val isLoading: Boolean = true,
    val reviewSubmitMessage: String? = null
) {
    val filteredFacilities: List<Facility>
        get() {
            if (filter == MapFilterType.REPORTS) return emptyList()
            val byType = when (filter) {
                MapFilterType.ALL -> facilities
                MapFilterType.RECYCLING -> facilities.filter { it.type == FacilityType.RECYCLING_CENTER }
                MapFilterType.EWASTE -> facilities.filter { it.type == FacilityType.EWASTE_FACILITY }
                MapFilterType.DONATION -> facilities.filter { it.type == FacilityType.DONATION_CENTER }
                MapFilterType.REPORTS -> emptyList()
            }
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return byType
            return byType.filter { f ->
                f.name.lowercase().contains(q) ||
                    f.address.lowercase().contains(q) ||
                    f.acceptedMaterials.any { it.lowercase().contains(q) }
            }
        }

    val filteredReports: List<CommunityReport>
        get() {
            if (filter != MapFilterType.ALL && filter != MapFilterType.REPORTS) return emptyList()
            val q = searchQuery.trim().lowercase()
            val withCoords = reports.filter { it.latitude != null && it.longitude != null }
            if (q.isEmpty()) return withCoords
            return withCoords.filter { r ->
                r.description.lowercase().contains(q) ||
                    (r.address?.lowercase()?.contains(q) == true) ||
                    r.type.displayName.lowercase().contains(q)
            }
        }
}

@HiltViewModel
class MapViewModel @Inject constructor(
    private val facilityRepo: FacilityRepository,
    private val opsRepo: OperationsRepository,
    private val locationHelper: LocationHelper,
    private val prefs: PreferencesDataStore,
    private val authManager: FirebaseAuthManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        loadMapData()
        viewModelScope.launch {
            opsRepo.observeCommunityReports().collect { reports ->
                _uiState.update { it.copy(reports = reports) }
            }
        }
    }

    fun loadMapData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loc = locationHelper.getCurrentOrFallbackLocation()
            val nearby = facilityRepo.searchNearby(loc.latitude, loc.longitude, 50_000.0)
            _uiState.update {
                it.copy(
                    userLocation = loc,
                    facilities = nearby,
                    isLoading = false
                )
            }
        }
    }

    fun setFilter(filter: MapFilterType) {
        _uiState.update {
            it.copy(filter = filter, selectedFacility = null, selectedReport = null)
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update {
            it.copy(searchQuery = query, selectedFacility = null, selectedReport = null)
        }
        if (query.length >= 3) {
            viewModelScope.launch { prefs.recordSearch() }
        }
    }

    fun selectFacility(facility: Facility?) {
        _uiState.update {
            it.copy(
                selectedFacility = facility,
                selectedReport = null,
                selectedFacilityReviews = emptyList(),
                reviewSubmitMessage = null
            )
        }
        if (facility != null) {
            viewModelScope.launch {
                val distKm = (facility.distanceMeters ?: 0.0) / 1000.0
                prefs.recordFacilityVisit(distKm)
                val reviews = facilityRepo.getReviews(facility.id)
                _uiState.update { it.copy(selectedFacilityReviews = reviews) }
            }
        }
    }

    fun selectReport(report: CommunityReport?) {
        _uiState.update { it.copy(selectedReport = report, selectedFacility = null) }
    }

    fun navigateTo(latitude: Double, longitude: Double) {
        viewModelScope.launch { prefs.recordNavigationClick() }
        locationHelper.launchTurnByTurnNavigation(latitude, longitude)
    }

    fun submitReview(facilityId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            val user = authManager.getCurrentUser()
            if (user == null) {
                _uiState.update { it.copy(reviewSubmitMessage = "Sign in on Profile tab to publish reviews.") }
                return@launch
            }
            val review = FacilityReview(
                id = user.uid,
                facilityId = facilityId,
                userId = user.uid,
                rating = rating,
                comment = comment,
                userDisplayName = user.displayName ?: "Eco Explorer"
            )
            facilityRepo.submitReview(review).onSuccess {
                val refreshed = facilityRepo.getReviews(facilityId)
                _uiState.update {
                    it.copy(
                        selectedFacilityReviews = refreshed,
                        reviewSubmitMessage = "Review submitted!"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(reviewSubmitMessage = err.message ?: "Failed to post review.") }
            }
        }
    }
}
