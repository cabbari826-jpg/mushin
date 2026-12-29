package app.mushin.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.mushin.data.DoctorOptions
import app.mushin.data.Emotions
import app.mushin.data.Entry
import app.mushin.data.Insights
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.T
import app.mushin.ui.components.Toggle
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private val Periods = listOf(14L, 31L, 92L, 100000L)

/**
 * The PDF for the doctor: period, what goes in, and which entries. Nothing is chosen for the user; the file is
 * made on the phone and leaves it only when the user sends it. [make] draws the file for the options.
 */
@Composable
fun DoctorPdfScreen(
    entries: List<Entry>, hasQuestions: Boolean, startPeriod: Int = 1, onBack: () -> Unit,
    make: suspend (DoctorOptions) -> File?, onView: (File) -> Unit, onSend: (File) -> Unit, onSave: (File, android.net.Uri) -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    var period by rememberSaveable { mutableIntStateOf(startPeriod) }
    var name by rememberSaveable { mutableStateOf(true) }
    var dx by rememberSaveable { mutableStateOf(true) }
    var meds by rememberSaveable { mutableStateOf(true) }
    var questions by rememberSaveable { mutableStateOf(true) }
    var chosen by rememberSaveable { mutableStateOf(longArrayOf()) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val from = today.minusDays(Periods[period] - 1)
    val shown = remember(entries, period) { entries.filter { !Insights.day(it).isBefore(from) }.sortedByDescending { it.at } }
    val picked = shown.count { it.id in chosen }
    var toSave by remember { mutableStateOf<File?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> val f = toSave; if (uri != null && f != null) onSave(f, uri) }
    fun build(then: (File) -> Unit) {
        if (busy) return
        busy = true; failed = false
        scope.launch {
            val f = make(DoctorOptions(Periods[period], name, dx, meds, questions && hasQuestions, shown.map { it.id }.filter { it in chosen }.toSet()))
            busy = false; if (f == null) failed = true else then(f)
        }
    }
    Screen {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { GlassIconButton(Ic.Back, "Назад", onClick = onBack) }
                item {
                    Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T("PDF для врача", ts(32f, 800, letterPx = -.6f))
                        T("Графики, смены лечения и записи, которые ты выберешь. Файл собирается на телефоне и никуда не уходит, пока ты его не отправишь.", ts(15f, 400, Mu.white(.7f), lineHeight = 1.45f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("2 недели", "Месяц", "3 месяца", "Всё").forEachIndexed { i, l ->
                            val on = i == period
                            Box(
                                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(if (on) Mu.white(.16f) else Color.Transparent)
                                    .border(1.dp, if (on) Mu.white(.3f) else Mu.white(.12f), RoundedCornerShape(22.dp)).tap(l) { period = i },
                                contentAlignment = Alignment.Center,
                            ) { T(l, ts(14f, 700), maxLines = 1) }
                        }
                    }
                }
                item {
                    Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                            Switch("Имя", name) { name = !name }
                            Switch("Диагнозы", dx) { dx = !dx }
                            Switch("Лекарства и побочные эффекты", meds) { meds = !meds }
                            if (hasQuestions) Switch("Вопросы врачу", questions) { questions = !questions }
                        }
                    }
                }
                item {
                    Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T("ЗАПИСИ", ts(13f, 700, Mu.white(.6f), letterPx = 1.2f), Modifier.weight(1f))
                            if (shown.isNotEmpty()) {
                                val all = picked == shown.size
                                T(if (all) "Снять все" else "Выбрать все", ts(14f, 700, Mu.SoftBlue), Modifier.tap(if (all) "Снять все" else "Выбрать все") { chosen = if (all) longArrayOf() else shown.map { it.id }.toLongArray() }.padding(vertical = 8.dp))
                            }
                        }
                        T(if (shown.isEmpty()) "За этот период записей нет." else if (picked == 0) "Пока не выбрано ни одной: текст записей в файл не попадёт." else "Выбрано: $picked", ts(14f, 400, Mu.white(.62f), lineHeight = 1.4f))
                    }
                }
                items(shown, key = { it.id }) { e ->
                    val on = e.id in chosen
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Mu.white(if (on) .13f else .06f))
                            .semantics { stateDescription = if (on) "Вкл" else "Выкл" }
                            .tap(Insights.whenLabel(e) + ", " + Insights.title(e), Role.Checkbox) { chosen = if (on) chosen.filter { it != e.id }.toLongArray() else chosen + e.id }.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.padding(top = 2.dp).size(24.dp).clip(CircleShape).background(if (on) Mu.Green else Color.Transparent).border(2.dp, if (on) Mu.Green else Mu.white(.35f), CircleShape), contentAlignment = Alignment.Center) { if (on) T("✓", ts(13f, 900, Mu.Black), raw = true) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                T(Insights.whenLabel(e), ts(12f, 700, Mu.white(.55f)), Modifier.weight(1f))
                                e.felt.sortedByDescending { it.intensity }.take(3).forEach { Box(Modifier.size(10.dp).clip(CircleShape).background(Emotions.color(it.name))) }
                            }
                            T(Insights.title(e), ts(15f, 700))
                            if (e.text.isNotBlank()) androidx.compose.foundation.text.BasicText(e.text, style = ts(14f, 400, Mu.white(.75f), lineHeight = 1.4f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 34.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (failed) T("Не получилось собрать файл. Проверь место в памяти и попробуй ещё раз.", ts(13f, 600, Mu.Orange, lineHeight = 1.4f))
                Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(Mu.White).tap("Посмотреть PDF") { build(onView) }, contentAlignment = Alignment.Center) { T(if (busy) "Собираю…" else "Посмотреть PDF", ts(16f, 700, Mu.Black)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Glass(RoundedCornerShape(26.dp), Modifier.weight(1f).height(52.dp).tap("Сохранить файл") { build { toSave = it; save.launch(it.name) } }) { T("Сохранить", ts(15f, 700), Modifier.align(Alignment.Center)) }
                    Glass(RoundedCornerShape(26.dp), Modifier.weight(1f).height(52.dp).tap("Отправить PDF") { build(onSend) }) { T("Отправить", ts(15f, 700), Modifier.align(Alignment.Center)) }
                }
            }
        }
    }
}

@Composable
private fun Switch(label: String, on: Boolean, onClick: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
    T(label, ts(16f, 600), Modifier.weight(1f)); Toggle(on, label, onClick = onClick)
}
