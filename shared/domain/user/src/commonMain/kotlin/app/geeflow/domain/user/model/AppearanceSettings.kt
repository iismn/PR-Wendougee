package app.geeflow.domain.user.model

import app.geeflow.data.user.model.AppPaletteStyle
import app.geeflow.data.user.model.AppTheme
import app.geeflow.data.user.model.ScreensaverDisplay
import app.geeflow.domain.ClockThemeSchedule
import app.geeflow.data.user.model.ThemeMode

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.CLOCK,
    val clockThemeSchedule: ClockThemeSchedule = ClockThemeSchedule.Default,
    val appTheme: AppTheme = AppTheme.ESPRESSO,
    val paletteStyle: AppPaletteStyle = AppPaletteStyle.TONAL_SPOT,
    val customSeedColor: Int = 0xFF1E88E5.toInt(),
    val textSizePercent: Int = 120,
    val fullScreenMode: Boolean = false,
    val keepScreenOn: Boolean = false,
    val keepScreenOnOnlyWhileCharging: Boolean = false,
    val screensaverEnabled: Boolean = false,
    val screensaverTimeoutMinutes: Int = 5,
    val screensaverSizePercent: Int = 100,
    val screensaverDisplay: ScreensaverDisplay = ScreensaverDisplay(),
)
