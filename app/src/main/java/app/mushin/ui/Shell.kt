package app.mushin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.mushin.ui.components.LocalHaze
import app.mushin.ui.theme.Mu
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A full screen: [content] is what the glass blurs; [overlay] holds the glass pieces that float
 * above it (tab capsule, top buttons, sheets). Glass inside [content] is drawn as tinted glass.
 */
@Composable
fun Screen(
    background: Color = Mu.Black,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val haze = remember { HazeState() }
    Box(Modifier.fillMaxSize().background(background)) {
        CompositionLocalProvider(LocalHaze provides null) {
            Box(Modifier.fillMaxSize().hazeSource(haze), content = content)
        }
        CompositionLocalProvider(LocalHaze provides haze) { overlay() }
    }
}

val Ru: Locale = Locale.forLanguageTag("ru")

fun todayLabel(d: LocalDate = LocalDate.now()): String =
    d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Ru)).replaceFirstChar { it.titlecase(Ru) }

fun greeting(t: LocalTime = LocalTime.now()): String = when (t.hour) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}
