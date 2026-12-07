package com.ecosnap.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecosnap.app.core.util.EcoScoreAndAnalyticsCalculator
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.data.repository.FacilityRepository
import com.ecosnap.app.data.repository.OperationsRepository
import com.ecosnap.app.data.repository.ProfileRepository
import com.ecosnap.app.data.repository.SyncTrigger
import com.ecosnap.app.data.repository.WasteAndGamificationRepository
import com.ecosnap.app.domain.model.SustainabilityGoalPreferences
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.domain.model.WasteItem
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AppEntryState {
    data object Loading : AppEntryState
    data object Onboarding : AppEntryState
    data object MainApp : AppEntryState
}

@HiltViewModel
class AppSessionViewModel @Inject constructor(
    private val prefs: PreferencesDataStore,
    private val authManager: FirebaseAuthManager,
    private val wasteRepo: WasteAndGamificationRepository,
    private val facilityRepo: FacilityRepository,
    private val profileRepo: ProfileRepository,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    private val _splashFinished = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _authError = MutableStateFlow<String?>(null)
    private val _infoMessage = MutableStateFlow<String?>(null)

    val isDarkTheme: StateFlow<Boolean> = prefs.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val entryState: StateFlow<AppEntryState> = combine(
        _splashFinished,
        prefs.onboardingCompleted
    ) { splashDone, onboarded ->
        when {
            !splashDone -> AppEntryState.Loading
            !onboarded -> AppEntryState.Onboarding
            else -> AppEntryState.MainApp
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppEntryState.Loading)

    val currentUser: StateFlow<UserProfile> = combine(
        authManager.authStateFlow,
        prefs.isGuestMode,
        prefs.guestName,
        prefs.guestEmail,
        profileRepo.profileAvatarUri,
        profileRepo.goalSettings
    ) { arr ->
        val fbUser = arr[0] as FirebaseUser?
        val guestName = arr[2] as String
        val guestEmail = arr[3] as String
        val persistedAvatar = arr[4] as String?
        val goals = arr[5] as SustainabilityGoalPreferences

        if (fbUser != null) {
            UserProfile(
                id = fbUser.uid,
                email = fbUser.email ?: guestEmail,
                displayName = fbUser.displayName?.takeIf { it.isNotBlank() } ?: "Eco Warrior",
                photoUrl = persistedAvatar ?: fbUser.photoUrl?.toString().orEmpty(),
                isGuest = false,
                dailyGoal = goals.dailyScanTarget,
                weeklyGoal = goals.weeklyScanTarget,
                monthlyGoal = goals.monthlyScanTarget
            )
        } else {
            UserProfile(
                id = "guest-offline-user",
                email = guestEmail,
                displayName = guestName,
                photoUrl = persistedAvatar.orEmpty(),
                isGuest = true,
                dailyGoal = goals.dailyScanTarget,
                weeklyGoal = goals.weeklyScanTarget,
                monthlyGoal = goals.monthlyScanTarget
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserProfile(id = "guest-offline-user", email = "explorer@ecosnap.app", displayName = "Eco Explorer", isGuest = true)
    )

    val authUiState: StateFlow<Triple<Boolean, String?, String?>> = combine(
        _isLoading, _authError, _infoMessage
    ) { loading, err, info -> Triple(loading, err, info) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple(false, null, null))

    init {
        viewModelScope.launch {
            wasteRepo.ensureSeedData()
            facilityRepo.ensureSeeded()
            authManager.getCurrentUser()?.uid?.let { uid ->
                profileRepo.syncFromRemoteIfSignedIn(uid)
            }
            kotlinx.coroutines.delay(900)
            _splashFinished.value = true
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingCompleted(true) }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _infoMessage.value = null
            val res = authManager.login(email, password)
            _isLoading.value = false
            res.onSuccess { profile ->
                prefs.setGuestMode(false)
                profileRepo.syncFromRemoteIfSignedIn(profile.id)
                syncTrigger.scheduleImmediateSync()
                onSuccess()
            }.onFailure {
                _authError.value = it.message ?: "Login failed."
            }
        }
    }

    fun register(email: String, password: String, name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _infoMessage.value = null
            val res = authManager.register(email, password, name)
            _isLoading.value = false
            res.onSuccess {
                prefs.setGuestMode(false, name, email)
                onSuccess()
            }.onFailure {
                _authError.value = it.message ?: "Registration failed."
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            val res = authManager.resetPassword(email)
            _isLoading.value = false
            res.onSuccess {
                _infoMessage.value = "Password reset email sent! Check your inbox."
            }.onFailure {
                _authError.value = it.message ?: "Could not send password reset email."
            }
        }
    }

    fun continueAsGuest(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            prefs.setGuestMode(true, "Eco Explorer (Guest)", "guest@ecosnap.local")
            _authError.value = null
            onSuccess()
        }
    }

    fun logout() {
        viewModelScope.launch {
            authManager.logout()
            prefs.setProfileAvatarUri(null)
            prefs.setGuestMode(true, "Eco Explorer (Guest)", "guest@ecosnap.local")
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun clearAuthMessages() {
        _authError.value = null
        _infoMessage.value = null
    }
}

data class HomeUiState(
    val recentScans: List<WasteItem> = emptyList(),
    val totalScansCount: Int = 0,
    val totalPoints: Int = 0,
    val co2SavedKg: Double = 0.0,
    val streakDays: Int = 4,
    val unreadNotificationsCount: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    wasteRepo: WasteAndGamificationRepository,
    opsRepo: OperationsRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        wasteRepo.observeScans(),
        wasteRepo.observePointsSummary(),
        opsRepo.observeNotifications()
    ) { scans, points, notifications ->
        val co2 = EcoScoreAndAnalyticsCalculator.calculateCo2SavedKg(scans)
        HomeUiState(
            recentScans = scans.take(5),
            totalScansCount = scans.size,
            totalPoints = points.totalPoints,
            co2SavedKg = co2,
            streakDays = points.currentStreak,
            unreadNotificationsCount = notifications.count { !it.read }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
