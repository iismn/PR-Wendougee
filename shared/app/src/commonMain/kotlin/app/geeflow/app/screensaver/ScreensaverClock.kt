package app.geeflow.app.screensaver

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.geeflow.ui.components.DotMatrixClock
import geeflow.shared.app.generated.resources.Res
import geeflow.shared.app.generated.resources.screensaver_am
import geeflow.shared.app.generated.resources.screensaver_pm
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AnalogScreensaverClock(time: LocalDateTime, ink: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.clearAndSetSemantics { contentDescription = time.clockLabel() }) {
        val x = maxWidth
        val numberStyle = MaterialTheme.typography.displayLarge.copy(
            fontSize = (x.value * .205f).sp, lineHeight = (x.value * .22f).sp, fontWeight = FontWeight.Medium,
        )
        val topBottom = x * .115f
        val leftRight = x * .123f
        Text("12", Modifier.align(Alignment.TopCenter).padding(top = topBottom), color = ink, style = numberStyle)
        Text("3", Modifier.align(Alignment.CenterEnd).padding(end = leftRight), color = ink, style = numberStyle)
        Text("6", Modifier.align(Alignment.BottomCenter).padding(bottom = topBottom), color = ink, style = numberStyle)
        Text("9", Modifier.align(Alignment.CenterStart).padding(start = leftRight), color = ink, style = numberStyle)

        Canvas(Modifier.matchParentSize()) {
            val diameter = size.minDimension
            val radius = diameter * .476f
            drawCircle(ink.copy(alpha = .10f), radius = radius * 1.01f, style = Stroke(1.dp.toPx()))
            repeat(60) { index ->
                val major = index % 5 == 0
                val turn = index / 60f
                drawLine(
                    ink.copy(alpha = if (major) .49f else .27f),
                    center + clockVector(turn, radius * if (major) .936f else .962f),
                    center + clockVector(turn, radius * .988f),
                    strokeWidth = (if (major) 1.8.dp else 1.25.dp).toPx(),
                    cap = StrokeCap.Round,
                )
            }
            val minute = time.minute + time.second / 60f
            val handColor = if (ink.luminance() < .18f) Color(0xFFFFFAE9) else ink
            val hourTip = center + clockVector((time.hour % 12 + minute / 60f) / 12f, diameter * .25f)
            val minuteTip = center + clockVector(minute / 60f, diameter * .371f)
            val handWidth = diameter * .012f
            drawLine(Color.Black.copy(alpha = .28f), center, hourTip, handWidth * 1.3f, StrokeCap.Round)
            drawLine(Color.Black.copy(alpha = .28f), center, minuteTip, handWidth * 1.15f, StrokeCap.Round)
            drawLine(handColor, center, hourTip, handWidth, StrokeCap.Round)
            drawLine(handColor, center, minuteTip, handWidth * .78f, StrokeCap.Round)
            drawCircle(handColor, diameter * .012f)
        }
    }
}

@Composable
internal fun DotScreensaverClock(time: LocalDateTime, ink: Color, modifier: Modifier = Modifier) {
    val formatted = time.clockLabel()
    val parsed = remember(formatted) { parseScreensaverTime(formatted) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        DotMatrixClock(
            parsed.digits, formatted, Modifier.fillMaxWidth().testTag("clock-digits"),
            color = ink, glowColor = ink,
        )
        Spacer(Modifier.height(14.dp).testTag("clock-period-gap"))
        Text(
            stringResource(if (parsed.isAm) Res.string.screensaver_am else Res.string.screensaver_pm),
            color = ink, style = MaterialTheme.typography.labelMedium, modifier = Modifier.testTag("clock-period"),
        )
    }
}

private fun LocalDateTime.clockLabel() =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

private fun clockVector(turn: Float, radius: Float): Offset {
    val angle = (turn - .25f) * (2 * PI)
    return Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
}
