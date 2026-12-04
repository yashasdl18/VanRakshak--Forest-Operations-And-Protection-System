package com.example.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import android.os.CancellationSignal
import com.example.core.model.CapturedLocation
import com.example.core.model.LocationSource
import com.example.core.util.GeoCoordinateValidator
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume

interface DeviceLocationService {
    fun checkPermissionStatus(): LocationPermissionStatus
    fun isLocationServicesEnabled(): Boolean
    suspend fun captureCurrentLocation(
        preferPrecise: Boolean = true,
        timeoutMillis: Long = 10_000L
    ): DeviceLocationResult
}

/**
 * Foreground-only single-fix GPS / Network location capture service.
 * Never requests or uses background location tracking.
 */
class AndroidDeviceLocationService(
    private val context: Context
) : DeviceLocationService {

    private val appContext = context.applicationContext

    override fun checkPermissionStatus(): LocationPermissionStatus {
        val fineGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return when {
            fineGranted -> LocationPermissionStatus.GRANTED_PRECISE
            coarseGranted -> LocationPermissionStatus.GRANTED_APPROXIMATE
            else -> LocationPermissionStatus.UNKNOWN
        }
    }

    override fun isLocationServicesEnabled(): Boolean {
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return runCatching { LocationManagerCompat.isLocationEnabled(manager) }
            .getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    override suspend fun captureCurrentLocation(
        preferPrecise: Boolean,
        timeoutMillis: Long
    ): DeviceLocationResult {
        val permissionStatus = checkPermissionStatus()
        if (permissionStatus != LocationPermissionStatus.GRANTED_PRECISE &&
            permissionStatus != LocationPermissionStatus.GRANTED_APPROXIMATE
        ) {
            return DeviceLocationResult.Error(
                reason = LocationFailureReason.PERMISSION_DENIED,
                message = "Location permission is required to capture GPS coordinates. You can enter location manually."
            )
        }

        if (!isLocationServicesEnabled()) {
            return DeviceLocationResult.Error(
                reason = LocationFailureReason.GPS_DISABLED,
                message = "Device location services (GPS) are turned off. Enable Location Services or enter location manually."
            )
        }

        val effectivePrecise = preferPrecise && permissionStatus == LocationPermissionStatus.GRANTED_PRECISE
        val isApproximateOnly = permissionStatus == LocationPermissionStatus.GRANTED_APPROXIMATE

        return try {
            withTimeout(timeoutMillis) {
                val fusedLocation = fetchFusedLocation(effectivePrecise, timeoutMillis)
                val resolvedLocation = fusedLocation ?: fetchLocationManagerCurrent(effectivePrecise)
                if (resolvedLocation == null) {
                    DeviceLocationResult.Error(
                        reason = LocationFailureReason.UNAVAILABLE,
                        message = "GPS signal is currently unavailable. Please move to an open area, select on the map, or enter location manually."
                    )
                } else {
                    mapLocationToResult(resolvedLocation, isApproximateOnly)
                }
            }
        } catch (_: TimeoutCancellationException) {
            DeviceLocationResult.Error(
                reason = LocationFailureReason.TIMEOUT,
                message = "GPS request timed out before obtaining a location fix. Please try again or enter location manually."
            )
        } catch (security: SecurityException) {
            DeviceLocationResult.Error(
                reason = LocationFailureReason.PERMISSION_DENIED,
                message = security.message
                    ?: "Location permission was revoked before reading coordinates."
            )
        } catch (t: Throwable) {
            DeviceLocationResult.Error(
                reason = LocationFailureReason.PROVIDER_ERROR,
                message = t.message
                    ?: "Unable to read coordinates from device location services."
            )
        }
    }

    private fun mapLocationToResult(
        location: Location,
        isApproximateOnly: Boolean
    ): DeviceLocationResult {
        val lat = location.latitude
        val lon = location.longitude
        if (!GeoCoordinateValidator.isValidCoordinates(lat, lon)) {
            return DeviceLocationResult.Error(
                reason = LocationFailureReason.INVALID_COORDINATES,
                message = "Location provider returned invalid coordinates. Please try again or choose on the map."
            )
        }
        val accuracy = if (location.hasAccuracy() && location.accuracy.isFinite() && location.accuracy >= 0f) {
            location.accuracy
        } else {
            null
        }
        val capturedAt = location.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        return DeviceLocationResult.Success(
            location = CapturedLocation(
                latitude = lat,
                longitude = lon,
                accuracyMeters = accuracy,
                capturedAtEpochMillis = capturedAt,
                source = LocationSource.GPS
            ),
            isApproximateOnly = isApproximateOnly
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLocation(
        useHighAccuracy: Boolean,
        timeoutMillis: Long
    ): Location? = runCatching {
        val client = LocationServices.getFusedLocationProviderClient(appContext)
        val priority = if (useHighAccuracy) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        val request = CurrentLocationRequest.Builder()
            .setPriority(priority)
            .setDurationMillis(timeoutMillis.coerceAtLeast(1_000L))
            .setMaxUpdateAgeMillis(30_000L)
            .build()

        suspendCancellableCoroutine<Location?> { continuation ->
            val cts = CancellationTokenSource()
            continuation.invokeOnCancellation { cts.cancel() }
            client.getCurrentLocation(request, cts.token)
                .addOnSuccessListener { loc ->
                    if (continuation.isActive) continuation.resume(loc)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
                .addOnCanceledListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }
    }.getOrNull()

    @SuppressLint("MissingPermission")
    private suspend fun fetchLocationManagerCurrent(useGps: Boolean): Location? {
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val preferredProviders = if (useGps) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        }
        val activeProvider = preferredProviders.firstOrNull { provider ->
            runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: return null

        return runCatching {
            suspendCancellableCoroutine<Location?> { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    activeProvider,
                    signal,
                    ContextCompat.getMainExecutor(appContext)
                ) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            }
        }.getOrNull()
    }
}
