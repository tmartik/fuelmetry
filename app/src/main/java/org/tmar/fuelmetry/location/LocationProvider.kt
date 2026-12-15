package org.tmar.fuelmetry.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object LocationProvider {

    fun hasPermission(context: Context): Boolean {

        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||

                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getLocation(context: Context): Location? {

        if (!hasPermission(context)) {
            return null
        }

        val manager = context.getSystemService(
            Context.LOCATION_SERVICE
        ) as LocationManager

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter {
            manager.isProviderEnabled(it)
        }

        if (providers.isEmpty()) {
            return null
        }

        // Use a recent cached location if available.
        val recentLocation = providers.mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (e: SecurityException) {
                null
            }
        }.filter {
            val age = android.os.SystemClock.elapsedRealtimeNanos() -
                    it.elapsedRealtimeNanos

            age in 0L..30_000_000_000L
        }.minByOrNull {
            it.accuracy
        }

        if (recentLocation != null) {
            return recentLocation
        }

        // Request a fresh location.
        val provider = providers.first()

        return withTimeoutOrNull(5000L) {

            suspendCancellableCoroutine<Location?> { continuation ->

                val cancellationSignal = CancellationSignal()

                continuation.invokeOnCancellation {
                    cancellationSignal.cancel()
                }

                try {
                    LocationManagerCompat.getCurrentLocation(
                        manager,
                        provider,
                        cancellationSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->

                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }

                } catch (e: SecurityException) {

                    if (continuation.isActive) {
                        continuation.resume(null)
                    }

                } catch (e: IllegalArgumentException) {

                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }
    }
}