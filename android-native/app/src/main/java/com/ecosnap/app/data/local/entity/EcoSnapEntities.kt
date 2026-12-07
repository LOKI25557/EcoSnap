package com.ecosnap.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

object SyncState {
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

@Entity(tableName = "waste_scans")
data class WasteScanEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val category: String,
    val confidenceScore: Float,
    val binRecommendation: String,
    val disposalInstructions: String,
    val imageUri: String?,
    val remoteImageUrl: String? = null,
    val pointsAwarded: Int,
    val barcodeData: String? = null,
    val detectedAtMillis: Long,
    val syncStatus: String = SyncState.PENDING,
    val retryCount: Int = 0
)

@Entity(tableName = "facilities")
data class FacilityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val phone: String,
    val website: String,
    val openingHours: String,
    val acceptedMaterialsCsv: String,
    val verified: Boolean,
    val isActive: Boolean,
    val rating: Double,
    val reviewCount: Int
)

@Entity(tableName = "pickup_requests")
data class PickupRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val wasteRecordId: String,
    val wasteCategory: String,
    val quantity: String,
    val pickupAddress: String,
    val pickupLatitude: Double?,
    val pickupLongitude: Double?,
    val preferredDateMillis: Long,
    val preferredTimeSlot: String,
    val notes: String,
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val syncStatus: String = SyncState.PENDING,
    val retryCount: Int = 0
)

@Entity(tableName = "community_reports")
data class CommunityReportEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val description: String,
    val address: String?,
    val latitude: Double?,
    val longitude: Double?,
    val photoUrl: String?,
    val photoPath: String?,
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val syncStatus: String = SyncState.PENDING,
    val retryCount: Int = 0
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val body: String,
    val read: Boolean,
    val createdAtMillis: Long,
    val actionUrl: String?
)

@Entity(tableName = "eco_points_history")
data class EcoPointsEntryEntity(
    @PrimaryKey val id: String,
    val source: String,
    val points: Int,
    val timestampMillis: Long,
    val description: String
)
