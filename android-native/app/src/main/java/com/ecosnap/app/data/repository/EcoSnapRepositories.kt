package com.ecosnap.app.data.repository

import com.ecosnap.app.core.util.DistanceCalculator
import com.ecosnap.app.core.util.EcoScoreAndAnalyticsCalculator
import com.ecosnap.app.core.util.RecyclingKnowledgeBase
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.data.local.SeedFacilitiesProvider
import com.ecosnap.app.data.local.dao.*
import com.ecosnap.app.data.local.entity.*
import com.ecosnap.app.domain.model.*
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.ecosnap.app.firebase.FirebaseStorageDataSource
import com.ecosnap.app.firebase.FirestoreRemoteDataSource
import kotlinx.coroutines.flow.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface SyncTrigger {
    fun scheduleImmediateSync()
}

@Singleton
class WasteAndGamificationRepository @Inject constructor(
    private val wasteScanDao: WasteScanDao,
    private val ecoPointsDao: EcoPointsDao,
    private val prefs: PreferencesDataStore,
    private val authManager: FirebaseAuthManager,
    private val firestoreRemote: FirestoreRemoteDataSource,
    private val storageRemote: FirebaseStorageDataSource,
    private val syncTrigger: SyncTrigger
) {
    fun observeScans(): Flow<List<WasteItem>> = wasteScanDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    fun observePointsSummary(): Flow<EcoPointsSummary> = combine(
        ecoPointsDao.observeTotalPoints(),
        ecoPointsDao.observeHistory(),
        prefs.streakDays
    ) { total, history, streak ->
        EcoPointsSummary(
            totalPoints = total,
            currentStreak = streak,
            history = history.map {
                EcoPointsHistoryEntry(
                    id = it.id,
                    source = it.source,
                    points = it.points,
                    timestamp = it.timestampMillis,
                    description = it.description
                )
            }
        )
    }

    suspend fun ensureSeedData() {
        if (prefs.seedInitialized.first()) return
        val existing = wasteScanDao.getAll()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val seeds = listOf(
                Triple(WasteCategory.PLASTIC, 0.94f, now - 18 * 60_000L),
                Triple(WasteCategory.PAPER, 0.91f, now - 75 * 60_000L),
                Triple(WasteCategory.METAL, 0.96f, now - 180 * 60_000L)
            ).mapIndexed { index, (cat, conf, time) ->
                val knowledge = RecyclingKnowledgeBase.getKnowledge(cat)
                val pts = EcoScoreAndAnalyticsCalculator.calculatePoints(cat)
                WasteScanEntity(
                    id = "seed-${index + 1}",
                    userId = "guest-offline-user",
                    category = cat.name,
                    confidenceScore = conf,
                    binRecommendation = knowledge.binRecommendation,
                    disposalInstructions = knowledge.disposalMethod,
                    imageUri = null,
                    pointsAwarded = pts,
                    detectedAtMillis = time,
                    syncStatus = SyncState.SYNCED
                )
            }
            wasteScanDao.insertAllIgnore(seeds)
            ecoPointsDao.insertAll(
                seeds.map {
                    EcoPointsEntryEntity(
                        id = "pt-${it.id}",
                        source = "scan",
                        points = it.pointsAwarded,
                        timestampMillis = it.detectedAtMillis,
                        description = "Scanned ${WasteCategory.fromPersistedString(it.category).displayName}"
                    )
                } + EcoPointsEntryEntity(
                    id = "pt-seed-streak",
                    source = "streak_bonus",
                    points = 140,
                    timestampMillis = now - 200 * 60_000L,
                    description = "Eco Explorer Starter Bonus"
                )
            )
        }
        prefs.markSeedInitialized()
    }

    suspend fun recordDetection(
        detection: DetectionResponse,
        imageUri: String?,
        barcodeData: String? = null
    ): WasteItem {
        val cat = detection.result.primaryCategory
        val points = EcoScoreAndAnalyticsCalculator.calculatePoints(cat)
        val knowledge = RecyclingKnowledgeBase.getKnowledge(cat)
        val currentUser = authManager.getCurrentUser()
        val uid = currentUser?.uid ?: "guest-offline-user"
        val scanId = "scan-${UUID.randomUUID()}"

        val entity = WasteScanEntity(
            id = scanId,
            userId = uid,
            category = cat.name,
            confidenceScore = detection.result.confidence,
            binRecommendation = knowledge.binRecommendation,
            disposalInstructions = knowledge.recyclingInstructions.joinToString("\n").ifBlank { knowledge.disposalMethod },
            imageUri = imageUri,
            pointsAwarded = points,
            barcodeData = barcodeData,
            detectedAtMillis = detection.metadata.timestamp,
            syncStatus = if (currentUser != null) SyncState.PENDING else SyncState.SYNCED
        )
        wasteScanDao.upsert(entity)
        ecoPointsDao.insert(
            EcoPointsEntryEntity(
                id = "pt-$scanId",
                source = "scan",
                points = points,
                timestampMillis = entity.detectedAtMillis,
                description = "Scanned ${cat.displayName}"
            )
        )

        if (currentUser != null) {
            syncTrigger.scheduleImmediateSync()
        }
        return entity.toDomain()
    }

    suspend fun clearHistory() {
        wasteScanDao.clearAll()
        ecoPointsDao.clearAll()
    }

    suspend fun syncPendingScans(): Boolean {
        val user = authManager.getCurrentUser() ?: return true
        val pending = wasteScanDao.getPendingSync()
        var allSuccess = true
        for (scan in pending) {
            try {
                var remoteUrl = scan.remoteImageUrl.orEmpty()
                var imagePath = ""
                if (remoteUrl.isBlank() && !scan.imageUri.isNullOrBlank()) {
                    val uploaded = runCatching {
                        storageRemote.uploadWasteImage(user.uid, scan.id, scan.imageUri)
                    }.getOrNull()
                    if (uploaded != null) {
                        remoteUrl = uploaded.downloadUrl
                        imagePath = uploaded.path
                    }
                }
                firestoreRemote.saveWasteRecord(
                    WasteRecord(
                        id = scan.id,
                        userId = user.uid,
                        category = WasteCategory.fromPersistedString(scan.category),
                        confidence = scan.confidenceScore,
                        binRecommendation = scan.binRecommendation,
                        disposalInstructions = scan.disposalInstructions,
                        imagePath = imagePath,
                        imageUrl = remoteUrl,
                        detectedAtMillis = scan.detectedAtMillis
                    )
                )
                wasteScanDao.updateSyncState(scan.id, SyncState.SYNCED, remoteUrl.ifBlank { null }, scan.retryCount)
            } catch (_: Exception) {
                wasteScanDao.updateSyncState(scan.id, SyncState.PENDING, scan.remoteImageUrl, scan.retryCount + 1)
                allSuccess = false
            }
        }
        return allSuccess
    }

    suspend fun restoreFromBackupScans(items: List<WasteItem>): Int {
        if (items.isEmpty()) return 0
        val entities = items.map { item ->
            val knowledge = RecyclingKnowledgeBase.getKnowledge(item.category)
            WasteScanEntity(
                id = item.id,
                userId = item.userId,
                category = item.category.name,
                confidenceScore = item.confidenceScore,
                binRecommendation = knowledge.binRecommendation,
                disposalInstructions = knowledge.disposalMethod,
                imageUri = item.imageUri,
                pointsAwarded = item.pointsAwarded,
                barcodeData = item.barcodeData,
                detectedAtMillis = item.detectedAtMillis,
                syncStatus = SyncState.SYNCED
            )
        }
        wasteScanDao.insertAllIgnore(entities)
        ecoPointsDao.insertAll(
            entities.map { entity ->
                EcoPointsEntryEntity(
                    id = "pt-${entity.id}",
                    source = "scan",
                    points = entity.pointsAwarded,
                    timestampMillis = entity.detectedAtMillis,
                    description = "Restored ${WasteCategory.fromPersistedString(entity.category).displayName}"
                )
            }
        )
        return entities.size
    }

    suspend fun pullRemoteScansIfSignedIn() {
        val user = authManager.getCurrentUser() ?: return
        val remoteRecords = runCatching { firestoreRemote.listWasteRecords(user.uid) }.getOrNull() ?: return
        val entities = remoteRecords.map { rec ->
            WasteScanEntity(
                id = rec.id,
                userId = rec.userId,
                category = rec.category.name,
                confidenceScore = rec.confidence,
                binRecommendation = rec.binRecommendation,
                disposalInstructions = rec.disposalInstructions,
                imageUri = null,
                remoteImageUrl = rec.imageUrl.ifBlank { null },
                pointsAwarded = EcoScoreAndAnalyticsCalculator.calculatePoints(rec.category),
                detectedAtMillis = rec.detectedAtMillis,
                syncStatus = SyncState.SYNCED
            )
        }
        wasteScanDao.insertAllIgnore(entities)
        ecoPointsDao.insertAll(
            entities.map { entity ->
                EcoPointsEntryEntity(
                    id = "pt-${entity.id}",
                    source = "scan",
                    points = entity.pointsAwarded,
                    timestampMillis = entity.detectedAtMillis,
                    description = "Synced ${WasteCategory.fromPersistedString(entity.category).displayName}"
                )
            }
        )
    }

    private fun WasteScanEntity.toDomain() = WasteItem(
        id = id,
        userId = userId,
        category = WasteCategory.fromPersistedString(category),
        confidenceScore = confidenceScore,
        imageUri = imageUri ?: remoteImageUrl,
        detectedAtMillis = detectedAtMillis,
        pointsAwarded = pointsAwarded,
        barcodeData = barcodeData,
        isSynced = syncStatus == SyncState.SYNCED
    )
}

@Singleton
class FacilityRepository @Inject constructor(
    private val facilityDao: FacilityDao,
    private val seedProvider: SeedFacilitiesProvider,
    private val firestoreRemote: FirestoreRemoteDataSource
) {
    suspend fun ensureSeeded() {
        if (facilityDao.count() == 0) {
            facilityDao.upsertAll(seedProvider.getBuiltinFacilityEntities())
        }
    }

    suspend fun searchNearby(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 50_000.0,
        typeFilter: FacilityType? = null
    ): List<Facility> {
        ensureSeeded()
        val local = facilityDao.getActive().map { it.toDomain() }.toMutableList()

        // Try non-blocking Firestore merge with graceful offline fallback
        runCatching {
            val remote = firestoreRemote.listFacilities()
            if (remote.isNotEmpty()) {
                val existingIds = local.map { it.id }.toSet()
                val newItems = remote.filter { it.id !in existingIds }
                local.addAll(newItems)
                facilityDao.upsertAll(local.map { it.toEntity() })
            }
        }

        val withDistance = local.map { f ->
            val d = if (DistanceCalculator.isValidCoordinate(latitude, longitude)) {
                DistanceCalculator.calculateDistanceMeters(latitude, longitude, f.latitude, f.longitude)
            } else 0.0
            f.copy(distanceMeters = d)
        }

        val filtered = withDistance.filter { f ->
            val typeOk = typeFilter == null || f.type == typeFilter
            val radiusOk = (f.distanceMeters ?: 0.0) <= radiusMeters
            typeOk && radiusOk
        }

        val finalList = if (filtered.isNotEmpty()) filtered else withDistance.filter { typeFilter == null || it.type == typeFilter }
        return finalList.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
    }

    suspend fun getRecommendedDropOffs(
        category: WasteCategory,
        userLat: Double,
        userLon: Double
    ): List<RecyclingCenter> {
        val centers = seedProvider.loadRecyclingCenters()
        val aliases = when (category) {
            WasteCategory.PLASTIC -> listOf("plastic", "pet")
            WasteCategory.PAPER -> listOf("paper", "cardboard")
            WasteCategory.GLASS -> listOf("glass")
            WasteCategory.METAL -> listOf("metal", "aluminum")
            WasteCategory.ORGANIC -> listOf("organic", "compost", "food", "wood")
            WasteCategory.E_WASTE -> listOf("ewaste", "e-waste", "electronic", "battery", "metal")
            WasteCategory.UNKNOWN -> emptyList()
        }
        val filtered = if (aliases.isEmpty()) centers else {
            centers.filter { center ->
                center.acceptedMaterials.any { m ->
                    val lm = m.lowercase()
                    aliases.any { kw -> lm.contains(kw) }
                }
            }.ifEmpty { centers }
        }
        return filtered.map { center ->
            val km = DistanceCalculator.calculateDistanceMeters(
                userLat, userLon, center.latitude, center.longitude
            ) / 1000.0
            center.copy(distanceKm = km)
        }.sortedBy { it.distanceKm }.take(3)
    }

    suspend fun getReviews(facilityId: String): List<FacilityReview> =
        runCatching { firestoreRemote.listReviews(facilityId) }.getOrDefault(emptyList())

    suspend fun submitReview(review: FacilityReview): Result<Unit> = runCatching {
        firestoreRemote.submitReview(review)
    }

    private fun FacilityEntity.toDomain() = Facility(
        id = id,
        name = name,
        type = FacilityType.fromString(type),
        description = description,
        latitude = latitude,
        longitude = longitude,
        address = address,
        phone = phone,
        website = website,
        openingHours = openingHours,
        acceptedMaterials = acceptedMaterialsCsv.split(",").filter { it.isNotBlank() },
        verified = verified,
        isActive = isActive,
        rating = rating,
        reviewCount = reviewCount
    )

    private fun Facility.toEntity() = FacilityEntity(
        id = id,
        name = name,
        type = type.firestoreValue,
        description = description,
        latitude = latitude,
        longitude = longitude,
        address = address,
        phone = phone,
        website = website,
        openingHours = openingHours,
        acceptedMaterialsCsv = acceptedMaterials.joinToString(","),
        verified = verified,
        isActive = isActive,
        rating = rating,
        reviewCount = reviewCount
    )
}
