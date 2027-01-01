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

/** «Я → Настройки»: everything that is set once, in groups. */
@Composable
fun SettingsScreen(
    profile: Profile, onBack: () -> Unit, onSetting: (Setting) -> Unit,
    remindLabel: String = "Утро и вечер", lockOn: Boolean = false, hapticsOn: Boolean = true, speechLabel: String = "Google", worryLabel: String = "Выкл",
) {
    val groups = listOf(
        "ЗАБОТА" to listOf(
            Triple("Напоминания", remindLabel, Setting.Reminders),
            Triple("Время для тревог", worryLabel, Setting.Worry),
            Triple("Замечать дрожь", if (profile.tremor) "Вкл" else "Выкл", Setting.Tremor),
            Triple("Близкий человек для звонка", profile.closeName.ifEmpty { "Не задан" }, Setting.Close),
        ),
        "ПРИЛОЖЕНИЕ" to listOf(
            Triple("Язык", if (profile.lang == "en") "English" else "Русский", Setting.Lang),
            Triple("Распознавание речи", speechLabel, Setting.Speech),
            Triple("Виброотклик", if (hapticsOn) "Вкл" else "Выкл", Setting.Haptics),
            Triple("Замок на вход", if (lockOn) "Вкл" else "Выкл", Setting.Lock),
        ),
        "ДАННЫЕ" to listOf(
            Triple("Резервная копия", "Google и файл", Setting.Backup),
            Triple("Журнал обучения", "", Setting.LearnLog),
            Triple("Приватность и данные", "", Setting.Privacy),
        ),
        "О ПРИЛОЖЕНИИ" to listOf(
            Triple("Обновления", app.mushin.BuildConfig.VERSION_NAME, Setting.Update),
            Triple("Лицензии", "", Setting.Licenses),
        ),
    )
    Screen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassIconButton(Ic.Back, "Назад", onClick = onBack)
            T("Настройки", ts(30f, 800, letterPx = -.5f), Modifier.padding(horizontal = 8.dp))
            groups.forEach { (title, rows) ->
                T(title, ts(13f, 700, Mu.white(.55f), letterPx = 1.2f), Modifier.padding(start = 8.dp, top = 8.dp))
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        rows.forEachIndexed { i, (l, v, s) ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).tap(l) { onSetting(s) }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                T(l, ts(16f, 600), Modifier.weight(1f)); T(v, ts(14f, 400, Mu.white(.55f)), raw = s == Setting.Close && profile.closeName.isNotEmpty()); T("›", ts(16f, 400, Mu.white(.4f)))
                            }
                            if (i < rows.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(Mu.white(.08f)))
                        }
                    }
                }
            }
        }
    }
}
