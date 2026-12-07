package com.ecosnap.app

import com.ecosnap.app.core.util.RecyclingKnowledgeBase
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.data.local.dao.CommunityReportDao
import com.ecosnap.app.data.local.dao.EcoPointsDao
import com.ecosnap.app.data.local.dao.NotificationDao
import com.ecosnap.app.data.local.dao.PickupRequestDao
import com.ecosnap.app.data.local.dao.WasteScanDao
import com.ecosnap.app.data.local.entity.SyncState
import com.ecosnap.app.data.local.entity.WasteScanEntity
import com.ecosnap.app.data.repository.OperationsRepository
import com.ecosnap.app.data.repository.SyncTrigger
import com.ecosnap.app.data.repository.WasteAndGamificationRepository
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.ecosnap.app.firebase.FirebaseStorageDataSource
import com.ecosnap.app.firebase.FirestoreRemoteDataSource
import com.google.firebase.auth.FirebaseUser
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class OperationsAndSyncTest {

    @Test
    fun `recording scan locally marks SYNCED in guest mode and PENDING with sync trigger when authenticated`() = runTest {
        val wasteDao = mockk<WasteScanDao>(relaxed = true)
        val pointsDao = mockk<EcoPointsDao>(relaxed = true)
        val prefs = mockk<PreferencesDataStore>(relaxed = true)
        val auth = mockk<FirebaseAuthManager>()
        val remote = mockk<FirestoreRemoteDataSource>(relaxed = true)
        val storage = mockk<FirebaseStorageDataSource>(relaxed = true)
        val syncTrigger = mockk<SyncTrigger>(relaxed = true)

        val repo = WasteAndGamificationRepository(wasteDao, pointsDao, prefs, auth, remote, storage, syncTrigger)
        val detection = DetectionResponse(
            result = DetectedWaste(WasteCategory.E_WASTE, 0.92f, 92.0f, emptyList()),
            metadata = InferenceMetadata(12L, 8L, 20L)
        )

        // 1. Guest mode
        every { auth.getCurrentUser() } returns null
        val guestItem = repo.recordDetection(detection, null)
        assertEquals(50, guestItem.pointsAwarded)
        assertTrue(guestItem.isSynced)
        verify(exactly = 0) { syncTrigger.scheduleImmediateSync() }

        // 2. Authenticated mode
        val fbUser = mockk<FirebaseUser>()
        every { fbUser.uid } returns "user-123"
        every { auth.getCurrentUser() } returns fbUser
        val authedItem = repo.recordDetection(detection, null)
        assertFalse(authedItem.isSynced)
        verify(exactly = 1) { syncTrigger.scheduleImmediateSync() }
    }

    @Test
    fun `pickup and community report persist offline and sync to Firestore cleanly`() = runTest {
        val pickupDao = mockk<PickupRequestDao>(relaxed = true)
        val reportDao = mockk<CommunityReportDao>(relaxed = true)
        val notifDao = mockk<NotificationDao>(relaxed = true)
        val auth = mockk<FirebaseAuthManager>()
        val remote = mockk<FirestoreRemoteDataSource>(relaxed = true)
        val storage = mockk<FirebaseStorageDataSource>(relaxed = true)
        val syncTrigger = mockk<SyncTrigger>(relaxed = true)

        val fbUser = mockk<FirebaseUser>()
        every { fbUser.uid } returns "user-abc"
        every { auth.getCurrentUser() } returns fbUser

        val opsRepo = OperationsRepository(pickupDao, reportDao, notifDao, auth, remote, storage, syncTrigger)

        val pickup = opsRepo.createPickupRequest(
            wasteRecordId = "scan-1",
            category = WasteCategory.PLASTIC,
            quantity = "3 kg",
            address = "Brookfield, Bengaluru",
            preferredDateMillis = System.currentTimeMillis() + 86_400_000L,
            timeSlot = PickupTimeSlot.MORNING,
            notes = "Left near gate"
        )
        assertEquals(PickupStatus.PENDING, pickup.status)
        coVerify(exactly = 1) { pickupDao.upsert(match { it.syncStatus == SyncState.PENDING }) }

        val report = opsRepo.createCommunityReport(
            type = CommunityReportType.OVERFLOWING_BIN,
            description = "Public dry waste bin overflowing near ITPL gate",
            address = "ITPL Main Road",
            latitude = 12.9715,
            longitude = 77.7170,
            localPhotoUri = null
        )
        assertEquals(CommunityReportStatus.PENDING, report.status)
        coVerify(exactly = 1) { reportDao.upsert(match { it.syncStatus == SyncState.PENDING }) }
        verify(exactly = 2) { syncTrigger.scheduleImmediateSync() }
    }
}
