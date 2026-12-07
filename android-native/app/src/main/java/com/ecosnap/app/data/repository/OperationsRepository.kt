package com.ecosnap.app.data.repository

import com.ecosnap.app.data.local.dao.CommunityReportDao
import com.ecosnap.app.data.local.dao.NotificationDao
import com.ecosnap.app.data.local.dao.PickupRequestDao
import com.ecosnap.app.data.local.entity.CommunityReportEntity
import com.ecosnap.app.data.local.entity.NotificationEntity
import com.ecosnap.app.data.local.entity.PickupRequestEntity
import com.ecosnap.app.data.local.entity.SyncState
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.ecosnap.app.firebase.FirebaseStorageDataSource
import com.ecosnap.app.firebase.FirestoreRemoteDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OperationsRepository @Inject constructor(
    private val pickupDao: PickupRequestDao,
    private val reportDao: CommunityReportDao,
    private val notificationDao: NotificationDao,
    private val authManager: FirebaseAuthManager,
    private val firestoreRemote: FirestoreRemoteDataSource,
    private val storageRemote: FirebaseStorageDataSource,
    private val syncTrigger: SyncTrigger
) {
    fun observePickupRequests(): Flow<List<PickupRequest>> = pickupDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    fun observeCommunityReports(): Flow<List<CommunityReport>> = reportDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    fun observeNotifications(): Flow<List<EcoNotification>> = notificationDao.observeAll().map { list ->
        list.map {
            EcoNotification(
                id = it.id,
                userId = it.userId,
                type = it.type,
                title = it.title,
                body = it.body,
                read = it.read,
                createdAtMillis = it.createdAtMillis,
                actionUrl = it.actionUrl
            )
        }
    }

    suspend fun createPickupRequest(
        wasteRecordId: String,
        category: WasteCategory,
        quantity: String,
        address: String,
        preferredDateMillis: Long,
        timeSlot: PickupTimeSlot,
        notes: String
    ): PickupRequest {
        val currentUser = authManager.getCurrentUser()
        val uid = currentUser?.uid ?: "guest-offline-user"
        val now = System.currentTimeMillis()
        val id = "pickup-${UUID.randomUUID()}"

        val entity = PickupRequestEntity(
            id = id,
            userId = uid,
            wasteRecordId = wasteRecordId.ifBlank { "manual-${UUID.randomUUID()}" },
            wasteCategory = category.name,
            quantity = quantity.trim(),
            pickupAddress = address.trim(),
            pickupLatitude = null,
            pickupLongitude = null,
            preferredDateMillis = preferredDateMillis,
            preferredTimeSlot = timeSlot.firestoreValue,
            notes = notes.trim().take(500),
            status = PickupStatus.PENDING.firestoreValue,
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = if (currentUser != null) SyncState.PENDING else SyncState.SYNCED
        )
        pickupDao.upsert(entity)
        notificationDao.upsert(
            NotificationEntity(
                id = "notif-$id",
                userId = uid,
                type = "pickup_created",
                title = "Pickup Requested",
                body = "${category.displayName} pickup ($quantity) scheduled for ${timeSlot.displayLabel}.",
                read = false,
                createdAtMillis = now,
                actionUrl = null
            )
        )
        if (currentUser != null) syncTrigger.scheduleImmediateSync()
        return entity.toDomain()
    }

    suspend fun cancelPickupRequest(requestId: String) {
        val now = System.currentTimeMillis()
        val currentUser = authManager.getCurrentUser()
        pickupDao.updateStatus(
            id = requestId,
            status = PickupStatus.CANCELLED.firestoreValue,
            updatedAt = now,
            syncStatus = if (currentUser != null) SyncState.PENDING else SyncState.SYNCED
        )
        if (currentUser != null) {
            runCatching { firestoreRemote.cancelPickupRequest(currentUser.uid, requestId) }
        }
    }

    suspend fun createCommunityReport(
        type: CommunityReportType,
        description: String,
        address: String?,
        latitude: Double?,
        longitude: Double?,
        localPhotoUri: String?
    ): CommunityReport {
        val currentUser = authManager.getCurrentUser()
        val uid = currentUser?.uid ?: "guest-offline-user"
        val now = System.currentTimeMillis()
        val id = "report-${UUID.randomUUID()}"

        val entity = CommunityReportEntity(
            id = id,
            userId = uid,
            type = type.firestoreValue,
            description = description.trim().take(1000),
            address = address?.trim()?.take(250),
            latitude = latitude,
            longitude = longitude,
            photoUrl = localPhotoUri,
            photoPath = null,
            status = CommunityReportStatus.PENDING.firestoreValue,
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = if (currentUser != null) SyncState.PENDING else SyncState.SYNCED
        )
        reportDao.upsert(entity)
        notificationDao.upsert(
            NotificationEntity(
                id = "notif-$id",
                userId = uid,
                type = "community_update",
                title = "Community Report Submitted",
                body = "Thank you for reporting ${type.displayName}. Status: Pending review.",
                read = false,
                createdAtMillis = now,
                actionUrl = null
            )
        )
        if (currentUser != null) syncTrigger.scheduleImmediateSync()
        return entity.toDomain()
    }

    suspend fun markNotificationRead(id: String) = notificationDao.markRead(id)
    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()

    suspend fun syncPendingOperations(): Boolean {
        val user = authManager.getCurrentUser() ?: return true
        var allSuccess = true

        for (pickup in pickupDao.getPendingSync()) {
            try {
                if (pickup.status == PickupStatus.CANCELLED.firestoreValue) {
                    firestoreRemote.cancelPickupRequest(user.uid, pickup.id)
                } else {
                    firestoreRemote.savePickupRequest(pickup.toDomain().copy(userId = user.uid))
                }
                pickupDao.updateSyncState(pickup.id, SyncState.SYNCED, pickup.retryCount)
            } catch (_: Exception) {
                pickupDao.updateSyncState(pickup.id, SyncState.PENDING, pickup.retryCount + 1)
                allSuccess = false
            }
        }

        for (report in reportDao.getPendingSync()) {
            try {
                var photoUrl = report.photoUrl
                var photoPath = report.photoPath
                if (!photoUrl.isNullOrBlank() && !photoUrl.startsWith("http")) {
                    val uploaded = runCatching {
                        storageRemote.uploadReportImage(user.uid, report.id, photoUrl)
                    }.getOrNull()
                    if (uploaded != null) {
                        photoUrl = uploaded.downloadUrl
                        photoPath = uploaded.path
                    }
                }
                firestoreRemote.saveCommunityReport(
                    report.toDomain().copy(userId = user.uid, photoUrl = photoUrl, photoPath = photoPath)
                )
                reportDao.updateSyncState(report.id, SyncState.SYNCED, photoUrl, report.retryCount)
            } catch (_: Exception) {
                reportDao.updateSyncState(report.id, SyncState.PENDING, report.photoUrl, report.retryCount + 1)
                allSuccess = false
            }
        }

        return allSuccess
    }

    suspend fun pullRemoteOperationsIfSignedIn() {
        val user = authManager.getCurrentUser() ?: return
        val remotePickups = runCatching { firestoreRemote.listPickupRequests(user.uid) }.getOrDefault(emptyList())
        remotePickups.forEach { req ->
            pickupDao.upsert(
                PickupRequestEntity(
                    id = req.id,
                    userId = req.userId,
                    wasteRecordId = req.wasteRecordId,
                    wasteCategory = req.wasteCategory.name,
                    quantity = req.quantity,
                    pickupAddress = req.pickupAddress,
                    pickupLatitude = req.pickupLatitude,
                    pickupLongitude = req.pickupLongitude,
                    preferredDateMillis = req.preferredDateMillis,
                    preferredTimeSlot = req.preferredTimeSlot.firestoreValue,
                    notes = req.notes,
                    status = req.status.firestoreValue,
                    createdAtMillis = req.createdAtMillis,
                    updatedAtMillis = req.updatedAtMillis,
                    syncStatus = SyncState.SYNCED
                )
            )
        }

        val remoteReports = runCatching { firestoreRemote.listCommunityReports(user.uid) }.getOrDefault(emptyList())
        remoteReports.forEach { rep ->
            reportDao.upsert(
                CommunityReportEntity(
                    id = rep.id,
                    userId = rep.userId,
                    type = rep.type.firestoreValue,
                    description = rep.description,
                    address = rep.address,
                    latitude = rep.latitude,
                    longitude = rep.longitude,
                    photoUrl = rep.photoUrl,
                    photoPath = rep.photoPath,
                    status = rep.status.firestoreValue,
                    createdAtMillis = rep.createdAtMillis,
                    updatedAtMillis = rep.updatedAtMillis,
                    syncStatus = SyncState.SYNCED
                )
            )
        }

        val remoteNotifications = runCatching { firestoreRemote.listNotifications(user.uid) }.getOrDefault(emptyList())
        if (remoteNotifications.isNotEmpty()) {
            notificationDao.upsertAll(
                remoteNotifications.map { n ->
                    NotificationEntity(
                        id = n.id,
                        userId = n.userId,
                        type = n.type,
                        title = n.title,
                        body = n.body,
                        read = n.read,
                        createdAtMillis = n.createdAtMillis,
                        actionUrl = n.actionUrl
                    )
                }
            )
        }
    }

    private fun PickupRequestEntity.toDomain() = PickupRequest(
        id = id,
        userId = userId,
        wasteRecordId = wasteRecordId,
        wasteCategory = WasteCategory.fromPersistedString(wasteCategory),
        quantity = quantity,
        pickupAddress = pickupAddress,
        pickupLatitude = pickupLatitude,
        pickupLongitude = pickupLongitude,
        preferredDateMillis = preferredDateMillis,
        preferredTimeSlot = PickupTimeSlot.fromString(preferredTimeSlot),
        notes = notes,
        status = PickupStatus.fromString(status),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        isSynced = syncStatus == SyncState.SYNCED
    )

    private fun CommunityReportEntity.toDomain() = CommunityReport(
        id = id,
        userId = userId,
        type = CommunityReportType.fromString(type),
        description = description,
        address = address,
        latitude = latitude,
        longitude = longitude,
        photoUrl = photoUrl,
        photoPath = photoPath,
        status = CommunityReportStatus.fromString(status),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        isSynced = syncStatus == SyncState.SYNCED
    )
}
