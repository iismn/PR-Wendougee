package app.geeflow.app.screensaver

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScreensaverAppearanceTest {
    @Test
    fun nightStaysBlackUntilSixAndFromNine() {
        val night = screensaverAppearanceAt(0f).ambient
        assertEquals(Color.Black, night.base)
        assertEquals(0f, night.glow.alpha)
        assertEquals(0f, night.cool.alpha)
        for (minute in listOf(359.9f, 360f, 1260f, 1380f, 1439.9f)) {
            assertEquals(night, screensaverAppearanceAt(minute).ambient)
        }
    }

    @Test
    fun dawnBrightensAndEveningGraduallyDims() {
        val dawn = screensaverAppearanceAt(400f).ambient.base.luminance()
        val morning = screensaverAppearanceAt(510f).ambient.base.luminance()
        val lateEvening = screensaverAppearanceAt(1170f).ambient.base.luminance()
        val evening = screensaverAppearanceAt(1110f).ambient.base.luminance()
        assertTrue(dawn > 0f && morning > dawn)
        assertTrue(lateEvening > 0f && evening > lateEvening)
    }
}
