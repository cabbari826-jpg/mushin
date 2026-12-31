package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.mushin.data.Insights
import app.mushin.data.Med
import app.mushin.data.Pattern
import app.mushin.data.Patterns
import app.mushin.data.Profile
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.T
import app.mushin.ui.components.Tab
import app.mushin.ui.components.TabCapsule
import app.mushin.ui.components.goo
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import java.time.LocalDate

private val Section = ts(13f, 700, Mu.white(.6f), letterPx = 1.2f)
private val StepKinds = listOf("Триггер" to Mu.Red, "Мысль" to Mu.Magenta, "Что делаю" to Mu.Yellow, "Что помогло" to Mu.Green)

enum class Setting { Tremor, Close, About, Profile, Reminders, Word, Lang, Privacy, Backup, Lock, Haptics, Worry, Update, Speech, Licenses, LearnLog }

/** Prototype screen 13, tab «Я»: profile, my patterns, medicines, for the doctor, settings. */
@Composable
fun MeScreen(
    profile: Profile,
    entryCount: Int,
    patterns: List<Pattern>,
    meds: List<Med>,
    taken: Set<Long>,
    onTake: (Long) -> Unit,
    onAddMed: () -> Unit,
    onVisit: (period: Int) -> Unit,
    onExport: (period: Int) -> Unit,
    onSetting: (Setting) -> Unit,
    onTab: (Tab) -> Unit,
    remindLabel: String = "Утро и вечер",
    todayFx: Set<String> = emptySet(),
    onFx: (String) -> Unit = {},
    onTimeline: () -> Unit = {},
    onEditMed: (Long) -> Unit = {},
    lockOn: Boolean = false,
    hapticsOn: Boolean = true,
    speechLabel: String = "Google",
    worryLabel: String = "Выкл",
    onPdf: (period: Int) -> Unit = {},
) {
    var open by rememberSaveable { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableIntStateOf(1) }
    val shown = app.mushin.ui.components.rememberSteps(4)
    Screen(overlay = { TabCapsule(Tab.Me, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp), onTab) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(72.dp).goo(6.dp, 20f, -8f)) {
                    Blob(Mu.Green, 44.dp, 6f, Modifier.offset(4.dp, 8.dp))
                    Blob(Mu.Magenta, 36.dp, 7f, Modifier.offset(30.dp, 4.dp), reverse = true)
                    Blob(Mu.Blue, 34.dp, 5f, Modifier.offset(22.dp, 34.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    T(profile.name.ifEmpty { "Я" }, ts(28f, 800))
                    val since = runCatching { LocalDate.parse(profile.since) }.getOrNull()
                    T((since?.let { "Ведёшь дневник с ${it.dayOfMonth} ${Insights.monthGen(it.monthValue)} · " } ?: "") + countLabel(entryCount), ts(14f, 400, Mu.white(.62f)))
                }
            }

            T("МОИ ПАТТЕРНЫ", Section, Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp))
            if (patterns.isEmpty()) T("Пока цепочек не видно. Они появятся, когда в записях начнёт что-то повторяться.", ts(14f, 400, Mu.white(.62f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp))
            patterns.forEachIndexed { i, p ->
                val isOpen = open == i
                Glass(RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth().tap(p.title) { open = if (isOpen) -1 else i }, verticalAlignment = Alignment.CenterVertically) {
                            T(p.title, ts(17f, 800), Modifier.weight(1f))
                            T(Patterns.timesLabel(p.times), ts(13f, 600, Mu.white(.6f)))
                        }
                        val vals = listOf(p.trigger, p.thought, p.action, p.helped)
                        if (isOpen && p.note != null) T(p.note, ts(13f, 600, Mu.white(.6f)))
                        val steps = if (isOpen) vals.indices.toList() else listOf(0)
                        steps.forEach { j ->
                            val (k, c) = StepKinds[j]
                            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.width(18.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.padding(top = 2.dp).size(16.dp).clip(CircleShape).background(c))
                                    Box(Modifier.padding(top = 4.dp).width(3.dp).weight(1f).clip(RoundedCornerShape(2.dp)).background(if (isOpen && j < 3) Mu.white(.14f) else Color.Transparent))
                                }
                                Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    val guess = !p.seen[j]
                                    T((if (guess && j == 3) "Можно попробовать" else if (j == 3 && !p.said) "После этого было легче" else k).uppercase(), ts(12f, 700, c, letterPx = 1f))
                                    T(if (isOpen) vals[j] + (if (guess && j in 1..2) " (так часто бывает у людей)" else "") else vals[j] + " → …", ts(15f, 400, if (guess) Mu.white(.7f) else Mu.White, lineHeight = 1.4f))
                                    if (isOpen) p.from[j]?.let { T(it, ts(13f, 400, Mu.white(.55f), lineHeight = 1.4f), raw = true) }
                                }
                            }
                        }
                    }
                }
            }
            T("Цепочки собираются из слов в твоих записях за месяц. Под найденным шагом видно, из какой он записи. Остальное: общие подсказки, не про тебя лично.", ts(12f, 400, Mu.white(.55f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp))

            if (shown > 0) {
            T("ЛЕКАРСТВА", Section, Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp))
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    meds.forEach { m ->
                        val on = m.id in taken
                        // the name opens it for changes, the pill marks today's dose
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(Modifier.weight(1f).tap("Изменить: " + m.name) { onEditMed(m.id) }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                T(m.name, ts(16f, 700))
                                Row { T(m.time + " · каждый день", ts(13f, 400, Mu.white(.62f))); T(" · изменить", ts(13f, 600, Mu.SoftBlue)) }
                            }
                            Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) Mu.Green else Mu.white(.1f)).tap(m.name) { onTake(m.id) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                T(if (on) "Принято" else "Отметить", ts(13f, 800, if (on) Color(0xFF06200F) else Mu.White))
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                    }
                    Box(Modifier.fillMaxWidth().height(52.dp).tap(onClick = onAddMed).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                        T("+ Добавить лекарство", ts(15f, 700, Mu.SoftBlue))
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        T("Побочки сегодня, в одно касание", ts(14f, 700, Mu.white(.62f)))
                        FxChips(todayFx, onFx)
                    }
                }
            }
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).tap("Лекарства и самочувствие", onClick = onTimeline).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        T("Лекарства и самочувствие", ts(16f, 700))
                        T("Настроение, сон и напряжение на одной шкале со сменой схемы", ts(13f, 400, Mu.white(.62f)))
                    }
                    T("›", ts(18f, 400, Mu.white(.4f)))
                }
            }

            }
            if (shown > 1) {
            T("ДЛЯ ВРАЧА", Section, Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp))
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    T("Шпаргалка на приём: с чего начать, что изменилось, вопросы. Или сводка текстом и PDF с графиками.", ts(15f, 400, Mu.white(.82f), lineHeight = 1.5f))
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(28.dp)).background(Mu.Blue).tap("К приёму") { onVisit(period) }, contentAlignment = Alignment.Center) {
                            T("К приёму", ts(15f, 800, Color(0xFF06121F)))
                        }
                        Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(28.dp)).background(Mu.White).tap("Сводка текстом") { onExport(period) }, contentAlignment = Alignment.Center) {
                            T("Сводка текстом", ts(15f, 700, Mu.Black))
                        }
                    }
                    Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth().height(56.dp).tap("PDF для врача") { onPdf(period) }) { T("PDF с графиками", ts(15f, 700), Modifier.align(Alignment.Center)) }
                }
            }

            }
            if (shown > 2) {
            T("НАСТРОЙКИ", Section, Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp))
            val rows = listOf(
                Triple("Замечать дрожь", if (profile.tremor) "Вкл" else "Выкл", Setting.Tremor),
                Triple("Близкий человек для звонка", profile.closeName.ifEmpty { "Не задан" }, Setting.Close),
                Triple("Анкета о себе", "", Setting.Profile),
                Triple("Напоминания", remindLabel, Setting.Reminders),
                Triple("Время для тревог", worryLabel, Setting.Worry),
                Triple("Замок на вход", if (lockOn) "Вкл" else "Выкл", Setting.Lock),
                Triple("Распознавание речи", speechLabel, Setting.Speech),
                Triple("Виброотклик", if (hapticsOn) "Вкл" else "Выкл", Setting.Haptics),
                Triple("О слове mushin", "", Setting.Word),
                Triple("Язык", if (profile.lang == "en") "English" else "Русский", Setting.Lang),
                Triple("Резервная копия", "Google и файл", Setting.Backup),
                Triple("Журнал обучения", "", Setting.LearnLog),
                Triple("Приватность и данные", "", Setting.Privacy),
                Triple("Лицензии", "", Setting.Licenses),
                Triple("Обновления", app.mushin.BuildConfig.VERSION_NAME, Setting.Update),
            )
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    rows.forEachIndexed { i, (l, v, s) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).tap(l) { onSetting(s) }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            T(l, ts(16f, 600), Modifier.weight(1f)); T(v, ts(14f, 400, Mu.white(.55f))); T("›", ts(16f, 400, Mu.white(.4f)))
                        }
                        if (i < rows.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                    }
                }
            }
            }
        }
    }
}
