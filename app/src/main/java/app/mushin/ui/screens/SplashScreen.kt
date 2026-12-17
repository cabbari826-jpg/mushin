package app.mushin.ui.screens

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import app.mushin.R
import app.mushin.ui.components.goo
import app.mushin.ui.components.tap
import app.mushin.ui.theme.Mu
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val W = 390f
private const val KS = 230f
private const val KT = 120f
private const val T1 = 2.8f
private const val T2 = 4.5f
private const val T3 = 6.0f
private val Colors = intArrayOf(0xFFF55549.toInt(), 0xFFF5D849.toInt(), 0xFF5FA6ED.toInt())

private class Glyphs(val kanji: Path, val word: Path, val parts: List<Path>)

/**
 * Prototype screen 0. Three drops (red, yellow, blue) fly in, stretched by speed, spiral to the
 * centre axis and melt into 無心 (Klee One); the colour lives behind the glyphs, then flows down
 * into the word "mushin" while the kanji stay white. [time] fixes the clock for screenshots.
 */
@Composable
fun SplashScreen(time: Float? = null, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val glyphs = remember {
        val klee = ResourcesCompat.getFont(ctx, R.font.klee_one_kanji) ?: Typeface.SERIF
        val manrope = ResourcesCompat.getFont(ctx, R.font.manrope) ?: Typeface.DEFAULT
        val kp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = klee; textSize = KS; textAlign = Paint.Align.CENTER }
        val kanji = Path()
        for ((i, ch) in listOf("無", "心").withIndex()) {
            val fm = kp.fontMetrics
            val base = KT + KS * (.5f + i) - (fm.ascent + fm.descent) / 2
            val p = Path(); kp.getTextPath(ch, 0, 1, W / 2, base, p); kanji.addPath(p)
        }
        val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = manrope; textSize = 64f; textAlign = Paint.Align.CENTER; fontVariationSettings = "'wght' 800"; letterSpacing = -1f / 64f }
        val word = Path().also { val fm = wp.fontMetrics; wp.getTextPath("mushin", 0, 6, W / 2, 680f - (fm.ascent + fm.descent) / 2, it) }
        val anchors = listOf(KT + KS * .35f, KT + KS * .92f, KT + KS * 1.5f)
        fun circle(i: Int) = Path().apply { addCircle(W / 2, anchors[i], if (i == 1) 120f else 150f, Path.Direction.CW) }
        val parts = (0..2).map { i ->
            val p = circle(i)
            for (j in i + 1..2) p.op(circle(j), Path.Op.DIFFERENCE)
            p.op(kanji, Path.Op.INTERSECT); p
        }
        Glyphs(kanji, word, parts)
    }
    var t by remember { mutableFloatStateOf(time ?: 0f) }
    if (time == null) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (t < T3 + 1.6f) { t = (withFrameNanos { it } - start) / 1e9f }
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Mu.Black).tap("Mushin, нажми, чтобы начать", onClick = onDone)) {
        Canvas(Modifier.fillMaxSize()) { fit { back(glyphs, t) } }
        Canvas(Modifier.fillMaxSize().goo(1.dp, 14f, -6.5f)) { fit { drops(glyphs, t) } }
    }
}

private inline fun DrawScope.fit(block: android.graphics.Canvas.() -> Unit) {
    val s = min(size.width / W, size.height / 844f)
    val c = drawContext.canvas.nativeCanvas
    c.save(); c.translate((size.width - W * s) / 2, (size.height - 844f * s) / 2); c.scale(s, s); c.block(); c.restore()
}

private fun clamp(v: Float) = v.coerceIn(0f, 1f)
private fun io(v: Float) = if (v < .5f) 4 * v * v * v else 1 - (-2 * v + 2).pow(3) / 2
private fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k

private fun anchors(t: Float): List<Pair<Float, Float>> {
    val cx = W / 2
    val kA = listOf(cx to KT + KS * .35f, cx to KT + KS * .92f, cx to KT + KS * 1.5f)
    val wA = listOf(cx - 95 to 680f, cx to 680f, cx + 95 to 680f)
    val m = io(clamp((t - T2) / (T3 - T2)))
    val wa = clamp((t - T2) / 1.2f)
    return kA.mapIndexed { i, a ->
        val s = lerp(26f, 22f, m)
        lerp(a.first, wA[i].first, m) + sin(t * 1.1f + i * 2.1f) * s * wa to lerp(a.second, wA[i].second, m) + cos(t * .9f + i * 1.7f) * s * wa
    }
}

/** White kanji and the colour field behind the glyph masks. */
private fun android.graphics.Canvas.back(g: Glyphs, t: Float) {
    val white = clamp((t - T2) / .9f)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    if (white > 0) { p.color = 0xFFFFFFFF.toInt(); p.alpha = (white * 255).toInt(); drawPath(g.kanji, p) }
    if (t >= T2) {
        val m = io(clamp((t - T2) / (T3 - T2)))
        save()
        val mask = Path(g.kanji).apply { addPath(g.word) }
        clipPath(mask)
        anchors(t).forEachIndexed { i, (x, y) ->
            p.color = Colors[i]; p.alpha = 255
            drawCircle(x, y, if (i == 1) lerp(120f, 88f, m) else lerp(150f, 88f, m), p)
        }
        restore()
    }
}

private data class Look(val r: Float, val asp: Float, val wf: Float, val wa: Float, val sm: Float, val tl: Float)
private val Looks = listOf(Look(50f, 1.12f, 4.2f, .05f, .5f, 1f), Look(24f, .95f, 9.5f, .07f, .3f, .7f), Look(38f, .86f, 6f, .04f, .6f, 1.25f))

/** Slime drops flying in a spiral, melting into their part of the glyph. */
private fun android.graphics.Canvas.drops(g: Glyphs, t: Float) {
    if (t >= T2) return
    val a = anchors(t)
    fun pos(i: Int, p: Float): Pair<Float, Float> {
        val e = (1 - cos(PI.toFloat() * p)) / 2
        val r = lerp(520f, 0f, e); val th = i * 2.09f + .6f + e * PI.toFloat() * 2.2f
        return a[i].first + cos(th) * r to a[i].second + sin(th) * r * 1.25f
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0..2) {
        val p = clamp((t - i * .15f) / T1)
        val k = io(clamp((t - (T1 + i * .15f)) / 1.15f))
        val blur = 3 * (1 - k) + sin(PI.toFloat() * k) * 16
        paint.maskFilter = if (blur > .5f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
        paint.color = Colors[i]
        if (k < 1) {
            val L = Looks[i]
            val (x, y) = pos(i, p); val (x0, y0) = pos(i, max(0f, p - .016f / T1))
            val sp = hypot(x - x0, y - y0); val ang = atan2(y - y0, x - x0)
            val st = (if (p >= 1) 1f else 1 + min(L.sm, sp / 28)) + sin(t * L.wf + i * 2) * L.wa
            val r = L.r * (1 + sin(t * L.wf * .6f + i) * L.wa) * (1 + k * .6f)
            val w = r * L.asp / sqrt(st); val tail = -r * (.15f + st * L.tl)
            val bump = 1 + sin(t * L.wf * 1.3f + i * 3) * L.wa * 1.5f
            val path = Path().apply {
                moveTo(0f, -w)
                cubicTo(r * .56f, -w * bump, r * 1.02f, -w * .55f, r * 1.02f, 0f)
                cubicTo(r * 1.02f, w * .55f, r * .56f, w, 0f, w)
                cubicTo(tail * .45f, w * (2 - bump), tail, w * .62f, tail, 0f)
                cubicTo(tail, -w * .62f, tail * .45f, -w, 0f, -w)
                close()
            }
            save(); translate(x, y); rotate(Math.toDegrees(ang.toDouble()).toFloat())
            paint.alpha = ((1 - k) * 255).toInt(); drawPath(path, paint); restore()
        }
        if (k > 0) { paint.alpha = (k * 255).toInt(); drawPath(g.parts[i], paint) }
    }
}
