package com.example.closet.location

import com.example.closet.domain.location.GeoCoordinate
import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLLocationAccuracyHundredMeters
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
class IOSCurrentLocationProvider : CurrentLocationProvider {

    private val locationManager = CLLocationManager().apply {
        desiredAccuracy = kCLLocationAccuracyHundredMeters
    }
    private var pendingContinuation: CancellableContinuation<GeoCoordinate?>? = null
    private var hasSkippedWarmupLocation: Boolean = false

    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val latest = didUpdateLocations.lastOrNull() as? CLLocation
            if (latest == null) {
                NSLog("[Closet] didUpdateLocations: empty")
                return
            }

            val accuracy = latest.horizontalAccuracy
            val coordinate = latest.coordinate.useContents {
                GeoCoordinate(latitude = latitude, longitude = longitude)
            }
            NSLog(
                "[Closet] didUpdateLocations: lat=%f, lng=%f, acc=%.1fm",
                coordinate.latitude,
                coordinate.longitude,
                accuracy
            )

            if (!hasSkippedWarmupLocation) {
                hasSkippedWarmupLocation = true
                NSLog("[Closet] skip warmup location once and wait for next fix")
                return
            }

            val accuracyAcceptable = accuracy in 0.0..3000.0
            if (!accuracyAcceptable) {
                NSLog("[Closet] ignore low-quality location and keep requesting")
                return
            }

            completePending(coordinate)
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            NSLog("[Closet] didFailWithError: %@(%ld)", didFailWithError.domain, didFailWithError.code)
            completePending(null)
        }

        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            NSLog("[Closet] didChangeAuthorization(new): %ld", CLLocationManager.authorizationStatus().toLong())
            resolveAuthorizationAndRequest(manager)
        }

        override fun locationManager(
            manager: CLLocationManager,
            didChangeAuthorizationStatus: CLAuthorizationStatus
        ) {
            NSLog("[Closet] didChangeAuthorization(old): %ld", didChangeAuthorizationStatus.toLong())
            resolveAuthorizationAndRequest(manager) 
        }
    }

    init {
        locationManager.delegate = delegate
    }

    override suspend fun getCurrentCoordinate(): GeoCoordinate? {
        if (pendingContinuation != null) return null

        return withTimeoutOrNull(12000) {
            suspendCancellableCoroutine { continuation ->
                pendingContinuation = continuation
                hasSkippedWarmupLocation = false
                continuation.invokeOnCancellation {
                    if (pendingContinuation === continuation) {
                        pendingContinuation = null
                    }
                    dispatch_async(dispatch_get_main_queue()) {
                        locationManager.stopUpdatingLocation()
                    }
                }

                dispatch_async(dispatch_get_main_queue()) {
                    resolveAuthorizationAndRequest(locationManager)
                }
            }
        }.also {
            if (it == null) {
                dispatch_async(dispatch_get_main_queue()) {
                    locationManager.stopUpdatingLocation()
                }
            }
        }
    }

    private fun resolveAuthorizationAndRequest(manager: CLLocationManager) {
        val status = CLLocationManager.authorizationStatus()
        NSLog("[Closet] resolveAuthorizationAndRequest: %ld", status.toLong())
        when {
            isNotDetermined(status) -> manager.requestWhenInUseAuthorization()
            isDeniedOrRestricted(status) -> completePending(null)
            isAuthorized(status) -> {
                NSLog("[Closet] authorized -> request real-time location")
                manager.startUpdatingLocation()
                manager.requestLocation()
            }
            else -> completePending(null)
        }
    }

    private fun completePending(result: GeoCoordinate?) {
        dispatch_async(dispatch_get_main_queue()) {
            locationManager.stopUpdatingLocation()
        }
        val continuation = pendingContinuation ?: return
        pendingContinuation = null
        if (continuation.isActive) {
            continuation.resume(result)
        }
    }

    private fun isNotDetermined(status: CLAuthorizationStatus): Boolean = status.toLong() == 0L

    private fun isDeniedOrRestricted(status: CLAuthorizationStatus): Boolean =
        status.toLong() == 1L || status.toLong() == 2L

    private fun isAuthorized(status: CLAuthorizationStatus): Boolean =
        status.toLong() == 3L || status.toLong() == 4L
}
