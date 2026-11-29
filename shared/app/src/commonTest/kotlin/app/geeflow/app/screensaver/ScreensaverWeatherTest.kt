package app.geeflow.app.screensaver

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ScreensaverWeatherTest {
    @Test
    fun readsCurrentTemperatureAndTodayForecast() {
        val weather = parseScreensaverWeather(
            """{"current":{"temperature_2m":3.4,"weather_code":1,"interval":900},
                "daily":{"time":["2026-11-29"],"temperature_2m_max":[5.6],"temperature_2m_min":[-2.7],
                "sunset":["2026-11-29T17:14"]}}""",
        )
        assertEquals(ScreensaverWeather.Current(3, 1, LocalDate(2026, 11, 29), 6, -3, "17:14"), weather)
    }

    @Test
    fun missingWeatherIsNotPresentedAsARealReading() {
        assertEquals(ScreensaverWeather.Unavailable, parseScreensaverWeather("""{"error":true}"""))
        assertEquals(ScreensaverWeather.Unavailable, parseScreensaverWeather("invalid"))
        val partial = assertIs<ScreensaverWeather.Current>(
            parseScreensaverWeather("""{"current":{"temperature_2m":0},"daily":{"sunset":[null]}}"""),
        )
        assertEquals(0, partial.temperature)
        assertNull(partial.sunset)
    }
}
