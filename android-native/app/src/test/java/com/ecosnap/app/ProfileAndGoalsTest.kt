package com.ecosnap.app

import com.ecosnap.app.core.util.EcoScoreAndAnalyticsCalculator
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.data.repository.AvatarMediaStore
import com.ecosnap.app.data.repository.ProfileRepository
import com.ecosnap.app.domain.model.SustainabilityGoalPreferences
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.domain.model.WasteItem
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.ecosnap.app.firebase.FirebaseStorageDataSource
import com.ecosnap.app.firebase.FirestoreRemoteDataSource
import com.ecosnap.app.firebase.StorageUploadResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ProfileAndGoalsTest {

    private fun createRepo(
        mediaStore: AvatarMediaStore = mockk(relaxed = true),
        prefs: PreferencesDataStore = mockk(relaxed = true),
        authManager: FirebaseAuthManager = mockk(relaxed = true),
        firestore: FirestoreRemoteDataSource = mockk(relaxed = true),
        storage: FirebaseStorageDataSource = mockk(relaxed = true)
    ): ProfileRepository {
        every { prefs.profileAvatarUri } returns flowOf(null)
        every { prefs.goalSettings } returns flowOf(SustainabilityGoalPreferences())
        return ProfileRepository(mediaStore, prefs, authManager, firestore, storage)
    }

    @Test
    fun `SustainabilityGoalPreferences validation accepts valid range and rejects invalid inputs`() {
        val valid = SustainabilityGoalPreferences.validateAll("5", "30", "120", "10", "20", "5")
        assertTrue(valid.isSuccess)
        assertEquals(5, valid.getOrThrow().dailyScanTarget)
        assertEquals(120, valid.getOrThrow().monthlyScanTarget)

        val minMax = SustainabilityGoalPreferences.validateAll("1", "1000", "100", "1", "1000", "1")
        assertTrue(minMax.isSuccess)

        assertTrue(SustainabilityGoalPreferences.validateTarget("0", "Daily goal").isFailure)
        assertTrue(SustainabilityGoalPreferences.validateTarget("-3", "Daily goal").isFailure)
        assertTrue(SustainabilityGoalPreferences.validateTarget("1001", "Monthly goal").isFailure)
        assertTrue(SustainabilityGoalPreferences.validateTarget("abc", "Plastic goal").isFailure)
        assertTrue(SustainabilityGoalPreferences.validateTarget("", "Paper goal").isFailure)
    }

    @Test
    fun `evaluateGoals reflects custom goal targets dynamically`() {
        val now = 1_700_000_000_000L
        val items = listOf(
            WasteItem("1", "u1", WasteCategory.PLASTIC, 0.9f, null, now, 10),
            WasteItem("2", "u1", WasteCategory.PLASTIC, 0.9f, null, now, 10),
            WasteItem("3", "u1", WasteCategory.PAPER, 0.8f, null, now, 5)
        )
        val custom = SustainabilityGoalPreferences(
            dailyScanTarget = 2,
            weeklyScanTarget = 3,
            monthlyScanTarget = 10,
            plasticGoalTarget = 2,
            paperGoalTarget = 5,
            weeklyDivertTarget = 3
        )

        val evaluated = EcoScoreAndAnalyticsCalculator.evaluateGoals(items, nowMillis = now, goalPrefs = custom)
        assertEquals(6, evaluated.size)

        val dailyGoal = evaluated.first { it.id == "daily-scan-goal" }
        assertTrue(dailyGoal.isCompleted)
        assertEquals(2, dailyGoal.target)

        val plasticGoal = evaluated.first { it.id == "recycle-10-bottles" }
        assertTrue(plasticGoal.isCompleted)
        assertEquals(2, plasticGoal.currentProgress)
        assertEquals(2, plasticGoal.target)

        val paperGoal = evaluated.first { it.id == "recycle-20-papers" }
        assertFalse(paperGoal.isCompleted)
        assertEquals(1, paperGoal.currentProgress)
        assertEquals(5, paperGoal.target)
    }

    @Test
    fun `saveAvatar persists locally for guest without invoking cloud storage`() = runTest {
        val mediaStore = mockk<AvatarMediaStore>(relaxed = true)
        val prefs = mockk<PreferencesDataStore>(relaxed = true)
        val storage = mockk<FirebaseStorageDataSource>(relaxed = true)
        val firestore = mockk<FirestoreRemoteDataSource>(relaxed = true)
        coEvery { mediaStore.persistPickedImageLocally("content://picker/1") } returns "file:///data/user/0/app/files/avatars/avatar.jpg"

        val repo = createRepo(mediaStore, prefs, firestore = firestore, storage = storage)
        val guest = UserProfile(id = "guest-offline-user", email = "guest@ecosnap.local", displayName = "Guest", isGuest = true)

        val outcome = repo.saveAvatar(guest, "content://picker/1")

        assertNull(outcome.error)
        assertFalse(outcome.syncedToCloud)
        assertEquals("file:///data/user/0/app/files/avatars/avatar.jpg", outcome.effectiveUri)
        coVerify(exactly = 1) { prefs.setProfileAvatarUri("file:///data/user/0/app/files/avatars/avatar.jpg") }
        coVerify(exactly = 0) { storage.uploadProfileImage(any(), any()) }
        coVerify(exactly = 0) { firestore.updateUserProfileFields(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `saveAvatar uploads via FirebaseStorageDataSource and updates Firestore for signed-in user`() = runTest {
        val mediaStore = mockk<AvatarMediaStore>(relaxed = true)
        val prefs = mockk<PreferencesDataStore>(relaxed = true)
        val authManager = mockk<FirebaseAuthManager>(relaxed = true)
        val firestore = mockk<FirestoreRemoteDataSource>(relaxed = true)
        val storage = mockk<FirebaseStorageDataSource>(relaxed = true)

        val localUri = "file:///data/user/0/app/files/avatars/avatar_1.jpg"
        val remoteUrl = "https://firebasestorage.example.com/users/uid-123/profile/avatar.jpg"

        coEvery { mediaStore.persistPickedImageLocally("content://picker/99") } returns localUri
        coEvery { storage.uploadProfileImage("uid-123", localUri) } returns StorageUploadResult("users/uid-123/profile/avatar.jpg", remoteUrl)
        coEvery { authManager.updatePhotoUrl(remoteUrl) } returns Result.success(Unit)

        val repo = createRepo(mediaStore, prefs, authManager, firestore, storage)
        val user = UserProfile(id = "uid-123", email = "eco@app.test", displayName = "Lokesh", isGuest = false)

        val outcome = repo.saveAvatar(user, "content://picker/99")

        assertNull(outcome.error)
        assertTrue(outcome.syncedToCloud)
        assertEquals(remoteUrl, outcome.effectiveUri)
        coVerify { storage.uploadProfileImage("uid-123", localUri) }
        coVerify { authManager.updatePhotoUrl(remoteUrl) }
        coVerify {
            firestore.updateUserProfileFields(
                uid = "uid-123",
                fallbackEmail = "eco@app.test",
                fallbackDisplayName = "Lokesh",
                photoUrl = remoteUrl
            )
        }
        coVerify { prefs.setProfileAvatarUri(remoteUrl) }
    }

    @Test
    fun `saveAvatar preserves local avatar gracefully when cloud upload fails offline`() = runTest {
        val mediaStore = mockk<AvatarMediaStore>(relaxed = true)
        val prefs = mockk<PreferencesDataStore>(relaxed = true)
        val storage = mockk<FirebaseStorageDataSource>(relaxed = true)
        val localUri = "file:///data/user/0/app/files/avatars/offline_avatar.jpg"

        coEvery { mediaStore.persistPickedImageLocally("content://picker/offline") } returns localUri
        coEvery { storage.uploadProfileImage("uid-123", localUri) } throws RuntimeException("Network unavailable")

        val repo = createRepo(mediaStore, prefs, storage = storage)
        val user = UserProfile(id = "uid-123", email = "eco@app.test", displayName = "Lokesh", isGuest = false)

        val outcome = repo.saveAvatar(user, "content://picker/offline")

        assertNull(outcome.error)
        assertFalse(outcome.syncedToCloud)
        assertEquals(localUri, outcome.effectiveUri)
        coVerify { prefs.setProfileAvatarUri(localUri) }
    }

    @Test
    fun `updateGoals persists locally and syncs allowed goal fields to Firestore when signed in`() = runTest {
        val prefs = mockk<PreferencesDataStore>(relaxed = true)
        val firestore = mockk<FirestoreRemoteDataSource>(relaxed = true)
        val repo = createRepo(prefs = prefs, firestore = firestore)
        val user = UserProfile(id = "uid-999", email = "eco@app.test", displayName = "Lokesh", isGuest = false)
        val updatedGoals = SustainabilityGoalPreferences(dailyScanTarget = 8, weeklyScanTarget = 40, monthlyScanTarget = 160)

        val outcome = repo.updateGoals(user, updatedGoals)

        assertTrue(outcome.syncedToCloud)
        assertEquals(updatedGoals, outcome.goals)
        coVerify { prefs.updateGoalSettings(updatedGoals) }
        coVerify {
            firestore.updateUserProfileFields(
                uid = "uid-999",
                fallbackEmail = "eco@app.test",
                fallbackDisplayName = "Lokesh",
                goalSettings = updatedGoals
            )
        }
    }
}
