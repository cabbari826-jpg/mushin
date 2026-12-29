package app.mushin.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.unit.dp
import app.mushin.data.Emotions
import app.mushin.data.Entry
import app.mushin.data.I18n
import app.mushin.data.Felt
import app.mushin.data.Sleep
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Orbits
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.Tab
import app.mushin.ui.components.TabCapsule
import app.mushin.ui.components.goo
import app.mushin.ui.components.keyframes
import app.mushin.ui.components.loop
import app.mushin.ui.components.softDisc
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.greeting
import app.mushin.ui.theme.Mu
import app.mushin.ui.todayLabel
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val SleepColors = listOf(Color(0xFFF55549), Color(0xFFF59A49), Color(0xFFF5D849), Color(0xFF82BAF1), Color(0xFF33D17A))
private val SleepWords = listOf("ужасно", "плохо", "так себе", "хорошо", "отлично")

/**
 * Tab 1 "Сейчас". Empty until today's first entry (prototype screen 2); after an entry the
 * entry's colours float around (screen 4).
 */
@Composable
fun NowScreen(
    today: Entry?,
    sleep: Sleep?,
    onSleep: (mark: Int?, hours: Int) -> Unit,
    onWrite: () -> Unit,
    onVoice: () -> Unit,
    onSos: () -> Unit,
    onTab: (Tab) -> Unit,
    praise: String? = null,
    onSleepTip: (() -> Unit)? = null,
    earlier: List<Felt> = emptyList(),
) {
    // The words and the buttons take what they need, the drops get the rest of the height: nothing overlaps
    // on a small phone or with a large font. On a phone as tall as the design the drops keep their full size.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val dens = androidx.compose.ui.platform.LocalDensity.current
    var words by remember { mutableIntStateOf(0) }
    var actions by remember { mutableIntStateOf(0) }
    val field = if (words == 0 || actions == 0) 348.dp else with(dens) { (maxHeight - 130.dp - words.toDp() - 20.dp - actions.toDp() - 116.dp).coerceIn(60.dp, 348.dp) }
    val actionsTop = 130.dp + field + with(dens) { words.toDp() } + 20.dp
    val wide = maxWidth; val tall = maxHeight
    Screen(overlay = {
        SosPill(Modifier.align(Alignment.TopEnd).padding(top = 66.dp, end = 20.dp), onSos)
        TabCapsule(Tab.Now, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp), onTab)
        // «Как спалось?» asks only in the first half of the day and only until answered or put off for today.
        // An answer stays on screen for a moment, then the card goes away.
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val day = java.time.LocalDate.now().toString()
        val prefs = remember { ctx.getSharedPreferences("mushin", android.content.Context.MODE_PRIVATE) }
        var skipped by androidx.compose.runtime.remember(day) { androidx.compose.runtime.mutableStateOf(prefs.getString("sleepSkip", "") == day) }
        var justAnswered by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(justAnswered) { if (justAnswered) { kotlinx.coroutines.delay(2500); justAnswered = false } }
        // after an entry that named the hours («спал часов пять») there is nothing left to ask
        val ask = (sleep?.mark ?: 0) == 0 && (today == null || sleep == null) && !skipped && SleepClock.hour() < SLEEP_ASK_UNTIL
        val answer: (Int?, Int) -> Unit = { mark, h -> onSleep(mark, h); if ((mark ?: 0) > 0) justAnswered = true }
        val later = { prefs.edit().putString("sleepSkip", day).apply(); skipped = true }
        if (today == null) androidx.compose.animation.AnimatedVisibility(ask || justAnswered, Modifier.align(Alignment.BottomCenter),
            enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
            SleepAsk(sleep, answer, later, Modifier.padding(start = 14.dp, end = 14.dp, bottom = 120.dp).onSizeChanged { actions = it.height }.testTag("now-actions"))
        } else Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = actionsTop).onSizeChanged { actions = it.height }.testTag("now-actions"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            androidx.compose.animation.AnimatedVisibility(ask || justAnswered, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                SleepPills(sleep, answer, later, Modifier)
            }
            // feelings change during the day: a new entry is always one tap away, it never replaces the last one
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillAction("Ещё запись", Ic.Pen, onWrite, small = true)
                PillAction("Сказать", Ic.Mic, onVoice, small = true)
            }
            // the entry complains about sleep or names a short night: one quiet link to the sleep article
            if (onSleepTip != null && !(ask || justAnswered)) SleepTip(Modifier, onSleepTip)
        }
    }) {
        if (today == null) EmptyNow(with(dens) { tall - 132.dp - actions.toDp() }, onWrite, onVoice)
        else AfterNow(today, praise, earlier, field, wide) { words = it }
    }
    }
}

@Composable
fun SosPill(modifier: Modifier, onClick: () -> Unit) {
    Glass(RoundedCornerShape(24.dp), modifier.height(48.dp).tap("Мне плохо", onClick = onClick)) {
        Row(Modifier.align(Alignment.Center).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(Mu.Red))
            T("Мне плохо", ts(15f, 700))
        }
    }
}

@Composable
private fun Header(title: String) {
    Column(Modifier.padding(start = 28.dp, end = 170.dp, top = 64.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OneLine(todayLabel(), 15, ts(15f, 600, Mu.white(.62f)))
        OneLine(title, 30, ts(30f, 800, letterPx = -.5f))
    }
}

/** One line that gets smaller rather than run under «Мне плохо» on a narrow phone. */
@Composable
private fun OneLine(text: String, size: Int, style: androidx.compose.ui.text.TextStyle) = androidx.compose.foundation.text.BasicText(
    I18n.tr(text), style = style, maxLines = 1, softWrap = false,
    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = size.sp, stepSize = .5f.sp),
)

@Composable
private fun EmptyNow(bottom: Dp, onWrite: () -> Unit, onVoice: () -> Unit) {
    Header(greeting())
    val dens = androidx.compose.ui.platform.LocalDensity.current
    var all by remember { mutableIntStateOf(0) }
    var circlePx by remember { mutableIntStateOf(0) }
    // the circle gives way first when the sleep question needs the room
    val circle = if (all == 0) 180.dp else with(dens) { (bottom - 150.dp - (all - circlePx).toDp()).coerceIn(72.dp, 180.dp) }
    Column(
        Modifier.fillMaxWidth().padding(top = 150.dp).onSizeChanged { all = it.height }.testTag("now-words"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // breathe: scale 1→1.12, opacity .55→.9 over 6s
        val t = loop(6f)
        val breath = arrayOf(floatArrayOf(1f, .55f), floatArrayOf(1.12f, .9f), floatArrayOf(1f, .55f))
        Box(Modifier.size(circle).onSizeChanged { circlePx = it.height }.tap("Отметить состояние", onClick = onWrite), contentAlignment = Alignment.Center) {
            // the layer must hold the whole glow (radius 120 + 2.5·40, ×1.12 breathing), or its edge shows as a square
            Box(Modifier.requiredSize(500.dp).graphicsLayer { val k = keyframes(t(), floatArrayOf(0f, .5f, 1f), breath); scaleX = k[0] * (circle / 180.dp); scaleY = scaleX; alpha = k[1] }.softDisc(Mu.white(.16f), 120.dp, 40.dp))
            Glass(CircleShape, Modifier.size(circle)) {}
            SvgIcon(Ic.Plus, 44.dp, strokeWidth = 1.6f)
        }
        Column(Modifier.padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("Как ты сейчас?", ts(24f, 700, align = TextAlign.Center))
            T("Расскажи словами или голосом. Можно просто выбрать цвет.", ts(15f, 500, Mu.white(.62f), lineHeight = 1.45f, align = TextAlign.Center))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillAction("Написать", Ic.Pen, onWrite)
            PillAction("Сказать", Ic.Mic, onVoice)
        }
    }
}

@Composable
private fun PillAction(label: String, icon: String, onClick: () -> Unit, small: Boolean = false) {
    Glass(RoundedCornerShape(28.dp), Modifier.height(if (small) 48.dp else 56.dp).tap(label, onClick = onClick)) {
        Row(Modifier.align(Alignment.Center).padding(horizontal = if (small) 20.dp else 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SvgIcon(icon, if (small) 18.dp else 20.dp)
            T(label, ts(if (small) 15f else 16f, 600))
        }
    }
}

/** Free places at the edges of the field for the day's earlier drops: x, y of the centre, dp. */
private val EarlierSpots = listOf(46 to 268, 344 to 40, 36 to 34, 352 to 256)

/** «Раньше: …» on one line: only whole names, the strongest first. */
internal fun earlierLine(names: List<String>): String {
    var line = I18n.tr("Раньше") + ": " + names.first()
    for (n in names.drop(1)) { if (line.length + n.length + 3 > 48) break; line += " · $n" }
    return line
}

/** An earlier feeling: the same colour, muted but still opaque. */
private fun muted(c: Color) = androidx.compose.ui.graphics.lerp(c, Color(0xFF1B1B1F), .5f)

/**
 * Screen 4: the entry's colours float in a goo layer; drop size follows the strongest feelings. What was
 * felt [earlier] today stays around them, small and muted, so the day's change is visible.
 */
@Composable
private fun AfterNow(e: Entry, praise: String?, earlier: List<Felt>, field: Dp, wide: Dp, onWords: (Int) -> Unit) {
    val top = e.felt.sortedByDescending { it.intensity }.take(3)
    val c = top.map { Emotions.color(it.name) }
    val c1 = c.getOrElse(0) { Mu.Green }; val c2 = c.getOrElse(1) { c1 }; val c3 = c.getOrElse(2) { c2 }
    val sp = 16f
    // their own layer below: in the shared goo the muted drops would melt into the bright ones
    val fit = minOf(1f, field / 330.dp, wide / 390.dp)
    Box(Modifier.fillMaxWidth().padding(top = 130.dp).height(field), contentAlignment = Alignment.Center) {
    Box(Modifier.requiredSize(390.dp, 330.dp).graphicsLayer { scaleX = fit; scaleY = fit }) {
    Box(Modifier.fillMaxSize()) {
        earlier.take(EarlierSpots.size).forEachIndexed { i, f ->
            val size = 26 + f.intensity.coerceIn(0, 100) * 22 / 100
            val (x, y) = EarlierSpots[i]
            OrbitBlob(muted(Emotions.color(f.name)), x - size / 2, y - size / 2, size, Orbits.bob, 9f + i, i % 2 == 1, 6f + i * .5f, i % 2 == 0)
        }
    }
    Box(Modifier.fillMaxSize().goo(12.dp, 24f, -10f)) {
        OrbitBlob(c1, 60, 60, 170, Orbits.o1, sp, false, 7f, false)
        OrbitBlob(c1, 110, 30, 44, Orbits.o3, Math.round(sp * 1.25f).toFloat(), true, 5f, false)
        OrbitBlob(c2, 190, 70, 130, Orbits.o2, Math.round(sp * 1.25f).toFloat(), false, 8f, true)
        OrbitBlob(c2, 270, 200, 38, Orbits.o1, Math.round(sp * .85f).toFloat(), true, 6f, false)
        OrbitBlob(c3, 130, 180, 95, Orbits.o3, Math.round(sp * .85f).toFloat(), false, 6.5f, false)
    }
    }
    }
    Header("Записано")
    Column(Modifier.fillMaxWidth().padding(top = 130.dp + field).onSizeChanged { onWords(it.height) }.testTag("now-words"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        T(top.joinToString(" · ") { it.name }, ts(20f, 800, align = TextAlign.Center), Modifier.padding(horizontal = 20.dp))
        val time = DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault()))
        T("$time · размер капли = сила чувства", ts(15f, 600, Mu.white(.82f)))
        if (earlier.isNotEmpty()) T(earlierLine(earlier.map { I18n.tr(it.name) }), ts(13f, 600, Mu.white(.6f), align = TextAlign.Center), Modifier.padding(horizontal = 28.dp), maxLines = 1, raw = true)
        // praise for keeping the diary: only on milestone days (1, 3, 7, 14, 21, 30…), never about gaps
        if (praise != null) T(praise, ts(14f, 600, Mu.Yellow, align = TextAlign.Center), Modifier.padding(horizontal = 28.dp))
    }
}

@Composable
private fun OrbitBlob(color: Color, x: Int, y: Int, size: Int, path: Array<FloatArray>, seconds: Float, reverse: Boolean, morph: Float, morphReverse: Boolean) {
    val clock = loop(seconds, reverse)
    Blob(color, size.dp, morph, Modifier.offset(x.dp, y.dp).graphicsLayer { val o = Orbits.at(clock(), path); translationX = o.x * density; translationY = o.y * density }, morphReverse)
}

/** Screen 2's sleep card: five blobs and hours, then a one-line summary. */
@Composable
private fun SleepAsk(sleep: Sleep?, onSleep: (Int?, Int) -> Unit, onLater: () -> Unit, modifier: Modifier) {
    val hours = sleep?.hours ?: 6
    Glass(RoundedCornerShape(32.dp), modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (sleep == null || sleep.mark == 0) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    T("Как спалось?", ts(18f, 700), Modifier.weight(1f))
                    RoundSmall("−", "Меньше часов") { onSleep(0, (hours - 1).coerceAtLeast(0)) }
                    T("≈ $hours ч", ts(14f, 700, align = TextAlign.Center), Modifier.widthIn(min = 44.dp).padding(horizontal = 8.dp))
                    RoundSmall("+", "Больше часов") { onSleep(0, (hours + 1).coerceAtMost(14)) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SleepColors.forEachIndexed { i, col ->
                        Box(Modifier.size(56.dp).tap(SleepWords[i]) { onSleep(i + 1, hours) }, contentAlignment = Alignment.Center) {
                            Blob(col, 56.dp, 5f + i * .7f)
                            T("${i + 1}", ts(15f, 800, Mu.Black))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    T("ужасно", ts(12f, 600, Mu.white(.5f))); Later(onLater, Modifier); T("отлично", ts(12f, 600, Mu.white(.5f)))
                }
            } else {
                val i = sleep.mark - 1
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Blob(SleepColors[i], 44.dp, 6f)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        T("Сон: ${SleepWords[i]} · ≈ $hours ч", ts(16f, 700))
                        T(if (i < 2) "Учту в дневнике. Бережнее с собой сегодня." else "Записал в дневник сна.", ts(13f, 500, Mu.white(.6f)))
                    }
                    Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(Mu.white(.1f)).tap { onSleep(null, hours) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        T("Изменить", ts(13f, 700))
                    }
                }
            }
        }
    }
}

/** Puts the sleep question off until tomorrow. */
@Composable
private fun Later(onClick: () -> Unit, modifier: Modifier) {
    Box(modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).tap("Не сегодня", onClick = onClick).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        T("Не сегодня", ts(13f, 600, Mu.white(.55f)))
    }
}

/** Until this hour the home screen asks about the night; later in the day it doesn't. */
const val SLEEP_ASK_UNTIL = 16

/** The clock the sleep question looks at; tests fix it. */
object SleepClock { var hour: () -> Int = { java.time.LocalTime.now().hour } }

@Composable
private fun RoundSmall(sign: String, label: String, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).clip(CircleShape).background(Mu.white(.1f)).tap(label, onClick = onClick), contentAlignment = Alignment.Center) {
        T(sign, ts(18f, 400))
    }
}

/** Screen 4's sleep card: five pills, picked one in soft blue. */
@Composable
private fun SleepTip(modifier: Modifier, onClick: () -> Unit) {
    Glass(RoundedCornerShape(20.dp), modifier.height(36.dp).tap("Про сон: что может помочь", onClick = onClick)) {
        Row(Modifier.align(Alignment.Center).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Mu.SoftBlue))
            T("Про сон: что может помочь", ts(13f, 600, Mu.white(.86f)))
            T("→", ts(13f, 700, Mu.SoftBlue))
        }
    }
}

@Composable
private fun SleepPills(sleep: Sleep?, onSleep: (Int?, Int) -> Unit, onLater: () -> Unit, modifier: Modifier) {
    val labels = listOf("Ужасно", "Плохо", "Так себе", "Хорошо", "Отлично")
    val hours = sleep?.hours ?: 6
    val pick = (sleep?.mark ?: 0) - 1
    Glass(RoundedCornerShape(34.dp), modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                T("Как спалось?", ts(18f, 700), Modifier.weight(1f))
                if (pick >= 0) T("${labels[pick]} · ≈ $hours ч", ts(14f, 600, Mu.white(.62f))) else Later(onLater, Modifier)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { i, l ->
                    val on = i == pick
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                            .background(if (on) Mu.SoftBlue else Mu.white(.06f))
                            .border(1.dp, if (on) Mu.SoftBlue else Mu.white(.14f), RoundedCornerShape(22.dp))
                            .tap(l) { onSleep(i + 1, hours) },
                        contentAlignment = Alignment.Center,
                    ) { T("${i + 1}", ts(13f, 700, if (on) Mu.Ink else Mu.White)) }
                }
            }
        }
    }
}

@Suppress("unused") private val keepLinear = LinearEasing
@Suppress("unused") private val keepCanvas: @Composable () -> Unit = { Canvas(Modifier) {} ; Spacer(Modifier.width(0.dp)) }
