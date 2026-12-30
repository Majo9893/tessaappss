package com.example.services

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.GpsPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "GpsTelemetryManager"

data class GpsSnapshot(
    val speedKmh: Float = 0f,
    val connected: Boolean = false,
    val accuracyMeters: Float? = null,
    val bearingDegrees: Float = 0f,
    val altitudeMeters: Double? = null,
    val tripDistanceKm: Float = 0f,
    val tripStartMs: Long = System.currentTimeMillis(),
    val maxSpeedKmh: Float = 0f,
    val trackPoints: List<GpsPoint> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val gpsTimeMs: Long? = null
)

class GpsTelemetryManager(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val _snapshot = MutableStateFlow(GpsSnapshot())
    val snapshot: StateFlow<GpsSnapshot> = _snapshot.asStateFlow()

    private var lastLocation: Location? = null
    private var accumulatedMeters = 0.0
    private var isStarted = false
    private var tripStartTimeMs = System.currentTimeMillis()
    private var maxSpeedKmh = 0f
    private val trackBuffer = ArrayDeque<GpsPoint>()

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val prev = lastLocation
            if (prev != null) {
                val delta = prev.distanceTo(location)
                if (delta in 1.5f..500f && location.accuracy <= 60f) {
                    accumulatedMeters += delta
                    appendTrackPoint(location.latitude, location.longitude)
                }
            } else {
                appendTrackPoint(location.latitude, location.longitude)
            }
            lastLocation = location

            val speedKmh = if (location.hasSpeed()) {
                (location.speed * 3.6f).coerceAtLeast(0f)
            } else {
                0f
            }
            if (speedKmh > maxSpeedKmh) {
                maxSpeedKmh = speedKmh
            }
            val bearing = if (location.hasBearing()) location.bearing else _snapshot.value.bearingDegrees
            val altitude = if (location.hasAltitude()) location.altitude else null

            _snapshot.value = GpsSnapshot(
                speedKmh = speedKmh,
                connected = true,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                bearingDegrees = bearing,
                altitudeMeters = altitude,
                tripDistanceKm = (accumulatedMeters / 1000.0).toFloat(),
                tripStartMs = tripStartTimeMs,
                maxSpeedKmh = maxSpeedKmh,
                trackPoints = trackBuffer.toList(),
                latitude = location.latitude,
                longitude = location.longitude,
                gpsTimeMs = if (location.time > 0L) location.time else null
            )
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) {
            _snapshot.value = _snapshot.value.copy(connected = false, speedKmh = 0f)
        }
    }

    private fun appendTrackPoint(lat: Double, lon: Double) {
        if (trackBuffer.size >= 80) trackBuffer.removeFirst()
        trackBuffer.addLast(GpsPoint(lat, lon))
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (isStarted || !hasLocationPermission()) return
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    500L,
                    1.0f,
                    locationListener,
                    Looper.getMainLooper()
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    5f,
                    locationListener,
                    Looper.getMainLooper()
                )
            }
            val lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (lastKnown != null) {
                lastLocation = lastKnown
                appendTrackPoint(lastKnown.latitude, lastKnown.longitude)
                _snapshot.value = _snapshot.value.copy(
                    connected = true,
                    bearingDegrees = if (lastKnown.hasBearing()) lastKnown.bearing else 0f,
                    accuracyMeters = if (lastKnown.hasAccuracy()) lastKnown.accuracy else null,
                    trackPoints = trackBuffer.toList(),
                    latitude = lastKnown.latitude,
                    longitude = lastKnown.longitude,
                    gpsTimeMs = if (lastKnown.time > 0L) lastKnown.time else null
                )
            }
            isStarted = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start GPS telemetry", e)
        }
    }

    fun resetTrip() {
        accumulatedMeters = 0.0
        tripStartTimeMs = System.currentTimeMillis()
        maxSpeedKmh = 0f
        trackBuffer.clear()
        _snapshot.value = _snapshot.value.copy(
            tripDistanceKm = 0f,
            tripStartMs = tripStartTimeMs,
            maxSpeedKmh = 0f,
            trackPoints = emptyList()
        )
    }

    fun stop() {
        if (!isStarted) return
        try {
            locationManager.removeUpdates(locationListener)
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping GPS updates", e)
        }
        isStarted = false
    }
}
