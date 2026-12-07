package com.ecosnap.app.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.ecosnap.app.core.util.DistanceCalculator
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class UserCoordinate(
    val latitude: Double,
    val longitude: Double,
    val isLiveGps: Boolean
)

@Singleton
class LocationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    // Bengaluru Brookfield fallback consistent with EcoSnap reference
    val defaultFallback = UserCoordinate(latitude = 12.9715, longitude = 77.7170, isLiveGps = false)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentOrFallbackLocation(): UserCoordinate {
        if (!hasLocationPermission()) return defaultFallback

        val current = runCatching {
            val tokenSource = CancellationTokenSource()
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token).await()
        }.getOrNull()

        if (current != null && DistanceCalculator.isValidCoordinate(current.latitude, current.longitude)) {
            return UserCoordinate(current.latitude, current.longitude, isLiveGps = true)
        }

        val last = runCatching { fusedClient.lastLocation.await() }.getOrNull()
        if (last != null && DistanceCalculator.isValidCoordinate(last.latitude, last.longitude)) {
            return UserCoordinate(last.latitude, last.longitude, isLiveGps = true)
        }

        return defaultFallback
    }

    @Suppress("DEPRECATION")
    suspend fun reverseGeocode(latitude: Double, longitude: Double): String {
        val fallback = "${String.format(Locale.US, "%.4f", latitude)}, ${String.format(Locale.US, "%.4f", longitude)}"
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val first: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        if (cont.isActive) cont.resume(list.firstOrNull())
                    }
                }
            } else {
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
            listOfNotNull(first?.thoroughfare, first?.subLocality, first?.locality)
                .joinToString(", ")
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }

    fun launchTurnByTurnNavigation(latitude: Double, longitude: Double): Boolean {
        if (!DistanceCalculator.isValidCoordinate(latitude, longitude)) return false
        val navIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=$latitude,$longitude")
        ).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(navIntent)
            true
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent); true }.getOrDefault(false)
        }
    }
}
