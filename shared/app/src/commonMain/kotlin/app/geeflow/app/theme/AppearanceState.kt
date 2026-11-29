package app.geeflow.app.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.geeflow.data.user.model.AppPaletteStyle
import app.geeflow.data.user.model.AppTheme
import app.geeflow.data.user.model.ScreensaverClockStyle
import app.geeflow.data.user.model.ScreensaverDisplay
import app.geeflow.data.user.model.ScreensaverWeatherCity
import app.geeflow.domain.ClockThemeSchedule
import app.geeflow.domain.user.model.AppearanceSettings
import app.geeflow.domain.user.usecase.GetAppearanceSettingsUseCase
import org.koin.compose.koinInject
import app.geeflow.data.user.model.ThemeMode as UserThemeMode

/**
 * Observes the selected user's appearance settings, retaining the last known values across
 * activity recreation so the UI does not flash the defaults before the flow re-emits.
 */
@Composable
internal fun rememberAppearanceSettings(): State<AppearanceSettings> {
    val getAppearanceSettings = koinInject<GetAppearanceSettingsUseCase>()
    val appearanceState = rememberSaveable(stateSaver = AppearanceSettingsSaver) {
        mutableStateOf(AppearanceSettings())
    }
    var appearance by appearanceState

    LaunchedEffect(Unit) {
        getAppearanceSettings().collect { appearance = it }
    }

    return appearanceState
}

private val AppearanceSettingsSaver = listSaver<AppearanceSettings, Any>(
    save = {
        listOf(
            it.themeMode.name,
            it.appTheme.name,
            it.paletteStyle.name,
            it.customSeedColor,
            it.fullScreenMode,
            it.keepScreenOn,
            it.screensaverEnabled,
            it.screensaverTimeoutMinutes,
            it.keepScreenOnOnlyWhileCharging,
            it.textSizePercent,
            it.screensaverSizePercent,
            it.clockThemeSchedule.encode(),
            it.screensaverDisplay.clockStyle.name,
            it.screensaverDisplay.showMachine,
            it.screensaverDisplay.weatherCity.name,
        )
    },
    restore = {
        AppearanceSettings(
            screensaverDisplay = ScreensaverDisplay(
                clockStyle = ScreensaverClockStyle.entries.firstOrNull { style -> style.name == it.getOrNull(12) }
                    ?: ScreensaverClockStyle.Analog,
                showMachine = it.getOrNull(13) == true,
                weatherCity = ScreensaverWeatherCity.entries.firstOrNull { city -> city.name == it.getOrNull(14) }
                    ?: ScreensaverWeatherCity.CurrentLocation,
            ),
            clockThemeSchedule = ClockThemeSchedule.decode(it.getOrNull(11) as? String),
            screensaverSizePercent = it.getOrNull(10) as? Int ?: 100,
            textSizePercent = it.getOrNull(9) as? Int ?: 120,
            themeMode = UserThemeMode.valueOf(it[0] as String),
            appTheme = AppTheme.valueOf(it[1] as String),
            paletteStyle = AppPaletteStyle.valueOf(it[2] as String),
            customSeedColor = it[3] as Int,
            fullScreenMode = it[4] as Boolean,
            keepScreenOn = it[5] as Boolean,
            keepScreenOnOnlyWhileCharging = it.getOrNull(8) as? Boolean ?: false,
            screensaverEnabled = it.getOrNull(6) as? Boolean ?: false,
            screensaverTimeoutMinutes = it.getOrNull(7) as? Int ?: 5,
        )
    },
)
