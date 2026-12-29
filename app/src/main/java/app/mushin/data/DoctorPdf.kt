package app.mushin.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Draws a [DoctorReport] on A4 pages: dark text on white, made to be printed. Everything happens on the phone. */
class DoctorPdf(ctx: Context, private val r: DoctorReport) {
    companion object {
        const val W = 595; const val H = 842
        private const val L = 44f; private const val R = 551f; private const val TOP = 44f; private const val BOTTOM = 790f
        private val Ink = Color.rgb(24, 24, 28); private val Dim = Color.rgb(96, 96, 104); private val Rule = Color.rgb(222, 222, 228)
        private val Mood = Color.rgb(46, 112, 196); private val Tension = Color.rgb(168, 52, 180); private val SleepC = Color.rgb(92, 122, 156); private val Mark = Color.rgb(196, 92, 20)

        /** Writes the PDF into the app's private share folder; the previous one is deleted. Nothing is sent. */
        fun write(ctx: Context, r: DoctorReport): File {
            val dir = File(ctx.cacheDir, "share/doctor").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val doc = PdfDocument()
            var page: PdfDocument.Page? = null
            DoctorPdf(ctx, r).draw({ n -> doc.startPage(PdfDocument.PageInfo.Builder(W, H, n).create()).also { page = it }.canvas }, { doc.finishPage(page) })
            val f = File(dir, "mushin-${r.to}.pdf")
            try { f.outputStream().use { doc.writeTo(it) } } finally { doc.close() }
            return f
        }
    }

    private val tr = I18n::tr
    private val base: Typeface = runCatching { ResourcesCompat.getFont(ctx, app.mushin.R.font.manrope) }.getOrNull() ?: Typeface.SANS_SERIF
    private fun tp(size: Float, weight: Int = 450, color: Int = Ink) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = base; fontVariationSettings = "'wght' $weight"; textSize = size; this.color = color }

    private lateinit var begin: (Int) -> Canvas
    private lateinit var end: () -> Unit
    private var c: Canvas? = null
    private var y = TOP
    private var n = 0
    private var total = 0

    /** Draws every page; the first pass only counts them for «1 / 3». Returns the number of pages. */
    fun draw(begin: (Int) -> Canvas, end: () -> Unit): Int {
        val blank = android.graphics.Picture()
        this.begin = { blank.beginRecording(W, H) }; this.end = { blank.endRecording() }
        total = 0; body(); total = n
        this.begin = begin; this.end = end; body()
        return n
    }

    private fun newPage() { closePage(); n++; c = begin(n); y = TOP }
    private fun closePage() {
        val cv = c ?: return
        cv.drawText(tr("Наблюдения из дневника Mushin, не диагноз."), L, 818f, tp(8.5f, 450, Dim))
        val s = "$n / $total"; val p = tp(8.5f, 600, Dim); cv.drawText(s, R - p.measureText(s), 818f, p)
        end(); c = null
    }
    private fun need(h: Float) { if (y + h > BOTTOM) newPage() }

    private fun layout(s: String, p: TextPaint, w: Float) = StaticLayout.Builder.obtain(s, 0, s.length, p, w.toInt()).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.28f).setIncludePad(false).build()

    /** Text that may run over to the next page, line by line. */
    private fun text(s: String, p: TextPaint, x: Float = L, w: Float = R - L, after: Float = 6f) {
        val l = layout(s, p, w)
        var line = 0
        while (line < l.lineCount) {
            need((l.getLineBottom(line) - l.getLineTop(line)).toFloat())
            var last = line
            while (last + 1 < l.lineCount && y + l.getLineBottom(last + 1) - l.getLineTop(line) <= BOTTOM) last++
            val top = l.getLineTop(line).toFloat(); val h = l.getLineBottom(last) - top
            val cv = c!!
            cv.save(); cv.translate(x, y - top); cv.clipRect(-2f, top, w + 2f, top + h); l.draw(cv); cv.restore()
            y += h; line = last + 1
            if (line < l.lineCount) newPage()
        }
        y += after
    }

    private fun head(s: String, keep: Float = 60f) { y += 12f; need(30f + keep); text(tr(s), tp(14f, 800), after = 8f) }
    private fun date(d: LocalDate) = "%02d.%02d.%d".format(d.dayOfMonth, d.monthValue, d.year)
    private fun num(v: Double) = String.format(java.util.Locale.US, "%.1f", v).let { if (I18n.lang == "en") it else it.replace('.', ',') }

    private fun body() {
        n = 0; c = null; newPage()
        text(tr("Дневник настроения для врача"), tp(21f, 800), after = 4f)
        text(listOf(r.name, "${date(r.from)} – ${date(r.to)}").filter { it.isNotBlank() }.joinToString(" · "), tp(11.5f, 600, Dim), after = 3f)
        text(tr("Записей") + ": ${r.records} · " + tr("дней с записями") + ": ${r.recordDays} " + tr("из") + " ${ChronoUnit.DAYS.between(r.from, r.to) + 1}", tp(10.5f, 450, Dim), after = 6f)
        if (r.diagnoses.isNotEmpty()) row("Диагнозы со слов пользователя", r.diagnoses.joinToString("; "))
        if (r.meds.isNotEmpty()) row("Лекарства сейчас", r.meds.joinToString("; "))
        r.sleep?.let { row("Сон", tr("в среднем") + " ${num(it.avg)} " + tr("ч") + ", " + tr("меньше 6 часов") + ": ${it.short} " + tr("из") + " ${it.nights} " + tr("отмеченных ночей")) }

        if (r.feelings.isNotEmpty()) {
            head("Чаще всего в записях", 80f)
            r.feelings.forEach { f -> feeling(f) }
            text(tr("Полоса показывает среднюю силу чувства от 0 до 100, её пользователь выбирает сам."), tp(9f, 450, Dim), after = 2f)
        }

        head("По дням", 330f)
        chart(tr("Настроение"), tr("выше: легче, ниже: тяжелее"), 84f, Mood, zero = true) { d -> d.mood?.let { (it + 100) / 200f } }
        chart(tr("Напряжение"), tr("от 0 до 100"), 64f, Tension) { d -> d.tension?.let { it / 100f } }
        chart(tr("Сон"), tr("часы, шкала до 12"), 56f, SleepC, bars = true) { d -> d.sleep?.let { (it / 12f).coerceAtMost(1f) } }
        axis()
        text(tr("Настроение и напряжение посчитаны из чувств, которые отметил пользователь. Это не клиническая шкала. Дни без записей оставлены пустыми.") +
            if (r.changes.isNotEmpty()) " " + tr("Цифры и линии: смены лечения из списка ниже.") else "", tp(9f, 450, Dim))

        if (r.showMeds) {
            head("Смены лечения", if (r.changes.isEmpty()) 30f else 150f)
            if (r.changes.isEmpty()) text(tr("В этом периоде смены лечения не отмечены."), tp(10.5f))
            else {
                text(tr("Средние за 7 дней до изменения и за первые дни после него, до 14. Совпадение по времени не доказывает, что причина в лекарстве."), tp(10f, 450, Dim), after = 8f)
                r.changes.forEachIndexed { i, ch -> change(i + 1, ch) }
            }
            if (r.effects.isNotEmpty()) { head("Побочные эффекты, отмеченные по дням", 30f); r.effects.forEach { (a, b) -> row(a, b) } }
            if (r.mentioned.isNotEmpty()) {
                head("Жалобы, найденные в тексте записей", 40f)
                text(r.mentioned.joinToString(", ") { (a, k) -> tr(a) + if (k > 1) " ($k)" else "" }, tp(10.5f), after = 3f)
                text(tr("Найдены автоматически по словам, в скобках число записей. Возможны ошибки."), tp(9f, 450, Dim))
            }
        }
        if (r.questions.isNotEmpty()) { head("Вопросы врачу", 24f); r.questions.forEach { text("•  $it", tp(10.5f), after = 4f) } }
        if (r.quotes.isNotEmpty()) {
            head("Записи, которые выбрал пользователь", 60f)
            r.quotes.forEach { q ->
                need(44f)
                text("${date(q.at.toLocalDate())}, %02d:%02d".format(q.at.hour, q.at.minute), tp(10f, 700), after = 1f)
                if (q.felt.isNotEmpty()) text(q.felt.joinToString(", ") { tr(it.name) + " ${it.intensity}" }, tp(9.5f, 600, Dim), after = 2f)
                if (q.text.isNotBlank()) text(q.text, tp(10.5f), after = 10f) else y += 8f
            }
        }
        closePage()
    }

    private fun row(k: String, v: String) {
        val kp = tp(10.5f, 700); val a = layout(tr(k), kp, 150f); val b = layout(v, tp(10.5f), R - L - 162f)
        if (b.height > 300) { text(tr(k), kp, after = 2f); text(v, tp(10.5f)); return }
        val h = maxOf(a.height, b.height).toFloat(); need(h + 5f)
        val cv = c!!
        cv.save(); cv.translate(L, y); a.draw(cv); cv.translate(162f, 0f); b.draw(cv); cv.restore()
        y += h + 5f
    }

    private fun feeling(f: DoctorReport.Feeling) {
        need(18f); val cv = c!!; val p = Paint(Paint.ANTI_ALIAS_FLAG)
        cv.drawText(tr(f.name), L, y + 10f, tp(10.5f, 600))
        val x = L + 130f; val w = 230f
        p.color = Color.rgb(238, 238, 242); cv.drawRoundRect(x, y + 2f, x + w, y + 11f, 4.5f, 4.5f, p)
        p.color = Emotions.color(f.name).toArgb(); cv.drawRoundRect(x, y + 2f, x + w * (f.strength / 100f).coerceIn(.04f, 1f), y + 11f, 4.5f, 4.5f, p)
        cv.drawText("${f.strength}", x + w + 8f, y + 10f, tp(10f, 600, Dim))
        cv.drawText(tr("записей") + ": ${f.times}", x + w + 44f, y + 10f, tp(10f, 450, Dim))
        y += 17f
    }

    private val x0 = L + 4f; private val x1 = R - 4f
    private fun xOf(d: LocalDate): Float { val k = r.days.size.coerceAtLeast(1); return x0 + (x1 - x0) * (ChronoUnit.DAYS.between(r.from, d) + .5f) / k }

    private fun chart(title: String, scale: String, h: Float, color: Int, zero: Boolean = false, bars: Boolean = false, v: (MedTimeline.Day) -> Float?) {
        need(h + 26f); val cv = c!!
        val tpTitle = tp(10.5f, 700); cv.drawText(title, L, y + 9f, tpTitle); cv.drawText(scale, L + tpTitle.measureText(title) + 8f, y + 9f, tp(9f, 450, Dim))
        val t = y + 16f; val b = t + h
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(247, 247, 250); cv.drawRect(L, t, R, b, p)
        p.color = Rule; p.strokeWidth = .7f
        listOf(0f, .5f, 1f).forEach { cv.drawLine(L, t + h * it, R, t + h * it, p) }
        if (zero) { p.color = Color.rgb(170, 170, 180); cv.drawLine(L, t + h / 2, R, t + h / 2, p) }
        // the treatment changes: dashed lines with the number from the list below
        val used = mutableListOf<Pair<Float, Float>>()
        r.changes.forEachIndexed { i, ch ->
            val x = xOf(ch.day); val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Mark; strokeWidth = 1f; style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f) }
            cv.drawPath(Path().apply { moveTo(x, t); lineTo(x, b) }, lp)
            val s = "${i + 1}"; val np = tp(8f, 800, Mark); val w = np.measureText(s)
            var nx = x + 2f; while (used.any { nx < it.second && nx + w > it.first }) nx += w + 2f
            used += nx to nx + w + 1f; cv.drawText(s, nx, t + 8f, np)
        }
        p.color = color
        val step = (x1 - x0) / r.days.size.coerceAtLeast(1)
        if (bars) r.days.forEach { d -> v(d)?.let { k -> val x = xOf(d.day); val w = (step * .32f).coerceIn(.4f, 7f); cv.drawRect(x - w, b - h * k, x + w, b, p) } }
        else {
            // neighbours are joined; a day without entries breaks the line instead of being guessed
            p.strokeWidth = 1.6f; p.strokeCap = Paint.Cap.ROUND
            var prev: Pair<Float, Float>? = null
            r.days.forEach { d ->
                val k = v(d); if (k == null) { prev = null; return@forEach }
                val x = xOf(d.day); val yy = b - h * k.coerceIn(.02f, .98f)
                prev?.let { cv.drawLine(it.first, it.second, x, yy, p) }
                cv.drawCircle(x, yy, (step * .3f).coerceIn(.9f, 2.4f), p); prev = x to yy
            }
        }
        y = b + 10f
    }

    private fun axis() {
        val cv = c!!; val p = tp(8.5f, 450, Dim); val k = r.days.size
        val at = if (k <= 8) (0 until k).toList() else (0..5).map { it * (k - 1) / 5 }.distinct()
        at.forEach { i -> val d = r.from.plusDays(i.toLong()); val s = "%02d.%02d".format(d.dayOfMonth, d.monthValue); val w = p.measureText(s); cv.drawText(s, (xOf(d) - w / 2).coerceIn(L, R - w), y, p) }
        y += 12f
    }

    private fun change(i: Int, ch: DoctorReport.Change) {
        need(92f)
        text("$i.  ${date(ch.day)}  " + tr(if (ch.stopped) "отмена" else "начало") + ": ${ch.name}", tp(11f, 700), after = 4f)
        val cv = c!!; val cols = listOf(L + 14f, L + 130f, L + 250f, L + 370f); val dim = tp(9f, 600, Dim); val v = tp(10.5f, 600)
        listOf("", "7 дней до", "после, дней: ${ch.afterDays}", "разница").forEachIndexed { k, s -> if (s.isNotEmpty()) cv.drawText(if (k == 2) tr("после, дней") + ": ${ch.afterDays}" else tr(s), cols[k], y + 8f, dim) }
        y += 14f
        fun line(name: String, p: DoctorReport.Pair2, f: (Double) -> String, unit: String = "", scale: Double = 1.0) {
            cv.drawText(tr(name), cols[0], y + 9f, tp(10f))
            if (!p.enough) cv.drawText(tr("мало данных, дней") + ": ${p.beforeDays} / ${p.afterDays}", cols[1], y + 9f, tp(10f, 450, Dim))
            else {
                // the difference of the numbers as shown, so the row adds up for the reader
                val a = Math.round(p.after!! * scale) / scale; val b = Math.round(p.before!! * scale) / scale; val d = a - b
                cv.drawText(f(b) + unit, cols[1], y + 9f, v); cv.drawText(f(a) + unit, cols[2], y + 9f, v)
                cv.drawText((if (d > 0) "+" else if (d < 0) "−" else "") + f(kotlin.math.abs(d)) + unit, cols[3], y + 9f, v)
            }
            y += 15f
        }
        line("Настроение, −100…100", ch.mood, { Math.round(it).toString().replace('-', '−') })
        line("Напряжение, 0…100", ch.tension, { Math.round(it).toString() })
        line("Сон", ch.sleep, ::num, " " + tr("ч"), 10.0)
        if (ch.overlaps) text(tr("В эти же дни отмечена ещё одна смена лечения, их влияние не разделить."), tp(9f, 450, Mark), x = L + 14f, w = R - L - 14f, after = 2f)
        y += 8f
    }
}
