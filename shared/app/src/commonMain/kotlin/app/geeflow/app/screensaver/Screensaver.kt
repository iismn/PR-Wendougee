package app.geeflow.app.screensaver

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import app.geeflow.data.user.model.ScreensaverClockStyle
import app.geeflow.data.user.model.ScreensaverWeatherCity
import app.geeflow.domain.ClockThemeSchedule
import app.geeflow.ui.theme.CoffeeAmbientPreview
import app.geeflow.ui.theme.GeeFlowPreviewWrapper
import app.geeflow.ui.theme.GeeFlowScreenPreview
import app.geeflow.ui.theme.coffeeClockAppearanceAt
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private val ScreensaverSchedule = ClockThemeSchedule.decode("360,510,720,990,1110,1260")

internal fun screensaverAppearanceAt(localMinute: Float) = coffeeClockAppearanceAt(localMinute, ScreensaverSchedule)

@Composable
internal fun Screensaver(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sizePercent: Int = 100,
    clockStyle: ScreensaverClockStyle = ScreensaverClockStyle.Analog,
    weatherCity: ScreensaverWeatherCity = ScreensaverWeatherCity.Seoul,
    weather: ScreensaverWeather? = null,
    machine: ScreensaverMachine? = null,
) {
    val now by produceState(Clock.System.now()) {
        while (true) {
            value = Clock.System.now()
            delay(1_000L - value.toEpochMilliseconds().mod(1_000L))
        }
    }
    Screensaver(now.toLocalDateTime(TimeZone.currentSystemDefault()), onDismiss, modifier,
        sizePercent, clockStyle, weatherCity, weather, machine)
}

@Composable
internal fun Screensaver(
    time: LocalDateTime,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sizePercent: Int = 100,
    clockStyle: ScreensaverClockStyle = ScreensaverClockStyle.Analog,
    weatherCity: ScreensaverWeatherCity = ScreensaverWeatherCity.Seoul,
    weather: ScreensaverWeather? = null,
    machine: ScreensaverMachine? = null,
) {
    val minute = time.hour * 60 + time.minute + time.second / 60f
    val ambient = remember(minute) { screensaverAppearanceAt(minute).ambient }
    val ink = when {
        ambient.base == Color.Black -> Color(0xFFDBD4C5)
        ambient.base.luminance() < .18f -> Color(0xFFFFF8EB)
        else -> Color(0xFF111A15)
    }
    val dismiss by rememberUpdatedState(onDismiss)
    val scale = sizePercent.coerceIn(60, 200) / 100f
    CoffeeAmbientPreview(
        ambient = ambient,
        modifier = modifier.fillMaxSize().testTag("screensaver").pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                val up = waitForUpOrCancellation(PointerEventPass.Initial)
                up?.consume()
                if (up != null) dismiss()
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth >= 640.dp && maxHeight >= 310.dp
            val inset = if (wide) 46.dp else 24.dp
            val footerHeight = if (machine == null) 0.dp else 46.dp
            val bodyWidth = (maxWidth - inset * 2).coerceAtLeast(1.dp)
            val bodyHeight = (maxHeight - inset * 2 - footerHeight).coerceAtLeast(1.dp)
            Column(Modifier.fillMaxSize().padding(inset)) {
                if (clockStyle == ScreensaverClockStyle.Analog && wide) {
                    Row(
                        Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(34.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1.35f), contentAlignment = Alignment.Center) {
                            val limit = minOf((bodyWidth - 34.dp) * .57f, bodyHeight)
                            val side = minOf(limit * .91f * scale, limit)
                            AnalogScreensaverClock(time, ink, Modifier.size(side).testTag("analog-screensaver"))
                        }
                        ScreensaverWeatherPanel(time.date, weatherCity, weather, ink, Modifier.weight(1f))
                    }
                } else {
                    Column(
                        Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        if (clockStyle == ScreensaverClockStyle.Analog) {
                            val limit = minOf(bodyWidth, bodyHeight * .57f)
                            AnalogScreensaverClock(time, ink,
                                Modifier.size(minOf(limit * .92f * scale, limit)).testTag("analog-screensaver"))
                        } else {
                            val width = minOf(bodyWidth * .68f, 430.dp, bodyHeight * .88f) * scale
                            DotScreensaverClock(time, ink, Modifier.width(minOf(width, bodyWidth)).testTag("dot-screensaver"))
                        }
                        ScreensaverWeatherPanel(
                            time.date, weatherCity, weather, ink,
                            Modifier.widthIn(max = if (wide) 580.dp else 420.dp).fillMaxWidth(),
                            compact = true,
                        )
                    }
                }
                if (machine != null) ScreensaverMachineRow(machine, ink, Modifier.fillMaxWidth())
            }
        }
    }
}

@PreviewWrapper(GeeFlowPreviewWrapper::class)
@Composable
@GeeFlowScreenPreview
private fun Preview() = Screensaver(LocalDateTime(2026, 11, 29, 9, 41), {})
