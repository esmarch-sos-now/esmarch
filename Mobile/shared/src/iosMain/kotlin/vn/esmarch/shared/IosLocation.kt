@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSinceNow
import platform.darwin.NSObject
import kotlin.coroutines.resume

/**
 * Location for the SOS screens with one CLLocationManager (main thread only): when-in-use authorization and a
 * one-shot precise fix, like the Android `EmergencyActions.currentLocation` (recent fix first, ~25 s budget).
 */
internal class LocationService : NSObject(), CLLocationManagerDelegateProtocol {
    private class Outcome(val location: CLLocation?, val denied: Boolean)

    private val manager = CLLocationManager()
    private val authorizationWaiters = mutableListOf<(Boolean) -> Unit>()
    private val fixWaiters = mutableListOf<(Outcome) -> Unit>()

    init {
        manager.delegate = this
        manager.desiredAccuracy = kCLLocationAccuracyBest
    }

    val authorized: Boolean get() {
        val status = manager.authorizationStatus
        return status == kCLAuthorizationStatusAuthorizedWhenInUse || status == kCLAuthorizationStatusAuthorizedAlways
    }

    /** Shows the system prompt when the user has not answered yet; [onResult] runs on the main thread. */
    fun requestAuthorization(onResult: (Boolean) -> Unit) {
        if (manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) { onResult(authorized); return }
        authorizationWaiters += onResult
        manager.requestWhenInUseAuthorization()
    }

    /** A fix at most 2 minutes old, else a fresh one within 25 s; null without permission or fix. */
    suspend fun current(): GeoFix? = withContext(Dispatchers.Main) {
        if (!authorized) return@withContext null
        manager.location?.takeIf { ageSeconds(it) in 0.0..120.0 && it.horizontalAccuracy in 0.0..200.0 }
            ?.let { return@withContext it.toGeoFix() }
        withTimeoutOrNull(25_000) {
            var fix: CLLocation? = null
            while (fix == null) {
                val outcome = requestOnce()
                fix = outcome.location
                if (fix == null) {
                    if (outcome.denied) break
                    // kCLErrorLocationUnknown and friends: Core Location may get a fix on the next attempt
                    delay(1_000)
                }
            }
            fix
        }?.toGeoFix()
    }

    private suspend fun requestOnce(): Outcome = suspendCancellableCoroutine { continuation ->
        val waiter: (Outcome) -> Unit = { if (continuation.isActive) continuation.resume(it) }
        fixWaiters += waiter
        continuation.invokeOnCancellation { onMain { fixWaiters.remove(waiter) } }
        manager.requestLocation()
    }

    private fun deliver(outcome: Outcome) {
        val waiting = fixWaiters.toList()
        fixWaiters.clear()
        waiting.forEach { it(outcome) }
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        // Also called once when the manager is created; only a real answer releases the waiters
        if (manager.authorizationStatus == kCLAuthorizationStatusNotDetermined) return
        val granted = authorized
        val waiting = authorizationWaiters.toList()
        authorizationWaiters.clear()
        waiting.forEach { it(granted) }
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val location = didUpdateLocations.lastOrNull() as? CLLocation ?: return
        deliver(Outcome(location, denied = false))
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        // kCLErrorDenied (1): permission revoked or location services off; anything else is worth a retry
        deliver(Outcome(null, denied = didFailWithError.code == 1L))
    }
}

/** Seconds since [location] was measured (wall clock). */
private fun ageSeconds(location: CLLocation): Double = -location.timestamp.timeIntervalSinceNow

/** Maps a Core Location fix onto [GeoFix], moving its wall-clock timestamp onto the [elapsedRealtimeNanos] clock. */
private fun CLLocation.toGeoFix(): GeoFix {
    val (latitude, longitude) = coordinate.useContents { latitude to longitude }
    val age = ageSeconds(this).coerceAtLeast(0.0)
    return GeoFix(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = horizontalAccuracy.takeIf { it >= 0.0 }?.toFloat(),
        elapsedRealtimeNanos = elapsedRealtimeNanos() - (age * 1_000_000_000.0).toLong(),
    )
}
