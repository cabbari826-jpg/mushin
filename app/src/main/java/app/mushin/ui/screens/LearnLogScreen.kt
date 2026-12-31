package app.mushin.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.T
import app.mushin.ui.components.Toggle
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

/** Settings → learning log. The whole file is on the screen first: the user sees every word before sending it. */
@Composable
fun LearnLogScreen(onBack: () -> Unit, make: suspend (withText: Boolean) -> String, onSend: (String) -> Unit, onSave: (String, android.net.Uri) -> Unit) {
    var full by rememberSaveable { mutableStateOf(false) }
    // the text always belongs to the switch as it stands now: while a new one is made there is nothing to send
    val made by produceState<Pair<Boolean, String>?>(null, full) { value = null; value = full to make(full) }
    val text = made?.takeIf { it.first == full }?.second
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri -> if (uri != null && text != null) onSave(text, uri) }
    Screen {
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 34.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassIconButton(Ic.Back, "Назад", onClick = onBack)
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T("Журнал обучения", ts(30f, 800, letterPx = -.6f))
                T("Какие слова приложение связало с какими чувствами и где ошиблось. В нём есть отдельные слова из твоих записей. Никуда не уходит, пока ты его не отправишь.", ts(14f, 400, Mu.white(.7f), lineHeight = 1.45f))
            }
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("Добавить тексты записей", ts(16f, 600))
                        T("Так ошибки видно точнее, но записи попадут в файл целиком.", ts(13f, 400, Mu.white(.6f), lineHeight = 1.35f))
                    }
                    Toggle(full, "Добавить тексты записей") { full = !full }
                }
            }
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth().weight(1f)) {
                if (text == null) T("Собираю…", ts(14f, 600, Mu.white(.6f)), Modifier.align(Alignment.Center))
                else SelectionContainer {
                    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp)) {
                        items(text.split('\n')) { BasicText(it, style = ts(12f, if (it.startsWith("==")) 700 else 400, Mu.white(.82f), lineHeight = 1.4f)) }
                    }
                }
            }
            PrimaryButton("Отправить журнал") { text?.let(onSend) }
            T("Сохранить файлом", ts(15f, 700, Mu.white(.8f)), Modifier.align(Alignment.CenterHorizontally).tap("Сохранить файлом") { if (text != null) save.launch("mushin-log-${java.time.LocalDate.now()}.txt") }.padding(8.dp))
        }
    }
}
