@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package app.geeflow

import app.geeflow.app.screensaver.ScreensaverWeather
import app.geeflow.app.screensaver.parseScreensaverWeather
import app.geeflow.data.user.model.ScreensaverWeatherCity
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithURL
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.math.round

internal suspend fun loadScreensaverWeather(city: ScreensaverWeatherCity): ScreensaverWeather {
    val location = if (city == ScreensaverWeatherCity.CurrentLocation) {
        withTimeoutOrNull(60_000L) { currentWeatherLocation() } ?: return ScreensaverWeather.Unavailable
    } else {
        WeatherLocation(city.latitude, city.longitude)
    }
    if (location.denied) return ScreensaverWeather.LocationDenied
    val latitude = location.latitude ?: return ScreensaverWeather.Unavailable
    val longitude = location.longitude ?: return ScreensaverWeather.Unavailable
    val url = NSURL.URLWithString(
        "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
            "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,sunset" +
            "&forecast_days=1&timezone=auto",
    ) ?: return ScreensaverWeather.Unavailable
    val session = NSURLSession.sessionWithConfiguration(NSURLSessionConfiguration.ephemeralSessionConfiguration)
    val body = try {
        withTimeoutOrNull(12_000L) {
            suspendCancellableCoroutine<String?> { continuation ->
                val task = session.dataTaskWithURL(url, completionHandler = { data, response, error ->
                    val status = (response as? NSHTTPURLResponse)?.statusCode
                    continuation.resume(
                        if (data != null && error == null && status == 200L) {
                            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                        } else null,
                    )
                })
                continuation.invokeOnCancellation { task.cancel() }
                task.resume()
            }
        }
    } finally {
        session.invalidateAndCancel()
    } ?: return ScreensaverWeather.Unavailable
    return withContext(Dispatchers.Default) { parseScreensaverWeather(body) }
}

private data class WeatherLocation(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val denied: Boolean = false,
)

private suspend fun currentWeatherLocation(): WeatherLocation = withContext(Dispatchers.Main) {
    val manager = CLLocationManager().apply { desiredAccuracy = 3_000.0 }
    val delegate = WeatherLocationDelegate(manager)
    try {
        suspendCancellableCoroutine { continuation ->
            delegate.onResult = { if (continuation.isActive) continuation.resume(it) }
            manager.delegate = delegate
            delegate.updateAuthorization()
        }
    } finally {
        manager.stopUpdatingLocation()
        manager.delegate = null
        delegate.onResult = null
    }
}

private class WeatherLocationDelegate(private val manager: CLLocationManager) : NSObject(), CLLocationManagerDelegateProtocol {
    var onResult: ((WeatherLocation) -> Unit)? = null
    private var requestedAuthorization = false
    private var requestedLocation = false

    fun updateAuthorization() {
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> if (!requestedAuthorization) {
                requestedAuthorization = true
                manager.requestWhenInUseAuthorization()
            }
            kCLAuthorizationStatusAuthorizedAlways, kCLAuthorizationStatusAuthorizedWhenInUse -> if (!requestedLocation) {
                requestedLocation = true
                manager.requestLocation()
            }
            kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> finish(WeatherLocation(denied = true))
            else -> finish(WeatherLocation())
        }
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = updateAuthorization()

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val location = (didUpdateLocations.lastOrNull() as? CLLocation)?.coordinate?.useContents {
            // Send only a coarse grid cell, even when iPadOS lets the user grant precise access.
            WeatherLocation(round(latitude * 10) / 10, round(longitude * 10) / 10)
        }
        finish(location ?: WeatherLocation())
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        finish(WeatherLocation())
    }

    private fun finish(location: WeatherLocation) {
        val callback = onResult
        onResult = null
        callback?.invoke(location)
    }
}
