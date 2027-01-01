package app.mushin.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import app.mushin.data.Profile
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.T
import app.mushin.ui.components.keyframes
import app.mushin.ui.components.loop
import app.mushin.ui.components.softDisc
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

private val Accents = listOf(0xFFF5D849, 0xFF5FA6ED, 0xFFD45FE0, 0xFFF55549, 0xFF8A6FF0, 0xFFF59A49, 0xFF33D17A, 0xFF5FA6ED, 0xFFF5D849).map { Color(it) }

private enum class K { Intro, Text, Date, Dx, Chips, List, Done }
private class Step(val k: K, val eb: String = "", val q: String = "", val hint: String = "", val ph: String = "", val skip: Boolean = false, val opts: List<String> = emptyList())

private val Steps = listOf(
    Step(K.Intro),
    Step(K.Text, "О тебе", "Как тебя зовут?", ph = "Имя"),
    Step(K.Date, "О тебе", "Когда у тебя день рождения?"),
    Step(K.Dx, "Здоровье", "Есть ли диагнозы?", "Необязательно, видишь только ты. Найди по названию или коду.", skip = true),
    Step(K.Chips, "Цель", "Зачем тебе отслеживать состояние?", "Можно выбрать несколько.", opts = listOf("Понять свои паттерны", "Для психиатра или терапевта", "Следить за лечением", "Меньше тревожиться", "Лучше спать", "Просто вести дневник")),
    Step(K.Text, "Жизнь", "Чем ты занимаешься?", ph = "Работа или учёба", skip = true),
    Step(K.List, "Жизнь", "Какое у тебя образование?", skip = true, opts = listOf("Школа", "Колледж", "Высшее", "Учёная степень", "Сейчас учусь")),
    Step(K.List, "Тело", "Сколько движения в твоей обычной неделе?", opts = listOf("Почти не двигаюсь", "Прогулки и бытовые дела", "Спорт 1–2 раза в неделю", "Спорт 3 раза и чаще", "Спорт — моя работа")),
    Step(K.Done),
)


private val Months = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")

/** Prototype screen 1: full-screen steps with a coloured glow that changes per step. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onDone: (Profile) -> Unit, initialStep: Int = 0, initial: Profile? = null,
    /** Show just this step and save it: one answer corrected from «Обо мне». */
    only: Int? = null,
    /** Set when the answers are being corrected: the way out without saving. */
    onClose: (() -> Unit)? = null,
) {
    var i by rememberSaveable { mutableIntStateOf(only ?: if (onClose != null && initialStep == 0) 1 else initialStep) }
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var job by rememberSaveable { mutableStateOf(initial?.job.orEmpty()) }
    val born = initial?.birth?.split("-")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 3 }
    var day by rememberSaveable { mutableIntStateOf(born?.get(2) ?: 1) }
    var month by rememberSaveable { mutableIntStateOf(born?.get(1) ?: 5) }
    var year by rememberSaveable { mutableIntStateOf(born?.get(0) ?: 1999) }
    var sel by remember { mutableStateOf(mapOf(4 to initial?.goals?.toList().orEmpty(), 6 to listOfNotNull(initial?.education?.ifEmpty { null }), 7 to listOfNotNull(initial?.activity?.ifEmpty { null }))) }
    // picked diagnoses survive going back and forth between steps, and come from the profile when editing it
    var dx by rememberSaveable { mutableStateOf(initial?.diagnoses?.toList().orEmpty()) }
    var sys11 by rememberSaveable { mutableStateOf(true) }
    var q by rememberSaveable { mutableStateOf("") }

    val s = Steps[i]
    val acc by animateColorAsState(Accents[i], tween(900), label = "acc")
    val accB by animateColorAsState(Accents[(i + 2) % Accents.size], tween(900), label = "accB")
    val pct by animateFloatAsState(i / (Steps.size - 1f), tween(500), label = "pct")

    fun finish() = onDone(
        Profile(
            onboarded = true, name = name.trim(), birth = "%04d-%02d-%02d".format(year, month, day), diagnoses = dx.toSet(),
            goals = sel[4].orEmpty().toSet(), job = job.trim(), education = sel[6]?.firstOrNull().orEmpty(), activity = sel[7]?.firstOrNull().orEmpty(),
        ),
    )
    /** One corrected answer: the rest of the profile stays as it was. */
    fun finishOne() {
        val p = initial ?: Profile()
        onDone(when (only) {
            1 -> p.copy(name = name.trim()); 2 -> p.copy(birth = "%04d-%02d-%02d".format(year, month, day)); 3 -> p.copy(diagnoses = dx.toSet()); 4 -> p.copy(goals = sel[4].orEmpty().toSet())
            5 -> p.copy(job = job.trim()); 6 -> p.copy(education = sel[6]?.firstOrNull().orEmpty()); else -> p.copy(activity = sel[7]?.firstOrNull().orEmpty())
        })
    }
    val next = { i = (i + 1).coerceAtMost(Steps.size - 1) }

    Screen {
        // drifting glows
        val la = loop(14f); val lb = loop(19f, true); val drift = arrayOf(floatArrayOf(0f, 0f, 1f), floatArrayOf(34f, -26f, 1.1f), floatArrayOf(0f, 0f, 1f))
        Box(
            Modifier.offset((-110).dp, (-140).dp).size(420.dp)
                .graphicsLayer { val ta = keyframes(la(), floatArrayOf(0f, .5f, 1f), drift); translationX = ta[0] * density; translationY = ta[1] * density; scaleX = ta[2]; scaleY = ta[2] }
                .softDisc(acc, 210.dp, 90.dp, .55f),
        )
        Box(
            Modifier.align(Alignment.BottomEnd).offset(130.dp, (-90).dp).size(340.dp)
                .graphicsLayer { val tb = keyframes(lb(), floatArrayOf(0f, .5f, 1f), drift); translationX = tb[0] * density; translationY = tb[1] * density; scaleX = tb[2]; scaleY = tb[2] }
                .softDisc(accB, 170.dp, 90.dp, .38f),
        )

        Column(Modifier.fillMaxSize().imePadding().padding(start = 24.dp, end = 24.dp, top = 60.dp, bottom = 36.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (i > 0) GlassIconButton(Ic.Back, "Назад", iconSize = 22.dp) { if (onClose != null && (only != null || i == 1)) onClose() else i = (i - 1).coerceAtLeast(0) }
                if (only == null) Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(999.dp)).background(Mu.white(.12f))) {
                    Box(Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(Mu.White))
                }
                if (only == null) T(if (i == 0) "" else "$i / ${Steps.size - 1}", ts(13f, 600, Mu.white(.66f)), Modifier.widthIn(min = 36.dp))
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterVertically),
            ) {
                when (s.k) {
                    K.Intro -> Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        T("mushin", ts(22f, 800, letterPx = -.4f))
                        T("Привет.\nДавай познакомимся", ts(46f, 800, letterPx = -1.2f, lineHeight = 1.05f))
                        T("Пара минут, чтобы приложение понимало тебя точнее. Всё, что ты расскажешь, хранится только у тебя.", ts(18f, 400, Mu.white(.72f), lineHeight = 1.5f))
                    }
                    K.Done -> Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        T("Спасибо, ${name.trim().ifEmpty { "что познакомились" }}.", ts(42f, 800, letterPx = -1f, lineHeight = 1.08f))
                        if (onClose == null) T("Дальше всё просто: раз в день, или когда захочется, отмечай, как ты. Словами, голосом или цветом.", ts(18f, 400, Mu.white(.72f), lineHeight = 1.5f))
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            T(s.eb.uppercase(), ts(14f, 700, acc, letterPx = 1.4f))
                            T(s.q, ts(34f, 800, letterPx = -.6f, lineHeight = 1.12f))
                            if (s.hint.isNotEmpty()) T(s.hint, ts(16f, 400, Mu.white(.66f), lineHeight = 1.45f))
                        }
                        when (s.k) {
                            K.Text -> {
                                val v = if (i == 1) name else job
                                Glass(RoundedCornerShape(38.dp), Modifier.fillMaxWidth().height(76.dp)) {
                                    Box(Modifier.fillMaxSize().padding(horizontal = 28.dp), contentAlignment = Alignment.CenterStart) {
                                        if (v.isEmpty()) T(s.ph, ts(22f, 600, Mu.white(.42f)))
                                        BasicTextField(v, { if (i == 1) name = it else job = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(22f, 600), cursorBrush = SolidColor(Mu.White))
                                    }
                                }
                            }
                            K.Date -> DateWheels(day, month, year, { day = it }, { month = it }, { year = it })
                            K.Dx -> DxPicker(sys11, { sys11 = it }, q, { q = it }, dx, { n -> dx = if (n in dx) dx - n else dx + n }, acc)
                            K.Chips -> FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                s.opts.forEach { o ->
                                    val on = sel[i].orEmpty().contains(o)
                                    OptionPill(o, on, acc, Modifier.height(52.dp), 26, 16f) {
                                        val cur = sel[i].orEmpty(); sel = sel + (i to if (on) cur - o else cur + o)
                                    }
                                }
                            }
                            K.List -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                s.opts.forEach { o ->
                                    OptionPill(o, sel[i].orEmpty().contains(o), acc, Modifier.fillMaxWidth().height(60.dp), 30, 17f, start = true) { sel = sel + (i to if (only != null && sel[i].orEmpty().contains(o)) emptyList() else listOf(o)) }
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (only != null) PrimaryButton("Сохранить") { finishOne() }
                else if (s.k == K.Done) PrimaryButton(if (onClose != null) "Сохранить" else "Как ты сейчас?") { finish() }
                else PrimaryButton(if (i == 0) "Начать" else "Дальше", onClick = next)
                if (s.skip && only == null) Box(Modifier.fillMaxWidth().height(44.dp).tap(onClick = next), contentAlignment = Alignment.Center) {
                    T("Пропустить", ts(15f, 600, Mu.white(.66f)))
                }
            }
        }
    }
}

@Composable
private fun OptionPill(label: String, on: Boolean, acc: Color, modifier: Modifier, radius: Int, size: Float, start: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) acc else Mu.white(.07f), tween(250), label = "bg")
    val fg by animateColorAsState(if (on) Mu.Ink else Mu.White, tween(250), label = "fg")
    val br by animateColorAsState(if (on) acc else Mu.white(.16f), tween(250), label = "br")
    val shape = RoundedCornerShape(radius.dp)
    Box(
        modifier.clip(shape).background(bg).border(1.dp, br, shape).tap(label, onClick = onClick).padding(horizontal = if (start) 24.dp else 22.dp),
        contentAlignment = if (start) Alignment.CenterStart else Alignment.Center,
    ) { T(label, ts(size, 600, fg)) }
}

/** Three no-keyboard wheels (day, month, year) with a glass band in the middle. */
@Composable
private fun DateWheels(day: Int, month: Int, year: Int, onDay: (Int) -> Unit, onMonth: (Int) -> Unit, onYear: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().height(220.dp)) {
        Glass(RoundedCornerShape(22.dp), Modifier.fillMaxWidth().offset(y = 88.dp).height(44.dp)) {}
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Wheel((1..31).map { "$it" }, day - 1, 22f, Modifier.weight(.8f)) { onDay(it + 1) }
            Wheel(Months, month - 1, 20f, Modifier.weight(1.4f)) { onMonth(it + 1) }
            Wheel((1950..2014).map { "$it" }, year - 1950, 22f, Modifier.weight(1f)) { onYear(it + 1950) }
        }
    }
}

@Composable
private fun Wheel(items: List<String>, selected: Int, size: Float, modifier: Modifier, onPick: (Int) -> Unit) {
    val st = rememberLazyListState(selected)
    var last by remember { mutableIntStateOf(-1) }
    // a light tick each time a new value passes the centre (not on the first layout)
    LaunchedEffect(st) { snapshotFlow { st.firstVisibleIndex() }.collect { if (last >= 0 && it != last) app.mushin.ui.components.Haptics.tick(); last = it; onPick(it) } }
    LazyColumn(
        modifier.fillMaxHeight()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0f to Color.Transparent, .35f to Color.Black, .65f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            },
        state = st, flingBehavior = rememberSnapFlingBehavior(st), contentPadding = PaddingValues(vertical = 88.dp),
    ) {
        itemsIndexed(items) { _, t -> Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) { T(t, ts(size, 700)) } }
    }
}

private fun androidx.compose.foundation.lazy.LazyListState.firstVisibleIndex(): Int =
    if (firstVisibleItemScrollOffset > layoutInfo.visibleItemsInfo.firstOrNull()?.size?.div(2) ?: 0) firstVisibleItemIndex + 1 else firstVisibleItemIndex

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DxPicker(sys11: Boolean, onSys: (Boolean) -> Unit, q: String, onQ: (String) -> Unit, picked: List<String>, toggle: (String) -> Unit, acc: Color) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    remember { app.mushin.data.Dx.init(ctx); 0 }
    val sys = if (sys11) 11 else 10
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Glass(RoundedCornerShape(24.dp), Modifier.fillMaxWidth().height(48.dp)) {
            Row(Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(true to "МКБ-11", false to "МКБ-10").forEach { (v, l) ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(if (sys11 == v) Mu.white(.16f) else Color.Transparent).tap(l) { onSys(v) },
                        contentAlignment = Alignment.Center,
                    ) { T(l, ts(15f, 700)) }
                }
            }
        }
        T(if (sys11) "МКБ-11: коды с цифры, например 6A70. Серым под кодом указан МКБ-10." else "МКБ-10: коды на F. Эти же коды стоят в DSM-5 и в большинстве справок.", ts(13f, 400, Mu.white(.55f), lineHeight = 1.4f), Modifier.padding(horizontal = 6.dp))
        Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth().height(56.dp)) {
            Box(Modifier.fillMaxSize().padding(horizontal = 22.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) T(if (sys11) "Название, код или сокращение: 6B00, ПТСР" else "Название, код или сокращение: F41, ОКР", ts(16f, 600, Mu.white(.42f)))
                BasicTextField(q, onQ, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(16f, 600), cursorBrush = SolidColor(Mu.White))
            }
        }
        if (picked.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            picked.forEach { id ->
                val d = app.mushin.data.Dx.find(id)
                val name = d?.title() ?: id
                val short = if (name.length > 22) name.take(20) + "…" else name
                Box(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(acc).tap("Убрать $name") { toggle(id) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    T((d?.let { it.code + " · " } ?: "") + short + " ×", ts(14f, 700, Mu.Ink), raw = true)
                }
            }
        }
        val found = remember(q, sys) { app.mushin.data.Dx.search(q, sys) }
        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (found.isEmpty()) T("Ничего не нашлось. Попробуй код из справки или другое слово.", ts(14f, 400, Mu.white(.6f)), Modifier.padding(6.dp))
            found.forEach { d ->
                // the same diagnosis picked earlier under the old short list still counts as picked
                val on = picked.any { it == d.id || app.mushin.data.Dx.find(it) == d }
                val shape = RoundedCornerShape(26.dp)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(if (on) Mu.white(.16f) else Mu.white(.05f))
                        .border(1.dp, if (on) acc else Mu.white(.12f), shape).tap(d.title()) { toggle(picked.firstOrNull { app.mushin.data.Dx.find(it) == d } ?: d.id) }.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(Modifier.widthIn(min = 62.dp)) {
                        T(d.code, ts(14f, 800, acc), raw = true)
                        if (d.other.isNotBlank()) T(d.other, ts(11f, 600, Mu.white(.45f)), raw = true)
                    }
                    T(d.title(), ts(15f, 600, lineHeight = 1.3f), raw = true)
                }
            }
        }
    }
}
