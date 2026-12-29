package app.mushin.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.mushin.data.Entry
import app.mushin.data.Library
import app.mushin.data.Worry
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Lab
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.Tab
import app.mushin.ui.components.TabCapsule
import app.mushin.ui.components.softDisc
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import kotlinx.coroutines.delay

/** Prototype screen «Читать»: an article for today, more articles, book quotes, exercises. */
@Composable
fun ReaderScreen(
    entries: List<Entry>, saved: Set<Int>, read: Map<String, Int>,
    onSave: (Int) -> Unit, onArticle: (String) -> Unit, onExercise: (String) -> Unit, onTab: (Tab) -> Unit,
) {
    val today = remember(entries) { Library.forToday(entries) }
    val shown = app.mushin.ui.components.rememberSteps(24)
    Screen(overlay = { TabCapsule(Tab.Read, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp), onTab) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            T("Читать", ts(30f, 800, letterPx = -.5f), Modifier.padding(horizontal = 8.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 250.dp).clip(RoundedCornerShape(36.dp)).tap(today.title) { onArticle(today.id) }) {
                Box(Modifier.offset((-50).dp, (-60).dp).size(240.dp).softDisc(today.color.copy(alpha = .7f), 70.dp, 40.dp))
                Box(Modifier.align(Alignment.BottomEnd).offset(60.dp, 80.dp).size(220.dp).softDisc(Mu.Green.copy(alpha = .65f), 60.dp, 40.dp))
                Glass(RoundedCornerShape(36.dp), Modifier.fillMaxWidth().heightIn(min = 250.dp)) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 250.dp).padding(24.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Box(Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = .35f)).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            T("Под твоё состояние сегодня", ts(13f, 700))
                        }
                        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            T(today.title, ts(26f, 800, lineHeight = 1.15f))
                            T("${today.minutes} ${minWord(today.minutes)} · " + today.feelings.take(2).joinToString { it.lowercase() } + progress(read[today.id]), ts(14f, 600, Mu.white(.78f)))
                        }
                    }
                }
            }
            Lab("Ещё для тебя", Modifier.padding(top = 8.dp))
            val list = remember(today) { Library.ofDay(Library.articles).filter { it.id != today.id } }
            list.take(3 + shown).forEach { a ->
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().tap(a.title) { onArticle(a.id) }) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).softDisc(a.color.copy(alpha = .55f), 26.dp, 10.dp)) { Box(Modifier.size(52.dp).clip(CircleShape).background(a.color)) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            T(a.title, ts(16f, 700, lineHeight = 1.3f)); T("${a.minutes} ${minWord(a.minutes)}" + progress(read[a.id]), ts(13f, 600, Mu.white(.6f)))
                        }
                    }
                }
            }
            if (shown > 4) Lab("Из книг", Modifier.padding(top = 8.dp))
            if (shown > 4) Row(Modifier.padding(horizontal = 0.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // saved quotes keep their place in the full list; the shelf starts at a new quote each day
                val all = Library.quotes
                remember { Library.ofDay(all) }.take(2 + (shown - 5)).forEach { q ->
                    val i = all.indexOf(q)
                    val on = i in saved
                    Glass(RoundedCornerShape(34.dp), Modifier.width(290.dp).height(250.dp)) {
                        Blob(q.color, 110.dp, 8f, Modifier.align(Alignment.TopEnd).offset(30.dp, (-30).dp))
                        Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            T("«${q.text}»", ts(19f, 700, lineHeight = 1.4f), Modifier.padding(end = 50.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { T(q.author, ts(14f, 700)); T(q.book, ts(13f, 400, Mu.white(.6f))) }
                                Box(Modifier.size(44.dp).clip(CircleShape).background(if (on) Mu.White else Mu.white(.1f)).tap(if (on) "Убрать из сохранённых" else "Сохранить цитату") { onSave(i) }, contentAlignment = Alignment.Center) {
                                    SvgIcon("M6 4h12v17l-6-4-6 4z", 18.dp, if (on) Mu.Black else Mu.White, filled = on)
                                }
                            }
                        }
                    }
                }
            }
            if (shown > 8) Lab("Упражнения", Modifier.padding(top = 8.dp))
            Library.exercises.take((shown - 8).coerceAtLeast(0)).forEach { e ->
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().tap(e.title) { onExercise(e.id) }) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Blob(e.color, 52.dp, e.speed)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { T(e.title, ts(16f, 700, lineHeight = 1.3f)); T(e.meta, ts(13f, 600, Mu.white(.6f))) }
                        SvgIcon("M9 5l7 7-7 7", 18.dp, Mu.white(.5f))
                    }
                }
            }
        }
    }
}

private fun progress(p: Int?) = when { p == null || p < 5 -> ""; p >= 98 -> " · прочитано"; else -> " · $p%" }
fun minWord(n: Int) = when { n % 10 == 1 && n % 100 != 11 -> "минута"; n % 10 in 2..4 && n % 100 !in 12..14 -> "минуты"; else -> "минут" }

/** Prototype «Статья»: mellow grey paper, a glass bar with reading progress and time left. */
@Composable
fun ArticleScreen(a: Library.Article, onBack: () -> Unit, onProgress: (Int) -> Unit, onTry: () -> Unit, notes: List<app.mushin.data.PlainNote> = emptyList(), onDropNote: (app.mushin.data.PlainNote) -> Unit = {}) {
    val scroll = rememberScrollState()
    val p = if (scroll.maxValue > 0) (scroll.value.toFloat() / scroll.maxValue).coerceIn(0f, 1f) else 0f
    LaunchedEffect(scroll) { snapshotFlow { if (scroll.maxValue > 0) scroll.value * 100 / scroll.maxValue else 0 }.collect { onProgress(it) } }
    val mins = kotlin.math.ceil(a.minutes * (1 - p)).toInt()
    Screen(background = Color(0xFF2A2A2D)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 24.dp, end = 24.dp, top = 140.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            T("${a.tag} · ${a.minutes} ${minWord(a.minutes)}".uppercase(), ts(13f, 700, a.accent, letterPx = 1.2f))
            T(a.title, ts(30f, 800, letterPx = -.5f, lineHeight = 1.15f))
            a.body.forEach { T(it, ts(17f, 400, Mu.white(.88f), lineHeight = 1.6f)) }
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().padding(top = 8.dp).tap("Попробуй сегодня", onClick = onTry)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T("Попробуй сегодня", ts(16f, 700)); T(a.tryToday, ts(15f, 400, Mu.white(.75f), lineHeight = 1.5f)); T("Сделать заметку", ts(14f, 700, a.accent))
                }
            PlainNotes(notes, onDropNote)
            }
            if (a.sources.isNotEmpty()) Sources(a.sources)
        }
        Glass(RoundedCornerShape(32.dp), Modifier.padding(start = 14.dp, end = 14.dp, top = 54.dp).fillMaxWidth().height(64.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Mu.white(.1f)).tap("Назад к статьям", onClick = onBack), contentAlignment = Alignment.Center) { SvgIcon(Ic.Back, 20.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Mu.white(.12f))) {
                        Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(a.accent))
                    }
                    T(if (mins == 0) "Дочитано" else "Осталось ≈ $mins мин", ts(12f, 600, Mu.white(.7f)))
                }
                T("${(p * 100).toInt()}%", ts(15f, 800, align = androidx.compose.ui.text.style.TextAlign.End), Modifier.padding(end = 10.dp).widthIn(min = 40.dp))
            }
        }
    }
}

/** Prototype «Упражнение»: worries put aside during the day, sorted in 15 evening minutes. */
@Composable
fun WorriesScreen(
    worries: List<Worry>, onChange: (List<Worry>) -> Unit, onBack: () -> Unit, onRemind: () -> Unit,
    remindOn: Boolean = false, remindAt: Int = 19 * 60, onRemindAt: (Boolean, Int) -> Unit = { _, _ -> },
) {
    var sec by rememberSaveable { mutableIntStateOf(900) }
    var run by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    var acting by remember { mutableIntStateOf(-1) }
    var action by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(run) { while (run && sec > 0) { delay(1000); sec--; if (sec == 0) { run = false; app.mushin.ui.components.Haptics.done() } } }
    val colors = listOf(Mu.Magenta, Mu.Violet, Mu.Orange, Mu.Blue, Mu.Red)
    val shown = worries.withIndex().filter { it.value.state != "drop" }
    val pending = worries.count { it.state == "open" }
    Screen {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 130.dp, bottom = 60.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            T("УПРАЖНЕНИЕ · 15 МИНУТ", ts(13f, 700, Color(0xFFDE82E8), letterPx = 1.2f))
            T("Время для тревог", ts(30f, 800, letterPx = -.5f, lineHeight = 1.15f))
            T("Днём тревоги складываются сюда, а не крутятся в голове. Вечером 15 минут разбираешь каждую: можно что-то сделать или пора отпустить.", ts(16f, 400, Mu.white(.72f), lineHeight = 1.55f))
            Glass(RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Canvas(Modifier.size(74.dp)) {
                        val w = 7.dp.toPx(); val r = 32.dp.toPx()
                        drawCircle(Mu.white(.12f), r, style = Stroke(w))
                        drawArc(Mu.Magenta, -90f, 360f * (1 - sec / 900f), false, Offset(size.width / 2 - r, size.height / 2 - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = Stroke(w, cap = StrokeCap.Round))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        T("${sec / 60}:" + "%02d".format(sec % 60), ts(30f, 800, letterPx = -.5f))
                        T(if (sec == 0) "Время вышло, остальное завтра" else if (run) "Идёт" else "Нажми, чтобы начать", ts(13f, 400, Mu.white(.6f)))
                    }
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Mu.White).tap(if (run) "Пауза" else "Старт") { if (sec > 0) run = !run }, contentAlignment = Alignment.Center) {
                        if (run) SvgIcon("M6 5h4v14H6zM14 5h4v14h-4z", 18.dp, Mu.Black, filled = true) else SvgIcon("M8 5v14l11-7z", 18.dp, Mu.Black, filled = true)
                    }
                }
            }
            // the daily slot: one reminder in the evening, opening this screen
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        T("Напоминать каждый день", ts(15f, 700))
                        T(if (remindOn) "в ${app.mushin.data.Tone.fmt(remindAt)}" else "Выкл", ts(13f, 400, Mu.white(.6f)))
                    }
                    if (remindOn) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Mu.white(.1f)).tap("Раньше") { onRemindAt(true, (remindAt - 30 + 1440) % 1440) }, contentAlignment = Alignment.Center) { T("−", ts(18f, 700)) }
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Mu.white(.1f)).tap("Позже") { onRemindAt(true, (remindAt + 30) % 1440) }, contentAlignment = Alignment.Center) { T("+", ts(18f, 700)) }
                    }
                    Box(
                        Modifier.width(52.dp).height(32.dp).clip(CircleShape).background(if (remindOn) Mu.Magenta else Mu.white(.16f)).tap("Напоминать каждый день") { onRemindAt(!remindOn, remindAt) },
                        contentAlignment = if (remindOn) Alignment.CenterEnd else Alignment.CenterStart,
                    ) { Box(Modifier.padding(3.dp).size(26.dp).clip(CircleShape).background(Mu.White)) }
                }
            }
            Lab("Отложено · " + if (worries.isNotEmpty() && pending == 0) "разобрано" else "$pending из ${worries.count { it.state != "drop" } + worries.count { it.state == "drop" }}", Modifier.padding(start = 4.dp, top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Glass(RoundedCornerShape(24.dp), Modifier.weight(1f).height(48.dp)) {
                    Box(Modifier.fillMaxSize().padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) T("Отложить тревогу", ts(15f, 400, Mu.white(.45f)))
                        BasicTextField(draft, { draft = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(15f, 400), cursorBrush = SolidColor(Mu.White))
                    }
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(Mu.Magenta).tap("Отложить") {
                    val d = draft.trim(); if (d.isNotEmpty()) { onChange(worries + Worry(d, day = java.time.LocalDate.now().toString())); draft = "" }
                }, contentAlignment = Alignment.Center) { T("+", ts(24f, 700, Mu.Black)) }
            }
            shown.forEach { (i, w) ->
                Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Blob(colors[i % colors.size], 22.dp, 6f, Modifier.padding(top = 2.dp)); T(w.text, ts(16f, 600, lineHeight = 1.45f), raw = true) }
                        when {
                            w.state == "open" && acting != i -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Pill("Могу сделать", Mu.Yellow, Mu.Black, Modifier.weight(1f)) { acting = i; action = "" }
                                Pill("Отпустить", Mu.white(.1f), Mu.White, Modifier.weight(1f)) { onChange(worries.mapIndexed { j, x -> if (j == i) x.copy(state = "drop") else x }) }
                            }
                            acting == i -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                T("Одно действие, реальное завтра", ts(13f, 700, Mu.Yellow))
                                Glass(RoundedCornerShape(22.dp), Modifier.fillMaxWidth().height(48.dp)) {
                                    Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                                        if (action.isEmpty()) T("Например: спросить прямо", ts(15f, 400, Mu.white(.45f)))
                                        BasicTextField(action, { action = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(15f, 400), cursorBrush = SolidColor(Mu.White))
                                    }
                                }
                                Pill("Готово", Mu.Yellow, Mu.Black, Modifier.fillMaxWidth()) {
                                    onChange(worries.mapIndexed { j, x -> if (j == i) x.copy(state = "act", action = action.trim()) else x }); acting = -1
                                }
                            }
                            w.state == "act" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                T("Одно действие, реальное завтра", ts(13f, 700, Mu.Yellow))
                                T(w.action.ifEmpty { "Решу завтра" }, ts(15f, 400, Mu.white(.85f), lineHeight = 1.45f))
                            }
                        }
                    }
                }
            }
            if (worries.isNotEmpty() && pending == 0) Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Blob(Mu.Blue, 70.dp, 6f)
                T("На сегодня всё", ts(20f, 800))
                T("Если тревога вернётся ночью, скажи ей: «завтра в 19:00». И отложи сюда.", ts(15f, 400, Mu.white(.66f), lineHeight = 1.5f, align = androidx.compose.ui.text.style.TextAlign.Center), Modifier.widthIn(max = 280.dp))
            }
            if (worries.isNotEmpty()) T("Начать заново", ts(13f, 700, Mu.white(.5f)), Modifier.align(Alignment.CenterHorizontally).padding(10.dp).tap("Начать заново") { onChange(emptyList()); sec = 900; run = false })
        }
        Glass(RoundedCornerShape(30.dp), Modifier.padding(start = 14.dp, end = 14.dp, top = 54.dp).fillMaxWidth().height(60.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Mu.white(.1f)).tap("Назад", onClick = onBack), contentAlignment = Alignment.Center) { SvgIcon(Ic.Back, 20.dp) }
                T(if (remindOn) "Каждый день в ${app.mushin.data.Tone.fmt(remindAt)}" else "Напоминание выключено", ts(14f, 600, Mu.white(.7f)), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(bg).tap(text, onClick = onClick), contentAlignment = Alignment.Center) { T(text, ts(14f, 700, fg)) }

/** A short step-by-step exercise in the article layout. */
@Composable
fun StepsScreen(e: Library.Exercise, onBack: () -> Unit, onWrite: () -> Unit, notes: List<app.mushin.data.PlainNote> = emptyList(), onDropNote: (app.mushin.data.PlainNote) -> Unit = {}) {
    Screen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 130.dp, bottom = 60.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            T("УПРАЖНЕНИЕ · " + e.meta.substringBefore(" ·").uppercase(), ts(13f, 700, e.color, letterPx = 1.2f))
            T(e.title, ts(30f, 800, letterPx = -.5f, lineHeight = 1.15f))
            e.steps.forEachIndexed { i, s ->
                Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(e.color), contentAlignment = Alignment.Center) { T("${i + 1}", ts(14f, 800, Mu.Black)) }
                        T(s, ts(16f, 500, lineHeight = 1.5f), Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            PlainNotes(notes, onDropNote)
            app.mushin.ui.components.PrimaryButton("Сделать заметку", onClick = onWrite)
        }
        Box(Modifier.padding(start = 20.dp, top = 58.dp)) { GlassIconButton(Ic.Back, "Назад", onClick = onBack) }
    }
}


/** «Источники» under an article: the text is Mushin's own, written from these pages; each opens in the browser. */
@Composable
private fun Sources(list: List<Library.Source>) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("ИСТОЧНИКИ", ts(13f, 700, Mu.white(.55f), letterPx = 1.2f))
        T("Текст написан для Mushin своими словами по материалам этих страниц. Большинство из них на английском.", ts(14f, 400, Mu.white(.6f), lineHeight = 1.45f))
        list.forEach { s ->
            val url = if (app.mushin.data.I18n.en && s.urlEn != null) s.urlEn else s.url
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Mu.white(.06f)).tap(s.site) {
                    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    T(s.page, ts(15f, 700)); T(s.site + " · " + android.net.Uri.parse(url).host.orEmpty().removePrefix("www."), ts(13f, 400, Mu.white(.6f)))
                }
                T("↗", ts(18f, 700, Mu.white(.7f)))
            }
        }
    }
}
