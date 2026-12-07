package com.ecosnap.app.firebase

import com.ecosnap.app.domain.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreRemoteDataSource @Inject constructor(
    private val firebaseInitializer: FirebaseInitializer
) {
    private val db: FirebaseFirestore? get() = firebaseInitializer.getFirestore()

    suspend fun getUserProfile(uid: String): UserProfile? {
        val firestore = db ?: return null
        val snap = firestore.collection("users").document(uid).get().await()
        if (!snap.exists()) return null
        return UserProfile(
            id = uid,
            email = snap.getString("email").orEmpty(),
            displayName = snap.getString("displayName") ?: snap.getString("name") ?: "Eco Warrior",
            photoUrl = snap.getString("photoURL") ?: snap.getString("avatar").orEmpty(),
            score = (snap.getLong("score") ?: 0L).toInt(),
            isGuest = false,
            preferredLanguage = snap.getString("preferredLanguage") ?: "en",
            themePreference = snap.getString("themePreference") ?: "light",
            dailyGoal = (snap.getLong("dailyGoal") ?: 5L).toInt(),
            weeklyGoal = (snap.getLong("weeklyGoal") ?: 30L).toInt(),
            monthlyGoal = (snap.getLong("monthlyGoal") ?: 120L).toInt(),
            joinedDateMillis = snap.getLong("joinedDate") ?: System.currentTimeMillis()
        )
    }

    suspend fun createUserProfile(profile: UserProfile) {
        val firestore = db ?: return
        val data = hashMapOf(
            "email" to profile.email,
            "displayName" to profile.displayName,
            "name" to profile.displayName,
            "photoURL" to profile.photoUrl,
            "avatar" to profile.photoUrl,
            "score" to 0, // Must be 0 per firestore.rules
            "preferredLanguage" to profile.preferredLanguage,
            "themePreference" to profile.themePreference,
            "dailyGoal" to profile.dailyGoal,
            "weeklyGoal" to profile.weeklyGoal,
            "monthlyGoal" to profile.monthlyGoal,
            "joinedDate" to profile.joinedDateMillis,
            "totalAchievements" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("users").document(profile.id).set(data, SetOptions.merge()).await()
    }

    suspend fun getGoalPreferences(uid: String): SustainabilityGoalPreferences? {
        val firestore = db ?: return null
        val snap = firestore.collection("users").document(uid).get().await()
        if (!snap.exists()) return null
        return SustainabilityGoalPreferences(
            dailyScanTarget = (snap.getLong("dailyGoal") ?: 5L).toInt().coerceIn(1, SustainabilityGoalPreferences.MAX_TARGET),
            weeklyScanTarget = (snap.getLong("weeklyGoal") ?: 30L).toInt().coerceIn(1, SustainabilityGoalPreferences.MAX_TARGET),
            monthlyScanTarget = (snap.getLong("monthlyGoal") ?: 120L).toInt().coerceIn(1, SustainabilityGoalPreferences.MAX_TARGET),
            plasticGoalTarget = (snap.getLong("plasticGoalTarget") ?: 10L).toInt().coerceIn(1, SustainabilityGoalPreferences.MAX_TARGET),
            paperGoalTarget = (snap.getLong("paperGoalTarget") ?: 20L).toInt().coerceIn(1, SustainabilityGoalPreferences.MAX_TARGET),
            weeklyDivertTarget = (snap.getLong("weeklyDivertTarget") ?: 5L).toInt().coerceIn(1, SustainabilityGoalPreferences.MAX_TARGET)
        )
    }

    /**
     * Updates allowed user profile fields without touching privileged keys
     * (`score`, `createdAt`, `joinedDate`) guarded by `firestore.rules`.
     */
    suspend fun updateUserProfileFields(
        uid: String,
        fallbackEmail: String = "",
        fallbackDisplayName: String = "Eco Warrior",
        photoUrl: String? = null,
        clearPhoto: Boolean = false,
        goalSettings: SustainabilityGoalPreferences? = null
    ) {
        val firestore = db ?: error("Firestore unavailable")
        val docRef = firestore.collection("users").document(uid)
        val snapshot = docRef.get().await()

        val updates = hashMapOf<String, Any>(
            "updatedAt" to FieldValue.serverTimestamp()
        )
        when {
            clearPhoto -> {
                updates["photoURL"] = ""
                updates["avatar"] = ""
            }
            photoUrl != null -> {
                updates["photoURL"] = photoUrl
                updates["avatar"] = photoUrl
            }
        }
        goalSettings?.let { goals ->
            updates["dailyGoal"] = goals.dailyScanTarget
            updates["weeklyGoal"] = goals.weeklyScanTarget
            updates["monthlyGoal"] = goals.monthlyScanTarget
            updates["plasticGoalTarget"] = goals.plasticGoalTarget
            updates["paperGoalTarget"] = goals.paperGoalTarget
            updates["weeklyDivertTarget"] = goals.weeklyDivertTarget
        }

        if (snapshot.exists()) {
            docRef.update(updates).await()
        } else {
            // Initialize required schema fields (`score == 0`) when the document does not exist yet
            val initial = hashMapOf<String, Any>(
                "email" to fallbackEmail,
                "displayName" to fallbackDisplayName,
                "name" to fallbackDisplayName,
                "photoURL" to (photoUrl ?: ""),
                "avatar" to (photoUrl ?: ""),
                "score" to 0,
                "preferredLanguage" to "en",
                "themePreference" to "light",
                "dailyGoal" to (goalSettings?.dailyScanTarget ?: 5),
                "weeklyGoal" to (goalSettings?.weeklyScanTarget ?: 30),
                "monthlyGoal" to (goalSettings?.monthlyScanTarget ?: 120),
                "plasticGoalTarget" to (goalSettings?.plasticGoalTarget ?: 10),
                "paperGoalTarget" to (goalSettings?.paperGoalTarget ?: 20),
                "weeklyDivertTarget" to (goalSettings?.weeklyDivertTarget ?: 5),
                "joinedDate" to System.currentTimeMillis(),
                "totalAchievements" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(initial).await()
        }
    }

    suspend fun saveWasteRecord(record: WasteRecord) {
        val firestore = db ?: error("Firestore unavailable")
        val data = hashMapOf(
            "id" to record.id,
            "userId" to record.userId,
            "category" to record.category.displayName,
            "confidence" to record.confidence.toDouble(),
            "binRecommendation" to record.binRecommendation,
            "disposalInstructions" to record.disposalInstructions,
            "imagePath" to record.imagePath,
            "imageUrl" to record.imageUrl,
            "detectedAt" to Timestamp(Date(record.detectedAtMillis)),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("users")
            .document(record.userId)
            .collection("wasteRecords")
            .document(record.id)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun savePickupRequest(request: PickupRequest) {
        val firestore = db ?: error("Firestore unavailable")
        val data = hashMapOf(
            "id" to request.id,
            "userId" to request.userId,
            "wasteRecordId" to request.wasteRecordId,
            "wasteCategory" to request.wasteCategory.displayName,
            "quantity" to request.quantity,
            "pickupAddress" to request.pickupAddress,
            "pickupLatitude" to request.pickupLatitude,
            "pickupLongitude" to request.pickupLongitude,
            "preferredDate" to Timestamp(Date(request.preferredDateMillis)),
            "preferredTimeSlot" to request.preferredTimeSlot.firestoreValue,
            "notes" to request.notes,
            "status" to request.status.firestoreValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("users")
            .document(request.userId)
            .collection("pickupRequests")
            .document(request.id)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun cancelPickupRequest(userId: String, requestId: String) {
        val firestore = db ?: return
        firestore.collection("users")
            .document(userId)
            .collection("pickupRequests")
            .document(requestId)
            .update(
                mapOf(
                    "status" to "cancelled",
                    "cancelledAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
    }

    suspend fun saveCommunityReport(report: CommunityReport) {
        val firestore = db ?: error("Firestore unavailable")
        val data = hashMapOf(
            "id" to report.id,
            "userId" to report.userId,
            "type" to report.type.firestoreValue,
            "description" to report.description,
            "address" to report.address,
            "latitude" to report.latitude,
            "longitude" to report.longitude,
            "photoUrl" to report.photoUrl,
            "photoPath" to report.photoPath,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("users")
            .document(report.userId)
            .collection("communityReports")
            .document(report.id)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun listCommunityReports(userId: String): List<CommunityReport> {
        val firestore = db ?: return emptyList()
        val snap = firestore.collection("users")
            .document(userId)
            .collection("communityReports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .get()
            .await()

        return snap.documents.mapNotNull { doc ->
            CommunityReport(
                id = doc.id,
                userId = doc.getString("userId") ?: userId,
                type = CommunityReportType.fromString(doc.getString("type")),
                description = doc.getString("description").orEmpty(),
                address = doc.getString("address"),
                latitude = doc.getDouble("latitude"),
                longitude = doc.getDouble("longitude"),
                photoUrl = doc.getString("photoUrl"),
                photoPath = doc.getString("photoPath"),
                status = CommunityReportStatus.fromString(doc.getString("status")),
                createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis(),
                isSynced = true
            )
        }
    }

    suspend fun listFacilities(): List<Facility> {
        val firestore = db ?: return emptyList()
        val snap = firestore.collection("facilities")
            .whereEqualTo("isActive", true)
            .limit(50)
            .get()
            .await()

        return snap.documents.mapNotNull { doc ->
            val lat = doc.getDouble("latitude") ?: return@mapNotNull null
            val lon = doc.getDouble("longitude") ?: return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val materials = (doc.get("acceptedMaterials") as? List<String>).orEmpty()
            Facility(
                id = doc.id,
                name = doc.getString("name").orEmpty(),
                type = FacilityType.fromString(doc.getString("type")),
                description = doc.getString("description").orEmpty(),
                latitude = lat,
                longitude = lon,
                address = doc.getString("address").orEmpty(),
                phone = doc.getString("phone").orEmpty(),
                email = doc.getString("email").orEmpty(),
                website = doc.getString("website").orEmpty(),
                openingHours = doc.get("openingHours")?.toString().orEmpty(),
                acceptedMaterials = materials,
                verified = doc.getBoolean("verified") ?: false,
                isActive = doc.getBoolean("isActive") ?: true,
                rating = doc.getDouble("rating") ?: 4.5,
                reviewCount = (doc.getLong("reviewCount") ?: 0L).toInt()
            )
        }
    }

    suspend fun listReviews(facilityId: String): List<FacilityReview> {
        val firestore = db ?: return emptyList()
        val snap = firestore.collection("facilities")
            .document(facilityId)
            .collection("reviews")
            .limit(25)
            .get()
            .await()

        return snap.documents.map { doc ->
            FacilityReview(
                id = doc.id,
                facilityId = facilityId,
                userId = doc.getString("userId").orEmpty(),
                rating = (doc.getLong("rating") ?: 5L).toInt(),
                comment = doc.getString("comment").orEmpty(),
                userDisplayName = doc.getString("userDisplayName") ?: "Eco Explorer",
                createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
    }

    suspend fun submitReview(review: FacilityReview) {
        val firestore = db ?: error("Firestore unavailable")
        val data = hashMapOf(
            "id" to review.userId,
            "facilityId" to review.facilityId,
            "userId" to review.userId,
            "rating" to review.rating.coerceIn(1, 5),
            "comment" to review.comment.trim().take(500),
            "userDisplayName" to review.userDisplayName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("facilities")
            .document(review.facilityId)
            .collection("reviews")
            .document(review.userId)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun saveNotification(notification: EcoNotification) {
        val firestore = db ?: return
        val data = hashMapOf(
            "id" to notification.id,
            "userId" to notification.userId,
            "type" to notification.type,
            "title" to notification.title,
            "body" to notification.body,
            "message" to notification.body,
            "read" to notification.read,
            "actionUrl" to notification.actionUrl,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("users")
            .document(notification.userId)
            .collection("notifications")
            .document(notification.id)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun listWasteRecords(userId: String): List<WasteRecord> {
        val firestore = db ?: return emptyList()
        val snap = firestore.collection("users")
            .document(userId)
            .collection("wasteRecords")
            .orderBy("detectedAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .await()

        return snap.documents.map { doc ->
            WasteRecord(
                id = doc.id,
                userId = doc.getString("userId") ?: userId,
                category = WasteCategory.fromPersistedString(doc.getString("category")),
                confidence = (doc.getDouble("confidence") ?: 0.0).toFloat(),
                binRecommendation = doc.getString("binRecommendation").orEmpty(),
                disposalInstructions = doc.getString("disposalInstructions").orEmpty(),
                imagePath = doc.getString("imagePath").orEmpty(),
                imageUrl = doc.getString("imageUrl").orEmpty(),
                detectedAtMillis = doc.getTimestamp("detectedAt")?.toDate()?.time ?: System.currentTimeMillis(),
                createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
    }

    suspend fun listPickupRequests(userId: String): List<PickupRequest> {
        val firestore = db ?: return emptyList()
        val snap = firestore.collection("users")
            .document(userId)
            .collection("pickupRequests")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .get()
            .await()

        return snap.documents.map { doc ->
            PickupRequest(
                id = doc.id,
                userId = doc.getString("userId") ?: userId,
                wasteRecordId = doc.getString("wasteRecordId").orEmpty(),
                wasteCategory = WasteCategory.fromPersistedString(doc.getString("wasteCategory")),
                quantity = doc.getString("quantity").orEmpty(),
                pickupAddress = doc.getString("pickupAddress").orEmpty(),
                pickupLatitude = doc.getDouble("pickupLatitude"),
                pickupLongitude = doc.getDouble("pickupLongitude"),
                preferredDateMillis = doc.getTimestamp("preferredDate")?.toDate()?.time ?: System.currentTimeMillis(),
                preferredTimeSlot = PickupTimeSlot.fromString(doc.getString("preferredTimeSlot")),
                notes = doc.getString("notes").orEmpty(),
                status = PickupStatus.fromString(doc.getString("status")),
                createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis(),
                isSynced = true
            )
        }
    }

    suspend fun listNotifications(userId: String): List<EcoNotification> {
        val firestore = db ?: return emptyList()
        val snap = firestore.collection("users")
            .document(userId)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .get()
            .await()

        return snap.documents.map { doc ->
            EcoNotification(
                id = doc.id,
                userId = doc.getString("userId") ?: userId,
                type = doc.getString("type") ?: "general",
                title = doc.getString("title").orEmpty(),
                body = doc.getString("body") ?: doc.getString("message").orEmpty(),
                read = doc.getBoolean("read") ?: false,
                createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                actionUrl = doc.getString("actionUrl")
            )
        }
    }
}
