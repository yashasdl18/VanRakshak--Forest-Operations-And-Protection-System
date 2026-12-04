package com.example.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object GeoCoordinateValidator {
    // Sample central forest reserve bounding box (Demo Operations Region)
    const val DEFAULT_RESERVE_CENTER_LAT = 21.4800
    const val DEFAULT_RESERVE_CENTER_LON = 77.2000
    const val RESERVE_MIN_LAT = 21.4200
    const val RESERVE_MAX_LAT = 21.5400
    const val RESERVE_MIN_LON = 77.1200
    const val RESERVE_MAX_LON = 77.2800

    fun isValidCoordinates(latitude: Double?, longitude: Double?): Boolean {
        if (latitude == null || longitude == null) return false
        if (!latitude.isFinite() || !longitude.isFinite()) return false
        return latitude in -90.0..90.0 && longitude in -180.0..180.0
    }

    fun formatCoordinates(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    fun formatAccuracy(accuracyMeters: Float?): String =
        accuracyMeters?.takeIf { it.isFinite() && it >= 0f }
            ?.let { "±${it.roundToInt()} m" }
            ?: "Accuracy unavailable"

    fun formatCapturedAt(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "Timestamp unavailable"
        return SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault())
            .format(Date(epochMillis))
    }

    fun parseCoordinateInput(rawLat: String, rawLon: String): Result<Pair<Double, Double>> {
        val lat = rawLat.trim().toDoubleOrNull()
        val lon = rawLon.trim().toDoubleOrNull()
        return if (lat == null || lon == null || !isValidCoordinates(lat, lon)) {
            Result.failure(
                IllegalArgumentException("Enter valid decimal coordinates: latitude (-90 to 90) and longitude (-180 to 180).")
            )
        } else {
            Result.success(lat to lon)
        }
    }

    fun fractionToReserveCoordinates(xFraction: Float, yFraction: Float): Pair<Double, Double> {
        val clampedX = xFraction.coerceIn(0f, 1f).toDouble()
        val clampedY = yFraction.coerceIn(0f, 1f).toDouble()
        val lat = RESERVE_MAX_LAT - (clampedY * (RESERVE_MAX_LAT - RESERVE_MIN_LAT))
        val lon = RESERVE_MIN_LON + (clampedX * (RESERVE_MAX_LON - RESERVE_MIN_LON))
        return lat to lon
    }

    fun reserveCoordinatesToFraction(latitude: Double, longitude: Double): Pair<Float, Float>? {
        if (!isValidCoordinates(latitude, longitude)) return null
        // Allow slight margin around the demo reserve bounding box; coords far away are reported as off-grid
        if (latitude !in 21.38..21.58 || longitude !in 77.08..77.32) return null
        val x = ((longitude - RESERVE_MIN_LON) / (RESERVE_MAX_LON - RESERVE_MIN_LON))
            .toFloat()
            .coerceIn(0.06f, 0.94f)
        val y = ((RESERVE_MAX_LAT - latitude) / (RESERVE_MAX_LAT - RESERVE_MIN_LAT))
            .toFloat()
            .coerceIn(0.06f, 0.94f)
        return x to y
    }
}
