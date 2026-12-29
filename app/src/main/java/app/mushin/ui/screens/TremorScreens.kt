package app.mushin.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.mushin.data.TremorPrefs
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Lab
import app.mushin.ui.components.T
import app.mushin.ui.components.Toggle
import app.mushin.ui.components.keyframes
import app.mushin.ui.components.loop
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

/** Prototype screen 12 «Замечать дрожь». */
@Composable
fun SensorsScreen(on: Boolean, prefs: TremorPrefs, onBack: () -> Unit, onToggle: (Boolean) -> Unit, onPrefs: (TremorPrefs) -> Unit) {
    Screen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.padding(start = 4.dp)) { GlassIconButton(Ic.Back, "Назад", onClick = onBack) }
            T("Замечать дрожь", ts(30f, 800, letterPx = -.5f), Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp))
            T("Пока ты держишь телефон в приложении, например пишешь запись, оно замечает мелкую дрожь рук и мягко спрашивает, всё ли хорошо. Иногда сам не замечаешь, что тело напряжено.", ts(15f, 400, Mu.white(.72f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp))
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Line("Замечать дрожь в приложении", "Включается только с твоего согласия", on) { onToggle(!on) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                    Line("Молчать, когда я иду или еду", "Чтобы не было ложных вопросов", prefs.walkQuiet) { onPrefs(prefs.copy(walkQuiet = !prefs.walkQuiet)) }
                }
            }
            Lab("Спрашивать не чаще", Modifier.padding(start = 2.dp, top = 8.dp))
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                Row(Modifier.padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Каждый раз", "Раз в день", "Раз в неделю").forEachIndexed { i, l ->
                        Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(if (prefs.freq == i) Mu.white(.16f) else Color.Transparent).tap(l) { onPrefs(prefs.copy(freq = i)) }, contentAlignment = Alignment.Center) { T(l, ts(14f, 700)) }
                    }
                }
            }
            T("Датчик работает, только когда приложение открыто. Данные остаются на телефоне. Ходьба, транспорт и холод тоже дают дрожь, поэтому в движении приложение молчит. Это подсказка, а не медицинское измерение.", ts(12f, 400, Mu.white(.55f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun Line(label: String, sub: String, on: Boolean, flip: () -> Unit) =
    Row(Modifier.fillMaxWidth().height(68.dp).tap(label, onClick = flip).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { T(label, ts(16f, 700)); T(sub, ts(13f, 400, Mu.white(.62f), lineHeight = 1.4f)) }
        Toggle(on, label, onClick = flip)
    }

/** Prototype screen 11: the gentle «Всё хорошо?» sheet when the phone in hand shakes. */
@Composable
fun BoxScope.TremorSheet(onBreath: () -> Unit, onMark: () -> Unit, onAnswer: (String) -> Unit, onDismiss: () -> Unit) {
    app.mushin.ui.components.HideKeyboard()
    var a by remember { mutableStateOf<String?>(null) }
    val up = remember { Animatable(1f) }
    LaunchedEffect(Unit) { up.animateTo(0f, tween(550, 200, CubicBezierEasing(.2f, .9f, .3f, 1f))) }
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .45f)).tap("Закрыть", onClick = onDismiss))
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = size.height * up.value }
            .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)).background(Color(0xFF141416))
            .border(1.dp, Mu.white(.12f), RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(CircleShape).background(Mu.white(.25f)))
        val done = a
        if (done == null) {
            val jit = loop(.18f); val shake = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(-1.5f, 1f), floatArrayOf(1.5f, -1f), floatArrayOf(-1f, -1.5f), floatArrayOf(0f, 0f))
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Blob(Mu.Yellow, 64.dp, 4f, Modifier.graphicsLayer { val j = keyframes(jit(), floatArrayOf(0f, .25f, .5f, .75f, 1f), shake); translationX = j[0] * density; translationY = j[1] * density })
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    T("Руки немного дрожат", ts(22f, 800, lineHeight = 1.2f))
                    T("Пока ты писал, телефон в руке немного дрожал. Всё хорошо?", ts(14f, 400, Mu.white(.7f), lineHeight = 1.4f))
                }
            }
            Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.White).tap("Да, всё хорошо") { a = "ok"; onAnswer("ok") }, contentAlignment = Alignment.Center) { T("Да, всё хорошо", ts(17f, 700, Mu.Black)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.Blue).tap("Подышать", onClick = onBreath), contentAlignment = Alignment.Center) { T("Подышать", ts(16f, 800, Color(0xFF06121F))) }
                Glass(RoundedCornerShape(30.dp), Modifier.weight(1f).height(60.dp).tap("Отметить тревогу", onClick = onMark)) { T("Отметить тревогу", ts(16f, 700), Modifier.align(Alignment.Center)) }
            }
            Row(Modifier.fillMaxWidth()) {
                T("Это кофе или холод", ts(14f, 600, Mu.white(.7f)), Modifier.weight(1f).height(44.dp).padding(top = 12.dp).tap("Это кофе или холод") { a = "coffee"; onAnswer("coffee") })
                T("Не спрашивать сегодня", ts(14f, 600, Mu.white(.7f)), Modifier.height(44.dp).padding(top = 12.dp).tap("Не спрашивать сегодня") { a = "quiet"; onAnswer("quiet") })
            }
        } else {
            val (t, s) = when (done) {
                "coffee" -> "Понял, учту" to "Запомню, что в это время дрожь бывает от кофе или холода, и буду спрашивать реже."
                "quiet" -> "До завтра тишина" to "Сегодня больше не спрошу."
                else -> "Хорошо, рад слышать" to "Тогда продолжай запись. Если что, кнопка «Мне плохо» всегда на главной."
            }
            Column(Modifier.padding(top = 10.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T(t, ts(22f, 800)); T(s, ts(15f, 400, Mu.white(.72f), lineHeight = 1.45f))
                Glass(RoundedCornerShape(26.dp), Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp).tap("Продолжить", onClick = onDismiss)) { T("Продолжить", ts(15f, 700), Modifier.align(Alignment.Center)) }
            }
        }
    }
}

/**
 * Listens to the accelerometer only while the calling screen is shown. Calls [onNotice] once when
 * fine tremor holds for a few seconds, unless the user is walking (if asked), asked to be quiet today,
 * was asked recently (frequency), or said this hour is usually coffee or cold.
 */
@Composable
fun TremorWatch(enabled: Boolean, prefs: TremorPrefs, onNotice: () -> Unit) {
    if (!enabled) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val today = java.time.LocalDate.now().toString()
    val gap = listOf(0L, 20 * 3600_000L, 6 * 24 * 3600_000L)[prefs.freq.coerceIn(0, 2)]
    val allowed = prefs.quietDay != today && System.currentTimeMillis() - prefs.lastAsk >= gap && java.time.LocalTime.now().hour !in prefs.coffeeHours
    if (!allowed) return
    val tremor = remember { app.mushin.data.Tremor(ctx) }
    androidx.compose.runtime.DisposableEffect(Unit) { tremor.start(); onDispose { tremor.stop() } }
    // the sensor is only on while the app is on screen
    app.mushin.ui.components.OnStop(onStart = { tremor.start() }) { tremor.stop() }
    LaunchedEffect(Unit) {
        var hits = 0
        while (true) {
            kotlinx.coroutines.delay(1000)
            if (!tremor.enough()) continue
            val still = !(prefs.walkQuiet && tremor.moving())
            hits = if (still && tremor.level() >= 1) hits + 1 else 0
            if (hits >= 4) { tremor.stop(); onNotice(); break }
        }
    }
}

/**
 * Right after an entry with words about not wanting to live or self-harm: a gentle sheet that
 * offers the «Мне плохо» screen and a call. It never waits for an observation period.
 */
@Composable
fun BoxScope.CareSheet(closeName: String, onSos: () -> Unit, onCall: () -> Unit, onDismiss: () -> Unit) {
    app.mushin.ui.components.HideKeyboard()
    val up = remember { Animatable(1f) }
    LaunchedEffect(Unit) { up.animateTo(0f, tween(550, 200, CubicBezierEasing(.2f, .9f, .3f, 1f))) }
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .5f)))
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = size.height * up.value }
            .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)).background(Color(0xFF141416))
            .border(1.dp, Mu.white(.12f), RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(CircleShape).background(Mu.white(.25f)))
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Blob(Mu.SoftBlue, 64.dp, 6f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T("Спасибо, что написал это", ts(22f, 800, lineHeight = 1.2f))
                T("Похоже, сейчас очень тяжело. Ты не один, и с этим не нужно оставаться наедине.", ts(14f, 400, Mu.white(.75f), lineHeight = 1.4f))
            }
        }
        Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.White).tap("Открыть «Мне плохо»", onClick = onSos), contentAlignment = Alignment.Center) { T("Открыть «Мне плохо»", ts(17f, 700, Mu.Black)) }
        Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().height(60.dp).tap("Позвонить", onClick = onCall)) {
            T(if (closeName.isNotBlank()) "Позвонить: $closeName" else "Позвонить близкому", ts(16f, 700), Modifier.align(Alignment.Center))
        }
        T("Если есть риск, что ты себе навредишь, звони 112.", ts(13f, 400, Mu.white(.6f), lineHeight = 1.4f))
        T("Я сейчас в безопасности", ts(14f, 600, Mu.white(.7f)), Modifier.height(44.dp).padding(top = 12.dp).tap("Я сейчас в безопасности", onClick = onDismiss))
    }
}

/** Offered once, after the first saved entry: close the diary with the phone's lock. Off unless the person says yes. */
@Composable
fun BoxScope.LockOffer(onYes: () -> Unit, onNo: () -> Unit) {
    app.mushin.ui.components.HideKeyboard()
    val up = remember { Animatable(1f) }
    LaunchedEffect(Unit) { up.animateTo(0f, tween(550, 200, CubicBezierEasing(.2f, .9f, .3f, 1f))) }
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .5f)))
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = size.height * up.value }
            .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)).background(Color(0xFF141416))
            .border(1.dp, Mu.white(.12f), RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(CircleShape).background(Mu.white(.25f)))
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Blob(Mu.Yellow, 64.dp, 6f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T("Закрыть дневник?", ts(22f, 800, lineHeight = 1.2f))
                T("Записи личные. Mushin может открываться отпечатком, лицом или PIN телефона. Включить или выключить можно в любой момент в «Я».", ts(14f, 400, Mu.white(.75f), lineHeight = 1.4f))
            }
        }
        Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.White).tap("Включить замок", onClick = onYes), contentAlignment = Alignment.Center) { T("Включить замок", ts(17f, 700, Mu.Black)) }
        T("Не сейчас", ts(14f, 600, Mu.white(.7f)), Modifier.align(Alignment.CenterHorizontally).height(44.dp).padding(top = 12.dp).tap("Не сейчас", onClick = onNo))
    }
}

/** A newer Mushin on GitHub: what changed, and one button that downloads and opens Android's installer. */
@Composable
fun BoxScope.UpdateSheet(version: String, notes: String, onUpdate: (progress: (Float) -> Unit, failed: () -> Unit) -> Unit, onLater: () -> Unit) {
    app.mushin.ui.components.HideKeyboard()
    val up = remember { Animatable(1f) }
    LaunchedEffect(Unit) { up.animateTo(0f, tween(550, 200, CubicBezierEasing(.2f, .9f, .3f, 1f))) }
    var pct by remember { androidx.compose.runtime.mutableFloatStateOf(-1f) }
    var failed by remember { androidx.compose.runtime.mutableStateOf(false) }
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .5f)))
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = size.height * up.value }
            .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)).background(Color(0xFF141416))
            .border(1.dp, Mu.white(.12f), RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(CircleShape).background(Mu.white(.25f)))
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Blob(Mu.Green, 56.dp, 6f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T("Новая версия $version", ts(22f, 800, lineHeight = 1.2f), raw = true)
                T("Записи и настройки останутся на месте.", ts(14f, 400, Mu.white(.75f), lineHeight = 1.4f))
            }
        }
        if (notes.isNotBlank()) T(notes, ts(14f, 400, Mu.white(.8f), lineHeight = 1.45f), raw = true, maxLines = 8)
        val busy = pct >= 0f && !failed
        Box(
            Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.White)
                .tap("Обновить") { if (!busy) { failed = false; pct = 0f; onUpdate({ pct = it }, { failed = true }) } },
            contentAlignment = Alignment.Center,
        ) {
            if (busy) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(pct.coerceIn(0.02f, 1f)).background(Mu.Green.copy(alpha = .35f)))
            T(when { failed -> "Не скачалось. Ещё раз"; busy -> "Скачиваю… ${(pct * 100).toInt()}%"; else -> "Обновить" }, ts(17f, 700, Mu.Black))
        }
        T("Позже", ts(14f, 600, Mu.white(.7f)), Modifier.align(Alignment.CenterHorizontally).height(44.dp).padding(top = 12.dp).tap("Позже", onClick = onLater))
    }
}
