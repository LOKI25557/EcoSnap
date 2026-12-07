package com.ecosnap.app.presentation.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecosnap.app.core.util.EcoScoreAndAnalyticsCalculator
import com.ecosnap.app.core.util.ExportBackupHelper
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.data.repository.OperationsRepository
import com.ecosnap.app.data.repository.ProfileRepository
import com.ecosnap.app.data.repository.SyncTrigger
import com.ecosnap.app.data.repository.WasteAndGamificationRepository
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.maps.LocationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalyticsUiState(
    val impactReport: UserImpactReport? = null,
    val trendData: TrendData? = null,
    val pointsSummary: EcoPointsSummary = EcoPointsSummary(0, 0, emptyList()),
    val challenges: List<ChallengeItem> = emptyList(),
    val badges: List<BadgeItem> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val goalSettings: SustainabilityGoalPreferences = SustainabilityGoalPreferences(),
    val isSavingGoals: Boolean = false,
    val goalError: String? = null,
    val goalStatusMessage: String? = null,
    val achievements: List<AchievementItem> = emptyList(),
    val insight: PersonalizedInsight? = null
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val wasteRepo: WasteAndGamificationRepository,
    private val profileRepo: ProfileRepository
) : ViewModel() {

    private val _isSavingGoals = MutableStateFlow(false)
    private val _goalError = MutableStateFlow<String?>(null)
    private val _goalStatus = MutableStateFlow<String?>(null)

    private val goalOpsState = combine(_isSavingGoals, _goalError, _goalStatus) { saving, err, msg ->
        Triple(saving, err, msg)
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        wasteRepo.observeScans(),
        wasteRepo.observePointsSummary(),
        profileRepo.goalSettings,
        goalOpsState
    ) { scans, points, goalPrefs, goalOps ->
        val report = EcoScoreAndAnalyticsCalculator.buildUserImpactReport(scans)
        val trend = EcoScoreAndAnalyticsCalculator.analyzeTrends(scans)
        AnalyticsUiState(
            impactReport = report,
            trendData = trend,
            pointsSummary = points,
            challenges = EcoScoreAndAnalyticsCalculator.evaluateChallenges(scans),
            badges = EcoScoreAndAnalyticsCalculator.evaluateBadges(scans, points.totalPoints),
            goals = EcoScoreAndAnalyticsCalculator.evaluateGoals(scans, goalPrefs = goalPrefs),
            goalSettings = goalPrefs,
            isSavingGoals = goalOps.first,
            goalError = goalOps.second,
            goalStatusMessage = goalOps.third,
            achievements = EcoScoreAndAnalyticsCalculator.evaluateAchievements(scans),
            insight = EcoScoreAndAnalyticsCalculator.generateInsights(scans, trend)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())

    fun clearScanHistory() {
        viewModelScope.launch { wasteRepo.clearHistory() }
    }

    fun saveGoalTargets(
        user: UserProfile,
        dailyRaw: String,
        weeklyRaw: String,
        monthlyRaw: String,
        plasticRaw: String,
        paperRaw: String,
        weeklyDivertRaw: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingGoals.value = true
            _goalError.value = null
            val res = profileRepo.validateAndUpdateGoals(
                user = user,
                dailyRaw = dailyRaw,
                weeklyRaw = weeklyRaw,
                monthlyRaw = monthlyRaw,
                plasticRaw = plasticRaw,
                paperRaw = paperRaw,
                weeklyDivertRaw = weeklyDivertRaw
            )
            _isSavingGoals.value = false
            res.onSuccess { outcome ->
                _goalStatus.value = outcome.message
                onSuccess()
            }.onFailure { err ->
                _goalError.value = err.message ?: "Invalid goal target."
            }
        }
    }

    fun resetGoalTargets(user: UserProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSavingGoals.value = true
            _goalError.value = null
            profileRepo.updateGoals(user, SustainabilityGoalPreferences())
            _isSavingGoals.value = false
            _goalStatus.value = "Sustainability goals reset to defaults."
            onSuccess()
        }
    }

    fun clearGoalError() {
        _goalError.value = null
    }
}

private data class ProfileMetaFlags(
    val isUploadingAvatar: Boolean,
    val avatarError: String?,
    val isSavingGoals: Boolean,
    val goalError: String?,
    val statusMessage: String?
)

data class ProfileUiState(
    val reminders: List<ReminderConfig> = emptyList(),
    val locationAnalytics: LocationAnalyticsSummary = LocationAnalyticsSummary(),
    val goalSettings: SustainabilityGoalPreferences = SustainabilityGoalPreferences(),
    val pendingSyncCount: Int = 0,
    val isUploadingAvatar: Boolean = false,
    val avatarError: String? = null,
    val isSavingGoals: Boolean = false,
    val goalError: String? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val prefs: PreferencesDataStore,
    private val wasteRepo: WasteAndGamificationRepository,
    private val opsRepo: OperationsRepository,
    private val profileRepo: ProfileRepository,
    private val exportBackupHelper: ExportBackupHelper,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isUploadingAvatar = MutableStateFlow(false)
    private val _avatarError = MutableStateFlow<String?>(null)
    private val _isSavingGoals = MutableStateFlow(false)
    private val _goalError = MutableStateFlow<String?>(null)

    private val opsMetaFlow = combine(
        _isUploadingAvatar,
        _avatarError,
        _isSavingGoals,
        _goalError,
        _statusMessage
    ) { uploading, avatarErr, savingGoals, goalErr, msg ->
        ProfileMetaFlags(uploading, avatarErr, savingGoals, goalErr, msg)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        prefs.reminders,
        prefs.locationAnalytics,
        profileRepo.goalSettings,
        wasteRepo.observeScans(),
        opsRepo.observePickupRequests(),
        opsRepo.observeCommunityReports(),
        opsMetaFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val reminders = arr[0] as List<ReminderConfig>
        val locStats = arr[1] as LocationAnalyticsSummary
        val goals = arr[2] as SustainabilityGoalPreferences
        @Suppress("UNCHECKED_CAST")
        val scans = arr[3] as List<WasteItem>
        @Suppress("UNCHECKED_CAST")
        val pickups = arr[4] as List<PickupRequest>
        @Suppress("UNCHECKED_CAST")
        val reports = arr[5] as List<CommunityReport>
        val flags = arr[6] as ProfileMetaFlags

        val pending = scans.count { !it.isSynced } + pickups.count { !it.isSynced } + reports.count { !it.isSynced }
        ProfileUiState(
            reminders = reminders,
            locationAnalytics = locStats,
            goalSettings = goals,
            pendingSyncCount = pending,
            isUploadingAvatar = flags.isUploadingAvatar,
            avatarError = flags.avatarError,
            isSavingGoals = flags.isSavingGoals,
            goalError = flags.goalError,
            statusMessage = flags.statusMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState())

    fun saveAvatar(user: UserProfile, pickedUriString: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            _avatarError.value = null
            val outcome = profileRepo.saveAvatar(user, pickedUriString)
            _isUploadingAvatar.value = false
            if (outcome.error != null) {
                _avatarError.value = outcome.error
            } else {
                _statusMessage.value = outcome.message
                onSuccess()
            }
        }
    }

    fun removeAvatar(user: UserProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            _avatarError.value = null
            val outcome = profileRepo.removeAvatar(user)
            _isUploadingAvatar.value = false
            _statusMessage.value = outcome.message
            onSuccess()
        }
    }

    fun saveGoalTargets(
        user: UserProfile,
        dailyRaw: String,
        weeklyRaw: String,
        monthlyRaw: String,
        plasticRaw: String,
        paperRaw: String,
        weeklyDivertRaw: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingGoals.value = true
            _goalError.value = null
            val result = profileRepo.validateAndUpdateGoals(
                user = user,
                dailyRaw = dailyRaw,
                weeklyRaw = weeklyRaw,
                monthlyRaw = monthlyRaw,
                plasticRaw = plasticRaw,
                paperRaw = paperRaw,
                weeklyDivertRaw = weeklyDivertRaw
            )
            _isSavingGoals.value = false
            result.onSuccess { outcome ->
                _statusMessage.value = outcome.message
                onSuccess()
            }.onFailure { err ->
                _goalError.value = err.message ?: "Invalid goal target."
            }
        }
    }

    fun resetGoalTargets(user: UserProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSavingGoals.value = true
            _goalError.value = null
            val outcome = profileRepo.updateGoals(user, SustainabilityGoalPreferences())
            _isSavingGoals.value = false
            _statusMessage.value = "Sustainability goals reset to defaults."
            onSuccess()
        }
    }

    fun clearGoalError() {
        _goalError.value = null
    }

    fun clearAvatarError() {
        _avatarError.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleReminder(id: String, enabled: Boolean) {
        viewModelScope.launch { prefs.toggleReminder(id, enabled) }
    }

    fun exportJson(profile: UserProfile) {
        viewModelScope.launch {
            val scans = wasteRepo.observeScans().first()
            val pts = wasteRepo.observePointsSummary().first()
            val json = exportBackupHelper.buildJsonExport(profile, scans, pts)
            exportBackupHelper.shareTextAsFile("ecosnap_export.json", "application/json", json, "Export EcoSnap JSON")
        }
    }

    fun exportCsv() {
        viewModelScope.launch {
            val scans = wasteRepo.observeScans().first()
            val csv = exportBackupHelper.buildCsvExport(scans)
            exportBackupHelper.shareTextAsFile("ecosnap_history.csv", "text/csv", csv, "Export EcoSnap CSV")
        }
    }

    fun createBackup(profile: UserProfile) {
        viewModelScope.launch {
            val scans = wasteRepo.observeScans().first()
            val pts = wasteRepo.observePointsSummary().first()
            val backup = exportBackupHelper.buildJsonExport(profile, scans, pts)
            exportBackupHelper.shareTextAsFile("ecosnap_backup.json", "application/json", backup, "Save EcoSnap Backup")
            _statusMessage.value = "Backup file ready to save."
        }
    }

    fun triggerSyncNow() {
        syncTrigger.scheduleImmediateSync()
        _statusMessage.value = "Background sync queued via WorkManager."
    }

    fun restoreBackupUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val restoredItems = exportBackupHelper.readBackupJsonFromUri(uri)
                val count = wasteRepo.restoreFromBackupScans(restoredItems)
                _statusMessage.value = "Restored $count scan records from backup."
            }.onFailure { err ->
                _statusMessage.value = "Backup restore failed: ${err.message}"
            }
        }
    }
}

@HiltViewModel
class OperationsViewModel @Inject constructor(
    private val opsRepo: OperationsRepository,
    private val wasteRepo: WasteAndGamificationRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    val pickups: StateFlow<List<PickupRequest>> = opsRepo.observePickupRequests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<CommunityReport>> = opsRepo.observeCommunityReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<EcoNotification>> = opsRepo.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentScans: StateFlow<List<WasteItem>> = wasteRepo.observeScans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun submitPickup(
        wasteRecordId: String,
        category: WasteCategory,
        quantity: String,
        address: String,
        timeSlot: PickupTimeSlot,
        notes: String
    ) {
        viewModelScope.launch {
            val tomorrow = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            opsRepo.createPickupRequest(
                wasteRecordId = wasteRecordId,
                category = category,
                quantity = quantity,
                address = address,
                preferredDateMillis = tomorrow,
                timeSlot = timeSlot,
                notes = notes
            )
        }
    }

    fun cancelPickup(id: String) {
        viewModelScope.launch { opsRepo.cancelPickupRequest(id) }
    }

    fun submitReport(
        type: CommunityReportType,
        description: String,
        address: String?,
        photoUri: Uri?,
        attachCurrentGps: Boolean
    ) {
        viewModelScope.launch {
            val loc = if (attachCurrentGps) locationHelper.getCurrentOrFallbackLocation() else null
            val resolvedAddress = if (!address.isNullOrBlank()) {
                address
            } else if (loc != null) {
                locationHelper.reverseGeocode(loc.latitude, loc.longitude)
            } else {
                "Bengaluru, India"
            }
            opsRepo.createCommunityReport(
                type = type,
                description = description,
                address = resolvedAddress,
                latitude = loc?.latitude,
                longitude = loc?.longitude,
                localPhotoUri = photoUri?.toString()
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { opsRepo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { opsRepo.markAllNotificationsRead() }
    }
}
