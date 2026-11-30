package app.geeflow.app.screensaver

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import app.geeflow.ui.components.LocalShowScreensaver
import app.geeflow.ui.theme.GeeFlowThemePreview
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TestTimeSource
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalTestApi::class)
class ScreensaverContainerTest {
    @Test
    fun weatherSourceOpensItsLicenceWithoutDismissingTheClock() = runComposeUiTest {
        var openedUri: String? = null
        var dismissed = false
        val time = LocalDateTime(2026, 11, 30, 9, 30)
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUri = uri
            }
        }
        setContent {
            GeeFlowThemePreview(false) {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    Screensaver(
                        time = time,
                        onDismiss = { dismissed = true },
                        weather = ScreensaverWeather.Current(5, 0, time.date, 9, 2, "17:14"),
                    )
                }
            }
        }
        onNodeWithText("Open-Meteo").assertDoesNotExist()
        onNodeWithTag("screensaver-weather-source").assertIsDisplayed().performTouchInput { click() }
        runOnIdle {
            assertEquals("https://open-meteo.com/en/licence", openedUri)
            assertEquals(false, dismissed)
        }
    }

    @Test
    fun dotClockCanBeOpenedManuallyAndDismissedWithoutClickingThePageBelow() = runComposeUiTest {
        var pageClicks = 0
        setContent { GeeFlowThemePreview(false) {
            ScreensaverContainer(enabled = false, timeoutMinutes = 1) {
                val show = LocalShowScreensaver.current!!
                Box(Modifier.fillMaxSize().clickable { pageClicks++ }) {
                    Button(onClick = show, modifier = Modifier.testTag("show")) { Text("Show clock") }
                }
            }
        } }
        onNodeWithTag("show").performClick()
        onNodeWithTag("screensaver").assertIsDisplayed().performTouchInput { click() }
        onNodeWithTag("screensaver").assertDoesNotExist()
        runOnIdle { assertEquals(0, pageClicks) }
    }

    @Test
    fun idleTimeoutShowsTheClockAndTouchStartsAFreshTimeout() = runComposeUiTest {
        val time = TestTimeSource()
        setContent { GeeFlowThemePreview(false) {
            ScreensaverContainer(enabled = true, timeoutMinutes = 1, timeSource = time) {
                Box(Modifier.fillMaxSize().testTag("page"))
            }
        } }
        runOnIdle { time += 2.minutes }
        mainClock.advanceTimeBy(1500)
        onNodeWithTag("screensaver").assertIsDisplayed().performTouchInput { click() }
        onNodeWithTag("screensaver").assertDoesNotExist()
        mainClock.advanceTimeBy(1500)
        onNodeWithTag("screensaver").assertDoesNotExist()
    }
}
