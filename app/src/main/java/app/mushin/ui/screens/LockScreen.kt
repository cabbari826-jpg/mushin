package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.mushin.ui.components.Blob
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.T
import app.mushin.ui.components.goo
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu

/** Shown over everything while the diary is locked. «Мне плохо» stays one tap away without unlocking. */
@Composable
fun LockScreen(onOpen: () -> Unit, onSos: () -> Unit, auto: Boolean = true) {
    LaunchedEffect(Unit) { if (auto) onOpen() }
    Box(Modifier.fillMaxSize().background(Mu.Black).tapBlocker()) {
        SosPill(Modifier.align(Alignment.TopEnd).padding(top = 66.dp, end = 20.dp), onSos)
        Column(Modifier.align(Alignment.Center).padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(120.dp).goo(8.dp, 22f, -9f)) {
                Blob(Mu.Red, 64.dp, 6f, Modifier.offset(10.dp, 14.dp))
                Blob(Mu.Yellow, 50.dp, 7f, Modifier.offset(56.dp, 8.dp), reverse = true)
                Blob(Mu.Blue, 54.dp, 5f, Modifier.offset(40.dp, 56.dp))
            }
            T("mushin", ts(34f, 800, letterPx = -.6f))
            T("Дневник закрыт. Открой отпечатком, лицом или PIN телефона.", ts(16f, 400, Mu.white(.7f), align = TextAlign.Center, lineHeight = 1.45f))
        }
        PrimaryButton("Открыть", Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = 48.dp), onOpen)
    }
}

/** Swallow taps so nothing under the lock can be pressed. */
private fun Modifier.tapBlocker(): Modifier = this.clickable(interactionSource = null, indication = null) {}
