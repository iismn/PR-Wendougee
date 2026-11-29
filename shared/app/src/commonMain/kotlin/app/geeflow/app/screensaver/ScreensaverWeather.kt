package app.geeflow.app.screensaver

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal sealed interface ScreensaverWeather {
    data object Loading : ScreensaverWeather
    data object LocationDenied : ScreensaverWeather
    data object Unavailable : ScreensaverWeather
    data class Current(
        val temperature: Int,
        val code: Int?,
        val forecastDate: LocalDate?,
        val high: Int?,
        val low: Int?,
        val sunset: String?,
    ) : ScreensaverWeather
}

internal class ScreensaverWeatherCache {
    var cached: ScreensaverWeather.Current? = null
    var fetchedAt: TimeMark? = null
}

@Composable
internal fun rememberScreensaverWeather(
    source: (suspend () -> ScreensaverWeather)?,
    cache: ScreensaverWeatherCache,
): ScreensaverWeather? {
    if (source == null) return null
    fun recentWeather() = cache.cached?.takeIf { cache.fetchedAt?.elapsedNow()?.let { it < 30.minutes } == true }
    var weather by remember(cache) { mutableStateOf<ScreensaverWeather>(recentWeather() ?: ScreensaverWeather.Loading) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, source, cache) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (recentWeather() != null) {
                val remaining = 30.minutes - requireNotNull(cache.fetchedAt).elapsedNow()
                if (remaining.isPositive()) delay(remaining)
            }
            while (true) {
                weather = source()
                when (val latest = weather) {
                    is ScreensaverWeather.Current -> {
                        cache.cached = latest
                        cache.fetchedAt = TimeSource.Monotonic.markNow()
                        delay(30.minutes)
                    }
                    ScreensaverWeather.LocationDenied -> {
                        cache.cached = null
                        cache.fetchedAt = null
                        return@repeatOnLifecycle
                    }
                    else -> delay(5.minutes)
                }
            }
        }
    }
    return weather
}

private val WeatherJson = Json { ignoreUnknownKeys = true }

internal fun parseScreensaverWeather(body: String): ScreensaverWeather {
    val response = try {
        WeatherJson.decodeFromString<Forecast>(body)
    } catch (_: SerializationException) {
        return ScreensaverWeather.Unavailable
    }
    val temperature = response.current?.temperature?.takeIf(Double::isFinite)
        ?: return ScreensaverWeather.Unavailable
    val daily = response.daily
    val sunset = daily?.sunset?.firstOrNull()?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
    return ScreensaverWeather.Current(
        temperature = temperature.roundToInt(),
        code = response.current.weatherCode,
        forecastDate = daily?.time?.firstOrNull()?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        high = daily?.high?.firstOrNull()?.takeIf(Double::isFinite)?.roundToInt(),
        low = daily?.low?.firstOrNull()?.takeIf(Double::isFinite)?.roundToInt(),
        sunset = sunset?.let { "${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}" },
    )
}

@Serializable
private data class Forecast(val current: Conditions? = null, val daily: Daily? = null)

@Serializable
private data class Conditions(
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
)

@Serializable
private data class Daily(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_max") val high: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val low: List<Double?> = emptyList(),
    val sunset: List<String?> = emptyList(),
)
