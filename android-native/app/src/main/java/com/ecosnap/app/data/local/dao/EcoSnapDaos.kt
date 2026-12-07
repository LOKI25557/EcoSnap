package com.ecosnap.app.data.local.dao

import androidx.room.*
import com.ecosnap.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WasteScanDao {
    @Query("SELECT * FROM waste_scans ORDER BY detectedAtMillis DESC")
    fun observeAll(): Flow<List<WasteScanEntity>>

    @Query("SELECT * FROM waste_scans ORDER BY detectedAtMillis DESC")
    suspend fun getAll(): List<WasteScanEntity>

    @Query("SELECT * FROM waste_scans WHERE syncStatus != 'SYNCED' AND retryCount < 5")
    suspend fun getPendingSync(): List<WasteScanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(scan: WasteScanEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(scans: List<WasteScanEntity>)

    @Query("UPDATE waste_scans SET syncStatus = :status, remoteImageUrl = :remoteUrl, retryCount = :retries WHERE id = :id")
    suspend fun updateSyncState(id: String, status: String, remoteUrl: String?, retries: Int)

    @Query("DELETE FROM waste_scans WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM waste_scans")
    suspend fun clearAll()
}

@Dao
interface FacilityDao {
    @Query("SELECT * FROM facilities WHERE isActive = 1")
    fun observeActive(): Flow<List<FacilityEntity>>

    @Query("SELECT * FROM facilities WHERE isActive = 1")
    suspend fun getActive(): List<FacilityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(facilities: List<FacilityEntity>)

    @Query("SELECT COUNT(*) FROM facilities")
    suspend fun count(): Int
}

@Dao
interface PickupRequestDao {
    @Query("SELECT * FROM pickup_requests ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<PickupRequestEntity>>

    @Query("SELECT * FROM pickup_requests WHERE syncStatus != 'SYNCED' AND retryCount < 5")
    suspend fun getPendingSync(): List<PickupRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(request: PickupRequestEntity)

    @Query("UPDATE pickup_requests SET status = :status, updatedAtMillis = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long, syncStatus: String)

    @Query("UPDATE pickup_requests SET syncStatus = :status, retryCount = :retries WHERE id = :id")
    suspend fun updateSyncState(id: String, status: String, retries: Int)
}

@Dao
interface CommunityReportDao {
    @Query("SELECT * FROM community_reports ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CommunityReportEntity>>

    @Query("SELECT * FROM community_reports WHERE syncStatus != 'SYNCED' AND retryCount < 5")
    suspend fun getPendingSync(): List<CommunityReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: CommunityReportEntity)

    @Query("UPDATE community_reports SET syncStatus = :status, photoUrl = :photoUrl, retryCount = :retries WHERE id = :id")
    suspend fun updateSyncState(id: String, status: String, photoUrl: String?, retries: Int)

    @Query("DELETE FROM community_reports WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET read = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EcoPointsDao {
    @Query("SELECT * FROM eco_points_history ORDER BY timestampMillis DESC")
    fun observeHistory(): Flow<List<EcoPointsEntryEntity>>

    @Query("SELECT COALESCE(SUM(points), 0) FROM eco_points_history")
    fun observeTotalPoints(): Flow<Int>

    @Query("SELECT * FROM eco_points_history ORDER BY timestampMillis DESC")
    suspend fun getHistory(): List<EcoPointsEntryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: EcoPointsEntryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<EcoPointsEntryEntity>)

    @Query("DELETE FROM eco_points_history")
    suspend fun clearAll()
}
