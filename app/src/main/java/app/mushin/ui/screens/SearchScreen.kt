package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.mushin.data.Emotions
import app.mushin.data.Entry
import app.mushin.data.Insights
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import java.time.LocalDate

/** Filter chips: family name → the colour shown on the chip. */
private val Chips = listOf("Усталость" to Mu.Green, "Тревога" to Mu.Magenta, "Грусть" to Mu.Violet, "Злость" to Mu.Red, "Спокойствие" to Mu.Blue, "Радость" to Mu.Yellow, "Энергия" to Mu.Orange)

/** Prototype screen 19: search words in entries, filter by feeling family and period. */
@Composable
fun SearchScreen(entries: List<Entry>, onBack: () -> Unit, onEntry: (Long) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var on by rememberSaveable { mutableStateOf(setOf<String>()) }
    var per by rememberSaveable { mutableIntStateOf(1) }
    val days = listOf(7L, 31L, 100000L)[per]
    val ql = q.trim().lowercase()
    val res = androidx.compose.runtime.remember(entries, ql, on, days) { entries.filter { e ->
        Insights.day(e).isAfter(LocalDate.now().minusDays(days)) &&
            (on.isEmpty() || e.felt.any { Emotions.family(it.name)?.name in on }) &&
            (ql.isEmpty() || (e.text + " " + Insights.title(e) + " " + e.notes.joinToString(" ") { it.text }).lowercase().contains(ql))
    } }
    Screen(overlay = {
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(0f to Mu.Black, .85f to Mu.Black, 1f to Mu.Black.copy(alpha = 0f)))
                .padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Ic.Back, "Назад", onClick = onBack)
                Glass(RoundedCornerShape(24.dp), Modifier.weight(1f).height(48.dp)) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SvgIcon(Ic.Search, 18.dp, Mu.white(.6f), 2f)
                        Box(Modifier.weight(1f)) {
                            if (q.isEmpty()) T("Слово, человек, место…", ts(16f, 400, Mu.white(.42f)))
                            BasicTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(16f, 400), cursorBrush = SolidColor(Mu.White))
                        }
                        if (q.isNotEmpty()) Box(Modifier.size(24.dp).clip(CircleShape).background(Mu.white(.2f)).tap("Очистить") { q = "" }, contentAlignment = Alignment.Center) {
                            T("✕", ts(13f, 400))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chips.forEach { (n, c) ->
                    val sel = n in on
                    Row(
                        Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (sel) Mu.white(.16f) else Mu.white(.05f))
                            .border(1.dp, if (sel) c else Mu.white(.1f), RoundedCornerShape(19.dp)).tap(n) { on = if (sel) on - n else on + n }
                            .padding(start = 8.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(c))
                        T(n, ts(14f, 700, if (sel) Mu.White else Mu.white(.75f)))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Неделя", "Месяц", "Всё время").forEachIndexed { i, n ->
                    Box(Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (i == per) Mu.White else Mu.white(.08f)).tap(n) { per = i }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        T(n, ts(13f, 700, if (i == per) Mu.Black else Mu.white(.8f)))
                    }
                }
            }
        }
    }) {
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.fillMaxSize().imePadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 218.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { T(countLabel(res.size), ts(14f, 700, Mu.white(.75f)), Modifier.padding(horizontal = 6.dp)) }
            items(res.size, key = { res[it].id }) { n ->
                val e = res[n]
                Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth().tap(Insights.title(e)) { onEntry(e.id) }) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ColorStack(e.felt.sortedByDescending { it.intensity }.take(3).map { Emotions.color(it.name) }, 26, 9)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            T(Insights.whenLabel(e), ts(12f, 600, Mu.white(.55f)))
                            T(Insights.title(e), ts(15f, 700))
                            if (e.text.isNotBlank()) BasicText(highlight(e.text, ql), style = ts(14f, 400, Mu.white(.75f), lineHeight = 1.45f), maxLines = 4)
                        }
                    }
                }
            }
            if (res.isEmpty()) item { Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(60.dp).clip(CircleShape).background(Mu.white(.1f)))
                T("Ничего не нашлось", ts(17f, 700, align = TextAlign.Center))
                T("Попробуй другое слово или убери фильтр.", ts(14f, 400, Mu.white(.6f), align = TextAlign.Center))
            } }
        }
    }
}

private fun highlight(text: String, q: String) = buildAnnotatedString {
    if (q.isEmpty()) { append(text); return@buildAnnotatedString }
    val low = text.lowercase(); var i = 0
    while (true) {
        val j = low.indexOf(q, i); if (j < 0) break
        append(text.substring(i, j))
        withStyle(SpanStyle(color = Mu.Yellow, fontWeight = FontWeight.Bold)) { append(text.substring(j, j + q.length)) }
        i = j + q.length
    }
    append(text.substring(i))
}

fun countLabel(n: Int): String {
    val w = if (n % 10 == 1 && n % 100 != 11) "запись" else if (n % 10 in 2..4 && (n % 100 < 10 || n % 100 >= 20)) "записи" else "записей"
    return "$n $w"
}
