package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

/** One thing Mushin is built with. [file]: its licence text in assets/licenses, as the authors published it. */
data class Credit(val name: String, val what: String, val licence: String, val file: String?, val link: String)

object Credits {
    val speech = listOf(
        Credit("Whisper", "Модель распознавания речи, © OpenAI", "MIT", "openai-whisper", "https://github.com/openai/whisper"),
        Credit("whisper.cpp, ggml", "Запускает Whisper на телефоне", "MIT", "whisper-cpp", "https://github.com/ggml-org/whisper.cpp"),
        Credit("LLVM libc++", "Стандартная библиотека C++", "Apache 2.0 with LLVM Exceptions", "llvm", "https://llvm.org"),
    )
    val fonts = listOf(
        Credit("Manrope", "Основной шрифт", "SIL OFL 1.1", "manrope", "https://github.com/googlefonts/manrope"),
        Credit("Klee One", "Иероглифы на заставке, взяты только нужные знаки", "SIL OFL 1.1", "klee-one", "https://github.com/fontworks-fonts/Klee"),
        Credit("Yuji Syuku", "Иероглифы в логотипе, взяты только нужные знаки", "SIL OFL 1.1", "yuji-syuku", "https://github.com/Kinutafontfactory/Yuji"),
    )
    val libraries = listOf(
        Credit("Android Jetpack, Compose", "Экраны, база данных, фоновые задачи, © The Android Open Source Project", "Apache 2.0", "apache-2.0", "https://developer.android.com/jetpack"),
        Credit("Kotlin, kotlinx", "Язык и его библиотеки, © JetBrains", "Apache 2.0", "apache-2.0", "https://github.com/JetBrains/kotlin"),
        Credit("Haze", "Размытие стекла, © Chris Banes", "Apache 2.0", "apache-2.0", "https://github.com/chrisbanes/haze"),
        Credit("Okio, JSpecify, Guava ListenableFuture", "Служебные библиотеки", "Apache 2.0", "apache-2.0", "https://github.com/square/okio"),
        Credit("Snowball", "Основы слов в словаре чувств", "BSD", "snowball", "https://snowballstem.org"),
        Credit("Protocol Buffers", "Хранение настроек, © Google", "BSD", "protobuf", "https://protobuf.dev"),
    )
}

/** «Я → Лицензии»: what Mushin is built with, the licence texts, and the source of the diagnosis codes. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassIconButton(Ic.Back, "Назад", onClick = onBack)
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T("Лицензии", ts(32f, 800, letterPx = -.6f))
                T("Mushin собран с помощью открытых проектов. Нажми на название, чтобы прочитать лицензию.", ts(15f, 400, Mu.white(.7f), lineHeight = 1.45f))
            }
            Group("РЕЧЬ", Credits.speech)
            Group("ШРИФТЫ", Credits.fonts)
            Group("БИБЛИОТЕКИ", Credits.libraries)
            T("ДИАГНОЗЫ", ts(13f, 700, Mu.white(.6f), letterPx = 1.2f), Modifier.padding(start = 8.dp, top = 8.dp))
            Glass(RoundedCornerShape(26.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    T("МКБ-11", ts(17f, 700))
                    T("International Classification of Diseases, Eleventh Revision (ICD-11), World Health Organization (WHO) 2019 https://icd.who.int/browse11. Licensed under the Creative Commons Attribution-NoDerivatives 3.0 IGO licence (CC BY-ND 3.0 IGO).", ts(14f, 400, Mu.white(.75f), lineHeight = 1.45f), raw = true)
                    Link("CC BY-ND 3.0 IGO", "https://creativecommons.org/licenses/by-nd/3.0/igo/")
                    T("МКБ-10", ts(17f, 700), Modifier.padding(top = 6.dp))
                    T("International Statistical Classification of Diseases and Related Health Problems, 10th Revision (ICD-10), © World Health Organization.", ts(14f, 400, Mu.white(.75f), lineHeight = 1.45f), raw = true)
                    Link("icd.who.int/browse10", "https://icd.who.int/browse10/2019/en")
                    T("Mushin добавил от себя, это не данные ВОЗ: разговорные названия для поиска, русские названия МКБ-10 и часть соответствий между МКБ-10 и МКБ-11. ВОЗ не связана с Mushin и не одобряла его.", ts(14f, 400, Mu.white(.75f), lineHeight = 1.45f), Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun Link(label: String, url: String) {
    val uri = LocalUriHandler.current
    T(label, ts(14f, 700, Mu.SoftBlue), Modifier.tap(label) { runCatching { uri.openUri(url) } }.padding(vertical = 6.dp), raw = true)
}

@Composable
private fun Group(title: String, items: List<Credit>) {
    val ctx = LocalContext.current
    T(title, ts(13f, 700, Mu.white(.6f), letterPx = 1.2f), Modifier.padding(start = 8.dp, top = 8.dp))
    Glass(RoundedCornerShape(26.dp), Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            items.forEachIndexed { i, c ->
                var open by rememberSaveable(c.name) { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().tap(c.name) { open = !open }.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        T(c.name, ts(16f, 700), Modifier.weight(1f), raw = true)
                        T(if (open) "−" else "+", ts(18f, 500, Mu.white(.5f)), raw = true)
                    }
                    T(c.what, ts(14f, 400, Mu.white(.7f), lineHeight = 1.4f))
                    T(c.licence, ts(13f, 600, Mu.white(.5f)), raw = true)
                }
                if (open) {
                    Link(c.link.removePrefix("https://"), c.link)
                    val text = remember(c.file) { c.file?.let { f -> runCatching { ctx.assets.open("licenses/$f.txt").bufferedReader().readText() }.getOrNull() }.orEmpty() }
                    T(text.trim(), ts(12f, 400, Mu.white(.65f), lineHeight = 1.45f), Modifier.padding(top = 6.dp, bottom = 16.dp), raw = true)
                }
                if (i < items.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).clip(RoundedCornerShape(1.dp)).background(Mu.white(.08f)))
            }
        }
    }
}
