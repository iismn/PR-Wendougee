package app.geeflow.data.user.model

enum class ScreensaverClockStyle { Analog, Dot }

/** The device's approximate location or fixed public city centers used for forecasts. */
enum class ScreensaverWeatherCity(val latitude: Double? = null, val longitude: Double? = null) {
    CurrentLocation,
    Seoul(37.57, 126.98),
    Incheon(37.46, 126.71),
    Suwon(37.26, 127.03),
    Seongnam(37.42, 127.13),
    Goyang(37.66, 126.83),
    Chuncheon(37.88, 127.73),
    Gangneung(37.75, 128.88),
    Daejeon(36.35, 127.38),
    Sejong(36.48, 127.29),
    Cheongju(36.64, 127.49),
    Cheonan(36.82, 127.15),
    Daegu(35.87, 128.60),
    Ulsan(35.54, 129.31),
    Busan(35.18, 129.08),
    Changwon(35.23, 128.68),
    Gwangju(35.16, 126.85),
    Jeonju(35.82, 127.15),
    Yeosu(34.76, 127.66),
    Jeju(33.50, 126.53),
}

data class ScreensaverDisplay(
    val clockStyle: ScreensaverClockStyle = ScreensaverClockStyle.Analog,
    val showMachine: Boolean = false,
    val weatherCity: ScreensaverWeatherCity = ScreensaverWeatherCity.CurrentLocation,
)
