package com.ecosnap.app.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.ecosnap.app.data.local.EcoSnapDatabase
import com.ecosnap.app.data.local.dao.*
import com.ecosnap.app.data.repository.AndroidAvatarMediaStore
import com.ecosnap.app.data.repository.AvatarMediaStore
import com.ecosnap.app.data.repository.SyncTrigger
import com.ecosnap.app.worker.WorkManagerSyncTrigger
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseAndWorkModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EcoSnapDatabase =
        Room.databaseBuilder(
            context,
            EcoSnapDatabase::class.java,
            "ecosnap_native.db"
        ).fallbackToDestructiveMigration().build()

    @Provides fun provideWasteScanDao(db: EcoSnapDatabase): WasteScanDao = db.wasteScanDao()
    @Provides fun provideFacilityDao(db: EcoSnapDatabase): FacilityDao = db.facilityDao()
    @Provides fun providePickupRequestDao(db: EcoSnapDatabase): PickupRequestDao = db.pickupRequestDao()
    @Provides fun provideCommunityReportDao(db: EcoSnapDatabase): CommunityReportDao = db.communityReportDao()
    @Provides fun provideNotificationDao(db: EcoSnapDatabase): NotificationDao = db.notificationDao()
    @Provides fun provideEcoPointsDao(db: EcoSnapDatabase): EcoPointsDao = db.ecoPointsDao()

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncBindingModule {
    @Binds
    @Singleton
    abstract fun bindSyncTrigger(impl: WorkManagerSyncTrigger): SyncTrigger

    @Binds
    @Singleton
    abstract fun bindAvatarMediaStore(impl: AndroidAvatarMediaStore): AvatarMediaStore
}
