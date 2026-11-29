@file:Suppress("TooManyFunctions")

package app.geeflow.data.user

import app.geeflow.data.user.model.AppPaletteStyle
import app.geeflow.data.user.model.AppTheme
import app.geeflow.domain.ClockThemeSchedule
import app.geeflow.data.user.model.ScreensaverClockStyle
import app.geeflow.data.user.model.ScreensaverDisplay
import app.geeflow.data.user.model.ScreensaverWeatherCity
import app.geeflow.data.user.model.HomeDockAction
import app.geeflow.data.user.model.ChartType
import app.geeflow.data.user.model.TemperatureUnit
import app.geeflow.data.user.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface UserSettingsRepository {
    fun homeDockOrder(userId: Long): Flow<List<HomeDockAction>>
    fun visibleCharts(userId: Long): Flow<Set<ChartType>>
    fun darkMode(userId: Long): Flow<ThemeMode>
    fun clockThemeSchedule(userId: Long): Flow<ClockThemeSchedule>
    suspend fun setClockThemeSchedule(userId: Long, schedule: ClockThemeSchedule)
    fun appTheme(userId: Long): Flow<AppTheme>
    fun paletteStyle(userId: Long): Flow<AppPaletteStyle>
    fun customSeedColor(userId: Long): Flow<Int>
    fun textSizePercent(userId: Long): Flow<Int>
    fun fullScreenMode(userId: Long): Flow<Boolean>
    fun keepScreenOn(userId: Long): Flow<Boolean>
    fun keepScreenOnOnlyWhileCharging(userId: Long): Flow<Boolean>
    fun screensaverEnabled(userId: Long): Flow<Boolean>
    fun screensaverTimeoutMinutes(userId: Long): Flow<Int>
    fun screensaverSizePercent(userId: Long): Flow<Int>
    fun screensaverDisplay(userId: Long): Flow<ScreensaverDisplay>
    fun autoConnect(userId: Long): Flow<Boolean>
    fun temperatureUnit(userId: Long): Flow<TemperatureUnit>
    suspend fun setHomeDockOrder(userId: Long, order: List<HomeDockAction>)
    suspend fun setVisibleCharts(userId: Long, types: Set<ChartType>)
    suspend fun setDarkMode(userId: Long, mode: ThemeMode)
    suspend fun setAppTheme(userId: Long, theme: AppTheme)
    suspend fun setPaletteStyle(userId: Long, style: AppPaletteStyle)
    suspend fun setCustomSeedColor(userId: Long, colorArgb: Int)
    suspend fun setTextSizePercent(userId: Long, percent: Int)
    suspend fun setFullScreenMode(userId: Long, enabled: Boolean)
    suspend fun setKeepScreenOn(userId: Long, enabled: Boolean)
    suspend fun setKeepScreenOnOnlyWhileCharging(userId: Long, enabled: Boolean)
    suspend fun setScreensaverEnabled(userId: Long, enabled: Boolean)
    suspend fun setScreensaverTimeoutMinutes(userId: Long, minutes: Int)
    suspend fun setScreensaverSizePercent(userId: Long, percent: Int)
    suspend fun setScreensaverClockStyle(userId: Long, style: ScreensaverClockStyle)
    suspend fun setScreensaverShowMachine(userId: Long, show: Boolean)
    suspend fun setScreensaverWeatherCity(userId: Long, city: ScreensaverWeatherCity)
    suspend fun setAutoConnect(userId: Long, enabled: Boolean)
    suspend fun setTemperatureUnit(userId: Long, unit: TemperatureUnit)
    suspend fun clearUserSettings(userId: Long)
}
