package app.mushin.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mushin.data.Reminders
import app.mushin.data.Tone
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Lab
import app.mushin.ui.components.T
import app.mushin.ui.components.Toggle
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import app.mushin.ui.theme.YujiSyuku

private val Slots = listOf(Triple("Утро", "Как спалось?", Mu.Yellow), Triple("Вечер", "Как прошёл день", Mu.Violet), Triple("Днём", "Короткая проверка", Mu.Blue))
private val Rules = listOf(
    "Не звать, если уже писал" to "Сегодня была запись: вечернее напоминание пропустим.",
    "Спросить ещё раз после тяжёлой записи" to "Через пару часов: «Как сейчас, легче?»",
    "Без счётчиков и «серий»" to "Никаких «ты пропустил 3 дня».",
)

/** Prototype screen 20: gentle reminders, no streaks, quiet hours. */
@Composable
fun RemindersScreen(r: Reminders, onBack: () -> Unit, onChange: (Reminders) -> Unit) {
    var pv by remember { mutableIntStateOf(0) }
    var pk by remember { mutableIntStateOf(0) }
    fun <T> List<T>.set(i: Int, v: T) = mapIndexed { j, x -> if (j == i) v else x }
    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 124.dp, bottom = 50.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            T("Напоминания", ts(30f, 800, letterPx = -.5f), Modifier.padding(horizontal = 6.dp))
            T("Mushin не торопит и не стыдит за пропуски. Только мягко зовёт.", ts(15f, 400, Mu.white(.65f), lineHeight = 1.5f), Modifier.padding(start = 6.dp, end = 6.dp, bottom = 4.dp))
            Box(Modifier.padding(horizontal = 6.dp).height(104.dp)) { Preview(r, pv, pk) }

            Lab("Когда")
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                Column {
                    Slots.forEachIndexed { i, (n, sub, c) ->
                        val on = r.on[i]
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(34.dp).alpha(if (on) 1f else .4f).clip(CircleShape).background(c))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                T(n, ts(16f, 700)); T(sub, ts(13f, 400, Mu.white(.55f)))
                            }
                            Row(Modifier.alpha(if (on) 1f else .4f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Step("−", "Раньше") { onChange(r.copy(time = r.time.set(i, maxOf(0, r.time[i] - 30)))); pv = i; pk++ }
                                T(Tone.fmt(r.time[i]), ts(15f, 800, align = TextAlign.Center), Modifier.widthIn(min = 46.dp))
                                Step("+", "Позже") { onChange(r.copy(time = r.time.set(i, minOf(23 * 60 + 30, r.time[i] + 30)))); pv = i; pk++ }
                            }
                            Toggle(on, n) { onChange(r.copy(on = r.on.set(i, !on))); pv = i; pk++ }
                        }
                        if (i < 2) Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                    }
                }
            }

            Lab("Как звать")
            Glass(RoundedCornerShape(26.dp), Modifier.fillMaxWidth()) {
                Row(Modifier.padding(5.dp)) {
                    Tone.names.forEachIndexed { i, n ->
                        val sel = i == r.tone
                        Box(
                            Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(21.dp)).background(if (sel) Mu.White else Color.Transparent)
                                .tap(n) { onChange(r.copy(tone = i)); pk++ },
                            contentAlignment = Alignment.Center,
                        ) { T(n, ts(14f, 700, if (sel) Mu.Black else Mu.white(.8f))) }
                    }
                }
            }

            Lab("Бережно")
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                Column {
                    Rules.forEachIndexed { i, (n, sub) ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                T(n, ts(15f, 700)); T(sub, ts(13f, 400, Mu.white(.55f), lineHeight = 1.4f))
                            }
                            Toggle(r.rules[i], n) { onChange(r.copy(rules = r.rules.set(i, !r.rules[i]))) }
                        }
                        if (i < 2) Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                    }
                }
            }
            T(
                "Тихие часы ${Tone.fmt(r.quietFrom)}–${Tone.fmt(r.quietTo)}: ни одного уведомления. Если пропустишь неделю, Mushin напишет один раз и замолчит.",
                ts(12f, 400, Mu.white(.45f), lineHeight = 1.5f), Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp),
            )
        }
        Box(Modifier.padding(start = 20.dp, top = 58.dp)) { GlassIconButton(Ic.Back, "Назад", onClick = onBack) }
    }
}

@Composable
private fun Step(s: String, label: String, onClick: () -> Unit) =
    Box(Modifier.size(28.dp).clip(CircleShape).background(Mu.white(.1f)).tap(label, onClick = onClick), contentAlignment = Alignment.Center) { T(s, ts(15f, 600)) }

/** The notification as it will look; drops in again on every change (animation drop .45s). */
@Composable
private fun Preview(r: Reminders, pv: Int, pk: Int) {
    val a = remember { Animatable(1f) }
    LaunchedEffect(pk) { if (pk > 0) { a.snapTo(0f); a.animateTo(1f, tween(450, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))) } }
    val silent = r.tone == 2
    Glass(
        RoundedCornerShape(24.dp),
        Modifier.fillMaxWidth().graphicsLayer { alpha = a.value; translationY = (1f - a.value) * -14f * density; val s = .97f + .03f * a.value; scaleX = s; scaleY = s },
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppGlyph(38)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row { T("mushin", ts(14f, 800), Modifier.weight(1f)); T(if (silent) "тихо" else Tone.fmt(r.time[pv]), ts(12f, 400, Mu.white(.5f))) }
                T(if (silent) "Без звука и баннера: на иконке появится маленькая капля." else Tone.texts[r.tone][pv], ts(14f, 400, Mu.white(.88f), lineHeight = 1.4f))
            }
        }
    }
}

/** The app mark: 無 red over 心 blue in Yuji Syuku on black. */
@Composable
fun AppGlyph(size: Int) {
    Column(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * .24f).dp)).background(Mu.Black).border(.5.dp, Mu.white(.2f), RoundedCornerShape((size * .24f).dp)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-size * .2f).dp, Alignment.CenterVertically),
    ) {
        val st = TextStyle(
            fontFamily = YujiSyuku, fontSize = (size * .38f).sp, lineHeight = (size * .4f).sp,
            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both),
        )
        T("無", st.copy(color = Mu.Red)); T("心", st.copy(color = Mu.Blue))
    }
}
