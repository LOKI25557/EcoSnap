package com.ecosnap.app.firebase

import android.net.Uri
import com.ecosnap.app.domain.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthManager @Inject constructor(
    private val firebaseInitializer: FirebaseInitializer,
    private val firestoreRemote: FirestoreRemoteDataSource
) {
    private val auth: FirebaseAuth? get() = firebaseInitializer.getAuth()

    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { fa ->
            trySend(fa.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    fun getCurrentUser(): FirebaseUser? = auth?.currentUser

    suspend fun login(email: String, password: String): Result<UserProfile> = runCatching {
        val cleanEmail = email.trim()
        require(cleanEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Invalid email address format."
        }
        require(password.isNotEmpty()) { "Password is required." }

        val fa = auth ?: error("Firebase is not configured. Continue as Guest to use offline features.")
        val result = fa.signInWithEmailAndPassword(cleanEmail, password).await()
        val user = result.user ?: error("Authentication failed.")
        firestoreRemote.getUserProfile(user.uid) ?: user.toFallbackProfile()
    }.recoverCatching { throw mapAuthException(it) }

    suspend fun register(email: String, password: String, name: String): Result<UserProfile> = runCatching {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        require(cleanName.isNotEmpty()) { "Name cannot be empty." }
        require(cleanEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Invalid email address format."
        }
        require(password.length >= 6) { "Password must be at least 6 characters." }

        val fa = auth ?: error("Firebase is not configured. Continue as Guest to use offline features.")
        val result = fa.createUserWithEmailAndPassword(cleanEmail, password).await()
        val user = result.user ?: error("Account creation failed.")

        user.updateProfile(
            UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
        ).await()

        val profile = UserProfile(
            id = user.uid,
            email = user.email ?: cleanEmail,
            displayName = cleanName,
            score = 0,
            isGuest = false
        )
        runCatching { firestoreRemote.createUserProfile(profile) }
        profile
    }.recoverCatching { throw mapAuthException(it) }

    suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        val cleanEmail = email.trim()
        require(cleanEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Invalid email address format."
        }
        val fa = auth ?: error("Firebase is not configured.")
        fa.sendPasswordResetEmail(cleanEmail).await()
        Unit
    }.recoverCatching { throw mapAuthException(it) }

    fun logout() {
        auth?.signOut()
    }

    suspend fun updatePhotoUrl(photoUrl: String?): Result<Unit> = runCatching {
        val user = auth?.currentUser ?: error("No authenticated Firebase user.")
        val parsedUri = photoUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        user.updateProfile(
            UserProfileChangeRequest.Builder()
                .setPhotoUri(parsedUri)
                .build()
        ).await()
        Unit
    }.recoverCatching { throw mapAuthException(it) }

    private fun FirebaseUser.toFallbackProfile(): UserProfile = UserProfile(
        id = uid,
        email = email.orEmpty(),
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Eco Warrior",
        photoUrl = photoUrl?.toString().orEmpty(),
        score = 0,
        isGuest = false
    )

    private fun mapAuthException(error: Throwable): Exception {
        val msg = error.message.orEmpty()
        val friendly = when {
            msg.contains("configuration-not-found", ignoreCase = true) ||
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ->
                "Firebase Auth is not enabled for email/password on this project. Tap \"Continue as Guest\" to explore!"
            msg.contains("wrong-password", ignoreCase = true) ||
                msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ->
                "Incorrect email or password."
            msg.contains("email-already-in-use", ignoreCase = true) ->
                "An account already exists with this email address."
            msg.contains("network-request-failed", ignoreCase = true) ->
                "Network error. Check your connection or use Guest mode."
            else -> msg.ifBlank { "Authentication error occurred." }
        }
        return IllegalStateException(friendly, error)
    }
}
