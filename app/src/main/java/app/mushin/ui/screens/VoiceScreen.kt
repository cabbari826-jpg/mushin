package app.mushin.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.mushin.data.Detector
import app.mushin.data.Emotions
import app.mushin.data.Felt
import app.mushin.data.Learned
import app.mushin.data.Listener
import app.mushin.data.SleepHeard
import app.mushin.data.Suggestion
import app.mushin.data.Sound
import app.mushin.data.VoiceBase
import app.mushin.ui.Screen
import app.mushin.ui.components.Blob
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.goo
import app.mushin.ui.components.loop
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/** What a finished voice entry hands back. */
data class VoiceResult(val text: String, val seconds: Int, val suggested: List<Suggestion>, val sleep: Pair<Int, Int?>?, val tone: Sound?, val toneHint: String?)

private val Greys = listOf(Color(0xFF8E8E93), Color(0xFF636366), Color(0xFFAEAEB2))

/** Prototype screen 4: voice entry. Grey drops take colour as feelings are heard; continuous listening. */
@Composable
fun VoiceScreen(
    lang: String, learned: Learned, base: VoiceBase, sleepKnown: Boolean,
    onClose: () -> Unit, onToText: (String) -> Unit, onSave: (VoiceResult) -> Unit, onEdit: (VoiceResult) -> Unit,
    preview: VoiceResult? = null,
    /** dictation for a plain note: no feelings, the text just goes back */
    plain: Boolean = false,
    /** tests: show the Whisper card with this download progress and failure */
    previewOffer: Pair<Float?, Boolean>? = null,
    previewNoisy: Boolean = false,
) {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(if (preview != null) "result" else "idle") }
    var text by remember { mutableStateOf(preview?.text ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf(preview) }
    var sec by remember { mutableIntStateOf(0) }
    var level by remember { mutableFloatStateOf(0f) }
    // «вокруг шумно»: at most once per recording, a tap closes it, the recording goes on
    var noisy by remember { mutableStateOf(previewNoisy) }; var noiseTold by remember { mutableStateOf(false) }
    // Whisper on the phone when chosen and downloaded; otherwise Google's recognizer
    var useWhisper by remember { mutableStateOf(app.mushin.data.SpeechInput.useWhisper(ctx)) }
    val offerWhisper = app.mushin.data.SpeechInput.engine(ctx) == "whisper" && app.mushin.data.WhisperNative.ok && !useWhisper
    val dl by app.mushin.data.WhisperModel.progress.collectAsState()
    val dlFailed by app.mushin.data.WhisperModel.failed.collectAsState()
    // the download finished: switch over, but never in the middle of a recording
    LaunchedEffect(dl, mode) { if (mode == "idle" && !useWhisper) useWhisper = app.mushin.data.SpeechInput.useWhisper(ctx) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // a failure after some words were heard keeps them: go on to the result with what there is
    val fail: (String) -> Unit = { error = it; mode = if (text.isBlank()) "idle" else "thinking" }
    val listener: app.mushin.data.SpeechInput = remember(useWhisper) {
        if (useWhisper) app.mushin.data.WhisperListener(ctx, lang, { text = it }, fail)
        else Listener(ctx, lang, { text = it }, fail)
    }
    // load the model while the user is still getting ready to speak
    LaunchedEffect(useWhisper) { if (useWhisper) app.mushin.data.WhisperModel.handle(ctx.applicationContext) }
    DisposableEffect(listener) { onDispose { listener.cancel() } }
    // the microphone never keeps running in the background: leaving the app finishes the recording
    app.mushin.ui.components.OnStop { if (mode == "listening") { scope.launch { listener.finish() }; mode = "thinking" } }
    fun begin() { noisy = false; noiseTold = false; error = null; text = ""; sec = 0; listener.start(); mode = "listening" }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) begin() else error = "Без микрофона голосом не получится. Можно написать текстом." }
    LaunchedEffect(mode) {
        while (mode == "listening") { delay(140); level = listener.tone.level; if (listener.tone.noisy && !noiseTold) { noiseTold = true; noisy = true }; if ((System.currentTimeMillis() - listener.startedAt) / 1000 > sec) sec = ((System.currentTimeMillis() - listener.startedAt) / 1000).toInt() }
        if (mode == "thinking") {
            delay(300)
            text = listener.finish().ifBlank { text }
            if (text.isBlank()) { mode = "idle"; return@LaunchedEffect }
            if (plain) { onToText(text); return@LaunchedEffect }
            delay(600)
            val t = text
            val words = Regex("[\\p{L}]+").findAll(t).count()
            val tone = listener.tone.result(words)
            result = VoiceResult(t, sec, Detector.suggest(t, learned), if (sleepKnown) null else SleepHeard.parse(t), tone, tone?.let { base.hint(it) })
            mode = "result"
        }
    }
    app.mushin.ui.components.KeepScreenOn(mode == "listening")
    val sug = remember(text) { Detector.suggest(text, learned) }
    val offer = mode == "idle" && (offerWhisper || previewOffer != null)
    Screen {
        if (mode == "result" && result != null) Result(result!!, onSave, onEdit)
        // one column, so nothing can lie over anything else on any phone: words and the card take what they need,
        // the drops live in the space left above the microphone and shrink to fit it
        else Column(Modifier.fillMaxSize().padding(top = 140.dp, bottom = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp).testTag("voice-top"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T(when (mode) { "listening" -> "Слушаю"; "thinking" -> "Разбираю…"; else -> "Расскажи, как ты" }, ts(30f, 800, letterPx = -.5f))
                Box(Modifier.animateContentSize().heightIn(min = if (offer) 0.dp else 110.dp, max = 170.dp).verticalScroll(rememberScrollState(), reverseScrolling = true)) {
                    if (mode == "idle" && text.isEmpty()) T(error ?: "Как спалось, что было за день, что сейчас внутри. Говори как удобно.", ts(19f, 500, Mu.white(.9f), lineHeight = 1.5f))
                    else if (mode == "listening" && useWhisper && text.isEmpty()) T("Говори, слова появятся через несколько секунд. Паузы не страшны.", ts(19f, 500, Mu.white(.6f), lineHeight = 1.5f))
                    else BasicText(remember(text, learned, mode == "listening") { colored(text, learned, mode == "listening") }, style = ts(19f, 500, Mu.white(.9f), lineHeight = 1.5f))
                }
                if (noisy && (mode == "listening" || previewNoisy)) NoiseHint { noisy = false }
                if (offer) WhisperOffer(if (previewOffer != null) previewOffer.first else dl, previewOffer?.second ?: dlFailed) { app.mushin.data.WhisperModel.startDownload(ctx) }
            }
            VoiceDrops(mode, { level }, sug.take(3).map { it.name }, Modifier.fillMaxWidth().weight(1f).testTag("voice-drops"))
            }
            Column(Modifier.testTag("voice-mic"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                T(when (mode) { "listening" -> "Нажми, когда закончишь"; "thinking" -> "Ищу чувства в словах"; else -> "Нажми и говори" }, ts(15f, 600, Mu.white(.62f)))
                val listening = mode == "listening"
                Box(
                    Modifier.size(84.dp).clip(CircleShape).background(if (listening) Mu.Red else Mu.White).tap(if (listening) "Закончить" else "Начать запись") {
                        when (mode) {
                            "listening" -> mode = "thinking"
                            "idle" -> if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) begin() else ask.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    if (listening) {
                        val r = loop(1.4f)
                        Box(Modifier.size(84.dp).graphicsLayer { val v = r(); scaleX = 1 + v * .5f; scaleY = 1 + v * .5f; alpha = 1 - v }.border(2.dp, Mu.Red, CircleShape))
                        Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(Mu.White))
                    } else SvgIcon(Ic.Mic, 32.dp, Mu.Black)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 62.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Ic.Close, "Закрыть", iconSize = 18.dp) { listener.cancel(); onClose() }
            T(if (mode == "listening") "%d:%02d".format(sec / 60, sec % 60) else app.mushin.ui.todayLabel(), ts(15f, 600, Mu.white(.62f), align = androidx.compose.ui.text.style.TextAlign.Center), Modifier.weight(1f))
            GlassIconButton(Ic.Pen, "Перейти к тексту") { scope.launch { onToText(listener.finish().ifBlank { text }) } }
        }
    }
}

/** Three drops, grey until a feeling is heard; they swell with the voice. All motion happens while drawing. */
@Composable
private fun VoiceDrops(mode: String, level: () -> Float, names: List<String>, modifier: Modifier) {
    val clock = loop(9f)
    val k = animateFloatAsState(if (mode == "listening") level() else if (mode == "thinking") .1f else .2f, tween(180), label = "k")
    val conv = animateFloatAsState(if (mode == "thinking") .3f else 1f, tween(500), label = "conv")
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // how much room the drops need: at rest, and at the loudest voice
        val need = if (mode == "idle") 210f else 280f
        val fit = animateFloatAsState(minOf(1f, maxHeight.value / need, maxWidth.value / 350f), tween(300), label = "fit")
        if (maxHeight >= 70.dp) Box(Modifier.requiredSize(350.dp, 280.dp).graphicsLayer { scaleX = fit.value; scaleY = fit.value }.goo(12.dp, 24f, -10f)) {
            listOf(Triple(110f, 70f, Pair(-55f, -10f)), Triple(90f, 60f, Pair(50f, -25f)), Triple(70f, 55f, Pair(20f, 50f))).forEachIndexed { i, (s0, ds, d) ->
                val c by animateColorAsState(names.getOrNull(i)?.let { Emotions.color(it) } ?: Greys[i], tween(1200), label = "c")
                Blob(c, (s0 + ds).dp, listOf(6f, 7f, 5f)[i], Modifier.align(Alignment.Center).graphicsLayer {
                    val v = k.value; val t = clock() * 2 * Math.PI.toFloat() * 3
                    fun w(j: Int) = sin(t * .5f + j * 2) * 18 * v
                    val s = (s0 + v * ds) / (s0 + ds); scaleX = s; scaleY = s
                    translationX = (d.first + w(2 * i + 1)) * conv.value * density; translationY = (d.second + w(2 * i + 2)) * conv.value * density
                }, reverse = i == 1)
            }
        }
    }
}

private fun colored(text: String, learned: Learned, cursor: Boolean) = buildAnnotatedString {
    val hits = Detector.hits(text, learned).map { it.first }.sortedBy { it.range.first }
    var at = 0
    for (h in hits) {
        if (h.range.first < at || h.range.last >= text.length) continue
        append(text.substring(at, h.range.first))
        withStyle(SpanStyle(color = Emotions.color(h.emotion), fontWeight = FontWeight.Bold)) { append(text.substring(h.range.first, h.range.last + 1)) }
        at = h.range.last + 1
    }
    append(text.substring(at))
    if (cursor) withStyle(SpanStyle(color = Mu.white(.35f))) { append(" …") }
}

/** A quiet suggestion while recording in a loud place. */
@Composable
private fun NoiseHint(onClose: () -> Unit) = Glass(RoundedCornerShape(24.dp), Modifier.fillMaxWidth().padding(top = 4.dp).tap("Закрыть подсказку", onClick = onClose)) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T("Вокруг шумно", ts(15f, 700))
            T("Если получится, найди место потише. Там спокойнее, и мне лучше тебя слышно. Запись идёт дальше.", ts(13f, 500, Mu.white(.7f), lineHeight = 1.4f))
        }
        T("×", ts(20f, 500, Mu.white(.6f)), raw = true)
    }
}

/** Asks once to download Whisper for recognition on the phone; until then Google listens. */
@Composable
private fun WhisperOffer(progress: Float?, failed: Boolean, onDownload: () -> Unit) {
    Glass(RoundedCornerShape(24.dp), Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("Распознавание прямо на телефоне", ts(15f, 700))
            T("Whisper слушает без интернета и без Google. Нужно один раз скачать модель, около 190 МБ, лучше по Wi-Fi. Пока она не скачана, слушает Google.", ts(13f, 500, Mu.white(.7f), lineHeight = 1.45f))
            if (failed && progress == null) T("Не скачалось. Проверь интернет и место в памяти, загрузка продолжится с того же места.", ts(13f, 600, Mu.Orange, lineHeight = 1.4f))
            Box(
                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (progress == null) Mu.White else Mu.white(.12f)).tap(if (progress == null) "Скачать модель" else "Скачиваю", onClick = onDownload).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) { T(if (progress == null) "Скачать модель" else "Скачиваю… ${(progress * 100).toInt()}%", ts(14f, 700, if (progress == null) Mu.Black else Mu.White)) }
        }
    }
}

@Composable
private fun Result(r: VoiceResult, onSave: (VoiceResult) -> Unit, onEdit: (VoiceResult) -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 140.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        T(if (r.suggested.isEmpty()) "Чувства не услышал" else "Похоже на это", ts(30f, 800, letterPx = -.5f))
        if (r.suggested.isNotEmpty()) Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
            r.suggested.take(3).forEachIndexed { i, s ->
                val rise = remember { Animatable(0f) }
                LaunchedEffect(Unit) { delay(150L * i); rise.animateTo(1f, tween(600, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))) }
                Column(Modifier.graphicsLayer { alpha = rise.value; translationY = (1 - rise.value) * 40 * density }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Blob(Emotions.color(s.name).let { if (s.unsure) it.copy(alpha = .45f) else it }, (40 + s.intensity * .9f).dp, 5f + i)
                    T(s.name + if (s.unsure) "?" else "", ts(15f, 700))
                    T(Emotions.word(s.intensity), ts(13f, 600, Emotions.color(s.name)))
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("ТЫ СКАЗАЛ", ts(13f, 700, Mu.white(.55f), letterPx = 1f)); T(r.text, ts(16f, 400, Mu.white(.88f), lineHeight = 1.5f), raw = true)
            }
        }
        r.sleep?.let { (h, mark) -> Note(Mu.SoftBlue, "Сон тоже услышал: около $h ${hoursWord(h)}" + (mark?.let { if (it <= 2) ", плохо" else ", хорошо" } ?: "") + ". Отмечу сам.") }
        r.toneHint?.let { Note(Mu.Violet, it + " Это только про звук, не про чувства.") }
        }
        Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(Mu.White).tap("Сохранить запись") { onSave(r) }, contentAlignment = Alignment.Center) { T("Сохранить запись", ts(17f, 700, Mu.Black)) }
        Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth().height(56.dp).tap("Поправить капли") { onEdit(r) }) { T("Поправить капли", ts(16f, 600), Modifier.align(Alignment.Center)) }
    }
}

@Composable
private fun Note(c: Color, text: String) = Glass(RoundedCornerShape(24.dp), Modifier.fillMaxWidth()) {
    Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(c)); T(text, ts(14f, 400, Mu.white(.8f), lineHeight = 1.4f))
    }
}

fun hoursWord(h: Int) = when { h % 10 == 1 && h % 100 != 11 -> "часа"; else -> "часов" }
