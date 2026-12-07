package com.ecosnap.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ecosnap.app.data.local.dao.*
import com.ecosnap.app.data.local.entity.*

@Database(
    entities = [
        WasteScanEntity::class,
        FacilityEntity::class,
        PickupRequestEntity::class,
        CommunityReportEntity::class,
        NotificationEntity::class,
        EcoPointsEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EcoSnapDatabase : RoomDatabase() {
    abstract fun wasteScanDao(): WasteScanDao
    abstract fun facilityDao(): FacilityDao
    abstract fun pickupRequestDao(): PickupRequestDao
    abstract fun communityReportDao(): CommunityReportDao
    abstract fun notificationDao(): NotificationDao
    abstract fun ecoPointsDao(): EcoPointsDao
}
