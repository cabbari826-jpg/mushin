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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.mushin.data.Insights
import app.mushin.data.Signals
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.Lab
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

/** Prototype screen 10 «Что я замечаю». */
@Composable
fun SignalsScreen(
    r: Signals.Report, onBack: () -> Unit, onDismiss: (String) -> Unit, onSos: () -> Unit, onRead: () -> Unit, onDoctor: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(r.found.firstOrNull()?.theme?.name) }
    Screen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.padding(horizontal = 4.dp)) { GlassIconButton(Ic.Back, "Назад к дневнику", onClick = onBack) }
            Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T("Что я замечаю", ts(30f, 800, letterPx = -.5f))
                T("По ${Signals.recordsLabel(r.entries)} за 2 недели. Это примерный сигнал, а не диагноз.", ts(15f, 400, Mu.white(.7f), lineHeight = 1.45f))
            }
            if (r.entries < 3) Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                T("Пока мало записей. Через несколько дней здесь появится картина: о чём ты чаще пишешь и как это меняется.", ts(16f, 400, Mu.white(.8f), lineHeight = 1.5f), Modifier.padding(20.dp))
            } else Glass(RoundedCornerShape(36.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) { Blob(Signals.levelColors[r.level], 96.dp, 6f) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            T(if (r.level == 0) "В ЗАПИСЯХ" else "ПОХОЖЕ НА", ts(13f, 700, Mu.white(.6f), letterPx = 1.2f))
                            T(if (r.level == 0) "почти нет признаков депрессии" else "${Signals.levels[r.level]} признаки депрессии", ts(24f, 800, lineHeight = 1.12f))
                            r.before?.let { b -> T(if (b == r.level) "2 недели назад так же" else "2 недели назад: ${Signals.levels[b]}", ts(14f, 400, Mu.white(.7f))) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Signals.levels.indices.forEach { i ->
                            val c = if (i == 3) Color(0xFF5A2622) else Signals.levelColors[i]
                            Box(Modifier.weight(1f).height(10.dp).then(if (i == r.level) Modifier.border(2.dp, Signals.levelColors[i], CircleShape).padding(3.dp) else Modifier).clip(CircleShape).background(if (i == r.level) Signals.levelColors[i] else c))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Signals.levels.forEachIndexed { i, l -> T(l, ts(12f, if (i == r.level) 800 else 600, if (i == r.level) Mu.White else Mu.white(.6f)), Modifier.weight(1f)) }
                    }
                    T("Это не медицинское обследование. Приложение видит только слова в записях и силу чувств, поэтому может ошибаться. Если врач или тест говорят другое, верь им.", ts(14f, 400, Mu.white(.75f), lineHeight = 1.45f))
                }
            }
            r.risk?.let {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Mu.Red).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    T("В одной из записей были мысли о том, что жить не хочется. Это важно обсудить с врачом как можно скорее. Если сейчас тяжело, не оставайся с этим один.", ts(16f, 700, Color(0xFF1A0503), lineHeight = 1.45f))
                    Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(Color(0xFF1A0503)).tap("Открыть «Мне плохо»", onClick = onSos), contentAlignment = Alignment.Center) { T("Открыть «Мне плохо»", ts(15f, 800)) }
                }
            }
            if (r.found.isNotEmpty()) Lab("О чём ты чаще писал", Modifier.padding(top = 8.dp))
            r.found.forEach { f ->
                val isOpen = open == f.theme.name
                Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                    Column {
                        Column(Modifier.fillMaxWidth().tap(f.theme.name) { open = if (isOpen) null else f.theme.name }.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(f.theme.color))
                                T(f.theme.name, ts(17f, 700), Modifier.weight(1f))
                                T("${f.quotes.size} из ${r.entries}", ts(13f, 600, Mu.white(.66f)))
                            }
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Mu.white(.1f))) {
                                Box(Modifier.fillMaxWidth(f.quotes.size / r.entries.coerceAtLeast(1).toFloat()).fillMaxHeight().clip(CircleShape).background(f.theme.color))
                            }
                        }
                        if (isOpen) Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            f.quotes.take(3).forEach { q -> Quote(q) }
                            Box(
                                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).border(1.dp, Mu.white(.18f), RoundedCornerShape(20.dp))
                                    .tap("Это не про то, убрать") { f.quotes.forEach { onDismiss("${f.theme.name}|${it.entryId}") } }.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) { T("Это не про то, убрать", ts(13f, 700, Mu.white(.8f))) }
                        }
                    }
                }
            }
            if (r.extras.isNotEmpty()) Lab("Ещё заметно", Modifier.padding(top = 8.dp))
            r.extras.forEach { (x, f) -> ExtraCard(x, f, onDismiss, onDoctor) }
            if (r.observeLeft > 0 && r.entries >= 1) T(
                "Приложение пока наблюдает. Через ${r.observeLeft} ${app.mushin.data.Wrapped.dayWord(r.observeLeft)} и ещё несколько записей здесь могут появиться подсказки по другим темам: тревога, сон, выгорание, внимание.",
                ts(14f, 400, Mu.white(.6f), lineHeight = 1.45f), Modifier.padding(horizontal = 8.dp),
            )
            if (r.entries >= 3) {
                Lab("Что можно сделать", Modifier.padding(top = 8.dp))
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val top = r.found.firstOrNull()?.theme?.name
                        T("Показать эту сводку врачу на ближайшем приёме." + (top?.let { " Особенно про ${about(it)}: эта тема встречается чаще всего." } ?: ""), ts(16f, 400, lineHeight = 1.5f))
                        advice(top)?.let { T(it, ts(16f, 400, lineHeight = 1.5f)) }
                        T("Почитать: усталость или апатия →", ts(15f, 700, Mu.SoftBlue), Modifier.tap("Почитать", onClick = onRead))
                    }
                }
                PrimaryButton("Отправить сводку врачу", onClick = onDoctor)
            }
            T("Приложение ищет в твоих словах темы, о которых обычно спрашивают на приёме: сон, силы, интерес, настроение, мысли о себе. Оно не заменяет тест у врача.", ts(12f, 400, Mu.white(.55f), lineHeight = 1.5f), Modifier.padding(horizontal = 8.dp))
        }
    }
}

private fun about(theme: String) = when (theme) { "Сон" -> "сон"; "Силы" -> "силы"; "Интерес к делам" -> "интерес к делам"; "Настроение" -> "настроение"; "Мысли о себе" -> "мысли о себе"; else -> "концентрацию" }
private fun advice(theme: String?) = when (theme) {
    "Сон" -> "Попробовать неделю ложиться в одно время и посмотреть, изменятся ли цвета записей."
    "Силы" -> "Отмечать в записях, после чего сил больше: сна, прогулки, еды, людей."
    "Интерес к делам" -> "Выбрать одно маленькое дело на день, которое раньше нравилось, без цели получить удовольствие."
    "Настроение" -> "Записывать, в какое время дня легче. Это пригодится врачу."
    "Мысли о себе" -> "Когда замечаешь мысль «я виноват», записать рядом, что сказал бы другу в той же ситуации."
    "Концентрация" -> "Делить дела на куски по 15 минут и отмечать, что получилось."
    else -> null
}

@Composable
private fun Quote(q: Signals.Quote) {
    val t = q.text
    val s = (q.hit.first - 40).coerceAtLeast(0); val e = (q.hit.last + 60).coerceAtMost(t.length - 1)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = Mu.white(.55f), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append("${q.day.dayOfMonth} ${Insights.monthGen(q.day.monthValue).take(3)} · ") }
        append((if (s > 0) "…" else "") + t.substring(s, q.hit.first))
        withStyle(SpanStyle(background = Mu.Yellow, color = Mu.Black)) { append(t.substring(q.hit.first, q.hit.last + 1)) }
        append(t.substring(q.hit.last + 1, e + 1) + if (e < t.length - 1) "…" else "")
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Mu.white(.06f)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        androidx.compose.foundation.text.BasicText(text, style = ts(14f, 400, Mu.white(.85f), lineHeight = 1.45f))
    }
}


/** One quiet extra topic: the user's own quotes, a note for the doctor and advice. No score. */
@Composable
private fun ExtraCard(x: Signals.Extra, f: Signals.Found, onDismiss: (String) -> Unit, onDoctor: () -> Unit) {
    Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(x.theme.color))
                T(x.theme.name, ts(17f, 700), Modifier.weight(1f))
                T("${f.quotes.size} ${app.mushin.data.Wrapped.countWord(f.quotes.size)}", ts(13f, 600, Mu.white(.66f)))
            }
            T(x.intro, ts(15f, 400, Mu.white(.85f), lineHeight = 1.5f))
            f.quotes.take(2).forEach { q -> Quote(q) }
            T(x.note, ts(15f, 700, lineHeight = 1.45f))
            T(x.advice, ts(15f, 400, Mu.white(.75f), lineHeight = 1.5f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (x.urgent) Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).tap("Показать врачу", onClick = onDoctor).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { T("Показать врачу", ts(13f, 700, Color.Black)) }
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).border(1.dp, Mu.white(.18f), RoundedCornerShape(20.dp))
                        .tap("Это не про меня") { f.quotes.forEach { onDismiss("${x.theme.name}|${it.entryId}") } }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { T("Это не про меня", ts(13f, 700, Mu.white(.8f))) }
            }
        }
    }
}
