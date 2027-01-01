package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.mushin.data.Profile
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.SolidColor
import app.mushin.data.AboutMe
import app.mushin.data.Dx
import app.mushin.data.Fact
import app.mushin.data.I18n
import app.mushin.data.Insights
import app.mushin.data.Patterns

private val Kinds = listOf(Fact.Kind.TRIGGER to "Что повторяется", Fact.Kind.THOUGHT to "Какие мысли приходят", Fact.Kind.DOING to "Что ты делаешь", Fact.Kind.HELPED to "После чего становилось легче")

@Composable private fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
@Composable private fun Head(s: String, sub: String) = Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    T(s, ts(13f, 700, Mu.white(.55f), letterPx = 1.2f)); T(sub, ts(13f, 400, Mu.white(.55f), lineHeight = 1.4f))
}

/** «Я → Обо мне»: the user's answers and, apart from them, what the app read in the entries. Both can be corrected. */
@Composable
fun AboutMeScreen(
    p: Profile, facts: List<Fact>, marks: List<Pair<String, String>>, hidden: List<String>,
    onBack: () -> Unit, onAnswer: (step: Int) -> Unit, onAgain: () -> Unit, onFact: (key: String, text: String?) -> Unit,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.remember { Dx.init(ctx); 0 }
    val born = runCatching { java.time.LocalDate.parse(p.birth) }.getOrNull()
    // label, value, step of the questionnaire, whether the value is the user's own text
    val answers = listOf(
        Triple("Имя", p.name, 1),
        Triple("День рождения", born?.let { I18n.tr("${it.dayOfMonth} ${Insights.monthGen(it.monthValue)}") + " " + it.year }.orEmpty(), 2),
        Triple("Диагнозы", p.diagnoses.joinToString("\n") { Dx.label(it) }, 3),
        Triple("Зачем веду дневник", p.goals.joinToString(", ") { I18n.tr(it) }, 4),
        Triple("Занятие", p.job, 5),
        Triple("Образование", I18n.tr(p.education), 6),
        Triple("Движение", I18n.tr(p.activity), 7),
    )
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var typed by rememberSaveable { mutableStateOf("") }
    Screen {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassIconButton(Ic.Back, "Назад", onClick = onBack)
            T("Обо мне", ts(30f, 800, letterPx = -.5f), Modifier.padding(horizontal = 8.dp))

            Head("ТЫ РАССКАЗАЛ", "Нажми на ответ, чтобы изменить его.")
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    answers.forEach { (l, v, step) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).tap(l) { onAnswer(step) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                T(l, ts(13f, 600, Mu.white(.55f)))
                                if (v.isBlank()) T("Не заполнено", ts(16f, 500, Mu.white(.45f))) else T(v, ts(16f, 600, lineHeight = 1.35f), raw = true)
                            }
                            T("›", ts(16f, 400, Mu.white(.4f)))
                        }
                        Line()
                    }
                    Box(Modifier.fillMaxWidth().height(54.dp).tap("Заполнить анкету заново", onClick = onAgain).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                        T("Заполнить анкету заново", ts(15f, 700, Mu.SoftBlue))
                    }
                }
            }

            if (marks.isNotEmpty()) {
                Head("ТЫ ОТМЕЧАЛ", "По твоим отметкам за три месяца.")
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        marks.forEach { (l, v) -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { T(l, ts(13f, 600, Mu.white(.55f))); T(v, ts(16f, 600, lineHeight = 1.35f), raw = true) } }
                    }
                }
            }

            Head("ПРИЛОЖЕНИЕ ЗАМЕТИЛО", "Это догадки по словам в записях за три месяца, они могут быть неверны. Нажми, чтобы исправить или убрать.")
            if (facts.isEmpty()) T("Пока ничего. Появится, когда записей станет больше.", ts(15f, 400, Mu.white(.7f), lineHeight = 1.45f), Modifier.padding(horizontal = 8.dp))
            Kinds.forEach { (kind, title) ->
                val fs = facts.filter { it.kind == kind }
                if (fs.isNotEmpty()) Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        T(title, ts(13f, 700, Mu.SoftBlue))
                        fs.forEachIndexed { i, f ->
                            val id = kind.name + f.key
                            if (i > 0) Line()
                            Column(Modifier.fillMaxWidth().tap(f.label) { if (open == id) open = null else { open = id; typed = if (f.edited) f.label else I18n.tr(f.label) } }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    T(f.label, ts(16f, 600, lineHeight = 1.35f), Modifier.weight(1f), raw = f.edited)
                                    T("${f.times} ${Patterns.timesWord(f.times)}", ts(13f, 600, Mu.white(.5f)))
                                }
                                if (f.quote != null) T(f.quote, ts(13f, 400, Mu.white(.55f), lineHeight = 1.4f), raw = true)
                                if (f.edited) T("Исправлено тобой", ts(12f, 600, Mu.Green))
                            }
                            if (open == id) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.fillMaxWidth().background(Mu.white(.1f), RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 14.dp)) {
                                    BasicTextField(typed, { typed = it.take(120) }, Modifier.fillMaxWidth(), textStyle = ts(16f, 600, lineHeight = 1.35f), cursorBrush = SolidColor(Mu.White))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Pill("Сохранить", true, Modifier.weight(1f)) { if (typed.isNotBlank()) { if (typed.trim() != (if (f.edited) f.label else I18n.tr(f.label))) onFact(f.key, typed); open = null } }
                                    Pill("Это не про меня", false, Modifier.weight(1f)) { onFact(f.key, ""); open = null }
                                }
                                if (f.edited) T("Вернуть как было", ts(14f, 700, Mu.SoftBlue), Modifier.tap("Вернуть как было") { onFact(f.key, null); open = null }.padding(vertical = 6.dp))
                            }
                        }
                    }
                }
            }
            if (hidden.isNotEmpty()) {
                Head("ТЫ УБРАЛ", "Этого нет в паттернах, итогах месяца и сводке для врача.")
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        hidden.forEach { k ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                T(k, ts(15f, 500, Mu.white(.7f)), Modifier.weight(1f))
                                T("Вернуть", ts(14f, 700, Mu.SoftBlue), Modifier.tap("Вернуть") { onFact(k, null) }.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(label: String, main: Boolean, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.height(48.dp).background(if (main) Mu.White else Mu.white(.12f), RoundedCornerShape(24.dp)).tap(label, onClick = onClick), contentAlignment = Alignment.Center,
) { T(label, ts(14f, 700, if (main) Mu.Black else Mu.White)) }
