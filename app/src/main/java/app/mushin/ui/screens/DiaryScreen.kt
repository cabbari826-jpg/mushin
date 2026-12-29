package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.mushin.data.Emotions
import app.mushin.data.Entry
import app.mushin.data.Insights
import app.mushin.data.Sleep
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.T
import app.mushin.ui.components.Tab
import app.mushin.ui.components.TabCapsule
import app.mushin.ui.components.softDisc
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import java.time.LocalDate
import java.time.format.TextStyle

private val ShortDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

/** Prototype screen 5: week/month, colour dots per day, signals, sleep bars, entries, month summary. */
@Composable
fun DiaryScreen(
    entries: List<Entry>,
    sleep: List<Sleep>,
    onSearch: () -> Unit,
    onSignals: () -> Unit,
    onEntry: (Long) -> Unit,
    onWrapped: () -> Unit,
    onTab: (Tab) -> Unit,
) {
    var month by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val byDay = remember(entries) { entries.groupBy(Insights::day) }
    val scope = remember(entries, month, today) { entries.filter { Insights.day(it).isAfter(today.minusDays(if (month) 31 else 7)) } }
    val summary = remember(scope, sleep, month) { Insights.summary(scope, month, sleep) }

    Screen(overlay = { TabCapsule(Tab.Diary, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp), onTab) }) {
        // lazy: only the rows on the screen are built, so opening the tab and scrolling stay smooth
        LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("Дневник", ts(30f, 800, letterPx = -.5f), Modifier.weight(1f))
                    GlassIconButton(Ic.Search, "Поиск по записям", onClick = onSearch)
                }
            }
            item {
                Segmented(listOf("Неделя", "Месяц"), if (month) 1 else 0) { month = it == 1 }
            }
            item {
                Glass(RoundedCornerShape(34.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                            week.forEachIndexed { i, d ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Insights.dayColors(byDay[d].orEmpty()).forEach { c ->
                                        Box(Modifier.size(26.dp).softDisc(c, 13.dp, 7.dp).clip(CircleShape).background(c))
                                    }
                                    T(ShortDays[d.dayOfWeek.value - 1], ts(12f, 700, if (i == 6) Mu.White else Mu.white(.55f)), Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                        T(summary, ts(16f, 400, Mu.white(.85f), lineHeight = 1.5f))
                    }
                }
            }
            item {
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().tap("Что я замечаю", onClick = onSignals)) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(Mu.Orange))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            T("Что я замечаю", ts(16f, 700)); T("Сигналы из твоих записей за 2 недели", ts(13f, 400, Mu.white(.66f)))
                        }
                        T("→", ts(20f, 400, Mu.white(.6f)))
                    }
                }
            }
            item {
                Glass(RoundedCornerShape(34.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        T("Сон, часов", ts(15f, 700))
                        val byDate = sleep.associateBy { it.day }
                        Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                            week.forEach { d ->
                                val h = byDate[d.toString()]?.hours
                                Box(
                                    Modifier.weight(1f).height(if (h == null) 6.dp else (h / 9f * 80f).coerceIn(6f, 80f).dp)
                                        .clip(RoundedCornerShape(999.dp)).background(Mu.SoftBlue.copy(alpha = if (h == null) .15f else if (h < 6) .45f else .95f)),
                                )
                            }
                        }
                    }
                }
            }
            item { T("ЗАПИСИ", ts(13f, 700, Mu.white(.6f), letterPx = 1.2f), Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) }
            if (entries.isEmpty()) item { T("Здесь будут твои записи.", ts(15f, 500, Mu.white(.6f)), Modifier.padding(horizontal = 8.dp)) }
            items(entries.take(if (month) 60 else 20), key = { it.id }) { e -> EntryRow(e, onEntry) }

            item { WrappedPromo(onWrapped) }
        }
    }
}

@Composable
fun Segmented(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Glass(RoundedCornerShape(26.dp), Modifier.fillMaxWidth().height(52.dp)) {
        Row(Modifier.fillMaxSize().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            labels.forEachIndexed { i, l ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(21.dp)).background(if (i == selected) Mu.white(.16f) else Color.Transparent).tap(l) { onPick(i) },
                    contentAlignment = Alignment.Center,
                ) { T(l, ts(15f, 700)) }
            }
        }
    }
}

/** Overlapping colour circles (30px, 2px #111 ring, −10px overlap). */
@Composable
fun ColorStack(colors: List<Color>, size: Int = 30, overlap: Int = 10) {
    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy((-overlap).dp)) {
        colors.forEach { c ->
            Box(Modifier.size(size.dp).clip(CircleShape).background(c).border(2.dp, Color(0xFF111111), CircleShape))
        }
    }
}

@Composable
private fun EntryRow(e: Entry, onEntry: (Long) -> Unit) {
    val colors = e.felt.sortedByDescending { it.intensity }.take(3).map { Emotions.color(it.name) }
    Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().tap(Insights.title(e)) { onEntry(e.id) }) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ColorStack(colors)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T(Insights.whenLabel(e), ts(13f, 600, Mu.white(.6f)))
                T(Insights.title(e), ts(16f, 700))
                if (e.text.isNotBlank()) T(e.text, ts(14f, 400, Mu.white(.72f), lineHeight = 1.45f), maxLines = 3, raw = true)
            }
        }
    }
}

@Composable
private fun WrappedPromo(onClick: () -> Unit) {
    val today = LocalDate.now()
    Box(Modifier.fillMaxWidth().heightIn(min = 170.dp).clip(RoundedCornerShape(34.dp)).tap("Итоги месяца", onClick = onClick)) {
        Box(Modifier.offset((-40).dp, (-60).dp).size(200.dp).softDisc(Mu.Yellow, 100.dp, 50.dp, .6f))
        Box(Modifier.align(Alignment.BottomEnd).offset(30.dp, 70.dp).size(180.dp).softDisc(Mu.Violet, 90.dp, 50.dp, .6f))
        Glass(RoundedCornerShape(34.dp), Modifier.fillMaxWidth().heightIn(min = 170.dp)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("ИТОГИ МЕСЯЦА", ts(13f, 700, Mu.white(.75f), letterPx = 1.2f))
                T("${Insights.monthName(today.monthValue)} откроется ${today.lengthOfMonth()}-го", ts(22f, 800, lineHeight = 1.2f))
                T("Цвета месяца, сон, что помогало и что повторялось. Можно отправить психиатру.", ts(14f, 400, Mu.white(.75f), lineHeight = 1.45f))
                T("Открыть →", ts(14f, 700))
            }
        }
    }
}

@Suppress("unused") private val keepTs = TextStyle.FULL
