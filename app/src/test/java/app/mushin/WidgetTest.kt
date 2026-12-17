package app.mushin

import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import app.mushin.data.Entry
import app.mushin.data.Felt
import app.mushin.data.I18n
import app.mushin.data.WidgetData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class WidgetTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val day = LocalDate.of(2026, 12, 17)
    private fun at(d: LocalDate, h: Int) = d.atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before fun russian() { I18n.init(ctx); I18n.set(ctx, "ru") }
    @org.junit.After fun back() { I18n.set(ctx, "ru") }

    @Test fun todayTakesOnlyTodayAndBiggestSize() {
        val e = listOf(
            Entry(1, at(day, 9), "", listOf(Felt("Тревога", 40), Felt("Усталость", 70))),
            Entry(2, at(day, 20), "", listOf(Felt("Тревога", 90), Felt("Радость", 20))),
            Entry(3, at(day.minusDays(1), 22), "", listOf(Felt("Злость", 100))),
        )
        val t = WidgetData.today(e, day)
        assertEquals(2, t.count)
        assertEquals(listOf("Тревога" to 90, "Усталость" to 70, "Радость" to 20), t.felt.map { it.name to it.intensity })
        assertEquals("Тревога, Усталость, Радость", WidgetData.subtitle(t))
        assertEquals("2 записи сегодня", WidgetData.count(t))
    }

    @Test fun emptyDayAsks() {
        val t = WidgetData.today(emptyList(), day)
        assertEquals("Как ты сейчас?", WidgetData.title(t))
        assertEquals("", WidgetData.count(t))
        I18n.lang = "en"
        assertEquals("How are you now?", WidgetData.title(t))
        assertEquals("1 entry today", WidgetData.count(WidgetData.Today(emptyList(), 1)))
        assertEquals("3 entries today", WidgetData.count(WidgetData.Today(emptyList(), 3)))
    }

    @Test fun dropsAreOpaqueAndInside() {
        val many = WidgetData.Today((1..4).map { Felt(listOf("Тревога", "Радость", "Грусть", "Злость")[it - 1], 100) }, 1)
        for (t in listOf(many, WidgetData.Today(emptyList(), 0))) {
            val b = WidgetData.drops(t, 200)
            // edges stay clear, the centre is a solid drop
            assertEquals(0, Color.alpha(b.getPixel(0, 0)))
            assertEquals(0, Color.alpha(b.getPixel(199, 199)))
            assertEquals(255, Color.alpha(b.getPixel(100, 100)))
        }
    }

    private fun inflate(t: WidgetData.Today): View {
        val parent = FrameLayout(ctx)
        val v = MushinWidget.views(ctx, t).apply(ctx, parent)
        val w = (300 * ctx.resources.displayMetrics.density).toInt(); val h = (140 * ctx.resources.displayMetrics.density).toInt()
        parent.addView(v, ViewGroup.LayoutParams(w, h))
        parent.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        parent.layout(0, 0, w, h)
        return v
    }

    @Test fun buttonsOpenTheRightScreen() {
        val v = inflate(WidgetData.today(emptyList(), day))
        assertEquals("Как ты сейчас?", v.findViewById<TextView>(R.id.w_title).text.toString())
        for ((id, what) in listOf(R.id.w_write to "write", R.id.w_voice to "voice", R.id.w_sos to "sos")) {
            val pi = MushinWidget.open(ctx, what)
            val i = Shadows.shadowOf(pi).savedIntent
            assertEquals(what, i.getStringExtra(MushinWidget.OPEN))
            assertEquals(MainActivity::class.java.name, i.component?.className)
            assertTrue(v.findViewById<View>(id).hasOnClickListeners())
        }
    }

    @Test fun shot() {
        val e = listOf(Entry(1, at(day, 9), "", listOf(Felt("Тревога", 80), Felt("Усталость", 60), Felt("Облегчение", 35))))
        val full = WidgetData.today(e, day)
        for ((name, t) in listOf("full" to full, "empty" to WidgetData.Today(emptyList(), 0))) {
            for (l in listOf("ru", "en")) {
                I18n.set(ctx, l)
                val wrap = FrameLayout(ctx).apply { setBackgroundColor(0xFF1C2A3A.toInt()); setPadding(40, 40, 40, 40) }
                val v = inflate(t); (v.parent as ViewGroup).removeView(v)
                val w = (300 * ctx.resources.displayMetrics.density).toInt(); val h = (140 * ctx.resources.displayMetrics.density).toInt()
                wrap.addView(v, FrameLayout.LayoutParams(w, h))
                wrap.measure(View.MeasureSpec.makeMeasureSpec(w + 80, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h + 80, View.MeasureSpec.EXACTLY))
                wrap.layout(0, 0, w + 80, h + 80)
                val bmp = android.graphics.Bitmap.createBitmap(w + 80, h + 80, android.graphics.Bitmap.Config.ARGB_8888)
                wrap.draw(android.graphics.Canvas(bmp))
                java.io.File("build/shots").mkdirs()
                java.io.FileOutputStream("build/shots/23-widget-$name-$l.png").use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    private fun render(rv: android.widget.RemoteViews, wDp: Int, hDp: Int, file: String): View {
        val d = ctx.resources.displayMetrics.density
        val w = (wDp * d).toInt(); val h = (hDp * d).toInt()
        val wrap = FrameLayout(ctx).apply { setBackgroundColor(0xFF1C2A3A.toInt()); setPadding(40, 40, 40, 40) }
        val v = rv.apply(ctx, wrap)
        wrap.addView(v, FrameLayout.LayoutParams(w, h))
        wrap.measure(View.MeasureSpec.makeMeasureSpec(w + 80, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h + 80, View.MeasureSpec.EXACTLY))
        wrap.layout(0, 0, w + 80, h + 80)
        val bmp = android.graphics.Bitmap.createBitmap(w + 80, h + 80, android.graphics.Bitmap.Config.ARGB_8888)
        wrap.draw(android.graphics.Canvas(bmp))
        java.io.File("build/shots").mkdirs()
        java.io.FileOutputStream("build/shots/$file.png").use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return v
    }

    private val weekEntries by lazy {
        val names = listOf("Тревога", "Усталость", "Спокойствие", "Радость", "Грусть")
        (0..12).filter { it != 2 && it != 5 }.map { k ->
            val d = day.minusDays(k.toLong())
            Entry(k + 1L, at(d, 10), "", listOf(Felt(names[k % 5], 40 + (k * 13) % 60), Felt(names[(k + 2) % 5], 30)))
        }
    }

    @Test fun slimesShowTodayOrGrey() {
        val t = WidgetData.today(weekEntries, day)
        val v = render(SlimeWidget.views(ctx, t), 150, 150, "23b-widget-slimes")
        assertEquals(View.VISIBLE, v.findViewById<View>(R.id.s_0).visibility)
        assertEquals(View.VISIBLE, v.findViewById<View>(R.id.s_1).visibility)
        assertEquals(View.GONE, v.findViewById<View>(R.id.s_2).visibility)
        val grey = render(SlimeWidget.views(ctx, WidgetData.Today(emptyList(), 0)), 150, 150, "23b-widget-slimes-grey")
        SlimeWidget.slots.forEach { assertEquals(View.VISIBLE, grey.findViewById<View>(it).visibility) }
        assertTrue(v.findViewById<android.widget.ProgressBar>(R.id.s_0).isIndeterminate)
        // old Android: still drops instead
        val old = render(SlimeWidget.views(ctx, t, sdk = 30), 150, 150, "23b-widget-slimes-old")
        assertEquals(View.GONE, old.findViewById<View>(R.id.s_spin).visibility)
    }

    @Test fun bigWidgetShowsWeekAndDays() {
        for (l in listOf("ru", "en")) {
            I18n.set(ctx, l)
            val v = render(BigWidget.views(ctx, weekEntries, day), 300, 300, "23c-widget-big-$l")
            val days = v.findViewById<TextView>(R.id.b_days).text.toString()
            assertEquals(if (l == "ru") "11 дней с дневником · в этом месяце 11" else "11 days with the diary · this month 11", days)
            render(BigWidget.views(ctx, emptyList(), day), 300, 300, "23c-widget-big-empty-$l")
        }
    }

    @Test fun praiseCountsDaysNotStreaks() {
        fun e(vararg ks: Int) = ks.map { Entry(it.toLong() + 1, at(day.minusDays(it.toLong()), 10), "", emptyList()) }
        assertEquals("Первая запись. Начало положено.", app.mushin.data.Praise.milestone(e(0), day))
        // 7 days with gaps between them still make a week
        assertEquals("Неделя с дневником. Это уже забота о себе.", app.mushin.data.Praise.milestone(e(0, 2, 4, 9, 15, 20, 30), day))
        assertEquals(null, app.mushin.data.Praise.milestone(e(0, 1, 2, 3), day))
        assertEquals(null, app.mushin.data.Praise.milestone(e(1, 2, 3, 4, 5, 6, 7), day)) // nothing written today
        assertEquals("50 дней с дневником. Спасибо, что продолжаешь.", app.mushin.data.Praise.milestone(e(*IntArray(50) { it }), day))
        I18n.set(ctx, "en")
        assertEquals("A week with the diary. That's real self-care.", I18n.tr("Неделя с дневником. Это уже забота о себе."))
        assertEquals("50 days with the diary. Thank you for keeping on.", I18n.tr("50 дней с дневником. Спасибо, что продолжаешь."))
    }
}
