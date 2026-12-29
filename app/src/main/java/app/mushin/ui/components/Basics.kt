package app.mushin.ui.components

import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.mushin.ui.theme.Manrope
import app.mushin.ui.theme.Mu

/** CSS-like text style: size in px→sp, letter-spacing in px, line-height as a multiplier. */
fun ts(
    size: Float,
    weight: Int = 400,
    color: Color = Mu.White,
    letterPx: Float = 0f,
    lineHeight: Float? = null,
    align: TextAlign = TextAlign.Unspecified,
): TextStyle = TextStyle(
    fontFamily = Manrope,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    color = color,
    letterSpacing = if (letterPx == 0f) TextUnit.Unspecified else (letterPx / size).em,
    lineHeight = lineHeight?.let { (size * it).sp } ?: TextUnit.Unspecified,
    textAlign = align,
)

@Composable
fun T(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, raw: Boolean = false) =
    BasicText(if (raw) text else app.mushin.data.I18n.tr(text), modifier, style = style, maxLines = maxLines)

/** Click without ripple (the prototype has none). */
fun Modifier.tap(label: String? = null, role: Role = Role.Button, onClick: () -> Unit): Modifier = this
    .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
    .clickable(interactionSource = null, indication = null, role = role) { Haptics.tap(); onClick() }

/** White pill CTA: height 64, radius 32, 18px/700 black text. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(Mu.White).tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { T(text, ts(18f, 700, Mu.Black)) }
}

/** 48×48 round glass button with a 20/22px icon. */
@Composable
fun GlassIconButton(icon: String, label: String, modifier: Modifier = Modifier, iconSize: Dp = 20.dp, stroke: Float = 2f, onClick: () -> Unit) {
    Glass(CircleShape, modifier.size(48.dp).tap(label, onClick = onClick)) {
        SvgIcon(icon, iconSize, strokeWidth = stroke, modifier = Modifier.align(Alignment.Center))
    }
}

enum class Tab(val label: String, val icon: String) {
    Now("Сейчас", Ic.TabNow), Diary("Дневник", Ic.TabDiary), Read("Читать", Ic.TabRead), Me("Я", Ic.TabMe)
}

/**
 * Where the light pill of the capsule is, in tabs (0 = the first). Every tab screen draws its own capsule, so
 * the place is kept above the screens: the pill then travels from the tab that was open to the one chosen,
 * and both capsules show it in the same spot while the screens cross-fade.
 */
class PillState(start: Int) {
    /** Where the pill is heading: a tab, or the finger while it slides. */
    var goal by androidx.compose.runtime.mutableFloatStateOf(start.toFloat())
    val at = androidx.compose.animation.core.Animatable(start.toFloat())
    val tab: Int get() = (goal + .5f).toInt().coerceIn(0, Tab.entries.size - 1)

    suspend fun run(): Unit = androidx.compose.runtime.snapshotFlow { goal }
        .collectLatest { at.animateTo(it, androidx.compose.animation.core.spring(.85f, 600f, .001f)) }
}

/** True under the app's own capsule: the tab screens then don't draw a second one. */
val LocalSharedCapsule = androidx.compose.runtime.compositionLocalOf { false }
val LocalPill = androidx.compose.runtime.compositionLocalOf<PillState?> { null }

/** Keeps the pill on [current]; pass null while no tab screen is open. */
@Composable
fun rememberPill(current: Tab?): PillState {
    val pill = androidx.compose.runtime.remember { PillState(current?.ordinal ?: 0) }
    androidx.compose.runtime.LaunchedEffect(current) { if (current != null) pill.goal = current.ordinal.toFloat() }
    androidx.compose.runtime.LaunchedEffect(pill) { pill.run() }
    return pill
}

/**
 * The four big tabs in one glass capsule (bottom 26, sides 14, height 78, radius 39). As on the iPhone,
 * a finger can slide along the capsule: the light pill follows it, ticks on each tab, and the tab under
 * it opens on release.
 */
@Composable
fun TabCapsule(current: Tab, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit) {
    if (LocalSharedCapsule.current) return
    val tabs = Tab.entries
    val select by androidx.compose.runtime.rememberUpdatedState(onSelect)
    val now by androidx.compose.runtime.rememberUpdatedState(current)
    val pill = LocalPill.current ?: rememberPill(current)
    var w by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 4.dp.toPx() }
    val cell = ((w - gap * (tabs.size - 1)) / tabs.size).coerceAtLeast(1f)
    Glass(RoundedCornerShape(39.dp), modifier.padding(horizontal = 14.dp).fillMaxWidth().height(78.dp)) {
        Box(
            Modifier.fillMaxWidth().padding(6.dp).onSizeChanged { w = it.width }
                .pointerInput(pill) {
                    // measured here: this block outlives the composition it was created in
                    fun under(x: Float): Float {
                        val c = (size.width - gap * (tabs.size - 1)) / tabs.size
                        return ((x - c / 2) / (c + gap)).coerceIn(0f, tabs.size - 1f)
                    }
                    var last = -1
                    detectHorizontalDragGestures(
                        onDragStart = { o -> pill.goal = under(o.x); last = pill.tab },
                        onDragEnd = { val i = pill.tab; pill.goal = i.toFloat(); if (tabs[i] != now) select(tabs[i]) },
                        onDragCancel = { pill.goal = now.ordinal.toFloat() },
                    ) { ch, _ ->
                        ch.consume()
                        pill.goal = under(ch.position.x)
                        if (pill.tab != last) { Haptics.tick(); last = pill.tab }
                    }
                },
        ) {
            if (w > 0) Box(
                Modifier.offset { androidx.compose.ui.unit.IntOffset((pill.at.value * (cell + gap)).roundToInt(), 0) }
                    .testTag("pill")
                    .width(with(androidx.compose.ui.platform.LocalDensity.current) { cell.toDp() }).fillMaxHeight()
                    .clip(RoundedCornerShape(33.dp)).background(Mu.white(.16f)),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { i, t -> TabItem(t, i == pill.tab) { onSelect(t) } }
            }
        }
    }
}

@Composable
private fun RowScope.TabItem(t: Tab, on: Boolean, onClick: () -> Unit) {
    val fg = if (on) Mu.White else Mu.white(.66f)
    Column(
        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(33.dp)).tap(t.label, Role.Tab, onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SvgIcon(t.icon, 24.dp, fg)
        T(t.label, ts(12f, if (on) 700 else 600, fg))
    }
}

@Suppress("unused") private val keep = MutableInteractionSource::class

/** iOS-like switch from the prototype (.tg): 52×32, green when on, white 26px knob. */
@Composable
fun Toggle(on: Boolean, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val x by androidx.compose.animation.core.animateDpAsState(if (on) 23.dp else 3.dp, androidx.compose.animation.core.tween(200), label = "knob")
    val bg by androidx.compose.animation.animateColorAsState(if (on) Mu.Green else Mu.white(.18f), androidx.compose.animation.core.tween(200), label = "bg")
    Box(
        modifier.size(52.dp, 32.dp).clip(RoundedCornerShape(16.dp)).background(bg)
            .semantics { stateDescription = if (on) "Вкл" else "Выкл" }.tap(label, Role.Switch, onClick),
    ) { Box(Modifier.offset(x = x, y = 3.dp).size(26.dp).clip(CircleShape).background(Mu.White)) }
}

/** Small uppercase section label (.lab). */
@Composable
fun Lab(text: String, modifier: Modifier = Modifier) =
    T(text.uppercase(), ts(13f, 700, Mu.white(.55f), letterPx = 1.2f), modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp))

/** The screen doesn't go dark while [on] (breathing, recording). */
@Composable
fun KeepScreenOn(on: Boolean = true) {
    val v = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(on) { v.keepScreenOn = on; onDispose { v.keepScreenOn = false } }
}

/** A sheet that appears while the user types must not hide behind the keyboard: put the keyboard away. */
@Composable
fun HideKeyboard() {
    val f = androidx.compose.ui.platform.LocalFocusManager.current
    val k = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.compose.runtime.LaunchedEffect(Unit) { f.clearFocus(true); k?.hide() }
}
