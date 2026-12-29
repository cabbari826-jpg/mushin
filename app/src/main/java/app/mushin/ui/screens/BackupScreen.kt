package app.mushin.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.mushin.data.Backups
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import kotlinx.coroutines.launch

/** Settings → backup: the automatic Google copy, and a file to save anywhere or load back. */
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { status = runCatching { Backups.save(ctx, uri); "Копия сохранена." }.getOrElse { "Не получилось сохранить." } }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { status = runCatching { "Загружено записей: " + Backups.load(ctx, uri) + "." }.getOrElse { "Это не копия Mushin или файл повреждён." } }
    }
    Screen {
        Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 60.dp, bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
            GlassIconButton(Ic.Back, "Назад", iconSize = 22.dp, onClick = onBack)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                T("ДАННЫЕ", ts(14f, 700, Mu.SoftBlue, letterPx = 1.4f))
                T("Резервная копия", ts(34f, 800, letterPx = -.6f, lineHeight = 1.12f))
                Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T("Сама, в Google-аккаунт", ts(17f, 700))
                        T("Android раз в сутки сохраняет зашифрованную копию, когда телефон заряжается и на Wi‑Fi. На новом телефоне всё вернётся при установке Mushin.", ts(15f, 400, Mu.white(.62f), lineHeight = 1.45f))
                    }
                }
                Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T("Файлом", ts(17f, 700))
                        T("Записи, сон, лекарства, анкета и то, чему научились подсказки. Сохрани куда удобно: на диск или себе в мессенджер.", ts(15f, 400, Mu.white(.62f), lineHeight = 1.45f))
                    }
                }
                if (status.isNotEmpty()) T(status, ts(15f, 600, Mu.Green))
            }
            Row { PrimaryButton("Сохранить копию") { save.launch(Backups.fileName()) } }
            T(
                if (confirm) "Записи на телефоне заменятся копией. Нажми ещё раз" else "Загрузить из файла",
                ts(16f, 700, if (confirm) Mu.Orange else Mu.white(.8f)),
                Modifier.align(Alignment.CenterHorizontally).tap("Загрузить из файла") {
                    if (confirm) { confirm = false; load.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) } else confirm = true
                },
            )
        }
    }
}
