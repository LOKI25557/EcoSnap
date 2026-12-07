package com.ecosnap.app.domain.model

enum class FacilityType(val firestoreValue: String, val displayLabel: String) {
    RECYCLING_CENTER("recycling_center", "Recycling Center"),
    EWASTE_FACILITY("ewaste_facility", "E-Waste Facility"),
    DONATION_CENTER("donation_center", "Donation Center");

    companion object {
        fun fromString(value: String?): FacilityType =
            entries.firstOrNull { it.firestoreValue == value } ?: RECYCLING_CENTER
    }
}

data class Facility(
    val id: String,
    val name: String,
    val type: FacilityType,
    val description: String = "",
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val openingHours: String = "",
    val acceptedMaterials: List<String> = emptyList(),
    val verified: Boolean = true,
    val isActive: Boolean = true,
    val rating: Double = 4.6,
    val reviewCount: Int = 0,
    val distanceMeters: Double? = null
)

data class RecyclingCenter(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val acceptedMaterials: List<String>,
    val openingHours: String,
    val rating: Double,
    val contactNumber: String,
    val website: String = "",
    val distanceKm: Double = 0.0
)

data class FacilityReview(
    val id: String,
    val facilityId: String,
    val userId: String,
    val rating: Int,
    val comment: String,
    val userDisplayName: String = "Eco Explorer",
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class CommunityReportType(val firestoreValue: String, val displayName: String) {
    ILLEGAL_DUMPING("illegal_dumping", "Illegal Dumping"),
    OVERFLOWING_BIN("overflowing_bin", "Overflowing Bin"),
    DAMAGED_BIN("damaged_bin", "Damaged Bin"),
    RECYCLING_FACILITY_ISSUE("recycling_facility_issue", "Recycling Facility Issue"),
    OTHER("other", "Other");

    companion object {
        fun fromString(value: String?): CommunityReportType =
            entries.firstOrNull { it.firestoreValue == value } ?: OTHER
    }
}

enum class CommunityReportStatus(val firestoreValue: String, val label: String) {
    PENDING("pending", "PENDING"),
    UNDER_REVIEW("under_review", "UNDER REVIEW"),
    VERIFIED("verified", "VERIFIED"),
    RESOLVED("resolved", "RESOLVED"),
    REJECTED("rejected", "REJECTED");

    companion object {
        fun fromString(value: String?): CommunityReportStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: PENDING
    }
}

data class CommunityReport(
    val id: String,
    val userId: String,
    val type: CommunityReportType,
    val description: String,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val photoUrl: String? = null,
    val photoPath: String? = null,
    val status: CommunityReportStatus = CommunityReportStatus.PENDING,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

enum class PickupStatus(val firestoreValue: String, val label: String) {
    PENDING("pending", "Pending"),
    SCHEDULED("scheduled", "Scheduled"),
    ASSIGNED("assigned", "Assigned"),
    PICKED_UP("picked_up", "Picked Up"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromString(value: String?): PickupStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: PENDING
    }
}

enum class PickupTimeSlot(val firestoreValue: String, val displayLabel: String) {
    MORNING("morning", "Morning (8AM - 12PM)"),
    AFTERNOON("afternoon", "Afternoon (12PM - 4PM)"),
    EVENING("evening", "Evening (4PM - 8PM)");

    companion object {
        fun fromString(value: String?): PickupTimeSlot =
            entries.firstOrNull { it.firestoreValue == value } ?: MORNING
    }
}

data class PickupRequest(
    val id: String,
    val userId: String,
    val wasteRecordId: String,
    val wasteCategory: WasteCategory,
    val quantity: String,
    val pickupAddress: String,
    val pickupLatitude: Double? = null,
    val pickupLongitude: Double? = null,
    val preferredDateMillis: Long,
    val preferredTimeSlot: PickupTimeSlot,
    val notes: String = "",
    val status: PickupStatus = PickupStatus.PENDING,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)
