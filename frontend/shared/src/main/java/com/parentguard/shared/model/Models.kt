package com.parentguard.shared.model

enum class UserRole {
    PARENT,
    CHILD
}

enum class AlertType {
    ARRIVED_SCHOOL,
    LEFT_SCHOOL,
    ARRIVED_HOME,
    SOS,
    CONNECTION_LOST,
    PERMISSION_REVOKED,
    NEW_STATS
}

data class ChildLocationState(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val updatedAtLabel: String,
    val isStale: Boolean,
    val gpsEnabled: Boolean,
    val internetConnected: Boolean,
    val placeLabel: String
)

data class SafeZone(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val type: String
)

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val minutesToday: Int,
    val minutesWeek: Int
)

data class DailyScreenTime(
    val dayLabel: String,
    val totalMinutes: Int
)

data class SafetyAlert(
    val id: String,
    val type: AlertType,
    val title: String,
    val description: String,
    val timestampLabel: String,
    val isUrgent: Boolean = false
)

data class PermissionGuideItem(
    val id: String,
    val title: String,
    val whyNeeded: String,
    val dependentFeatures: String,
    val dataSharedWithParent: String,
    val howToDisable: String,
    val isGranted: Boolean,
    val requiresSystemSettings: Boolean
)
