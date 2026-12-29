package app.mushin.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.mushin.data.Tremor
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.keyframes
import app.mushin.ui.components.loop
import app.mushin.ui.components.softDisc
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import kotlinx.coroutines.delay

private val Ink = Color(0xFF06121F)
private val Ground = listOf(
    listOf("5", "Найди 5 вещей, которые видишь", "Назови их про себя: цвет, форма. Не торопись.") to Mu.Blue,
    listOf("4", "Потрогай 4 вещи рядом", "Ткань одежды, стол, свои ладони. Какие они на ощупь?") to Mu.Green,
    listOf("3", "Услышь 3 звука", "Далёкие и близкие. Просто отметь их.") to Mu.Yellow,
    listOf("2", "Почувствуй 2 запаха", "Если запахов нет, вспомни два любимых.") to Mu.Orange,
    listOf("1", "Один медленный вдох", "И скажи себе: я здесь, я в безопасности.") to Mu.Violet,
)
private val Levels = listOf(
    Triple("Руки спокойные", "Дрожи почти нет. Если внутри всё ещё тревожно, подыши пару минут.", Mu.Green),
    Triple("Лёгкая дрожь", "Это частая реакция тела на тревогу. Дыхание с длинным выдохом помогает её снять.", Mu.Yellow),
    Triple("Заметная дрожь", "Тело сейчас в режиме тревоги. Это неприятно, но не опасно. Давай подышим вместе.", Mu.Red),
)

/** Prototype screen 9 «Мне плохо»: breathing with a drop, grounding 5-4-3-2-1, tremor check, calls. */
@Composable
fun SosScreen(closeName: String, onClose: () -> Unit, onCallClose: () -> Unit, onCall112: () -> Unit, start: String = "home") {
    var mode by rememberSaveable { mutableStateOf(start) }
    Screen {
        when (mode) {
            "breath" -> Breath(onClose)
            "ground" -> GroundSteps { mode = "breath" }
            "here" -> HereSteps(onGround = { mode = "ground" }, onBreath = { mode = "breath" })
            "shake" -> Shake { mode = "breath" }
            else -> Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 130.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                T("Ты не один.\nЭто пройдёт.", ts(34f, 800, letterPx = -.6f, lineHeight = 1.1f), Modifier.padding(bottom = 4.dp))
                T("Паника пугает, но она не опасна и спадает за несколько минут. Выбери, что сейчас проще.", ts(17f, 400, Mu.white(.75f), lineHeight = 1.45f), Modifier.padding(bottom = 8.dp))
                Row(
                    Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(44.dp)).background(Mu.Blue).tap("Подышать со мной") { mode = "breath" }.padding(horizontal = 26.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Blob(Ink.copy(alpha = .9f), 40.dp, 5f)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { T("Подышать со мной", ts(19f, 800, Ink)); T("2 минуты, просто следи за каплей", ts(14f, 600, Ink)) }
                }
                Big("Вернуться в «здесь и сейчас»", "5 вещей вокруг, по шагам") { mode = "ground" }
                Big("Всё как в тумане или накрывает прошлым", "Где я, какой сегодня день, холод, опора") { mode = "here" }
                Big("Проверить дрожь в руках", "Положи телефон на ладонь на 10 секунд") { mode = "shake" }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Glass(RoundedCornerShape(30.dp), Modifier.weight(1f).height(60.dp).tap("Позвонить близкому", onClick = onCallClose)) {
                        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SvgIcon("M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z", 18.dp)
                            T(closeName.ifBlank { "Близкому" }, ts(16f, 700), maxLines = 1)
                        }
                    }
                    Box(Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.Red).tap("Экстренно: 112", onClick = onCall112), contentAlignment = Alignment.Center) {
                        T("Экстренно: 112", ts(16f, 700, Color(0xFF1A0503)))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 58.dp)) {
            if (mode != "home") GlassIconButton(Ic.Back, "Назад") { if (start == "breath") onClose() else mode = "home" }
            Spacer(Modifier.weight(1f))
            GlassIconButton(Ic.Close, "Закрыть", onClick = onClose)
        }
    }
}

@Composable
private fun Big(title: String, sub: String, onClick: () -> Unit) =
    Glass(RoundedCornerShape(38.dp), Modifier.fillMaxWidth().height(76.dp).tap(title, onClick = onClick)) {
        Column(Modifier.fillMaxHeight().padding(horizontal = 26.dp), verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
            T(title, ts(18f, 700)); T(sub, ts(14f, 400, Mu.white(.7f)))
        }
    }

const val BREATH_CYCLES = 8

/** Breathe in 4 · hold 4 · out 6, eight cycles (about two minutes), then it ends by itself with a quiet «Готово». */
@Composable
fun Breath(onClose: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.key(round) { BreathRound(onClose) { round++ } }
}

@Composable
private fun BreathRound(onClose: () -> Unit, onAgain: () -> Unit) {
    app.mushin.ui.components.KeepScreenOn()
    // one clock for the drop, the words and the end
    var ms by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val t = (ms / 1000).toInt()
    val done = t >= BREATH_CYCLES * 14
    LaunchedEffect(Unit) {
        val from = androidx.compose.animation.core.withInfiniteAnimationFrameMillis { it }
        while (ms < BREATH_CYCLES * 14_000L) ms = androidx.compose.animation.core.withInfiniteAnimationFrameMillis { it } - from
    }
    // a light tap on each phase change, so it can be followed with eyes closed
    LaunchedEffect(t) { if (done) app.mushin.ui.components.Haptics.done() else if (t > 0 && t % 14 in setOf(0, 4, 8)) app.mushin.ui.components.Haptics.tap() }
    if (done) {
        Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 150.dp, bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.weight(1f))
            Blob(Mu.Blue, 150.dp, 9f)
            T("Готово", ts(34f, 800), Modifier.padding(top = 16.dp))
            T("Две минуты позади. Если ещё накрывает, это нормально, можно подышать ещё.", ts(17f, 400, Mu.white(.75f), lineHeight = 1.5f, align = TextAlign.Center))
            Spacer(Modifier.weight(1f))
            PrimaryButton("Закончить", onClick = onClose)
            T("Ещё раз", ts(16f, 700, Mu.white(.7f)), Modifier.padding(6.dp).tap("Ещё раз", onClick = onAgain))
        }
        return
    }
    val k = keyframes((ms % 14_000) / 14_000f, floatArrayOf(0f, .286f, .571f, 1f), arrayOf(floatArrayOf(.55f), floatArrayOf(1f), floatArrayOf(1f), floatArrayOf(.55f)))[0]
    val c = t % 14
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterVertically)) {
        Box(Modifier.size(300.dp).graphicsLayer { scaleX = k; scaleY = k }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(300.dp).softDisc(Mu.Blue.copy(alpha = .6f), 150.dp, 40.dp))
            Blob(Mu.Blue, 300.dp, 7f)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T(if (c < 4) "Вдох" else if (c < 8) "Задержи" else "Медленный выдох", ts(32f, 800))
            T("Вдох 4 · пауза 4 · выдох 6. Цикл ${t / 14 + 1} из $BREATH_CYCLES", ts(16f, 400, Mu.white(.7f), align = TextAlign.Center))
        }
    }
}

@Composable
private fun GroundSteps(onBreath: () -> Unit) {
    var g by rememberSaveable { mutableIntStateOf(0) }
    val (txt, col) = Ground[g]
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 150.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ground.indices.forEach { i -> Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (i <= g) col else Mu.white(.15f))) } }
        T(txt[0], ts(96f, 800, col, lineHeight = 1f))
        T(txt[1], ts(30f, 800, lineHeight = 1.15f))
        T(txt[2], ts(17f, 400, Mu.white(.75f), lineHeight = 1.5f))
        Spacer(Modifier.weight(1f))
        PrimaryButton(if (g < 4) "Готово, дальше" else "Подышать ещё") { if (g < 4) g++ else onBreath() }
    }
}

/** For feeling unreal, detached or pulled back into a memory: date and place, feet, cold, a strong taste, then 5-4-3-2-1. */
@Composable
fun HereSteps(onGround: () -> Unit, onBreath: () -> Unit, now: java.time.LocalDateTime? = null) {
    var g by rememberSaveable { mutableIntStateOf(0) }
    var clock by remember { mutableStateOf(now ?: java.time.LocalDateTime.now()) }
    LaunchedEffect(now) { if (now == null) while (true) { delay(1000); clock = java.time.LocalDateTime.now() } }
    val days = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")
    val steps = listOf(
        Triple("%02d:%02d".format(clock.hour, clock.minute), "Сегодня ${days[clock.dayOfWeek.value - 1]}, ${clock.dayOfMonth} ${app.mushin.data.Insights.monthGen(clock.monthValue)}", "Скажи вслух, где ты: комната, город. Это происходит сейчас, а не тогда.") ,
        Triple("Опора", "Упрись ступнями в пол", "Надави сильнее и почувствуй, как пол держит тебя. Ты здесь, в своём теле."),
        Triple("Холод", "Холодная вода", "Подержи запястья под холодной водой или умой лицо, секунд тридцать. Можно просто взять что-то холодное в руки."),
        Triple("Вкус", "Что-то с сильным вкусом", "Мятная конфета, лимон, жвачка. Резкий вкус возвращает в настоящее."),
        Triple("Цвет", "Найди вокруг 5 синих вещей", "Назови каждую про себя. Если синих нет, ищи любой другой цвет."),
    )
    val cols = listOf(Mu.Blue, Mu.Green, Mu.SoftBlue, Mu.Yellow, Mu.Violet)
    val (big, title, note) = steps[g]
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 150.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { steps.indices.forEach { i -> Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (i <= g) cols[g] else Mu.white(.15f))) } }
        T(big, ts(if (g == 0) 84f else 64f, 800, cols[g], lineHeight = 1f), raw = g == 0)
        T(title, ts(30f, 800, lineHeight = 1.15f))
        T(note, ts(17f, 400, Mu.white(.75f), lineHeight = 1.5f))
        Spacer(Modifier.weight(1f))
        if (g < steps.lastIndex) PrimaryButton("Готово, дальше") { g++ }
        else {
            PrimaryButton("Дальше: 5-4-3-2-1", onClick = onGround)
            T("Подышать", ts(16f, 700, Mu.white(.7f)), Modifier.align(Alignment.CenterHorizontally).padding(6.dp).tap("Подышать", onClick = onBreath))
        }
    }
}

/** Phone on the open palm for 10 s; the accelerometer tells calm, light or noticeable tremor. */
@Composable
private fun Shake(onBreath: () -> Unit) {
    val ctx = LocalContext.current
    val tremor = remember { Tremor(ctx) }
    var st by rememberSaveable { mutableStateOf("idle") }
    var sec by rememberSaveable { mutableIntStateOf(0) }
    var level by rememberSaveable { mutableIntStateOf(0) }
    var real by rememberSaveable { mutableStateOf(true) }
    DisposableEffect(Unit) { onDispose { tremor.stop() } }
    LaunchedEffect(st) {
        if (st == "run") {
            tremor.reset(); tremor.start(); sec = 0
            while (sec < 10) { delay(1000); sec++ }
            tremor.stop(); real = tremor.available && tremor.samples > 20; level = if (real) tremor.level() else 1; st = "done"
        }
    }
    val done = st == "done"
    val col = if (done) Levels[level].third else Mu.Blue
    val size by animateDpAsState(if (done) listOf(120, 150, 180)[level].dp else 140.dp, tween(400), label = "blob")
    val jit = if (done && level > 0) loop(if (level == 1) .25f else .12f) else null
    val shake = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(-3f, 2f), floatArrayOf(3f, -2f), floatArrayOf(-2f, -3f), floatArrayOf(0f, 0f))
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 150.dp, bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) { Blob(col, size, 5f, Modifier.graphicsLayer { if (jit != null) { val j = keyframes(jit(), floatArrayOf(0f, .25f, .5f, .75f, 1f), shake); translationX = j[0] * density; translationY = j[1] * density } }) }
        T(if (done) Levels[level].first else if (st == "run") "Держи ровно… ${10 - sec}" else "Положи телефон на открытую ладонь", ts(28f, 800, lineHeight = 1.2f, align = TextAlign.Center))
        T(
            if (done) Levels[level].second + if (real) "" else " (Датчик движения недоступен, результат примерный.)"
            else if (st == "run") "Не сжимай его, просто держи. Датчик телефона чувствует даже мелкую дрожь."
            else "Вытяни руку перед собой и подержи 10 секунд. Это не диагноз, просто подсказка для тебя.",
            ts(16f, 400, Mu.white(.75f), lineHeight = 1.5f, align = TextAlign.Center),
        )
        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Mu.white(.12f))) { Box(Modifier.fillMaxWidth(sec / 10f).fillMaxHeight().clip(CircleShape).background(col)) }
        Spacer(Modifier.weight(1f))
        if (done) Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(Mu.Blue).tap("Подышать вместе", onClick = onBreath), contentAlignment = Alignment.Center) { T("Подышать вместе", ts(18f, 800, Ink)) }
        if (st == "idle") PrimaryButton("Начать проверку") { st = "run" }
    }
}
