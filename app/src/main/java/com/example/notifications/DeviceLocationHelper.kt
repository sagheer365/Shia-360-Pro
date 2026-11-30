package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class ResolvedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val countryName: String,
    val timeZoneId: String,
    val elevationMeters: Double = 0.0
)

object DeviceLocationHelper {

    private data class KnownPlace(
        val city: String,
        val country: String,
        val lat: Double,
        val lon: Double
    )

    // Offline fallback reference places so even with 0 internet connection, GPS coordinates
    // resolve to the nearest regional city & country name while using the exact GPS lat/lon for Sunrise/Sunset.
    private val offlineKnownPlaces = listOf(
        KnownPlace("Rahim Yar Khan", "Pakistan", 28.4212, 70.2989),
        KnownPlace("Bahawalpur", "Pakistan", 29.3544, 71.6911),
        KnownPlace("Multan", "Pakistan", 30.1575, 71.5249),
        KnownPlace("Lahore", "Pakistan", 31.5204, 74.3587),
        KnownPlace("Islamabad", "Pakistan", 33.6844, 73.0479),
        KnownPlace("Rawalpindi", "Pakistan", 33.5651, 73.0169),
        KnownPlace("Karachi", "Pakistan", 24.8607, 67.0011),
        KnownPlace("Hyderabad", "Pakistan", 25.3960, 68.3578),
        KnownPlace("Sukkur", "Pakistan", 27.7052, 68.8574),
        KnownPlace("Faisalabad", "Pakistan", 31.4504, 73.1350),
        KnownPlace("Gujranwala", "Pakistan", 32.1877, 74.1945),
        KnownPlace("Sialkot", "Pakistan", 32.4945, 74.5229),
        KnownPlace("Sargodha", "Pakistan", 32.0836, 72.6711),
        KnownPlace("Jhang", "Pakistan", 31.2781, 72.3317),
        KnownPlace("Dera Ghazi Khan", "Pakistan", 30.0489, 70.6455),
        KnownPlace("Bhakkar", "Pakistan", 31.6333, 71.0667),
        KnownPlace("Peshawar", "Pakistan", 34.0151, 71.5249),
        KnownPlace("Parachinar", "Pakistan", 33.8992, 70.1008),
        KnownPlace("Quetta", "Pakistan", 30.1798, 66.9750),
        KnownPlace("Gilgit", "Pakistan", 35.9208, 74.3083),
        KnownPlace("Skardu", "Pakistan", 35.2971, 75.6333),
        KnownPlace("Karbala", "Iraq", 32.6160, 44.0249),
        KnownPlace("Najaf", "Iraq", 31.9985, 44.3125),
        KnownPlace("Baghdad", "Iraq", 33.3152, 44.3661),
        KnownPlace("Mashhad", "Iran", 36.2605, 59.6168),
        KnownPlace("Qom", "Iran", 34.6416, 50.8746),
        KnownPlace("Tehran", "Iran", 35.6892, 51.3890),
        KnownPlace("Lucknow", "India", 26.8467, 80.9462),
        KnownPlace("Delhi", "India", 28.6139, 77.2090),
        KnownPlace("Mumbai", "India", 19.0760, 72.8777),
        KnownPlace("Hyderabad", "India", 17.3850, 78.4867),
        KnownPlace("Srinagar", "India", 34.0837, 74.7973),
        KnownPlace("Dubai", "UAE", 25.2048, 55.2708),
        KnownPlace("Abu Dhabi", "UAE", 24.4539, 54.3773),
        KnownPlace("Muscat", "Oman", 23.5880, 58.3829),
        KnownPlace("Kuwait City", "Kuwait", 29.3759, 47.9774),
        KnownPlace("Manama", "Bahrain", 26.2285, 50.5860),
        KnownPlace("Doha", "Qatar", 25.2854, 51.5310),
        KnownPlace("Riyadh", "Saudi Arabia", 24.7136, 46.6753),
        KnownPlace("Madinah", "Saudi Arabia", 24.5247, 39.5692),
        KnownPlace("Makkah", "Saudi Arabia", 21.3891, 39.8579),
        KnownPlace("London", "UK", 51.5072, -0.1276),
        KnownPlace("Birmingham", "UK", 52.4862, -1.8904),
        KnownPlace("New York", "USA", 40.7128, -74.0060),
        KnownPlace("Dearborn", "USA", 42.3223, -83.1763),
        KnownPlace("Houston", "USA", 29.7604, -95.3698),
        KnownPlace("Los Angeles", "USA", 34.0522, -118.2437),
        KnownPlace("Mountain View", "USA", 37.3861, -122.0839),
        KnownPlace("Toronto", "Canada", 43.6532, -79.3832),
        KnownPlace("Sydney", "Australia", -33.8688, 151.2093)
    )

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun fetchAndResolveLocation(
        context: Context,
        scope: CoroutineScope,
        onLocationResolved: (ResolvedDeviceLocation) -> Unit
    ) {
        if (!hasLocationPermission(context)) return

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var bestLocation: Location? = null
        for (provider in providers) {
            val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null) {
                if (bestLocation == null || loc.time > bestLocation.time) {
                    bestLocation = loc
                }
            }
        }

        if (bestLocation != null) {
            val alt = if (bestLocation.hasAltitude()) bestLocation.altitude else 0.0
            resolveCoordinates(context, scope, bestLocation.latitude, bestLocation.longitude, alt, onLocationResolved)
        }

        // Also request a fresh current fix so if the user just granted permission or moved, it updates live
        val activeProvider = when {
            runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            else -> null
        }

        if (activeProvider != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    locationManager.getCurrentLocation(
                        activeProvider,
                        null,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (loc != null) {
                            val alt = if (loc.hasAltitude()) loc.altitude else 0.0
                            resolveCoordinates(context, scope, loc.latitude, loc.longitude, alt, onLocationResolved)
                        }
                    }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(loc: Location) {
                            locationManager.removeUpdates(this)
                            val alt = if (loc.hasAltitude()) loc.altitude else 0.0
                            resolveCoordinates(context, scope, loc.latitude, loc.longitude, alt, onLocationResolved)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    }
                    @Suppress("DEPRECATION")
                    locationManager.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                }
            }
        }
    }

    private fun resolveCoordinates(
        context: Context,
        scope: CoroutineScope,
        latitude: Double,
        longitude: Double,
        elevationMeters: Double,
        onLocationResolved: (ResolvedDeviceLocation) -> Unit
    ) {
        scope.launch(Dispatchers.IO) {
            val tzId = TimeZone.getDefault().id
            var cityName = ""
            var countryName = ""

            runCatching {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.ENGLISH)
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                    val first = addresses?.firstOrNull()
                    if (first != null) {
                        cityName = (first.locality ?: first.subAdminArea ?: first.adminArea).orEmpty().trim()
                        countryName = first.countryName.orEmpty().trim()
                    }
                }
            }

            if (cityName.isBlank() || countryName.isBlank()) {
                val (fallbackCity, fallbackCountry) = findNearestKnownPlace(latitude, longitude)
                if (cityName.isBlank()) cityName = fallbackCity
                if (countryName.isBlank()) countryName = fallbackCountry
            }

            val resolved = ResolvedDeviceLocation(
                latitude = latitude,
                longitude = longitude,
                cityName = cityName,
                countryName = countryName,
                timeZoneId = tzId,
                elevationMeters = elevationMeters
            )

            launch(Dispatchers.Main) {
                onLocationResolved(resolved)
            }
        }
    }

    private fun findNearestKnownPlace(lat: Double, lon: Double): Pair<String, String> {
        var closest = offlineKnownPlaces.first()
        var minDistanceKm = Double.MAX_VALUE
        for (place in offlineKnownPlaces) {
            val dist = haversineKm(lat, lon, place.lat, place.lon)
            if (dist < minDistanceKm) {
                minDistanceKm = dist
                closest = place
            }
        }
        return if (minDistanceKm <= 280.0) {
            closest.city to closest.country
        } else {
            closest.city to closest.country
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
