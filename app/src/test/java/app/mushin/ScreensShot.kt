package app.mushin

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.mushin.data.Entry
import app.mushin.data.Felt
import app.mushin.data.Sleep
import app.mushin.ui.screens.CheckinScreen
import app.mushin.ui.screens.Draft
import app.mushin.ui.screens.NowScreen
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Rule
import app.mushin.ui.screens.TremorSheet
import app.mushin.ui.screens.CareSheet
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders screens at the prototype's 390×844 so they can be compared with design/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreensShot {
    init { app.mushin.ui.screens.SleepClock.hour = { 9 } }
    @get:Rule val rule = createComposeRule()
    @org.junit.Before fun lang() { EnMode.sfx() }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent(content)
        rule.mainClock.advanceTimeBy(1200)
        rule.onRoot().captureRoboImage("build/shots/$name${EnMode.sfx()}.png")
    }

    @Test fun nowEmpty() = shot("02-now-empty") { NowScreen(null, null, { _, _ -> }, {}, {}, {}, {}) }

    @Test fun checkin() = shot("03-checkin") {
        CheckinScreen(
            Draft(
                "Спал часов пять, проснулся разбитым. Полдня ждал ответа на сообщение и не мог сосредоточиться. Вечером поиграл с друзьями, стало легче.",
                manual = mapOf("Усталость" to 80, "Тревога" to 55, "Облегчение" to 25), focus = "Тревога",
                order = listOf("Усталость", "Тревога", "Облегчение"),
            ),
            null, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test fun checkinGuess() = shot("03b-checkin-guess") {
        CheckinScreen(
            Draft("так заебись, болит горло", suggested = app.mushin.data.Detector.suggest("так заебись, болит горло"), manual = mapOf("Усталость" to 60), order = listOf("Усталость")),
            null, {}, {}, {}, {}, {}, {}, {},
        )
    }

    @Test fun nowAfter() = shot("04-now-after") {
        NowScreen(
            Entry(1, System.currentTimeMillis(), "", listOf(Felt("Усталость", 80), Felt("Тревога", 55), Felt("Облегчение", 25))),
            Sleep("d", 2, 5), { _, _ -> }, {}, {}, {}, {},
        )
    }

    @Test fun nowAfterPraiseAndSleepTip() = shot("04d-now-praise-sleep") {
        NowScreen(
            Entry(1, System.currentTimeMillis(), "Спал часов пять", listOf(Felt("Усталость", 80), Felt("Тревога", 55), Felt("Облегчение", 25))),
            Sleep("d", 2, 5), { _, _ -> }, {}, {}, {}, {},
            praise = "Две недели записей. Теперь приложение понимает тебя лучше.", onSleepTip = {},
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class OnboardingShot {
    @get:Rule val rule = createComposeRule()
    @org.junit.Before fun lang() { EnMode.sfx() }
    private fun shot(step: Int) {
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.OnboardingScreen({}, step) }
        rule.mainClock.advanceTimeBy(1500)
        rule.onRoot().captureRoboImage("build/shots/01-onboarding-$step${EnMode.sfx()}.png")
    }
    @Test fun intro() = shot(0)
    @Test fun date() = shot(2)
    @Test fun dx() = shot(3)
    @Test fun goals() = shot(4)
    @Test fun activity() = shot(7)
}

object Sample {
    private val now = System.currentTimeMillis()
    private const val D = 86_400_000L
    val entries = listOf(
        Entry(1, now - 60_000, "Спал часов пять, проснулся разбитым. Полдня ждал ответа на сообщение и не мог сосредоточиться. Вечером поиграл с друзьями, стало легче.",
            listOf(Felt("Усталость", 82), Felt("Тревога", 58), Felt("Облегчение", 30)), voice = true, voiceSeconds = 21),
        Entry(2, now - 2 * D, "Тяжёлый вечер. Новые таблетки, непонятно, от них ли.", listOf(Felt("Тревога", 60), Felt("Раздражение", 45))),
        Entry(3, now - 3 * D, "Долго гулял. Голова тише.", listOf(Felt("Спокойствие", 55))),
        Entry(4, now - 4 * D, "Играли с друзьями весь день, давно так не смеялся.", listOf(Felt("Радость", 70), Felt("Энергия", 50))),
        Entry(5, now - 6 * D, "Ничего не хочется. Работа выжала.", listOf(Felt("Грусть", 60), Felt("Усталость", 70))),
    )
    val sleep = (0..6).map { Sleep(java.time.LocalDate.now().minusDays(it.toLong()).toString(), 3, listOf(5, 6, 4, 8, 7, 5, 6)[it]) }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DiaryShot {
    @get:Rule val rule = createComposeRule()
    @org.junit.Before fun lang() { EnMode.sfx() }
    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent(content)
        rule.mainClock.advanceTimeBy(1500)
        rule.onRoot().captureRoboImage("build/shots/$name${EnMode.sfx()}.png")
    }
    @Test fun diary() = shot("05-diary") { app.mushin.ui.screens.DiaryScreen(Sample.entries, Sample.sleep, {}, {}, {}, {}, {}) }
    @Test fun entry() = shot("18-entry") { app.mushin.ui.screens.EntryScreen(Sample.entries[0], Sample.sleep[0], {}, {}, {}, {}) }
    @Test fun search() = shot("19-search") { app.mushin.ui.screens.SearchScreen(Sample.entries, {}, {}) }
    @Test fun backup() = shot("21-backup") { app.mushin.ui.screens.BackupScreen {} }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MeShot {
    @get:Rule val rule = createComposeRule()
    @org.junit.Before fun lang() { EnMode.sfx() }
    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent { content() }
        rule.onRoot().captureRoboImage("build/shots/$name${EnMode.sfx()}.png")
    }

    @Test fun splash1() = shot("00-splash-1") { app.mushin.ui.screens.SplashScreen(1.6f) {} }
    @Test fun splash2() = shot("00-splash-2") { app.mushin.ui.screens.SplashScreen(3.3f) {} }
    @Test fun splash3() = shot("00-splash-3") { app.mushin.ui.screens.SplashScreen(4.9f) {} }
    @Test fun splash4() = shot("00-splash-4") { app.mushin.ui.screens.SplashScreen(7.2f) {} }
    @Test fun icon() = shot("00-icon") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(216.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(50.dp)).background(androidx.compose.ui.graphics.Color.Black)) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(app.mushin.R.drawable.ic_launcher_fg), null, androidx.compose.ui.Modifier.size(216.dp))
        }
    }
    @Test fun reader() = shot("06-reader") { app.mushin.ui.screens.ReaderScreen(Sample.entries, setOf(1), mapOf("tired" to 40), {}, {}, {}, {}) }
    @Test fun articleSources() {
        rule.setContent { app.mushin.ui.screens.ArticleScreen(app.mushin.data.Library.articles[1], {}, {}, {}) }
        repeat(8) { rule.onRoot().performTouchInput { swipeUp() } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/shots/07b-article-sources${EnMode.sfx()}.png")
    }
    @Test fun article() = shot("07-article") { app.mushin.ui.screens.ArticleScreen(app.mushin.data.Library.articles[0], {}, {}, {}) }
    @Test fun worries() = shot("08-exercise") {
        app.mushin.ui.screens.WorriesScreen(listOf(app.mushin.data.Worry("Вдруг на работе решат, что я не справляюсь"), app.mushin.data.Worry("Плохо сплю, вдруг лекарства не подходят", "act", "Записать в «К приёму у врача»")), {}, {}, {})
    }
    @Test fun sos() = shot("09-sos") { app.mushin.ui.screens.SosScreen("", {}, {}, {}) }
    @Test fun sosBreath() = shot("09b-breath") { app.mushin.ui.screens.SosScreen("", {}, {}, {}, start = "breath") }
    @Test fun sosGround() = shot("09c-ground") { app.mushin.ui.screens.SosScreen("", {}, {}, {}, start = "ground") }
    @Test fun signals() = shot("10-signals") {
        val es = Sample.entries + listOf(Entry(id = 9, at = System.currentTimeMillis() - 3600_000, text = "Опять спал часов пять, встал разбитым. Даже игры не радуют.", felt = listOf(Felt("Усталость", 70))))
        app.mushin.ui.screens.SignalsScreen(app.mushin.data.Signals.report(es, emptySet()), {}, {}, {}, {}, {})
    }
    @Test fun signalsOverload() {
        val day = 86_400_000L; val now = System.currentTimeMillis()
        val es = Sample.entries + listOf(
            Entry(id = 21, at = now - 3 * day, text = "В офисе слишком громко, к вечеру как выжатый.", felt = listOf(Felt("Усталость", 70))),
            Entry(id = 22, at = now - 9 * day, text = "После свадьбы устал от людей, хотелось просто тишины.", felt = listOf(Felt("Напряжение", 60))),
            Entry(id = 23, at = now - 30 * day, text = "Планы поменялись в последний момент, выбило из колеи.", felt = listOf(Felt("Раздражение", 50))),
            Entry(id = 24, at = now - 2 * day, text = "Спал часа три, но мысли скачут и столько идей, спать вообще не хочется.", felt = listOf(Felt("Энергия", 90))),
            Entry(id = 25, at = now - 4 * day, text = "Накупил всякого, энергии через край.", felt = listOf(Felt("Воодушевление", 85))),
        )
        rule.setContent { app.mushin.ui.screens.SignalsScreen(app.mushin.data.Signals.report(es, emptySet()), {}, {}, {}, {}, {}) }
        repeat(2) { rule.onRoot().performTouchInput { swipeUp() } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/shots/10b-signals-overload${EnMode.sfx()}.png")
    }
    @Test fun care() = shot("09d-care") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(390.dp, 844.dp)) { CareSheet("Мама", {}, {}, {}) }
    }
    @Test fun tremor() = shot("11-tremor") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(390.dp, 844.dp)) { TremorSheet({}, {}, {}, {}) }
    }
    @Test fun sensors() = shot("12-sensors") { app.mushin.ui.screens.SensorsScreen(true, app.mushin.data.TremorPrefs(), {}, {}, {}) }
    @Test fun voice() = shot("04b-voice") { app.mushin.ui.screens.VoiceScreen("ru", app.mushin.data.Learned(), app.mushin.data.VoiceBase(), false, {}, {}, {}, {}) }
    @Test fun voiceResult() = shot("04c-voice-result") {
        val t = "Спал часов пять, проснулся разбитым. Полдня ждал ответа на сообщение и не мог сосредоточиться. Вечером поиграл с друзьями, стало легче."
        app.mushin.ui.screens.VoiceScreen("ru", app.mushin.data.Learned(), app.mushin.data.VoiceBase(), false, {}, {}, {}, {},
            preview = app.mushin.ui.screens.VoiceResult(t, 42, app.mushin.data.Detector.suggest(t), app.mushin.data.SleepHeard.parse(t), null, "Голос сегодня тише и медленнее, чем обычно."))
    }
    @Test fun about() = shot("15-about") { app.mushin.ui.screens.AboutScreen {} }
    @Test fun reminders() = shot("20-reminders") { app.mushin.ui.screens.RemindersScreen(app.mushin.data.Reminders(), {}, {}) }
    @Test fun visit() = shot("14-visit") {
        val sheet = app.mushin.data.VisitPrep.build(Sample.entries, Sample.sleep, listOf(app.mushin.data.Med(1, "Буспирон", "09:00")), emptyList(), 31)
        app.mushin.ui.screens.VisitScreen(sheet, listOf(app.mushin.data.Question("Может ли бессонница быть от нового лечения?"), app.mushin.data.Question("Через сколько ждать эффекта?", true)), {}, {}, {}, {})
    }
}
