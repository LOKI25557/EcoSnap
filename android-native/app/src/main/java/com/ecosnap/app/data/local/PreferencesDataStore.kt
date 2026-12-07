package com.ecosnap.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.ecosnap.app.domain.model.LocationAnalyticsSummary
import com.ecosnap.app.domain.model.ReminderConfig
import com.ecosnap.app.domain.model.SustainabilityGoalPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ecosnap_prefs")

@Singleton
class PreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
        val GUEST_NAME = stringPreferencesKey("guest_name")
        val GUEST_EMAIL = stringPreferencesKey("guest_email")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SEED_INITIALIZED = booleanPreferencesKey("seed_initialized")
        val STREAK_DAYS = intPreferencesKey("streak_days")

        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val STREAK_REMINDER_ENABLED = booleanPreferencesKey("streak_reminder_enabled")
        val CHALLENGES_ENABLED = booleanPreferencesKey("challenges_enabled")

        val LOC_VISITS = intPreferencesKey("loc_visits")
        val LOC_NAV_CLICKS = intPreferencesKey("loc_nav_clicks")
        val LOC_SEARCHES = intPreferencesKey("loc_searches")
        val LOC_TOTAL_DISTANCE_KM = doublePreferencesKey("loc_total_distance_km")

        val PROFILE_AVATAR_URI = stringPreferencesKey("profile_avatar_uri")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val WEEKLY_GOAL = intPreferencesKey("weekly_goal")
        val MONTHLY_GOAL = intPreferencesKey("monthly_goal")
        val PLASTIC_GOAL_TARGET = intPreferencesKey("plastic_goal_target")
        val PAPER_GOAL_TARGET = intPreferencesKey("paper_goal_target")
        val WEEKLY_DIVERT_TARGET = intPreferencesKey("weekly_divert_target")
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    val isGuestMode: Flow<Boolean> = context.dataStore.data.map { it[Keys.IS_GUEST_MODE] ?: true }
    val guestName: Flow<String> = context.dataStore.data.map { it[Keys.GUEST_NAME] ?: "Eco Explorer" }
    val guestEmail: Flow<String> = context.dataStore.data.map { it[Keys.GUEST_EMAIL] ?: "explorer@ecosnap.app" }
    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { it[Keys.DARK_MODE] ?: false }
    val seedInitialized: Flow<Boolean> = context.dataStore.data.map { it[Keys.SEED_INITIALIZED] ?: false }
    val streakDays: Flow<Int> = context.dataStore.data.map { it[Keys.STREAK_DAYS] ?: 4 }

    val reminders: Flow<List<ReminderConfig>> = context.dataStore.data.map { prefs ->
        listOf(
            ReminderConfig(
                id = "daily-reminder",
                title = "Time to recycle!",
                body = "Don't forget to scan your daily waste items.",
                type = "daily",
                time = "20:00",
                isEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true
            ),
            ReminderConfig(
                id = "streak-reminder",
                title = "Keep your streak alive!",
                body = "Scan an item today to protect your eco streak.",
                type = "streak",
                time = "21:00",
                isEnabled = prefs[Keys.STREAK_REMINDER_ENABLED] ?: true
            ),
            ReminderConfig(
                id = "challenge-reminder",
                title = "Weekly Eco Challenge",
                body = "Check your recycling targets in the Impact dashboard.",
                type = "weekly",
                time = "10:00",
                isEnabled = prefs[Keys.CHALLENGES_ENABLED] ?: true
            )
        )
    }

    val locationAnalytics: Flow<LocationAnalyticsSummary> = context.dataStore.data.map { prefs ->
        val visits = prefs[Keys.LOC_VISITS] ?: 0
        val totalKm = prefs[Keys.LOC_TOTAL_DISTANCE_KM] ?: 0.0
        LocationAnalyticsSummary(
            visits = visits,
            navigationClicks = prefs[Keys.LOC_NAV_CLICKS] ?: 0,
            searches = prefs[Keys.LOC_SEARCHES] ?: 0,
            totalTravelDistanceKm = totalKm,
            averageTravelDistanceKm = if (visits > 0) totalKm / visits else 0.0
        )
    }

    val profileAvatarUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.PROFILE_AVATAR_URI]?.takeIf { it.isNotBlank() }
    }

    val goalSettings: Flow<SustainabilityGoalPreferences> = context.dataStore.data.map { prefs ->
        SustainabilityGoalPreferences(
            dailyScanTarget = prefs[Keys.DAILY_GOAL] ?: 5,
            weeklyScanTarget = prefs[Keys.WEEKLY_GOAL] ?: 30,
            monthlyScanTarget = prefs[Keys.MONTHLY_GOAL] ?: 120,
            plasticGoalTarget = prefs[Keys.PLASTIC_GOAL_TARGET] ?: 10,
            paperGoalTarget = prefs[Keys.PAPER_GOAL_TARGET] ?: 20,
            weeklyDivertTarget = prefs[Keys.WEEKLY_DIVERT_TARGET] ?: 5
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setGuestMode(enabled: Boolean, name: String? = null, email: String? = null) {
        context.dataStore.edit {
            it[Keys.IS_GUEST_MODE] = enabled
            if (name != null) it[Keys.GUEST_NAME] = name
            if (email != null) it[Keys.GUEST_EMAIL] = email
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun markSeedInitialized() {
        context.dataStore.edit { it[Keys.SEED_INITIALIZED] = true }
    }

    suspend fun toggleReminder(id: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            when (id) {
                "daily-reminder" -> prefs[Keys.DAILY_REMINDER_ENABLED] = enabled
                "streak-reminder" -> prefs[Keys.STREAK_REMINDER_ENABLED] = enabled
                "challenge-reminder" -> prefs[Keys.CHALLENGES_ENABLED] = enabled
            }
        }
    }

    suspend fun recordFacilityVisit(distanceKm: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOC_VISITS] = (prefs[Keys.LOC_VISITS] ?: 0) + 1
            prefs[Keys.LOC_TOTAL_DISTANCE_KM] = (prefs[Keys.LOC_TOTAL_DISTANCE_KM] ?: 0.0) + distanceKm
        }
    }

    suspend fun recordNavigationClick() {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOC_NAV_CLICKS] = (prefs[Keys.LOC_NAV_CLICKS] ?: 0) + 1
        }
    }

    suspend fun recordSearch() {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOC_SEARCHES] = (prefs[Keys.LOC_SEARCHES] ?: 0) + 1
        }
    }

    suspend fun setProfileAvatarUri(uri: String?) {
        context.dataStore.edit { prefs ->
            val cleaned = uri?.trim().orEmpty()
            if (cleaned.isEmpty()) {
                prefs.remove(Keys.PROFILE_AVATAR_URI)
            } else {
                prefs[Keys.PROFILE_AVATAR_URI] = cleaned
            }
        }
    }

    suspend fun updateGoalSettings(settings: SustainabilityGoalPreferences) {
        require(settings.dailyScanTarget in SustainabilityGoalPreferences.MIN_TARGET..SustainabilityGoalPreferences.MAX_TARGET)
        require(settings.weeklyScanTarget in SustainabilityGoalPreferences.MIN_TARGET..SustainabilityGoalPreferences.MAX_TARGET)
        require(settings.monthlyScanTarget in SustainabilityGoalPreferences.MIN_TARGET..SustainabilityGoalPreferences.MAX_TARGET)
        require(settings.plasticGoalTarget in SustainabilityGoalPreferences.MIN_TARGET..SustainabilityGoalPreferences.MAX_TARGET)
        require(settings.paperGoalTarget in SustainabilityGoalPreferences.MIN_TARGET..SustainabilityGoalPreferences.MAX_TARGET)
        require(settings.weeklyDivertTarget in SustainabilityGoalPreferences.MIN_TARGET..SustainabilityGoalPreferences.MAX_TARGET)
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL] = settings.dailyScanTarget
            prefs[Keys.WEEKLY_GOAL] = settings.weeklyScanTarget
            prefs[Keys.MONTHLY_GOAL] = settings.monthlyScanTarget
            prefs[Keys.PLASTIC_GOAL_TARGET] = settings.plasticGoalTarget
            prefs[Keys.PAPER_GOAL_TARGET] = settings.paperGoalTarget
            prefs[Keys.WEEKLY_DIVERT_TARGET] = settings.weeklyDivertTarget
        }
    }
}
