package com.ecosnap.app.data.repository

import android.content.Context
import android.net.Uri
import com.ecosnap.app.data.local.PreferencesDataStore
import com.ecosnap.app.domain.model.SustainabilityGoalPreferences
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.firebase.FirebaseAuthManager
import com.ecosnap.app.firebase.FirebaseStorageDataSource
import com.ecosnap.app.firebase.FirestoreRemoteDataSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class AvatarSaveOutcome(
    val effectiveUri: String?,
    val syncedToCloud: Boolean,
    val message: String,
    val error: String? = null
)

data class GoalSaveOutcome(
    val goals: SustainabilityGoalPreferences,
    val syncedToCloud: Boolean,
    val message: String
)

interface AvatarMediaStore {
    suspend fun persistPickedImageLocally(uriString: String): String
    suspend fun clearLocalAvatars()
}

@Singleton
class AndroidAvatarMediaStore @Inject constructor(
    @ApplicationContext private val context: Context
) : AvatarMediaStore {

    override suspend fun persistPickedImageLocally(uriString: String): String = withContext(Dispatchers.IO) {
        val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
        val sourceUri = if (uriString.startsWith("/")) Uri.fromFile(File(uriString)) else Uri.parse(uriString)
        val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: File(uriString).takeIf { it.exists() }?.readBytes()
            ?: throw IllegalStateException("Could not read the selected image.")

        require(bytes.isNotEmpty()) { "Selected image file is empty." }
        require(bytes.size <= MAX_AVATAR_BYTES) { "Profile image must be 5 MB or smaller." }

        avatarsDir.listFiles()?.forEach { oldFile -> oldFile.delete() }
        val destination = File(avatarsDir, "avatar_${System.currentTimeMillis()}.jpg")
        destination.writeBytes(bytes)
        Uri.fromFile(destination).toString()
    }

    override suspend fun clearLocalAvatars() = withContext(Dispatchers.IO) {
        val avatarsDir = File(context.filesDir, "avatars")
        avatarsDir.listFiles()?.forEach { file -> file.delete() }
        Unit
    }

    companion object {
        private const val MAX_AVATAR_BYTES = 5L * 1024L * 1024L
    }
}

@Singleton
class ProfileRepository @Inject constructor(
    private val avatarMediaStore: AvatarMediaStore,
    private val prefs: PreferencesDataStore,
    private val authManager: FirebaseAuthManager,
    private val firestoreRemote: FirestoreRemoteDataSource,
    private val storageRemote: FirebaseStorageDataSource
) {
    val profileAvatarUri: Flow<String?> = prefs.profileAvatarUri
    val goalSettings: Flow<SustainabilityGoalPreferences> = prefs.goalSettings

    suspend fun saveAvatar(user: UserProfile, pickedUriString: String): AvatarSaveOutcome {
        val localUri = runCatching {
            avatarMediaStore.persistPickedImageLocally(pickedUriString)
        }.getOrElse { err ->
            return AvatarSaveOutcome(
                effectiveUri = user.photoUrl.takeIf { it.isNotBlank() },
                syncedToCloud = false,
                message = err.message ?: "Failed to read selected image.",
                error = err.message ?: "Failed to read selected image."
            )
        }

        prefs.setProfileAvatarUri(localUri)

        if (user.isGuest) {
            return AvatarSaveOutcome(
                effectiveUri = localUri,
                syncedToCloud = false,
                message = "Profile avatar updated on this device."
            )
        }

        return runCatching {
            val uploaded = storageRemote.uploadProfileImage(user.id, localUri)
            if (uploaded != null) {
                authManager.updatePhotoUrl(uploaded.downloadUrl).getOrThrow()
                firestoreRemote.updateUserProfileFields(
                    uid = user.id,
                    fallbackEmail = user.email,
                    fallbackDisplayName = user.displayName,
                    photoUrl = uploaded.downloadUrl
                )
                prefs.setProfileAvatarUri(uploaded.downloadUrl)
                AvatarSaveOutcome(
                    effectiveUri = uploaded.downloadUrl,
                    syncedToCloud = true,
                    message = "Profile avatar uploaded and synced."
                )
            } else {
                AvatarSaveOutcome(
                    effectiveUri = localUri,
                    syncedToCloud = false,
                    message = "Avatar saved locally (Firebase Storage unavailable)."
                )
            }
        }.getOrElse { err ->
            AvatarSaveOutcome(
                effectiveUri = localUri,
                syncedToCloud = false,
                message = "Avatar saved offline; cloud upload skipped (${err.message ?: "offline"})."
            )
        }
    }

    suspend fun removeAvatar(user: UserProfile): AvatarSaveOutcome {
        avatarMediaStore.clearLocalAvatars()
        prefs.setProfileAvatarUri(null)

        if (user.isGuest) {
            return AvatarSaveOutcome(
                effectiveUri = null,
                syncedToCloud = false,
                message = "Profile avatar removed."
            )
        }

        return runCatching {
            authManager.updatePhotoUrl(null)
            firestoreRemote.updateUserProfileFields(
                uid = user.id,
                fallbackEmail = user.email,
                fallbackDisplayName = user.displayName,
                clearPhoto = true
            )
            AvatarSaveOutcome(
                effectiveUri = null,
                syncedToCloud = true,
                message = "Profile avatar removed and synced."
            )
        }.getOrElse { err ->
            AvatarSaveOutcome(
                effectiveUri = null,
                syncedToCloud = false,
                message = "Avatar removed locally (${err.message ?: "offline"})."
            )
        }
    }

    suspend fun validateAndUpdateGoals(
        user: UserProfile,
        dailyRaw: String,
        weeklyRaw: String,
        monthlyRaw: String,
        plasticRaw: String,
        paperRaw: String,
        weeklyDivertRaw: String
    ): Result<GoalSaveOutcome> =
        SustainabilityGoalPreferences.validateAll(
            dailyRaw = dailyRaw,
            weeklyRaw = weeklyRaw,
            monthlyRaw = monthlyRaw,
            plasticRaw = plasticRaw,
            paperRaw = paperRaw,
            weeklyDivertRaw = weeklyDivertRaw
        ).map { validated ->
            updateGoals(user, validated)
        }

    suspend fun updateGoals(
        user: UserProfile,
        goals: SustainabilityGoalPreferences
    ): GoalSaveOutcome {
        prefs.updateGoalSettings(goals)

        if (user.isGuest) {
            return GoalSaveOutcome(
                goals = goals,
                syncedToCloud = false,
                message = "Sustainability goals saved on this device."
            )
        }

        return runCatching {
            firestoreRemote.updateUserProfileFields(
                uid = user.id,
                fallbackEmail = user.email,
                fallbackDisplayName = user.displayName,
                goalSettings = goals
            )
            GoalSaveOutcome(
                goals = goals,
                syncedToCloud = true,
                message = "Sustainability goals updated and synced."
            )
        }.getOrElse { err ->
            GoalSaveOutcome(
                goals = goals,
                syncedToCloud = false,
                message = "Goals saved locally; cloud sync failed (${err.message ?: "offline"})."
            )
        }
    }

    suspend fun syncFromRemoteIfSignedIn(uid: String) {
        runCatching {
            val remoteProfile = firestoreRemote.getUserProfile(uid)
            val remoteGoals = firestoreRemote.getGoalPreferences(uid)
            if (remoteProfile != null && remoteProfile.photoUrl.isNotBlank()) {
                prefs.setProfileAvatarUri(remoteProfile.photoUrl)
            }
            if (remoteGoals != null) {
                prefs.updateGoalSettings(remoteGoals)
            }
        }
    }
}
