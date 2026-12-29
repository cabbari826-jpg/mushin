package app.mushin.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * CSS `border-radius: a% b% c% d% / e% f% g% h%` as a Compose shape: four elliptical corners,
 * horizontal radii as a share of the width, vertical radii as a share of the height.
 * Order: top-left, top-right, bottom-right, bottom-left (as in CSS).
 */
class BlobShape(private val r: FloatArray) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = Outline.Generic(Path().also { addTo(it, size) })

    /** Adds the drop to [p], so an animation can reuse one path for all its frames. */
    fun addTo(p: Path, size: Size) {
        val w = size.width; val h = size.height
        // CSS scales radii down when adjacent ones add up past 100%.
        var f = 1f
        fun fit(a: Float, b: Float) { if (a + b > 100f) f = minOf(f, 100f / (a + b)) }
        fit(r[0], r[1]); fit(r[3], r[2]); fit(r[4], r[7]); fit(r[5], r[6])
        val tlx = r[0] * f / 100 * w; val trx = r[1] * f / 100 * w; val brx = r[2] * f / 100 * w; val blx = r[3] * f / 100 * w
        val tly = r[4] * f / 100 * h; val try_ = r[5] * f / 100 * h; val bry = r[6] * f / 100 * h; val bly = r[7] * f / 100 * h
        val k = 0.5522848f
        p.apply {
            moveTo(tlx, 0f)
            lineTo(w - trx, 0f)
            cubicTo(w - trx + trx * k, 0f, w, try_ - try_ * k, w, try_)
            lineTo(w, h - bry)
            cubicTo(w, h - bry + bry * k, w - brx + brx * k, h, w - brx, h)
            lineTo(blx, h)
            cubicTo(blx - blx * k, h, 0f, h - bly + bly * k, 0f, h - bly)
            lineTo(0f, tly)
            cubicTo(0f, tly - tly * k, tlx - tlx * k, 0f, tlx, 0f)
            close()
        }
    }
}

/** The prototype's `@keyframes morph`. */
private val MorphFrames = arrayOf(
    floatArrayOf(58f, 42f, 47f, 53f, 45f, 55f, 45f, 55f),
    floatArrayOf(42f, 58f, 63f, 37f, 58f, 41f, 59f, 42f),
    floatArrayOf(50f, 50f, 38f, 62f, 38f, 62f, 50f, 50f),
    floatArrayOf(63f, 37f, 52f, 48f, 52f, 46f, 54f, 48f),
)

/** CSS `ease-in-out` = cubic-bezier(.42,0,.58,1). */
val CssEaseInOut = androidx.compose.animation.core.CubicBezierEasing(.42f, 0f, .58f, 1f)

fun morphAt(phase: Float): BlobShape {
    // 0..1 across the four 25% segments, ease-in-out inside each (CSS applies timing per keyframe).
    val seg = (phase * 4).coerceIn(0f, 3.9999f)
    val i = seg.toInt(); val t = CssEaseInOut.transform(seg - i)
    val a = MorphFrames[i]; val b = MorphFrames[(i + 1) % 4]
    return BlobShape(FloatArray(8) { a[it] + (b[it] - a[it]) * t })
}

/** `animation: morph <seconds>s ease-in-out infinite` */
@Composable
fun rememberMorph(seconds: Float): State<Float> =
    rememberInfiniteTransition(label = "morph").animateFloat(
        0f, 1f, infiniteRepeatable(tween((seconds * 1000).toInt(), easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )

@Suppress("unused") private val keepEasing = FastOutSlowInEasing
@Suppress("unused") private val keepRect = Rect.Zero
