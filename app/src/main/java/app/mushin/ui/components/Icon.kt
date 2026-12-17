package app.mushin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The prototype's inline stroke icons (24×24 viewBox), drawn from the same SVG path data.
 * `rect`/`circle` elements are written as path data.
 */
@Composable
fun SvgIcon(
    d: String,
    size: Dp = 24.dp,
    color: Color = Color.White,
    strokeWidth: Float = 1.8f,
    round: Boolean = true,
    filled: Boolean = false,
    viewBox: Float = 24f,
    modifier: Modifier = Modifier,
) {
    val path = remember(d) { PathParser().parsePathString(d).toPath() }
    Canvas(modifier.size(size)) {
        val s = this.size.width / viewBox
        scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(
                path, color,
                style = if (filled) Fill else Stroke(
                    width = strokeWidth,
                    cap = if (round) StrokeCap.Round else StrokeCap.Butt,
                    join = if (round) StrokeJoin.Round else StrokeJoin.Miter,
                ),
            )
        }
    }
}

fun circle(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"
fun rect(x: Float, y: Float, w: Float, h: Float, rx: Float) =
    "M${x + rx},$y h${w - 2 * rx} a$rx,$rx 0 0 1 $rx,$rx v${h - 2 * rx} a$rx,$rx 0 0 1 ${-rx},$rx h${-(w - 2 * rx)} a$rx,$rx 0 0 1 ${-rx},${-rx} v${-(h - 2 * rx)} a$rx,$rx 0 0 1 $rx,${-rx}z"

/** Icon path data copied from the prototype. */
object Ic {
    val Plus = "M12 5v14M5 12h14"
    val Pen = "M4 20l4-1 10.5-10.5a2.1 2.1 0 0 0-3-3L5 16z"
    val Mic = rect(9f, 3f, 6f, 12f, 3f) + "M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21"
    val Close = "M6 6l12 12M18 6L6 18"
    val Back = "M15 5l-7 7 7 7"
    val Sparkle = "M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"
    val TabNow = circle(12f, 12f, 8f) + circle(12f, 12f, 3f)
    val TabDiary = rect(5f, 3.5f, 14f, 17f, 4f) + "M9 8.5h6M9 12h6M9 15.5h3.5"
    val TabRead = "M3.5 6.5c3-1.5 6-1.5 8.5.5v12c-2.5-2-5.5-2-8.5-.5zM20.5 6.5c-3-1.5-6-1.5-8.5.5v12c2.5-2 5.5-2 8.5-.5z"
    val TabMe = circle(12f, 8.5f, 3.8f) + "M4.5 20c1.4-3.6 4.2-5.4 7.5-5.4s6.1 1.8 7.5 5.4"
    val Search = circle(11f, 11f, 6.5f) + "M16 16l4.5 4.5"
}
