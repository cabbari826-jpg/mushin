package app.mushin.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.mushin.data.Emotions
import app.mushin.data.Felt
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Glass
import app.mushin.ui.components.Ic
import app.mushin.ui.components.MuSlider
import app.mushin.ui.components.Orbits
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.goo
import app.mushin.ui.components.loop
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * State of an entry being written. Feelings come from the words ([suggested]) and from the
 * user's taps ([manual]: added feelings and changed sizes); [removed] are suggestions turned off.
 */
data class Draft(
    val text: String = "",
    val suggested: List<app.mushin.data.Suggestion> = emptyList(),
    val manual: Map<String, Int> = emptyMap(),
    val removed: Set<String> = emptySet(),
    val focus: String? = null,
    val order: List<String> = emptyList(),
) {
    val felt: List<Felt>
        get() {
            val auto = suggested.filter { it.name !in removed }.associate { it.name to (manual[it.name] ?: it.intensity) }
            val all = auto + manual.filterKeys { it !in removed }
            val names = (order.filter { it in all } + all.keys.filter { it !in order })
            return names.map { Felt(it, all.getValue(it), fromAi = it in auto && it !in manual) }
        }
}

/** Prototype screen 3: text, the chosen cluster (size = intensity), a slider for the focused drop, and all families. */
@Composable
fun CheckinScreen(
    draft: Draft,
    hint: String?,
    onText: (String) -> Unit,
    onToggle: (String) -> Unit,
    onFocus: (String) -> Unit,
    onIntensity: (Int) -> Unit,
    onClose: () -> Unit,
    onVoice: () -> Unit,
    onSave: () -> Unit,
) {
    Screen(overlay = {
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(0f to Color.Transparent, .4f to Mu.Black))
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        ) { PrimaryButton("Сохранить запись", onClick = onSave) }
    }) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Ic.Close, "Закрыть", onClick = onClose)
                T("Сегодня, " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), ts(15f, 600, Mu.white(.62f), align = TextAlign.Center), Modifier.weight(1f))
                GlassIconButton(Ic.Mic, "Сказать голосом", stroke = 1.8f, onClick = onVoice)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                T("Как ты сейчас?", ts(30f, 800, letterPx = -.5f))
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        if (draft.text.isEmpty()) T("Что происходит? Что чувствуешь?", ts(16f, 400, Mu.white(.42f), lineHeight = 1.5f))
                        BasicTextField(
                            draft.text, onText, Modifier.fillMaxWidth().height(96.dp),
                            textStyle = ts(16f, 400, lineHeight = 1.5f), cursorBrush = SolidColor(Mu.White),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SvgIcon(Ic.Sparkle, 16.dp, Mu.white(.66f))
                    T(hint ?: "Похоже на это. Нажми на каплю и покажи ползунком, насколько сильно.", ts(14f, 600, Mu.white(.66f)))
                }
                Cluster(draft.felt, draft.suggested.filter { it.unsure && it.name !in draft.manual }.map { it.name }.toSet(), onFocus)
                val f = draft.felt.find { it.name == draft.focus }
                if (f != null) FocusCard(f, onIntensity)
                Emotions.families.forEachIndexed { fi, fam ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        T(fam.name.uppercase(), ts(13f, 700, fam.color, letterPx = 1.2f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            fam.items.forEachIndexed { ii, (label, c) ->
                                val on = draft.felt.any { it.name == label }
                                val k = fi * 3 + ii + 1
                                Column(
                                    Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(28.dp))
                                        .background(if (on) Mu.white(.12f) else Mu.white(.04f))
                                        .border(1.dp, if (on) c else Mu.white(.1f), RoundedCornerShape(28.dp))
                                        .tap(label) { onToggle(label) }.padding(horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                ) {
                                    // lift .5s: up 14 then settle at -4, scale .85
                                    val lift = remember { Animatable(0f) }
                                    LaunchedEffect(on) { lift.animateTo(if (on) 1f else 0f, tween(500)) }
                                    val p = lift.value
                                    val dy = if (p < .5f) -14f * (p / .5f) else -14f + 10f * ((p - .5f) / .5f)
                                    val sc = if (p < .5f) 1f - .3f * (p / .5f) else .7f + .15f * ((p - .5f) / .5f)
                                    Blob(c, 32.dp, 5f + (k % 4), Modifier.graphicsLayer { translationY = dy * density; scaleX = sc; scaleY = sc })
                                    T(label, ts(13f, if (on) 800 else 600, if (on) c else Mu.white(.85f)), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cluster(felt: List<Felt>, guesses: Set<String>, onFocus: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(170.dp).goo(9.dp, 22f, -9f), horizontalArrangement = Arrangement.spacedBy((-28).dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            felt.forEachIndexed { i, f ->
                val clock = loop(7f + i * 1.7f)
                val size by animateDpAsState((40 + f.intensity * .9f).dp, tween(120), label = "size")
                // rise .7s cubic-bezier(.2,.9,.3,1.2): from 80px below, scale .3, transparent
                val rise = remember(f.name) { Animatable(0f) }
                LaunchedEffect(f.name) { rise.animateTo(1f, tween(700, easing = CubicBezierEasing(.2f, .9f, .3f, 1.2f))) }
                Box(
                    Modifier.graphicsLayer {
                            val bob = Orbits.at(clock(), Orbits.bob); val r = rise.value
                            translationX = bob.x * density; translationY = (bob.y + 80f * (1f - r)) * density
                            val s = .3f + .7f * r; scaleX = s; scaleY = s; alpha = r.coerceIn(0f, 1f) * (if (f.name in guesses) .45f else 1f)
                        }
                        .tap("${f.name}, ${Emotions.word(f.intensity)}${if (f.name in guesses) ", догадка" else ""}. Нажми, чтобы настроить силу") { onFocus(f.name) },
                ) { Blob(Emotions.color(f.name), size, 6f + i * 1.3f) }
            }
        }
        T(
            if (felt.isEmpty()) "Выбери, что ближе" else felt.joinToString(" · ") { it.name + (if (it.name in guesses) "?" else " " + Emotions.word(it.intensity)) },
            ts(15f, 700, lineHeight = 1.4f, align = TextAlign.Center), Modifier.padding(horizontal = 10.dp),
        )
    }
}

@Composable
private fun FocusCard(f: Felt, onIntensity: (Int) -> Unit) {
    val c = Emotions.color(f.name)
    Glass(RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(18.dp).clip(CircleShape).background(c))
                T(f.name, ts(17f, 700), Modifier.weight(1f))
                T(Emotions.word(f.intensity), ts(15f, 700, c))
            }
            MuSlider(f.intensity, onIntensity, "Насколько сильно: ${f.name}")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                T("едва заметно", ts(12f, 600, Mu.white(.55f))); T("переполняет", ts(12f, 600, Mu.white(.55f)))
            }
        }
    }
}

@Suppress("unused") private val keepCircle = CircleShape
