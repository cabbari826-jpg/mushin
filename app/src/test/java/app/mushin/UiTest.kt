package app.mushin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import app.mushin.data.Entry
import app.mushin.data.Felt
import app.mushin.data.I18n
import app.mushin.data.Library
import app.mushin.data.MushinDb
import app.mushin.data.Profile
import app.mushin.data.ProfileStore
import app.mushin.data.Signals
import app.mushin.data.VisitPrep
import app.mushin.data.Wrapped
import app.mushin.ui.MushinApp
import app.mushin.ui.screens.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth

/** Taps and typing, like a person would, plus every screen on empty and extreme data. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UiTest {
    init { app.mushin.ui.screens.SleepClock.hour = { 9 } }
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun step(ms: Long = 400) { rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }
    /** Taps through semantics, so a button below the fold or under the tab capsule still works, as after a scroll. */
    private fun tapText(t: String) { rule.onAllNodesWithText(t)[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
    @org.junit.Before fun work() { androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx); app.mushin.data.Updater.fetch = { null } }

    @Test fun everyScreenOnEmptyAndExtremeData() {
        I18n.lang = "ru"
        val long = Entry(1, System.currentTimeMillis(), "очень ".repeat(800) + "😀", listOf(Felt("Тревога", 100), Felt("Усталость", 1)))
        val sets = listOf(emptyList(), listOf(long))
        var i by mutableIntStateOf(0)
        val screens: List<@androidx.compose.runtime.Composable (List<Entry>) -> Unit> = listOf(
            { es -> NowScreen(es.firstOrNull(), null, { _, _ -> }, {}, {}, {}, {}) },
            { es -> DiaryScreen(es, emptyList(), {}, {}, {}, {}, {}) },
            { es -> SearchScreen(es, {}, {}) },
            { es -> ReaderScreen(es, emptySet(), emptyMap(), {}, {}, {}, {}) },
            { es -> MeScreen(Profile(), es.size, emptyList(), emptyList(), emptySet(), {}, {}, {}, {}, {}, {}) },
            { es -> SignalsScreen(Signals.report(es, emptySet()), {}, {}, {}, {}, {}) },
            { es -> VisitScreen(VisitPrep.build(es, emptyList(), emptyList(), emptyList(), 31), emptyList(), {}, {}, {}, {}) },
            { es -> WrappedScreen(Wrapped.story(YearMonth.now(), es, emptyList(), emptyList()), 0, {}, {}) },
            { es -> es.firstOrNull()?.let { EntryScreen(it, null, {}, {}, {}, {}) } ?: AboutScreen {} },
            { _ -> SosScreen("", {}, {}, {}) },
            { _ -> WorriesScreen(emptyList(), {}, {}, {}) },
            { _ -> StepsScreen(Library.exercises.last(), {}, {}) },
            { _ -> RemindersScreen(app.mushin.data.Reminders(), {}, {}) },
            { _ -> CloseScreen("", "", {}, { _, _ -> }) },
            { _ -> AddMedScreen({}, { _, _, _ -> }) },
            { _ -> BackupScreen {} },
            { _ -> SettingsScreen(Profile(), {}, {}) },
            { es -> AboutMeScreen(Profile(), app.mushin.data.Patterns.facts(es, emptyList()), app.mushin.data.AboutMe.marks(es, emptyList()), emptyList(), {}, {}, {}, { _, _ -> }) },
            { _ -> SensorsScreen(false, app.mushin.data.TremorPrefs(), {}, {}, {}) },
            { _ -> ArticleScreen(Library.articles.first(), {}, {}, {}) },
        )
        var es by androidx.compose.runtime.mutableStateOf(emptyList<Entry>())
        rule.mainClock.autoAdvance = false
        rule.setContent { screens[i](es) }
        for (set in sets) for (k in screens.indices) { es = set; i = k; step(300) }
    }

    @Test fun wrappedTapsThroughAllSlides() {
        val s = Wrapped.story(YearMonth.now(), emptyList(), emptyList(), emptyList())
        var closed = false; var doctor = false
        rule.mainClock.autoAdvance = false
        rule.setContent { WrappedScreen(s, 0, { closed = true }, { doctor = true }) }
        repeat(7) { rule.onNodeWithContentDescription("Следующий слайд").performClick(); step() }
        rule.onNodeWithText("Отправить сводку врачу").assertExists()
        tapText("Отправить сводку врачу"); step()
        assertTrue(doctor)
        // tap the left edge above the buttons
        rule.onNodeWithContentDescription("Предыдущий слайд").performTouchInput { click(androidx.compose.ui.geometry.Offset(30f, 600f)) }
        repeat(4) { step() }
        rule.onNodeWithText("Твоя капля месяца").assertExists()
        rule.onNodeWithContentDescription("Закрыть").performClick(); assertTrue(closed)
    }

    @Test fun wrappedBackWorks() {
        val s = Wrapped.story(YearMonth.now(), emptyList(), emptyList(), emptyList())
        rule.mainClock.autoAdvance = false
        rule.setContent { WrappedScreen(s, 0, {}, {}) }
        step()
        rule.onNodeWithContentDescription("Следующий слайд").performClick(); step()
        rule.onNodeWithText("Цвет месяца").assertDoesNotExist()
        rule.onNodeWithContentDescription("Следующий слайд").performClick(); step()
        rule.onNodeWithText("Цвет месяца").assertExists()
        rule.onNodeWithContentDescription("Предыдущий слайд").performTouchInput { click(androidx.compose.ui.geometry.Offset(30f, 600f)) }; step()
        rule.onNodeWithText("Цвет месяца").assertDoesNotExist()
    }

    @Test fun wrappedBackFromLast() {
        val s = Wrapped.story(YearMonth.now(), emptyList(), emptyList(), emptyList())
        rule.mainClock.autoAdvance = false
        rule.setContent { WrappedScreen(s, 7, {}, {}) }
        step()
        // tap the left side above the buttons
        rule.onNodeWithContentDescription("Предыдущий слайд").performTouchInput { click(androidx.compose.ui.geometry.Offset(30f, 600f)) }
        repeat(4) { step() } // the drop slide takes a few frames to settle
        rule.onNodeWithText("Твоя капля месяца").assertExists()
    }

    @Test fun searchFindsAWord() {
        rule.mainClock.autoAdvance = false
        rule.setContent { SearchScreen(Sample.entries, {}, {}) }
        step()
        rule.onNode(hasSetTextAction()).performTextInput("гулял"); step()
        rule.onNodeWithText("1 запись", substring = true).assertExists()
    }

    @Test fun onboardingReachesTheEnd() {
        var done: Profile? = null
        rule.mainClock.autoAdvance = false
        rule.setContent { OnboardingScreen({ done = it }) }
        step(1500)
        repeat(14) {
            if (done != null) return@repeat
            if (rule.onAllNodesWithText("Как тебя зовут?").fetchSemanticsNodes().isNotEmpty() && rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty())
                runCatching { rule.onNode(hasSetTextAction()).performTextInput("Alex") }
            val next = listOf("Как ты сейчас?", "Начать", "Дальше", "Пропустить").firstOrNull { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
            if (next != null) tapText(next)
            step(900)
        }
        assertEquals("Alex", done?.name)
        assertTrue(done!!.onboarded)
    }

    @Test fun writeAnEntryEndToEnd() {
        runBlocking {
            MushinDb.get(ctx).entries().clearEntries()
            MushinDb.get(ctx).entries().clearAllSleep()
            ProfileStore(ctx).save(Profile(onboarded = true, name = "J"))
            app.mushin.data.LearnStore(ctx).save(app.mushin.data.Learned(blocked = setOf("тих|Спокойствие"), personal = app.mushin.data.Personal(docs = 3)))
        }
        I18n.lang = "ru"
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000) // splash
        tapText("Написать"); step(800)
        rule.onNode(hasSetTextAction()).performTextInput("Спал часов пять, весь день тревожно и устал"); step(800)
        tapText("Сохранить запись"); step(800)
        var saved = emptyList<Entry>()
        repeat(30) { if (saved.isEmpty()) { Thread.sleep(100); step(100); saved = runBlocking { MushinDb.get(ctx).entries().allEntries() } } }
        assertEquals(1, saved.size)
        assertTrue(saved[0].felt.toString(), saved[0].felt.any { it.name in setOf("Тревога", "Усталость", "Сонливость") })
        repeat(40) { if (rule.onAllNodesWithText("Записано").fetchSemanticsNodes().isEmpty()) { Thread.sleep(100); step(200) } }
        rule.onNodeWithText("Записано").assertExists()
        // «Спал часов пять» filled today's sleep card by itself
        val sl = runBlocking { MushinDb.get(ctx).entries().allSleep() }.find { it.day == java.time.LocalDate.now().toString() }
        assertEquals(5, sl?.hours)
        // the learning went on from what was there, and the log remembers the drops without the text
        repeat(60) { if (runBlocking { app.mushin.data.LearnLogStore(ctx).all() }.none { it.seen.any { d -> d.after == "устал" } }) { Thread.sleep(50); step(100) } }
        val l = runBlocking { app.mushin.data.LearnStore(ctx).learned.first() }
        assertEquals(4, l.personal.docs); assertTrue("тих|Спокойствие" in l.blocked)
        val ev = runBlocking { app.mushin.data.LearnLogStore(ctx).all() }.last()
        assertTrue(ev.toString(), ev.seen.any { it.words.isNotEmpty() && it.after == "устал" }); assertFalse("весь день" in ev.toString())
        // the link appears once the saved night has reached the screen, which takes a moment on a busy machine
        repeat(40) { if (rule.onAllNodesWithText("Про сон: что может помочь").fetchSemanticsNodes().isEmpty()) { Thread.sleep(100); step(200) } }
        assertTrue(rule.onAllNodesWithText("Про сон: что может помочь").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun languageSwitchChangesTheUi() {
        runBlocking { ProfileStore(ctx).save(Profile(onboarded = true, name = "J")) }
        EnMode.load()
        I18n.lang = "ru"
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000)
        tapText("Я"); step(800)
        tapText("Настройки"); step(800)
        tapText("Язык"); repeat(4) { step(300) }
        rule.onAllNodesWithText("Language").fetchSemanticsNodes().let { assertTrue("no English after switch", it.isNotEmpty()) }
        tapText("Language"); repeat(4) { step(300) }
        rule.onAllNodesWithText("Язык").fetchSemanticsNodes().let { assertTrue("no Russian after switching back", it.isNotEmpty()) }
    }

    @Test fun widgetSosOpensOverTheSplash() {
        runBlocking { ProfileStore(ctx).save(Profile(onboarded = true, name = "J")) }
        I18n.lang = "ru"
        Launch.pending = "sos"
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(600) // well before the splash ends
        assertTrue(rule.onAllNodesWithText("Подышать со мной").fetchSemanticsNodes().isNotEmpty())
        assertEquals(null, Launch.pending)
        step(9000) // the splash finishing behind must not throw «Мне плохо» away
        assertTrue(rule.onAllNodesWithText("Подышать со мной").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun widgetWriteWaitsForTheSplash() {
        runBlocking { ProfileStore(ctx).save(Profile(onboarded = true, name = "J")) }
        I18n.lang = "ru"
        Launch.pending = "write"
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000)
        repeat(20) { if (Launch.pending != null) { Thread.sleep(50); step(200) } }
        assertEquals(null, Launch.pending)
        assertTrue(rule.onAllNodesWithText("Что происходит? Что чувствуешь?").fetchSemanticsNodes().isNotEmpty())
    }
}
