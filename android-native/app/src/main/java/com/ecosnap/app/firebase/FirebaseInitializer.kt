package com.ecosnap.app.firebase

import android.content.Context
import android.util.Log
import com.ecosnap.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseInitializer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val tag = "FirebaseInitializer"

    val isConfigured: Boolean by lazy {
        BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.FIREBASE_PROJECT_ID.isNotBlank() &&
            BuildConfig.FIREBASE_APP_ID.isNotBlank()
    }

    val firebaseApp: FirebaseApp? by lazy {
        try {
            val existing = FirebaseApp.getApps(context)
            if (existing.isNotEmpty()) {
                existing.first()
            } else if (isConfigured) {
                val options = FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .apply {
                        if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotBlank()) {
                            setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
                        }
                        if (BuildConfig.FIREBASE_MESSAGING_SENDER_ID.isNotBlank()) {
                            setGcmSenderId(BuildConfig.FIREBASE_MESSAGING_SENDER_ID)
                        }
                    }
                    .build()
                FirebaseApp.initializeApp(context, options)
            } else {
                Log.w(tag, "Firebase credentials not provided in BuildConfig; running in offline-first mode.")
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to initialize FirebaseApp", e)
            null
        }
    }

    fun getAuth(): FirebaseAuth? = firebaseApp?.let { FirebaseAuth.getInstance(it) }
    fun getFirestore(): FirebaseFirestore? = firebaseApp?.let { FirebaseFirestore.getInstance(it) }
    fun getStorage(): FirebaseStorage? = firebaseApp?.let { FirebaseStorage.getInstance(it) }
}
