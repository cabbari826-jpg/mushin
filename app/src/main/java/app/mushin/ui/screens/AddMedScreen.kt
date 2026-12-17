package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import app.mushin.ui.components.tap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.T
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

/** Add a medicine: name and time, in the onboarding's big-field style. */
@Composable
fun AddMedScreen(onBack: () -> Unit, onSave: (String, String, java.time.LocalDate?) -> Unit) {
    var ago by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("09:00") }
    Screen {
        Column(Modifier.fillMaxSize().imePadding().padding(start = 24.dp, end = 24.dp, top = 60.dp, bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
            GlassIconButton(Ic.Back, "Назад", iconSize = 22.dp, onClick = onBack)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                T("ЛЕКАРСТВА", ts(14f, 700, Mu.SoftBlue, letterPx = 1.4f))
                T("Что принимаешь?", ts(34f, 800, letterPx = -.6f, lineHeight = 1.12f))
                Field(name, { name = it }, "Название и доза")
                Field(time, { time = it.filter { c -> c.isDigit() || c == ':' }.take(5) }, "Время, например 09:00")
                StartedChips(ago) { ago = it }
                T("Отметка «Принято» появится во вкладке «Я». День начала встанет на шкалу «Лекарства и самочувствие».", ts(15f, 400, Mu.white(.62f), lineHeight = 1.45f))
            }
            Row { PrimaryButton("Сохранить") { if (name.isNotBlank()) onSave(name.trim(), time.ifBlank { "09:00" }, if (ago < 0) null else java.time.LocalDate.now().minusDays(ago.toLong())) } }
        }
    }
}

@Composable
fun Field(v: String, on: (String) -> Unit, ph: String) {
    Glass(RoundedCornerShape(38.dp), Modifier.fillMaxWidth().height(76.dp)) {
        Box(Modifier.fillMaxSize().padding(horizontal = 28.dp), contentAlignment = Alignment.CenterStart) {
            if (v.isEmpty()) T(ph, ts(20f, 600, Mu.white(.42f)))
            BasicTextField(v, on, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(20f, 600), cursorBrush = SolidColor(Mu.White))
        }
    }
}

/** When the medicine was started: today, yesterday… or «Давно» (no mark on the timeline). */
@androidx.compose.foundation.layout.ExperimentalLayoutApi
@Composable
private fun StartedChipsFlow(ago: Int, onPick: (Int) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to "Сегодня", 1 to "Вчера", 2 to "2 дня назад", 3 to "3 дня назад", 7 to "Неделю назад", -1 to "Давно").forEach { (v, l) ->
            val on = v == ago
            Box(
                Modifier.height(40.dp).androidx_clip().background(if (on) Mu.White else Mu.white(.1f)).tap(l) { onPick(v) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { T(l, ts(14f, 700, if (on) Mu.Black else Mu.White)) }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun StartedChips(ago: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("Когда начал принимать", ts(14f, 700, Mu.white(.62f)))
        StartedChipsFlow(ago, onPick)
    }
}

private fun Modifier.androidx_clip() = this.clip(RoundedCornerShape(20.dp))
