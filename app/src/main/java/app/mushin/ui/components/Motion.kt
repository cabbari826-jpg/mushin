package app.mushin.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A looping 0..1 clock: `animation: x <seconds>s linear infinite` (reverse plays it backwards).
 * It is a function on purpose: call it only while drawing or in a graphicsLayer / offset block. A clock read
 * while composing rebuilds the whole screen on every frame, which is what made the app stutter before 0.6.1.
 */
@Composable
fun loop(seconds: Float, reverse: Boolean = false): () -> Float {
    val t = rememberInfiniteTransition(label = "loop").animateFloat(
        0f, 1f, infiniteRepeatable(tween((seconds * 1000).toInt().coerceAtLeast(1), easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    return remember(t, reverse) { if (reverse) { { 1f - t.value } } else { { t.value } } }
}

/**
 * Grows by one each frame up to [max]. A long screen builds its lower sections with it one after another, so
 * opening a tab never has to build everything in a single frame. It is over before the fade-in ends.
 */
@Composable
fun rememberSteps(max: Int): Int {
    var n by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(Unit) { while (n < max) { androidx.compose.runtime.withFrameNanos { }; n++ } }
    return n
}

/**
 * CSS keyframes of `transform: translate(x,y) [scale(s)]` with ease-in-out between frames.
 * [stops] are the keyframe percentages (0..1), [frames] the values: x, y in px and an optional scale.
 */
fun keyframes(t: Float, stops: FloatArray, frames: Array<FloatArray>): FloatArray {
    var i = 0
    while (i < stops.size - 2 && t > stops[i + 1]) i++
    val span = stops[i + 1] - stops[i]
    val local = if (span <= 0f) 1f else CssEaseInOut.transform(((t - stops[i]) / span).coerceIn(0f, 1f))
    val a = frames[i]; val b = frames[i + 1]
    return FloatArray(a.size) { a[it] + (b[it] - a[it]) * local }
}

/** The prototype's orbit paths (o1, o2, o3) used by blobs after an entry. */
object Orbits {
    private val stops = floatArrayOf(0f, .33f, .66f, 1f)
    val o1 = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(70f, 40f), floatArrayOf(-20f, 80f), floatArrayOf(0f, 0f))
    val o2 = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(-80f, 30f), floatArrayOf(-30f, -50f), floatArrayOf(0f, 0f))
    val o3 = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(40f, -70f), floatArrayOf(80f, 10f), floatArrayOf(0f, 0f))
    val bob = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(6f, -9f), floatArrayOf(-7f, 5f), floatArrayOf(0f, 0f))
    fun at(t: Float, path: Array<FloatArray>) = keyframes(t, stops, path).let { Offset(it[0], it[1]) }
}

/**
 * SVG "goo" filter: feGaussianBlur(stdDeviation) then alpha × mul + add, so touching blobs
 * merge like lava-lamp wax. Android 12+; older phones simply show the blobs unmerged.
 */
fun Modifier.goo(stdDeviation: Dp, mul: Float, add: Float): Modifier =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) this else this.graphicsLayer {
        val r = stdDeviation.toPx()
        val m = ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, mul, add * 255f,
        ))
        renderEffect = RenderEffect.createColorFilterEffect(
            ColorMatrixColorFilter(m), RenderEffect.createBlurEffect(r, r, Shader.TileMode.DECAL),
        ).asComposeRenderEffect()
        // the blur spreads outside the bounds; keep it visible
        clip = false
    }

/** One morphing blob: `background: color; animation: morph <seconds>s ease-in-out infinite`. */
@Composable
fun Blob(color: Color, size: Dp, seconds: Float, modifier: Modifier = Modifier, reverse: Boolean = false) {
    val phase = loop(seconds, reverse)
    val path = remember { Path() }
    Canvas(modifier.size(size)) {
        path.rewind(); morphAt(phase()).addTo(path, this.size)
        drawPath(path, color)
    }
}

@Composable
fun pxToDp(px: Float): Dp = with(LocalDensity.current) { px.dp }

/**
 * A disc of [color] with CSS `filter: blur(sigma)`: drawn as a radial gradient that follows the
 * Gaussian falloff of a blurred disc, so it looks the same on every phone (and in screenshots).
 * The glow is centred in this element and may spill outside it.
 */
fun Modifier.softDisc(color: Color, radius: Dp, sigma: Dp, alpha: Float = 1f): Modifier = this.drawWithCache {
    val r = radius.toPx(); val s = sigma.toPx(); val outer = r + 2.5f * s
    fun a(d: Float): Float {
        // ≈ 0.5·erfc((d − r)/(σ√2)) for a large disc
        val x = (d - r) / (s * 1.41421f)
        val t = 1f / (1f + 0.3275911f * kotlin.math.abs(x))
        val erf = 1f - (((((1.061405429f * t - 1.453152027f) * t) + 1.421413741f) * t - 0.284496736f) * t + 0.254829592f) * t * kotlin.math.exp(-x * x)
        return (0.5f * (1f - if (x >= 0) erf else -erf)).coerceIn(0f, 1f)
    }
    val stops = (0..12).map { i -> val d = outer * i / 12f; (d / outer) to color.copy(alpha = color.alpha * alpha * a(d)) }.toTypedArray()
    val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
    val brush = androidx.compose.ui.graphics.Brush.radialGradient(*stops, center = center, radius = outer)
    onDrawBehind { drawCircle(brush, outer, center) }
}
