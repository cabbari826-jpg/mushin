package app.mushin.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mushin.R
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.PrimaryButton
import app.mushin.ui.components.SvgIcon
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import app.mushin.ui.theme.YujiSyuku
import java.util.Locale

/** Prototype screen 15 «О слове mushin», on the mellow grey reading paper. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) { onDispose { tts?.shutdown() } }
    val scroll = rememberScrollState()
    val p = if (scroll.maxValue > 0) scroll.value.toFloat() / scroll.maxValue else 0f
    val body = ts(17f, 400, Mu.white(.88f), lineHeight = 1.6f)
    val h2 = ts(22f, 800, letterPx = -.3f)
    Screen(background = Color(0xFF2A2A2D)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 24.dp, end = 24.dp, top = 140.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            T("О ПРИЛОЖЕНИИ · 4 МИНУТЫ", ts(13f, 700, Mu.SoftBlue, letterPx = 1.2f))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                T("無心", TextStyle(fontFamily = YujiSyuku, fontSize = 72.sp, lineHeight = 72.sp, color = Mu.White))
                T("mushin", ts(34f, 800, letterPx = -.6f), Modifier.padding(bottom = 6.dp))
            }
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Kv("Как звучит", "му-щин", Modifier.weight(1f))
                        Box(Modifier.size(52.dp).clip(CircleShape).background(Mu.Blue).tap("Послушать произношение") {
                            val t = tts
                            if (t == null) tts = TextToSpeech(ctx) { st -> if (st == TextToSpeech.SUCCESS) tts?.let { it.language = Locale.JAPANESE; it.setSpeechRate(.8f); it.speak("むしん", TextToSpeech.QUEUE_FLUSH, null, "mushin") } }
                            else t.speak("むしん", TextToSpeech.QUEUE_FLUSH, null, "mushin")
                        }, contentAlignment = Alignment.Center) { SvgIcon("M4 9v6h4l5 4V5L8 9z M16 9a4 4 0 0 1 0 6 M18.5 6.5a7.5 7.5 0 0 1 0 11", 22.dp, Mu.Black) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Kv("МФА", "[mɯ.ɕĩɴ]", Modifier.weight(1f)); Kv("Поливанов", "мусин", Modifier.weight(1f)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Kv("Хэпбёрн", "mushin", Modifier.weight(1f)); Kv("По-китайски", "wúxīn · у-синь", Modifier.weight(1f)) }
                    T("Оба слога звучат ровно, без ударения. «У» короткое, губы почти не округляются. «Ш» мягкое, между русскими «с» и «щ».", ts(14f, 400, Mu.white(.65f), lineHeight = 1.5f))
                }
            }
            T("Что значит", h2)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(Triple("無", "mu", "нет, без"), Triple("心", "shin", "сердце, ум")).forEach { (k, r, m) ->
                    Glass(RoundedCornerShape(26.dp), Modifier.weight(1f)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            T(k, TextStyle(fontFamily = YujiSyuku, fontSize = 34.sp, color = Mu.White)); T(r, ts(16f, 700)); T(m, ts(14f, 400, Mu.white(.7f)))
                        }
                    }
                }
            }
            T("Дословно «без ума», но смысл не в пустоте и не в равнодушии. Mushin это ум, который ни за что не цепляется. Мысль приходит, чувство приходит, и ум не застревает в них, а остаётся подвижным, как вода.", body)
            T("Полная форма звучит как 無心の心, mushin no shin: «ум без ума».", body)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.huineng), "Монах рубит бамбук, тушь на бумаге", Modifier.fillMaxWidth().height(420.dp).clip(RoundedCornerShape(30.dp)), contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, .4f))
                T("Хуэйнэн рубит бамбук. Свиток приписывают Лян Каю, XIII век, Токийский национальный музей. Общественное достояние, Wikimedia Commons.", ts(13f, 400, Mu.white(.55f), lineHeight = 1.5f))
            }
            T("Откуда пришло", h2)
            T("Идея родилась в китайском чань-буддизме. Хуэйнэн (638–713), шестой патриарх чань, учил «не-мысли»: не запрещать себе думать, а думать и не прилипать к мыслям. По преданию, он был простым дровосеком и понял главное, услышав строку Алмазной сутры: «пусть ум возникает, ни на чём не задерживаясь».", body)
            T("В Японии слово стало общим и для дзэн, и для боевых искусств. Монах Такуан Сохо в XVII веке писал мастеру меча: если ум остановится на клинке противника, тебя ударят. Пусть ум не задерживается нигде, тогда он есть везде.", body)
            T("Почему так называется приложение", h2)
            T("Mushin не про то, чтобы не чувствовать. Тревога, злость, усталость приходят всё равно. Разница в том, держишься ли ты за них.", body)
            T("Здесь чувство можно заметить, назвать и отпустить каплей. Она всплывает, смешивается с другими и уплывает. А записанное остаётся, чтобы со временем стало видно, где ум цепляется чаще всего.", body)
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T("Попробуй сейчас", ts(16f, 700))
                    T("Заметь одну мысль, которая крутится сегодня. Не спорь с ней. Скажи про себя: «вот она» и вернись к дыханию.", ts(15f, 400, Mu.white(.75f), lineHeight = 1.5f))
                }
            }
        }
        Glass(RoundedCornerShape(32.dp), Modifier.padding(start = 14.dp, end = 14.dp, top = 54.dp).fillMaxWidth().height(64.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Mu.white(.1f)).tap("Назад", onClick = onBack), contentAlignment = Alignment.Center) { SvgIcon(Ic.Back, 20.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Mu.white(.12f))) { Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(Mu.Blue)) }
                    val mins = kotlin.math.ceil(4 * (1 - p)).toInt()
                    T(if (mins == 0) "Дочитано" else "Осталось ≈ $mins мин", ts(12f, 600, Mu.white(.7f)))
                }
                T("${(p * 100).toInt()}%", ts(15f, 800, align = androidx.compose.ui.text.style.TextAlign.End), Modifier.padding(end = 10.dp).widthIn(min = 40.dp))
            }
        }
    }
}

@Composable
private fun Kv(k: String, v: String, modifier: Modifier = Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    T(k.uppercase(), ts(12f, 700, Mu.white(.55f), letterPx = 1f)); T(v, ts(17f, 700))
}

/** Settings → close person for the «Мне плохо» call button. */
@Composable
fun CloseScreen(name: String, phone: String, onBack: () -> Unit, onSave: (String, String) -> Unit) {
    var n by rememberSaveable { mutableStateOf(name) }
    var p by rememberSaveable { mutableStateOf(phone) }
    Screen {
        Column(Modifier.fillMaxSize().imePadding().padding(start = 24.dp, end = 24.dp, top = 60.dp, bottom = 36.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
            GlassIconButton(Ic.Back, "Назад", iconSize = 22.dp, onClick = onBack)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                T("БЛИЗКИЙ ЧЕЛОВЕК", ts(14f, 700, Mu.SoftBlue, letterPx = 1.4f))
                T("Кому позвонить, когда плохо?", ts(34f, 800, letterPx = -.6f, lineHeight = 1.12f))
                Field(n, { n = it }, "Имя")
                Field(p, { p = it.filter { c -> c.isDigit() || c in "+ ()-" } }, "Телефон")
                T("Кнопка появится на экране «Мне плохо». Номер остаётся только на телефоне.", ts(15f, 400, Mu.white(.62f), lineHeight = 1.45f))
            }
            PrimaryButton("Сохранить") { onSave(n.trim(), p.trim()) }
        }
    }
}
