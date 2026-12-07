package com.ecosnap.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.ecosnap.app.firebase.FirebaseInitializer
import com.ecosnap.app.worker.WorkManagerSyncTrigger
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class EcoSnapApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var firebaseInitializer: FirebaseInitializer

    @Inject
    lateinit var syncTrigger: WorkManagerSyncTrigger

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Initialize FirebaseApp early using BuildConfig secrets if available
        firebaseInitializer.firebaseApp
        syncTrigger.scheduleDailyReminders()
    }
}
