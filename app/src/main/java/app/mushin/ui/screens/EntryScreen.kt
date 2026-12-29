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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.mushin.data.Detector
import app.mushin.data.Emotions
import app.mushin.data.Entry
import app.mushin.data.Insights
import app.mushin.data.Sleep
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Orbits
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.goo
import app.mushin.ui.components.loop
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Lab = ts(13f, 700, Mu.white(.55f), letterPx = 1.2f)

/** Prototype screen 18: one entry, its drops, intensity bars, the text with the words that showed each feeling, notes added later. */
@Composable
fun EntryScreen(
    e: Entry,
    sleep: Sleep?,
    onBack: () -> Unit,
    onAddNote: (String) -> Unit,
    onEditDrops: () -> Unit,
    onDoctor: () -> Unit,
) {
    val felt = e.felt.sortedByDescending { it.intensity }
    Screen(overlay = {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Ic.Back, "Назад к дневнику", onClick = onBack)
        }
    }) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 124.dp, bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val z = Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault())
                T(app.mushin.ui.todayLabel(z.toLocalDate()) + " · " + z.format(DateTimeFormatter.ofPattern("HH:mm")), ts(15f, 600, Mu.white(.6f)))
                T(Insights.title(e), ts(28f, 800, letterPx = -.5f))
            }
            // drops
            Box(Modifier.fillMaxWidth().height(190.dp).goo(12.dp, 24f, -10f)) {
                val spots = listOf(Triple(70, 30, Orbits.o1 to (9f to false)), Triple(170, 40, Orbits.o2 to (11f to false)), Triple(150, 110, Orbits.o1 to (8f to true)))
                felt.take(3).forEachIndexed { i, f ->
                    val (x, y, orbit) = spots[i]
                    val clock = loop(orbit.second.first, orbit.second.second)
                    Blob(
                        Emotions.color(f.name), (40 + f.intensity * .9f).dp, listOf(7f, 8f, 6f)[i],
                        Modifier.offset(x.dp, y.dp).graphicsLayer { val o = Orbits.at(clock(), orbit.first); translationX = o.x * density; translationY = o.y * density }, reverse = i == 1,
                    )
                }
            }
            if (felt.isNotEmpty()) Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    felt.forEach { f ->
                        val c = Emotions.color(f.name)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(c))
                                T(f.name, ts(16f, 700), Modifier.padding(start = 10.dp).weight(1f))
                                T(Emotions.word(f.intensity), ts(13f, 700, c))
                            }
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(Mu.white(.1f))) {
                                Box(Modifier.fillMaxWidth(f.intensity / 100f).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(c))
                            }
                        }
                    }
                }
            }
            NotesCard(e, onAddNote)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallStat("Сон", sleep?.let { s -> (if (s.mark > 0) listOf("Ужасно", "Плохо", "Так себе", "Хорошо", "Отлично")[s.mark - 1] + " · " else "") + "≈ ${s.hours} ч" } ?: "не отмечен", Modifier.weight(1f))
                SmallStat("Чувств", "${felt.size}", Modifier.weight(1f))
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassAction("Поправить капли", Modifier.weight(1f), onEditDrops)
                GlassAction("Показать врачу", Modifier.weight(1f), onDoctor)
            }
        }
    }
}

@Composable
private fun NotesCard(e: Entry, onAddNote: (String) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("ЧТО БЫЛО", Lab, Modifier.weight(1f))
                if (e.voice) Row(
                    Modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(Mu.white(.1f)).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SvgIcon(Ic.Mic, 12.dp, Mu.white(.75f), 2.2f)
                    T("голосом · %d:%02d".format(e.voiceSeconds / 60, e.voiceSeconds % 60), ts(12f, 700, Mu.white(.75f)))
                }
            }
            val hits = remember(e.text) { Detector.hits(e.text) }
            val text = buildAnnotatedString {
                var i = 0
                hits.sortedBy { it.first.range.first }.forEach { (h, _) ->
                    if (h.range.first < i) return@forEach
                    append(e.text.substring(i, h.range.first))
                    withStyle(SpanStyle(color = Emotions.color(h.emotion), fontWeight = FontWeight.Bold)) { append(e.text.substring(h.range.first, h.range.last + 1)) }
                    i = h.range.last + 1
                }
                append(e.text.substring(i))
            }
            if (e.text.isNotBlank()) BasicText(text, style = ts(17f, 400, Mu.white(.9f), lineHeight = 1.6f))
            e.notes.forEach { n ->
                Column(Modifier.fillMaxWidth().border(width = 0.dp, color = Color.Transparent).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.1f)))
                    T(Insights.whenLabel(Entry(at = n.at, text = "", felt = emptyList())), ts(12f, 700, Mu.white(.5f)), Modifier.padding(top = 10.dp))
                    T(n.text, ts(15f, 400, Mu.white(.85f), lineHeight = 1.5f), raw = true)
                }
            }
            if (adding) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(Mu.white(.06f)).border(1.dp, Mu.white(.16f), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (draft.isEmpty()) T("Что думаешь об этом сейчас?", ts(15f, 400, Mu.white(.42f)))
                    BasicTextField(draft, { draft = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(15f, 400), cursorBrush = SolidColor(Mu.White))
                }
                Box(Modifier.size(44.dp).clip(CircleShape).background(Mu.White).tap("Добавить") {
                    if (draft.isNotBlank()) onAddNote(draft.trim()); draft = ""; adding = false
                }, contentAlignment = Alignment.Center) { T("↑", ts(20f, 700, Mu.Black)) }
            } else Box(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(Mu.white(.1f)).tap { adding = true }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                T("+ Дописать мысль", ts(14f, 700))
            }
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String, modifier: Modifier) {
    Glass(RoundedCornerShape(26.dp), modifier) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            T(label.uppercase(), Lab); T(value, ts(17f, 700))
        }
    }
}

@Composable
fun GlassAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Glass(RoundedCornerShape(26.dp), modifier.height(52.dp).tap(label, onClick = onClick)) {
        T(label, ts(15f, 700), Modifier.align(Alignment.Center))
    }
}
