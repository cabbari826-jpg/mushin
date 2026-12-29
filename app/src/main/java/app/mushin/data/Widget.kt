package app.mushin.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sin

/** What the home-screen widget shows: today's feelings (biggest size per name) and how many entries. */
object WidgetData {
    data class Today(val felt: List<Felt>, val count: Int)

    fun today(entries: List<Entry>, day: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Today {
        val list = entries.filter { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() == day }
        val felt = list.flatMap { it.felt }.groupBy { it.name }.map { (_, v) -> v.maxBy { it.intensity } }
            .sortedByDescending { it.intensity }.take(4)
        return Today(felt, list.size)
    }

    fun title(t: Today) = I18n.tr(if (t.count == 0) "Как ты сейчас?" else "Сегодня")

    fun subtitle(t: Today): String = when {
        t.count == 0 -> I18n.tr("Пара слов, и капли покажут день")
        t.felt.isEmpty() -> I18n.tr("${t.count} ${Wrapped.countWord(t.count)} сегодня")
        else -> t.felt.take(3).joinToString(", ") { I18n.tr(it.name) }
    }

    fun count(t: Today): String = if (t.count == 0) "" else I18n.tr("${t.count} ${Wrapped.countWord(t.count)} сегодня")

    /** Soft opaque drops: size = intensity, the biggest in the middle, the rest around it. Grey when the day is empty. */
    fun drops(t: Today, px: Int): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val items: List<Pair<Int, Float>> = if (t.felt.isEmpty())
            listOf(0xFF48484A.toInt() to .62f, 0xFF3A3A3C.toInt() to .44f, 0xFF2C2C2E.toInt() to .34f)
        else t.felt.map { Emotions.color(it.name).toArgb() to (.34f + .34f * it.intensity.coerceIn(1, 100) / 100f) }
        val unit = px / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = px / 2f; val cy = px / 2f
        // the biggest first, at the centre; others sit on a ring, touching it
        val first = items.first().second * unit * .62f
        val spots = items.mapIndexed { i, (col, s) ->
            val r = s * unit * .62f
            if (i == 0) Triple(cx, cy, r) to col
            else {
                val a = Math.toRadians(-40.0 + (i - 1) * 125.0)
                val d = (first + r) * .78f
                Triple(cx + (d * cos(a)).toFloat(), cy + (d * sin(a)).toFloat(), r) to col
            }
        }
        // centre the cluster by its bounds and fit it inside the bitmap
        val l = spots.minOf { it.first.first - it.first.third }; val r = spots.maxOf { it.first.first + it.first.third }
        val t0 = spots.minOf { it.first.second - it.first.third }; val b = spots.maxOf { it.first.second + it.first.third }
        val k = minOf(1.25f, px * .94f / maxOf(r - l, b - t0))
        val mx = (l + r) / 2; val my = (t0 + b) / 2
        spots.reversed().forEach { (p, col) ->
            val x = cx + (p.first - mx) * k; val y = cy + (p.second - my) * k; val rr = p.third * k
            paint.shader = RadialGradient(x - rr * .3f, y - rr * .35f, rr * 1.5f, intArrayOf(lighten(col), col, darken(col)), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(x, y, rr, paint)
        }
        return bmp
    }

    /** Last 7 days ending today: for each day its feelings (biggest per name, strongest first). */
    fun week(entries: List<Entry>, day: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<Pair<LocalDate, List<Felt>>> =
        (6 downTo 0).map { day.minusDays(it.toLong()) }.map { d -> d to today(entries, d, zone).felt }

    /** «Тревога · сильно» lines for the big widget. */
    fun lines(t: Today): List<String> = t.felt.take(3).map { I18n.tr(it.name) + " · " + I18n.tr(Emotions.word(it.intensity)) }

    /** The week strip: one drop per day (its strongest colour, a smaller second one beside), an empty ring for a day without entries. */
    fun weekStrip(week: List<Pair<LocalDate, List<Felt>>>, w: Int, h: Int, font: android.graphics.Typeface?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val col = w / 7f
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = h * .2f; textAlign = Paint.Align.CENTER; typeface = font }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = h * .025f; color = 0x33FFFFFF }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val names = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        val cy = h * .36f; val maxR = minOf(col * .42f, h * .32f)
        week.forEachIndexed { i, (d, felt) ->
            val x = col * i + col / 2
            if (felt.isEmpty()) c.drawCircle(x, cy, maxR * .45f, ring)
            else {
                felt.getOrNull(1)?.let { f ->
                    val r = maxR * (.3f + .25f * f.intensity / 100f); val cc = Emotions.color(f.name).toArgb()
                    fill.shader = RadialGradient(x + maxR * .45f - r * .3f, cy + maxR * .35f - r * .35f, r * 1.5f, intArrayOf(lighten(cc), cc, darken(cc)), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)
                    c.drawCircle(x + maxR * .45f, cy + maxR * .35f, r, fill)
                }
                val f = felt[0]; val r = maxR * (.5f + .5f * f.intensity / 100f); val cc = Emotions.color(f.name).toArgb()
                fill.shader = RadialGradient(x - r * .3f, cy - r * .35f, r * 1.5f, intArrayOf(lighten(cc), cc, darken(cc)), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)
                c.drawCircle(x, cy, r, fill)
            }
            val last = i == week.lastIndex
            label.color = if (last) 0xFFFFFFFF.toInt() else 0x80FFFFFF.toInt()
            label.isFakeBoldText = last
            c.drawText(I18n.tr(names[d.dayOfWeek.value - 1]), x, h * .93f, label)
        }
        return bmp
    }

    private fun mix(c: Int, to: Int, f: Float): Int {
        fun ch(s: Int) = (((c shr s) and 255) * (1 - f) + ((to shr s) and 255) * f).toInt() shl s
        return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
    }
    private fun lighten(c: Int) = mix(c, 0xFFFFFF, .14f)
    private fun darken(c: Int) = mix(c, 0x000000, .10f)
}
