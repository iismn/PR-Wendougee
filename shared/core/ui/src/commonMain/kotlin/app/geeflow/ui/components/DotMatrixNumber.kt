package app.geeflow.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt

/** The horizontal position of a decimal point in the measured number. */
val DotMatrixDecimalAnchor = VerticalAlignmentLine(::minOf)

/** Seven-row dot digits, drawn at the requested height rather than relying on a system font. */
@Composable
fun DotMatrixNumber(value: Int, color: Color, modifier: Modifier = Modifier, glowColor: Color = color) =
    DotMatrixNumber(value.toString(), color, modifier, glowColor)

/** [minimumIntegerDigits] reserves leading space so decimal glyphs can keep a fixed anchor. */
@Composable
fun DotMatrixNumber(
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    glowColor: Color = color,
    minimumIntegerDigits: Int = 1,
) {
    DotMatrix(value, value, color, glowColor, clock = false, modifier = modifier, minimumIntegerDigits = minimumIntegerDigits)
}

@Composable
fun DotMatrixClock(
    value: String,
    spokenTime: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = .92f),
    glowColor: Color = Color.White,
) {
    DotMatrix(value, spokenTime, color, glowColor, clock = true, modifier = modifier)
}

@Composable
private fun DotMatrix(
    value: String,
    label: String,
    color: Color,
    glowColor: Color,
    clock: Boolean,
    modifier: Modifier,
    minimumIntegerDigits: Int = 1,
) {
    val matrix = remember(value, clock, minimumIntegerDigits) { dotMatrix(value, clock, minimumIntegerDigits) }
    val previous = remember { mutableStateOf(matrix) }
    val pulse = remember { mutableStateOf<DotPulse?>(null) }
    val progress = remember { mutableFloatStateOf(1f) }

    LaunchedEffect(matrix) {
        val newDots = matrix.dots - previous.value.dots
        previous.value = matrix
        pulse.value = null
        if (newDots.isEmpty()) return@LaunchedEffect

        // The glyph is always drawn from the current value. Only its halo animates.
        progress.floatValue = 0f
        pulse.value = DotPulse(matrix, newDots)
        animate(0f, 1f, animationSpec = tween(140, easing = LinearEasing)) { fraction, _ ->
            progress.floatValue = fraction
        }
        pulse.value = null
    }

    val padding = if (clock) 4 else 0
    val width = matrix.columns + padding
    val height = 7 + padding
    Spacer(
        modifier.aspectRatio(width.toFloat() / height, matchHeightConstraintsFirst = !clock)
            .semantics { contentDescription = label }
            .then(matrix.decimalColumn?.let { column ->
                Modifier.layout { measurable, constraints ->
                    val number = measurable.measure(constraints)
                    val pitch = minOf(number.width.toFloat() / width, number.height.toFloat() / height)
                    val anchor = (number.width / 2f + column * pitch).roundToInt()
                    layout(number.width, number.height, mapOf(DotMatrixDecimalAnchor to anchor)) {
                        number.place(0, 0)
                    }
                }
            } ?: Modifier)
            .drawWithCache {
                val pitch = minOf(size.width / width, size.height / height)
                val radius = pitch * if (clock) .16f else .22f
                val halo = radius * 5f
                val lights = matrix.dots.map { dot ->
                    val center = Offset(
                        size.width / 2f + dot.column * pitch,
                        size.height / 2f + (dot.row - 3) * pitch,
                    )
                    val horizontal = (dot.column + matrix.columns / 2).toFloat() / (matrix.columns - 1).coerceAtLeast(1)
                    DotLight(
                        dot, center,
                        delay = .24f * horizontal.coerceIn(0f, 1f) + .12f * dot.row / 6f,
                        outerGlow = Brush.radialGradient(
                            0f to glowColor.copy(alpha = if (clock) .36f else .46f),
                            .3f to glowColor.copy(alpha = if (clock) .16f else .20f),
                            1f to Color.Transparent,
                            center = center, radius = halo,
                        ),
                        innerGlow = Brush.radialGradient(
                            listOf(glowColor.copy(alpha = if (clock) .58f else .82f), Color.Transparent),
                            center, radius * 2f,
                        ),
                    )
                }

                onDrawBehind {
                    val activePulse = pulse.value?.takeIf { it.matrix == matrix }
                    val fraction = progress.floatValue
                    for (light in lights) {
                        val accent = if (activePulse != null && light.dot in activePulse.dots) {
                            val phase = ((fraction - light.delay) / (1f - light.delay)).coerceIn(0f, 1f)
                            4f * phase * (1f - phase)
                        } else 0f
                        val glowAlpha = .61f + .39f * accent
                        drawCircle(light.outerGlow, halo, light.center, alpha = glowAlpha)
                        drawCircle(light.innerGlow, radius * 2f, light.center, alpha = glowAlpha)
                        drawCircle(color, radius, light.center)
                    }
                }
            },
    )
}

private data class DotCell(val column: Int, val row: Int)

private data class DotLayout(val columns: Int, val dots: Set<DotCell>, val decimalColumn: Int?)

private data class DotPulse(val matrix: DotLayout, val dots: Set<DotCell>)

private data class DotLight(
    val dot: DotCell,
    val center: Offset,
    val delay: Float,
    val outerGlow: Brush,
    val innerGlow: Brush,
)

private fun dotMatrix(value: String, clock: Boolean, minimumIntegerDigits: Int): DotLayout {
    val glyphs = value.mapNotNull { character ->
        when (character) {
            '.' -> DotPoint.takeUnless { clock }
            ':' -> DotColon.takeIf { clock }
            '-' -> if (clock) DotDash else DotMinus
            ' ' -> DotSpace.takeUnless { clock }
            else -> character.digitToIntOrNull()?.let(DotDigits::get)
        }
    }
    val leadingColumns = if (!clock && '.' in value) {
        val integerDigits = value.substringBefore('.').count(Char::isDigit)
        (minimumIntegerDigits - integerDigits).coerceAtLeast(0) * (DotDigits.first().first().length + 1)
    } else 0
    val columns = (glyphs.sumOf { it.first().length } + glyphs.size - 1 + leadingColumns).coerceAtLeast(1)
    var decimalColumn: Int? = null
    val dots = buildSet {
        var x = -columns / 2 + leadingColumns
        for (glyph in glyphs) {
            if (glyph === DotPoint && decimalColumn == null) decimalColumn = x
            glyph.forEachIndexed { row, cells ->
                cells.forEachIndexed { column, cell ->
                    if (cell == '1') add(DotCell(x + column, row))
                }
            }
            x += glyph.first().length + 1
        }
    }
    return DotLayout(columns, dots, decimalColumn)
}

private val DotColon = listOf("0", "0", "1", "0", "1", "0", "0")
private val DotDash = listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000")
private val DotPoint = listOf("0", "0", "0", "0", "0", "0", "1")
private val DotMinus = listOf("000", "000", "000", "111", "000", "000", "000")
private val DotSpace = List(7) { "0" }

private val DotDigits = listOf(
    listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    listOf("11111", "10000", "10000", "11110", "00001", "00001", "11110"),
    listOf("01110", "10000", "10000", "11110", "10001", "10001", "01110"),
    listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    listOf("01110", "10001", "10001", "01111", "00001", "00001", "01110"),
)
