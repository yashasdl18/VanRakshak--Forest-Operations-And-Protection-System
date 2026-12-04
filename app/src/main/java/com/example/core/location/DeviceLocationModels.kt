package com.example.core.location

import com.example.core.model.CapturedLocation

enum class LocationFailureReason {
    PERMISSION_DENIED,
    GPS_DISABLED,
    UNAVAILABLE,
    TIMEOUT,
    PROVIDER_ERROR,
    INVALID_COORDINATES
}

enum class LocationPermissionStatus {
    UNKNOWN,
    GRANTED_APPROXIMATE,
    GRANTED_PRECISE,
    DENIED_CAN_RETRY,
    PERMANENTLY_DENIED
}

sealed interface DeviceLocationResult {
    data class Success(
        val location: CapturedLocation,
        val isApproximateOnly: Boolean
    ) : DeviceLocationResult

    data class Error(
        val reason: LocationFailureReason,
        val message: String
    ) : DeviceLocationResult
}

enum class MapRenderMode {
    LIVE_GOOGLE_MAP,
    MISSING_API_KEY,
    ERROR
}

interface MapConfiguration {
    val isLiveMapConfigured: Boolean
    val statusSummary: String
}
