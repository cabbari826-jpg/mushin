package app.mushin.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.mushin.data.Entry
import app.mushin.data.Insights
import app.mushin.data.MedEvent
import app.mushin.data.MedTimeline
import app.mushin.data.SideFx
import app.mushin.data.Sleep
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import java.time.LocalDate

private val MoodC = Mu.Yellow
private val TensionC = Mu.Magenta
private val SleepC = Mu.SoftBlue
private val MarkC = Color.White

/** «Лекарства и самочувствие»: mood, tension and sleep per day on one scale, with the days medicines changed and side effects. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedTimelineScreen(
    entries: List<Entry>, sleep: List<Sleep>, log: List<MedEvent>, fx: List<SideFx>,
    onFx: (String) -> Unit, onBack: () -> Unit, onDoctor: () -> Unit, today: LocalDate = LocalDate.now(),
) {
    var period by rememberSaveable { mutableIntStateOf(0) }
    val len = listOf(14L, 31L, 92L)[period]
    val from = today.minusDays(len - 1)
    val days = androidx.compose.runtime.remember(entries, sleep, fx, from) { MedTimeline.days(entries, sleep, fx, from, today) }
    val marks = log.filter { val d = LocalDate.parse(it.day); !d.isBefore(from) && !d.isAfter(today) }.sortedBy { it.day }
    val todayFx = fx.filter { it.day == today.toString() }.map { it.name }.toSet()
    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassIconButton(Ic.Back, "Назад", onClick = onBack)
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T("ЛЕКАРСТВА И САМОЧУВСТВИЕ", ts(13f, 700, Mu.SoftBlue, letterPx = 1.2f))
                T("Как менялось", ts(32f, 800, letterPx = -.6f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("2 недели", "Месяц", "3 месяца").forEachIndexed { i, l ->
                    val on = i == period
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(if (on) Mu.white(.16f) else Color.Transparent)
                            .border(1.dp, if (on) Mu.white(.3f) else Mu.white(.12f), RoundedCornerShape(22.dp)).tap(l) { period = i },
                        contentAlignment = Alignment.Center,
                    ) { T(l, ts(14f, 700)) }
                }
            }
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Lane("Настроение", "легче вверх", MoodC)
                    Chart(days, marks, from, 80.dp, MoodC, zero = true) { d -> d.mood?.let { (it + 100) / 200f } }
                    Lane("Напряжение", "0–100", TensionC)
                    Chart(days, marks, from, 64.dp, TensionC) { d -> d.tension?.let { it / 100f } }
                    Lane("Сон", "часы, до 10", SleepC)
                    Chart(days, marks, from, 56.dp, SleepC, bars = true) { d -> d.sleep?.let { (it / 10f).coerceAtMost(1f) } }
                    Lane("Побочки", "", Mu.Red)
                    FxRow(days)
                    Row(Modifier.fillMaxWidth()) {
                        T("${from.dayOfMonth} ${Insights.monthGen(from.monthValue)}", ts(12f, 600, Mu.white(.5f)), Modifier.weight(1f))
                        T("сегодня", ts(12f, 600, Mu.white(.5f)))
                    }
                }
            }
            if (marks.isEmpty()) T(
                if (log.isEmpty()) "Отметь, когда начал принимать лекарство (при добавлении), и здесь появятся линии смены схемы."
                else "В этом периоде схема не менялась.",
                ts(14f, 400, Mu.white(.62f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp),
            )
            marks.forEach { e ->
                val c = androidx.compose.runtime.remember(e, entries, sleep, fx) { MedTimeline.compare(e, entries, sleep, fx, today) }
                Glass(RoundedCornerShape(26.dp), Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.padding(top = 4.dp).size(10.dp).clip(CircleShape).background(MarkC))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            T(MedTimeline.line(c), ts(15f, 600, lineHeight = 1.45f), raw = true)
                            if (c.fxAfter.isNotEmpty()) T(c.fxAfter.entries.sortedByDescending { it.value }.joinToString(" · ") { "${it.key}: ${it.value}" }, ts(13f, 400, Mu.white(.62f)))
                        }
                    }
                }
            }

            T("ПОБОЧКИ СЕГОДНЯ", ts(13f, 700, Mu.white(.6f), letterPx = 1.2f), Modifier.padding(start = 8.dp, top = 8.dp))
            FxChips(todayFx, onFx)
            T("Отметка в одно касание. Они попадут в сводку для врача.", ts(13f, 400, Mu.white(.55f)), Modifier.padding(horizontal = 8.dp))
            Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(Mu.White).tap("Сводка для врача", onClick = onDoctor), contentAlignment = Alignment.Center) {
                T("Сводка для врача", ts(15f, 700, Mu.Black))
            }
            T("Это наблюдение по записям, а не вывод о лекарстве. Настроение меняется по многим причинам. Решения о схеме принимает врач.", ts(13f, 400, Mu.white(.55f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp))
        }
    }
}

/** The one-tap side-effect chips (also used in «Я»). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FxChips(on: Set<String>, onFx: (String) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MedTimeline.effects.forEach { n ->
            val sel = n in on
            Box(
                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (sel) Mu.Red else Mu.white(.1f)).tap(n) { onFx(n) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { T(n, ts(14f, 700, if (sel) Color(0xFF1A0503) else Mu.White)) }
        }
    }
}

@Composable
private fun Lane(name: String, hint: String, c: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(c))
        T(name, ts(14f, 700))
        if (hint.isNotEmpty()) T(hint, ts(12f, 400, Mu.white(.45f)))
    }
}

private fun DrawScope.marksAt(days: Int, marks: List<MedEvent>, from: LocalDate) {
    val step = size.width / (days - 1).coerceAtLeast(1)
    marks.forEach { e ->
        val x = (java.time.temporal.ChronoUnit.DAYS.between(from, LocalDate.parse(e.day))) * step
        drawLine(MarkC.copy(alpha = .55f), Offset(x, 0f), Offset(x, size.height), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
    }
}

@Composable
private fun Chart(days: List<MedTimeline.Day>, marks: List<MedEvent>, from: LocalDate, h: androidx.compose.ui.unit.Dp, c: Color, bars: Boolean = false, zero: Boolean = false, value: (MedTimeline.Day) -> Float?) {
    Canvas(Modifier.fillMaxWidth().height(h)) {
        val n = days.size
        val step = size.width / (n - 1).coerceAtLeast(1)
        drawLine(Mu.white(.08f), Offset(0f, size.height), Offset(size.width, size.height), 2f)
        if (zero) drawLine(Mu.white(.12f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f)))
        marksAt(n, marks, from)
        if (bars) {
            val w = (step * .6f).coerceIn(3f, 18f)
            days.forEachIndexed { i, d -> value(d)?.let { v -> drawLine(c, Offset(i * step, size.height), Offset(i * step, size.height * (1 - v)), w, StrokeCap.Round) } }
        } else {
            // line through the days that have entries; gaps are bridged, each day with data gets a dot
            val pts = days.mapIndexedNotNull { i, d -> value(d)?.let { Offset(i * step, size.height * (1 - it.coerceIn(0f, 1f))) } }
            if (pts.size > 1) drawPath(Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }, c, style = Stroke(5f, cap = StrokeCap.Round))
            pts.forEach { drawCircle(c, if (n > 40) 4f else 7f, it) }
        }
    }
}

@Composable
private fun FxRow(days: List<MedTimeline.Day>) {
    Canvas(Modifier.fillMaxWidth().height(18.dp)) {
        val step = size.width / (days.size - 1).coerceAtLeast(1)
        days.forEachIndexed { i, d -> if (d.fx.isNotEmpty()) drawCircle(Mu.Red, (5f + 2f * d.fx.size).coerceAtMost(14f), Offset(i * step, size.height / 2)) }
    }
}
