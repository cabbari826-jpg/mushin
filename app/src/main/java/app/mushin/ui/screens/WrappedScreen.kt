package app.mushin.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.mushin.data.Emotions
import app.mushin.data.Insights
import app.mushin.data.MonthStory
import app.mushin.data.Wrapped
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Orbits
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.goo
import app.mushin.ui.components.loop
import app.mushin.ui.components.softDisc
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import java.io.File

private val BG = listOf(0xFF050507, 0xFF07090D, 0xFF070B08, 0xFF0B070D, 0xFF06080E, 0xFF0D0A05, 0xFF08080A, 0xFF050507).map { Color(it) }
private const val N = 8

/** Month stories (prototype Wrapped): tap right for next, left for back. Built from the real month. */
@Composable
fun WrappedScreen(s: MonthStory, start: Int = 0, onClose: () -> Unit, onDoctor: () -> Unit) {
    var i by rememberSaveable { mutableIntStateOf(start) }
    val ctx = LocalContext.current
    val drop = s.drop.colors.map { Color(it) }
    val c0 = drop.getOrElse(0) { Mu.Green }; val c1 = drop.getOrElse(1) { Mu.Magenta }; val c2 = drop.getOrElse(2) { Mu.Blue }
    val glows = listOf(Mu.Violet, Mu.Blue, s.top?.let(Emotions::color) ?: Mu.Green, s.biggest?.let { Emotions.color(it.name) } ?: Mu.Magenta, Mu.Blue, Mu.Yellow, c0, Mu.Yellow)
    val bg by animateColorAsState(BG[i], tween(600), label = "bg")
    val glow by animateColorAsState(glows[i], tween(600), label = "glow")
    val monthName = Insights.monthName(s.month.monthValue)
    val gen = Insights.monthGen(s.month.monthValue)

    Box(Modifier.fillMaxSize().background(bg)) {
        Box(Modifier.offset((-60).dp, 160.dp).size(460.dp).softDisc(glow, 230.dp, 110.dp, .45f))
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(.35f).fillMaxHeight().tap("Предыдущий слайд") { i = (i - 1).coerceAtLeast(0) })
            Box(Modifier.weight(.65f).fillMaxHeight().tap("Следующий слайд") { i = (i + 1).coerceAtMost(N - 1) })
        }
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 54.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(N) { k ->
                val w by animateFloatAsState(if (k <= i) 1f else 0f, tween(400), label = "seg")
                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Mu.white(.22f))) {
                    Box(Modifier.fillMaxWidth(w).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 70.dp), verticalAlignment = Alignment.CenterVertically) {
            T("$monthName ${s.month.year}", ts(13f, 700, Mu.white(.7f)), Modifier.weight(1f))
            Box(Modifier.size(44.dp).tap("Закрыть", onClick = onClose), contentAlignment = Alignment.Center) { SvgIcon(Ic.Close, 22.dp, strokeWidth = 2f) }
        }

        Column(Modifier.fillMaxSize().padding(top = 130.dp, bottom = 40.dp, start = 28.dp, end = 28.dp)) {
            when (i) {
                0 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceBetween) {
                    Box(Modifier.fillMaxWidth().height(340.dp).goo(12.dp, 24f, -10f)) {
                        Orbit(c0, 30, 50, 150, Orbits.o1, 14f, false, 7f, false)
                        Orbit(c1, 150, 30, 120, Orbits.o2, 16f, false, 8f, true)
                        Orbit(c2, 110, 160, 110, Orbits.o3, 12f, false, 6f, false)
                        Orbit(drop.getOrElse(3) { Mu.Yellow }, 220, 190, 70, Orbits.o1, 18f, true, 5f, false)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        T("Твой\n${monthName.lowercase()}", ts(56f, 800, letterPx = -1.5f, lineHeight = 1f))
                        T("Месяц в цветах. Нажимай справа, чтобы листать.", ts(18f, 400, Mu.white(.78f), lineHeight = 1.45f))
                    }
                }
                1 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterVertically)) {
                    Column {
                        T("${s.count}", ts(120f, 800, letterPx = -4f, lineHeight = .9f))
                        T("${Wrapped.countWord(s.count)} за ${s.calendar.size} ${Wrapped.dayWord(s.calendar.size)}", ts(24f, 700), Modifier.padding(top = 8.dp))
                    }
                    DotGrid(s.calendar)
                    T(
                        when {
                            s.streak >= 2 -> "Самая длинная серия: ${s.streak} ${Wrapped.dayWord(s.streak)} подряд, с ${s.streakFrom!!.dayOfMonth} по ${s.streakTo!!.dayOfMonth} $gen."
                            s.count > 0 -> "Пустые кружки не ошибка. Возвращаться можно когда угодно."
                            else -> "В этом месяце записей пока нет. Хватит пары слов или голоса."
                        }, ts(17f, 400, Mu.white(.8f), lineHeight = 1.45f),
                    )
                }
                2 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically)) {
                    T("Цвет месяца", ts(20f, 700, Mu.white(.8f)))
                    val c = s.top?.let(Emotions::color) ?: Mu.white(.3f)
                    Box(Modifier.align(Alignment.CenterHorizontally).size(250.dp)) {
                        Box(Modifier.align(Alignment.Center).size(250.dp).softDisc(c, 125.dp, 45.dp, .8f))
                        Blob(c, 250.dp, 6f)
                    }
                    T(s.top ?: "Пока без цвета", ts(46f, 800, Emotions.family(s.top ?: "")?.color?.let { lerp(it, Color.White, .1f) } ?: Color.White, letterPx = -1f, lineHeight = 1.02f))
                    T(s.topNote, ts(17f, 400, Mu.white(.8f), lineHeight = 1.45f))
                }
                3 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)) {
                    T("Самая большая капля", ts(20f, 700, Mu.white(.8f)))
                    val b = s.biggest
                    Row(Modifier.height(230.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
                        s.biggestSide.getOrNull(0)?.let { Blob(Emotions.color(it), 60.dp, 7f) }
                        if (b != null) Box(Modifier.size(210.dp)) {
                            Box(Modifier.align(Alignment.Center).size(210.dp).softDisc(Emotions.color(b.name), 105.dp, 40.dp, .75f))
                            Blob(Emotions.color(b.name), (60 + 150 * b.intensity / 100).dp.coerceAtMost(210.dp), 6f, Modifier.align(Alignment.BottomCenter))
                        }
                        s.biggestSide.getOrNull(1)?.let { Blob(Emotions.color(it), 44.dp, 5f) }
                    }
                    if (b != null) {
                        T("${b.name} · ${s.biggestDay!!.dayOfMonth} $gen", ts(40f, 800, lerp(Emotions.color(b.name), Color.White, .35f), lineHeight = 1.05f))
                        T(s.biggestNote, ts(17f, 400, Mu.white(.8f), lineHeight = 1.45f))
                    } else T("Капли появятся с первыми записями.", ts(17f, 400, Mu.white(.8f), lineHeight = 1.45f))
                }
                4 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterVertically)) {
                    T("Сон и цвета", ts(20f, 700, Mu.white(.8f)))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SleepCard("7+ ч", s.longSleep, Modifier.weight(1f))
                        SleepCard("до 6 ч", s.shortSleep, Modifier.weight(1f))
                    }
                    T(s.sleepNote, ts(22f, 700, lineHeight = 1.35f))
                }
                5 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                    T("Что помогало", ts(20f, 700, Mu.white(.8f)), Modifier.padding(bottom = 10.dp))
                    if (s.helps.isEmpty()) Glass(RoundedCornerShape(34.dp), Modifier.fillMaxWidth()) {
                        T("Пока не видно. Если в записи написать «помогло» или «стало легче», здесь появится, что именно.", ts(17f, 600, lineHeight = 1.4f), Modifier.padding(horizontal = 20.dp, vertical = 18.dp))
                    }
                    s.helps.forEach { (n, t, sub) ->
                        Glass(RoundedCornerShape(34.dp), Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                T("$n", ts(34f, 800), Modifier.widthIn(min = 44.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { T(t, ts(18f, 700)); T(sub, ts(14f, 400, Mu.white(.7f))) }
                            }
                        }
                    }
                }
                6 -> Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                    T("Твоя капля месяца", ts(20f, 700, Mu.white(.8f)))
                    Glass(RoundedCornerShape(44.dp), Modifier.size(280.dp, 360.dp)) {
                        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                            MonthDropView(s.drop.colors.map { Color(it) }, s.drop.sizes, s.month.monthValue, 170)
                            T(s.drop.name, ts(26f, 800, align = TextAlign.Center))
                            T("Собрана из твоих цветов $gen", ts(14f, 600, Mu.white(.7f), align = TextAlign.Center))
                        }
                    }
                    T(
                        (if (s.dropIndex == 1) "Первая в коллекции." else "${ordinal(s.dropIndex)} в коллекции.") + " За год соберётся 12 капель, у каждой своя форма.",
                        ts(16f, 400, Mu.white(.8f), lineHeight = 1.45f, align = TextAlign.Center),
                    )
                }
                else -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) {
                    T("На ${Insights.monthName(s.month.plusMonths(1).monthValue).lowercase()}", ts(20f, 700, Mu.white(.8f)))
                    T(s.next, ts(30f, 800, lineHeight = 1.2f))
                    T(s.nextNote, ts(16f, 400, Mu.white(.78f), lineHeight = 1.45f))
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Color.White).tap(onClick = onDoctor), contentAlignment = Alignment.Center) {
                            T("Отправить сводку врачу", ts(17f, 700, Color.Black))
                        }
                        Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().height(60.dp).tap { shareDrop(ctx, s) }) {
                            T("Поделиться картинкой", ts(17f, 700), Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }
}

private fun ordinal(n: Int) = listOf("", "Первая", "Вторая", "Третья", "Четвёртая", "Пятая", "Шестая", "Седьмая", "Восьмая", "Девятая", "Десятая", "Одиннадцатая", "Двенадцатая").getOrElse(n) { "$n-я" }

@Composable
private fun Orbit(color: Color, x: Int, y: Int, size: Int, path: Array<FloatArray>, seconds: Float, reverse: Boolean, morph: Float, morphReverse: Boolean) {
    val clock = loop(seconds, reverse)
    Blob(color, size.dp, morph, Modifier.offset(x.dp, y.dp).graphicsLayer { val o = Orbits.at(clock(), path); translationX = o.x * density; translationY = o.y * density }, morphReverse)
}

/**
 * A drop of the month: its colours merged with goo. The month number turns the layout, so each of
 * the twelve drops has its own shape.
 */
@Composable
fun MonthDropView(colors: List<Color>, sizes: List<Float>, month: Int, box: Int) {
    val k = box / 200f
    val layouts = listOf(
        listOf(20 to 30, 90 to 60, 60 to 110), listOf(40 to 20, 30 to 100, 100 to 80), listOf(10 to 60, 80 to 20, 100 to 100),
        listOf(50 to 40, 110 to 30, 20 to 110), listOf(30 to 70, 100 to 50, 70 to 10),
    )
    val l = layouts[(month - 1) % layouts.size]
    val base = listOf(120, 90, 70)
    val paths = listOf(Orbits.o1, Orbits.o2, Orbits.o3)
    Box(Modifier.size(box.dp).goo((12 * k).dp, 24f, -10f)) {
        colors.take(3).forEachIndexed { j, c ->
            val sz = (base[j] * (sizes.getOrElse(j) { .7f } / sizes.first().coerceAtLeast(.1f)).coerceIn(.55f, 1.4f) * k).toInt()
            Orbit(c, (l[j].first * k).toInt(), (l[j].second * k).toInt(), sz, paths[j], 10f + j * 1.5f, month % 2 == 0, 6f + j, j == 1)
        }
    }
}

@Composable
private fun DotGrid(days: List<Color?>) {
    Layout({
        days.forEach { c ->
            Box(Modifier.aspectRatio(1f).clip(CircleShape).then(if (c == null) Modifier.border(2.dp, Mu.white(.18f), CircleShape) else Modifier.background(c)))
        }
    }) { ms, cons ->
        val gap = 10.dp.roundToPx(); val w = (cons.maxWidth - gap * 6) / 7
        val ps = ms.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(w, w)) }
        val rows = (ps.size + 6) / 7
        layout(cons.maxWidth, rows * w + (rows - 1) * gap) { ps.forEachIndexed { n, p -> p.place((n % 7) * (w + gap), (n / 7) * (w + gap)) } }
    }
}

@Composable
private fun SleepCard(label: String, colors: List<Color>, modifier: Modifier) {
    Glass(RoundedCornerShape(32.dp), modifier.height(200.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T(label, ts(30f, 800))
            if (colors.isEmpty()) T("нет данных о сне", ts(14f, 400, Mu.white(.6f)))
            else Layout({ colors.forEach { Box(Modifier.size(34.dp).clip(CircleShape).background(it)) } }) { ms, cons ->
                val g = 6.dp.roundToPx(); val ps = ms.map { it.measure(cons.copy(minWidth = 0, minHeight = 0)) }
                var x = 0; var y = 0; val pos = ps.map { p -> if (x + p.width > cons.maxWidth) { x = 0; y += p.height + g }; (x to y).also { x += p.width + g } }
                layout(cons.maxWidth, (pos.maxOfOrNull { it.second } ?: 0) + (ps.firstOrNull()?.height ?: 0)) { ps.forEachIndexed { n, p -> p.place(pos[n].first, pos[n].second) } }
            }
        }
    }
}

/** Draws the drop of the month as a 1080×1350 picture and opens the share sheet. */
private fun shareDrop(ctx: Context, s: MonthStory) {
    val w = 1080; val h = 1350
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.drawColor(0xFF050507.toInt())
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val cols = s.drop.colors.ifEmpty { listOf(Mu.Green.toArgb()) }
    // soft glow, then solid overlapping discs
    cols.firstOrNull()?.let { g ->
        p.shader = android.graphics.RadialGradient(540f, 560f, 520f, intArrayOf(g and 0x00FFFFFF or 0x66000000, g and 0x00FFFFFF), null, android.graphics.Shader.TileMode.CLAMP)
        c.drawCircle(540f, 560f, 520f, p); p.shader = null
    }
    val spots = listOf(Triple(470f, 500f, 210f), Triple(640f, 560f, 165f), Triple(540f, 690f, 130f))
    cols.take(3).forEachIndexed { j, col ->
        val (x, y, r) = spots[j]; p.color = col
        c.drawCircle(x, y, r * (s.drop.sizes.getOrElse(j) { .7f } / s.drop.sizes.first().coerceAtLeast(.1f)).coerceIn(.6f, 1.3f), p)
    }
    p.color = android.graphics.Color.WHITE; p.textAlign = android.graphics.Paint.Align.CENTER
    p.typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
    p.textSize = 84f; c.drawText(s.drop.name, 540f, 1060f, p)
    p.textSize = 40f; p.color = 0xB3FFFFFF.toInt()
    c.drawText("${Insights.monthName(s.month.monthValue)} ${s.month.year}", 540f, 1130f, p)
    p.textSize = 36f; p.color = 0x80FFFFFF.toInt(); c.drawText("mushin", 540f, 1270f, p)
    val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
    val f = File(dir, "mushin-${s.month}.png")
    f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(send, "Капля месяца"))
}


