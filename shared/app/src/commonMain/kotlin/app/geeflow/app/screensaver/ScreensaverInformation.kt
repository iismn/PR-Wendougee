package app.geeflow.app.screensaver

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.geeflow.data.device.model.DeviceState.BrewStatus
import app.geeflow.data.device.model.DeviceState.ConnectionStatus
import app.geeflow.data.user.model.ScreensaverWeatherCity
import app.geeflow.data.user.model.TemperatureUnit
import geeflow.shared.app.generated.resources.*
import geeflow.shared.core.ui.generated.resources.Res as CoreRes
import geeflow.shared.core.ui.generated.resources.screensaver_weather_cities
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ScreensaverWeatherPanel(
    date: LocalDate,
    city: ScreensaverWeatherCity,
    weather: ScreensaverWeather?,
    ink: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val day = stringArrayResource(Res.array.screensaver_weekdays)[date.dayOfWeek.ordinal]
    val dateLabel = stringResource(Res.string.screensaver_date, date.month.number, date.day, day)
    val current = weather as? ScreensaverWeather.Current
    val daily = current?.takeIf { it.forecastDate == date }
    val sunset = daily?.sunset
    if (compact) {
        Row(
            modifier.testTag("screensaver-weather"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(dateLabel, color = ink, style = MaterialTheme.typography.titleSmall)
                if (sunset != null) {
                    Text(stringResource(Res.string.screensaver_sunset_time, sunset), color = ink, style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                WeatherReading(city, weather, ink, compact = true)
            }
        }
    } else {
        Column(modifier.testTag("screensaver-weather"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(dateLabel, color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
            WeatherReading(city, weather, ink, compact = false)
            val high = daily?.high
            val low = daily?.low
            if (high != null && low != null) {
                Text(stringResource(Res.string.screensaver_high_low, high, low), color = ink, style = MaterialTheme.typography.bodyMedium)
            }
            if (sunset != null) {
                HorizontalDivider(color = ink.copy(alpha = .19f), modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(Res.string.screensaver_sunset), color = ink, style = MaterialTheme.typography.bodyMedium)
                    Text(sunset, color = ink, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun WeatherReading(
    city: ScreensaverWeatherCity,
    weather: ScreensaverWeather?,
    ink: Color,
    compact: Boolean,
) {
    val location = stringArrayResource(CoreRes.array.screensaver_weather_cities)[city.ordinal]
    when (weather) {
        is ScreensaverWeather.Current -> {
            Text(
                "${weather.temperature}°",
                color = ink,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (compact) 36.sp else 80.sp,
                    lineHeight = if (compact) 40.sp else 86.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = Modifier.testTag("screensaver-weather-temperature"),
            )
            val condition = when (weather.code) {
                0, 1 -> Res.string.screensaver_clear
                2 -> Res.string.screensaver_partly_cloudy
                3 -> Res.string.screensaver_overcast
                45, 48 -> Res.string.screensaver_fog
                51, 53, 55 -> Res.string.screensaver_drizzle
                56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Res.string.screensaver_rain
                71, 73, 75, 77, 85, 86 -> Res.string.screensaver_snow
                95, 96, 97, 99 -> Res.string.screensaver_thunderstorm
                else -> null
            }
            val label = if (condition == null) location else "$location · ${stringResource(condition)}"
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, Modifier.weight(1f, fill = false), color = ink,
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleMedium)
                WeatherSourceLink(ink)
            }
        }
        ScreensaverWeather.LocationDenied -> Text(
            stringResource(Res.string.screensaver_weather_location_denied),
            color = ink, style = MaterialTheme.typography.bodySmall,
        )
        ScreensaverWeather.Loading, ScreensaverWeather.Unavailable -> {
            Text(
                stringResource(
                    if (weather == ScreensaverWeather.Loading) Res.string.screensaver_weather_loading
                    else Res.string.screensaver_weather_unavailable,
                    location,
                ),
                color = ink,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        null -> Unit
    }
}

@Composable
private fun WeatherSourceLink(ink: Color) {
    val uriHandler = LocalUriHandler.current
    val label = stringResource(Res.string.screensaver_weather_credit)
    Box(
        modifier = Modifier.size(32.dp).testTag("screensaver-weather-source")
            .clickable(role = Role.Button) { uriHandler.openUri("https://open-meteo.com/en/licence") }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp)) {
            val stroke = 1.2.dp.toPx()
            drawCircle(ink, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
            drawCircle(ink, radius = stroke / 2, center = Offset(center.x, size.height * .32f))
            drawLine(ink, Offset(center.x, size.height * .49f), Offset(center.x, size.height * .71f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
internal fun ScreensaverMachineRow(machine: ScreensaverMachine, ink: Color, modifier: Modifier = Modifier) {
    val message = when (machine.connection) {
        ConnectionStatus.Disconnected -> Res.string.screensaver_machine_disconnected
        ConnectionStatus.Connecting, ConnectionStatus.Synchronizing -> Res.string.screensaver_machine_connecting
        ConnectionStatus.Connected -> when {
            machine.hasError -> Res.string.screensaver_machine_alert
            else -> when (machine.status) {
                BrewStatus.Idle -> Res.string.screensaver_machine_idle
                BrewStatus.Cleaning -> Res.string.screensaver_machine_cleaning
                BrewStatus.WaterFlow -> Res.string.screensaver_machine_water_flow
                else -> Res.string.screensaver_machine_brewing
            }
        }
    }
    Column(modifier.testTag("screensaver-machine-status")) {
        HorizontalDivider(color = ink.copy(alpha = .19f))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(6.dp)) { drawCircle(ink.copy(alpha = if (machine.connection == ConnectionStatus.Connected) 1f else .45f)) }
            Text(
                listOfNotNull(machine.name, stringResource(message)).joinToString(" · "),
                modifier = Modifier.weight(1f),
                color = ink, style = MaterialTheme.typography.labelMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            machine.brewBoilerTemp?.let {
                val unit = if (machine.unit == TemperatureUnit.CELSIUS) "°C" else "°F"
                Text(stringResource(Res.string.screensaver_machine_boiler, it, unit), color = ink, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
