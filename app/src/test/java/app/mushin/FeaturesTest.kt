package app.mushin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.test.core.app.ApplicationProvider
import app.mushin.data.Entry
import app.mushin.data.Extras
import app.mushin.data.ExtrasStore
import app.mushin.data.Felt
import app.mushin.data.I18n
import app.mushin.data.MedEvent
import app.mushin.data.MushinDb
import app.mushin.ui.AppModel
import app.mushin.ui.Route
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import app.mushin.data.Profile
import app.mushin.data.ProfileStore
import app.mushin.data.SideFx
import app.mushin.data.Sleep
import app.mushin.ui.MushinApp
import app.mushin.ui.components.Haptics
import app.mushin.ui.screens.HereSteps
import app.mushin.ui.screens.LockScreen
import app.mushin.ui.screens.MedTimelineScreen
import app.mushin.ui.screens.WorriesScreen
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.onLast
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Lock, medicines timeline, side effects, grounding, worry time, haptics: taps and screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class FeaturesTest {
    init { app.mushin.ui.screens.SleepClock.hour = { 9 } }
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun step(ms: Long = 400) { rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }
    private fun tapText(t: String) { rule.onAllNodesWithText(t)[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
    private fun has(t: String) = rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty()

    @Before fun setup() {
        I18n.lang = "ru"; Lock.set(ctx, false)
        app.mushin.data.Updater.fetch = { null } // never ask the real GitHub from tests
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
    }
    @org.junit.After fun off() { Lock.set(ctx, false); app.mushin.data.Updater.fetch = null }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent(content)
        step(1200)
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    private val day = LocalDate.of(2026, 12, 17)
    private fun at(d: LocalDate) = d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val entries = (0..20).map { k ->
        val d = day.minusDays(k.toLong())
        // heavier before the change 4 days ago, a bit lighter after
        val heavy = k > 4
        Entry(k + 1L, at(d), "", listOf(Felt(if (heavy) "Грусть" else "Спокойствие", if (heavy) 70 else 40), Felt("Тревога", if (heavy) 80 - k else 45 + k)))
    }
    private val sleep = (0..20).map { k -> Sleep(day.minusDays(k.toLong()).toString(), 3, if (k > 4) 5 else 7) }
    private val log = listOf(MedEvent(day.minusDays(4).toString(), "Витамин D"), MedEvent(day.minusDays(5).toString(), "Омега-3"))
    private val fx = listOf(SideFx(day.minusDays(3).toString(), "Дрожь"), SideFx(day.minusDays(2).toString(), "Дрожь"), SideFx(day.toString(), "Тошнота"))

    @Test fun timelineShot() = shot("24-med-timeline") {
        MedTimelineScreen(entries, sleep, log, fx, {}, {}, {}, today = day)
    }

    @Test fun timelineEmpty() = shot("24b-med-timeline-empty") {
        MedTimelineScreen(emptyList(), emptyList(), emptyList(), emptyList(), {}, {}, {}, today = day)
    }

    @Test fun lockShot() = shot("25-lock") { LockScreen({}, {}, auto = false) }

    @Test fun hereShot() = shot("26-sos-here") { app.mushin.ui.Screen { HereSteps({}, {}, now = LocalDateTime.of(2026, 12, 17, 11, 42)) } }

    @Test fun worriesShot() = shot("27-worry-time") { WorriesScreen(emptyList(), {}, {}, {}, remindOn = true, remindAt = 19 * 60) }

    @Test fun lockCoversAppButNotSos() {
        runBlocking { ProfileStore(ctx).save(Profile(onboarded = true, name = "J")) }
        Lock.set(ctx, true); Lock.locked = true
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000)
        assertTrue("lock not shown", has("Дневник закрыт. Открой отпечатком, лицом или PIN телефона."))
        // «Мне плохо» works without unlocking
        tapText("Мне плохо"); step(800)
        assertTrue(has("Подышать со мной"))
        assertTrue(!has("Дневник закрыт. Открой отпечатком, лицом или PIN телефона."))
    }

    @Test fun lockComesBackAfterBeingAway() {
        Lock.set(ctx, true)
        assertTrue(!Lock.locked)
        Lock.onStop(1_000); Lock.onStart(1_000 + Lock.AWAY_MS - 1)
        assertTrue("locked too early", !Lock.locked)
        Lock.onStop(5_000); Lock.onStart(5_000 + Lock.AWAY_MS)
        assertTrue(Lock.locked)
        Lock.set(ctx, false)
        assertTrue(!Lock.shut)
    }

    @Test fun sideEffectOneTapAndTimeline() {
        runBlocking {
            ProfileStore(ctx).save(Profile(onboarded = true, name = "J"))
            ExtrasStore(ctx).update { Extras() }
        }
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000)
        tapText("Я"); step(800)
        tapText("Тошнота"); step(800)
        var ex = Extras()
        repeat(20) { if (ex.sideFx.isEmpty()) { Thread.sleep(50); step(100); ex = runBlocking { ExtrasStore(ctx).get() } } }
        assertEquals(listOf(SideFx(LocalDate.now().toString(), "Тошнота")), ex.sideFx)
        tapText("Тошнота"); step(800)
        repeat(20) { if (ex.sideFx.isNotEmpty()) { Thread.sleep(50); step(100); ex = runBlocking { ExtrasStore(ctx).get() } } }
        assertTrue("second tap should take it back", ex.sideFx.isEmpty())
        tapText("Лекарства и самочувствие"); step(800)
        assertTrue(has("Как менялось"))
    }

    @Test fun groundingStepsReachFiveFourThree() {
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.SosScreen("", {}, {}, {}) }
        step()
        tapText("Всё как в тумане или накрывает прошлым"); step()
        assertTrue(has("Упрись ступнями в пол").not())
        repeat(4) { tapText("Готово, дальше"); step() }
        tapText("Дальше: 5-4-3-2-1"); step()
        assertTrue(has("Найди 5 вещей, которые видишь"))
    }

    @Test fun worryReminderIsPlanned() {
        app.mushin.data.Notify.worry(ctx, true, 19 * 60)
        val infos = androidx.work.WorkManager.getInstance(ctx).getWorkInfosForUniqueWork("worry").get()
        assertEquals(1, infos.size)
        assertEquals(androidx.work.WorkInfo.State.ENQUEUED, infos[0].state)
        app.mushin.data.Notify.worry(ctx, false, 19 * 60)
        assertTrue(androidx.work.WorkManager.getInstance(ctx).getWorkInfosForUniqueWork("worry").get().all { it.state == androidx.work.WorkInfo.State.CANCELLED })
    }

    @Test fun tapsGiveLightHaptics() {
        Haptics.on = true
        val before = Haptics.count
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.SosScreen("", {}, {}, {}) }
        step()
        tapText("Подышать со мной"); step()
        assertTrue(Haptics.count > before)
        Haptics.on = false
        val off = Haptics.count
        step(5000)
        assertEquals("no haptics when switched off", off, Haptics.count)
        Haptics.on = true
    }

    @Test fun lockIsOffAndOfferedOnceAfterFirstEntry() {
        ctx.getSharedPreferences("mushin", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        Lock.init(ctx)
        assertTrue("lock must be off by default", !Lock.enabled)
        Lock.availableForTest = true
        try {
            runBlocking {
                MushinDb.get(ctx).entries().clearEntries()
                ProfileStore(ctx).save(Profile(onboarded = true, name = "J"))
            }
            rule.mainClock.autoAdvance = false
            rule.setContent { MushinApp() }
            step(9000)
            assertTrue(!has("Закрыть дневник?"))
            tapText("Написать"); step(800)
            rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("Обычный день, немного устал"); step(800)
            tapText("Сохранить запись"); step(800)
            repeat(40) { if (!has("Закрыть дневник?")) { Thread.sleep(50); step(200) } }
            assertTrue("offer not shown", has("Закрыть дневник?"))
            tapText("Не сейчас"); step(800)
            assertTrue(!has("Закрыть дневник?"))
            assertTrue(!Lock.enabled)
            assertTrue(Lock.offered(ctx))
        } finally { Lock.availableForTest = null }
    }

    @Test fun diagnosisSearchPicksSeveral() {
        var saved: Profile? = null
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.OnboardingScreen({ saved = it }, initialStep = 3) }
        step(800)
        val field = rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0]
        field.performTextInput("птср"); step(600)
        tapText("Посттравматическое стрессовое расстройство"); step(400)
        field.performTextClearance(); field.performTextInput("а41.1"); step(600)
        assertTrue(has("Генерализованное тревожное расстройство"))
        tapText("Генерализованное тревожное расстройство"); step(400)
        field.performTextClearance(); field.performTextInput("дистимя"); step(600)
        rule.onRoot().captureRoboImage("build/shots/29-dx-search.png")
        assertTrue(rule.onAllNodesWithText("6B40 · Посттравматическое", substring = true).fetchSemanticsNodes().isNotEmpty())
        // finish the questionnaire: both picks are saved as ids
        repeat(12) { if (saved == null) { if (has("Как ты сейчас?")) tapText("Как ты сейчас?") else tapText("Дальше"); step(600) } }
        assertEquals(setOf("11:6B40", "11:6B00"), saved?.diagnoses)
    }


    @Test fun sleepQuestionDoesNotHangOnHome() {
        var sleep by androidx.compose.runtime.mutableStateOf<app.mushin.data.Sleep?>(null)
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.NowScreen(null, sleep, { m, h -> sleep = app.mushin.data.Sleep(java.time.LocalDate.now().toString(), m ?: 0, h) }, {}, {}, {}, {}) }
        step(600)
        assertTrue(has("Как спалось?"))
        // an answer shows for a moment, then the card goes away
        tapText("4"); step(600)
        assertTrue(has("Сон: хорошо · ≈ 6 ч"))
        step(4000)
        assertTrue(!has("Сон: хорошо · ≈ 6 ч") && !has("Как спалось?"))
    }

    @Test fun sleepQuestionCanWaitAndSleepsInTheEvening() {
        rule.mainClock.autoAdvance = false
        var hour by androidx.compose.runtime.mutableStateOf(9)
        app.mushin.ui.screens.SleepClock.hour = { hour }
        rule.setContent { androidx.compose.runtime.key(hour) { app.mushin.ui.screens.NowScreen(null, null, { _, _ -> }, {}, {}, {}, {}) } }
        step(600)
        tapText("Не сегодня"); step(800)
        assertTrue(!has("Как спалось?"))
        ctx.getSharedPreferences("mushin", 0).edit().remove("sleepSkip").commit()
        hour = 18; step(800)
        assertTrue(!has("Как спалось?"))
        app.mushin.ui.screens.SleepClock.hour = { 9 }
    }


    @Test fun medicineCanBeChangedAndDeleted() {
        runBlocking {
            MushinDb.get(ctx).entries().clearMeds()
            MushinDb.get(ctx).entries().putMed(app.mushin.data.Med(name = "Витамин D", time = "1900"))
            ProfileStore(ctx).save(Profile(onboarded = true, name = "J"))
        }
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000)
        tapText("Я"); step(800)
        repeat(20) { if (!has("19:00 · каждый день")) { Thread.sleep(50); step(200) } }
        assertTrue("old time fixed", has("19:00 · каждый день"))
        rule.onAllNodesWithContentDescription("Изменить: Витамин D")[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); step(800)
        assertTrue(has("Изменить лекарство"))
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[1].performTextReplacement("2575"); step(400)
        tapText("Сохранить"); step(600)
        assertTrue("bad time is refused", has("Время в виде 09:00 или 21:30"))
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[1].performTextReplacement("0830"); step(400)
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0].performTextReplacement("Витамин D3"); step(400)
        tapText("Сохранить"); step(800)
        repeat(20) { if (!has("08:30 · каждый день")) { Thread.sleep(50); step(200) } }
        assertTrue(has("Витамин D3") && has("08:30 · каждый день"))
        // deleting is checked on the screen alone (deleteAsksOnce): the paused test clock and this screen don't mix
        runBlocking { MushinDb.get(ctx).entries().clearMeds() }
    }


    @Test fun deleteAsksOnce() {
        var deleted = false
                rule.setContent { app.mushin.ui.screens.AddMedScreen({}, { _, _, _ -> }, initial = app.mushin.data.Med(id = 1, name = "Витамин D", time = "99"), onDelete = { deleted = true }) }
        rule.waitForIdle()
        tapText("Сохранить"); rule.waitForIdle()
        assertTrue("save shows error", has("Время в виде 09:00 или 21:30"))
        rule.onAllNodesWithContentDescription("Удалить лекарство")[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.waitForIdle()
        assertTrue("confirm shown", has("Да, удалить"))
        rule.onAllNodesWithContentDescription("Да, удалить")[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.waitForIdle()
        assertTrue(deleted)
    }


    @Test fun swipeAlongTabsOpensTheTabUnderTheFinger() {
        var tab by androidx.compose.runtime.mutableStateOf(app.mushin.ui.components.Tab.Now)
        rule.setContent {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(390.dp, 844.dp)) {
                app.mushin.ui.components.TabCapsule(tab, androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter)) { tab = it }
            }
        }
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Сейчас")[0].performTouchInput { swipe(center, center + androidx.compose.ui.geometry.Offset(width * 3.2f, 0f), 400) }
        rule.waitForIdle()
        assertEquals(app.mushin.ui.components.Tab.Me, tab)
        rule.onAllNodesWithContentDescription("Я")[0].performTouchInput { swipe(center, center - androidx.compose.ui.geometry.Offset(width * 1.1f, 0f), 300) }
        rule.waitForIdle()
        assertEquals(app.mushin.ui.components.Tab.Read, tab)
    }


    private fun entriesNow() = runBlocking { MushinDb.get(ctx).entries().allEntries() }
    private fun waitFor(what: String, f: () -> Boolean) { repeat(60) { if (!f()) { Thread.sleep(50); step(200) } }; assertTrue(what, f()) }
    private fun openApp() {
        runBlocking { MushinDb.get(ctx).entries().clearEntries(); ProfileStore(ctx).save(Profile(onboarded = true, name = "J")) }
        rule.mainClock.autoAdvance = false
        rule.setContent { MushinApp() }
        step(9000)
    }

    @Test fun secondEntryFromHomeKeepsTheFirst() {
        openApp()
        tapText("Написать"); step(800)
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("Спокойно и хорошо"); step(400)
        tapText("Сохранить запись"); waitFor("button for one more entry") { has("Ещё запись") }
        tapText("Ещё запись"); step(800)
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("Накрыла сильная тревога"); step(400)
        tapText("Сохранить запись"); waitFor("two entries") { entriesNow().size == 2 }
        assertEquals(setOf("Спокойно и хорошо", "Накрыла сильная тревога"), entriesNow().map { it.text }.toSet())
    }

    /** The pill's left edge in every capsule on screen (two while tabs cross-fade), frame by frame. */
    private fun pillPath(ms: Int = 900): List<List<Float>> = (0 until ms / 48).map {
        rule.mainClock.advanceTimeBy(48); rule.waitForIdle()
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("pill"), useUnmergedTree = true).fetchSemanticsNodes().map { n -> n.positionInRoot.x }
    }.filter { it.isNotEmpty() }

    @Test fun pillTravelsFromTheOpenTabToTheChosenOne() {
        openApp()
        fun tap(t: String) = rule.onAllNodesWithContentDescription(t).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        val home = pillPath(100).last().first()
        tap("Я"); val right = pillPath()
        val me = right.last().single()
        assertTrue("goes right $right", me > home + 400 && right.first().all { it < home + 0.7f * (me - home) })
        tap("Читать"); val left = pillPath()
        val read = left.last().single()
        assertTrue("starts at the open tab $left", left.first().all { it > read && it <= me + 1 })
        assertTrue("never jumps to the left edge $left", left.flatten().all { it > read - 20 })
        assertTrue("both capsules agree $left", left.all { f -> f.all { kotlin.math.abs(it - f[0]) < 1.5f } })
        tap("Сейчас"); tap("Я"); assertEquals("quick change of mind", me, pillPath().last().single(), 1.5f)
        rule.onAllNodesWithContentDescription("Я").onLast().performTouchInput { swipe(center, center - androidx.compose.ui.geometry.Offset(width * 2.2f, 0f), 300) }
        val diary = pillPath().last().single()
        assertTrue("swipe lands on the diary $diary", diary > home + 100 && diary < read - 100)
    }

    @Test fun anUnfinishedWordWaits() {
        openApp()
        val m = AppModel(ctx)
        "мне груст".forEach { m.text(m.draft.text + it) }
        assertTrue(m.draft.suggested.toString(), m.draft.suggested.isEmpty()); assertEquals("мне груст", m.draft.text)
        "но ".forEach { m.text(m.draft.text + it) }
        assertEquals("Грусть", m.draft.suggested.single().name)
        "и страшно".forEach { m.text(m.draft.text + it) }
        m.saveDraft() // at once: the last word is not lost
        waitFor("saved") { entriesNow().size == 1 }
        assertTrue(entriesNow().single().felt.toString(), entriesNow().single().felt.any { it.name == "Страх" })
    }

    @Test fun leavingACorrectionNeverOverwritesTheOldEntry() {
        openApp()
        val m = AppModel(ctx)
        runBlocking { MushinDb.get(ctx).entries().put(app.mushin.data.Entry(at = System.currentTimeMillis(), text = "Всё хорошо", felt = emptyList())) }
        val old = entriesNow().single()
        m.root(Route.Tabs(app.mushin.ui.components.Tab.Now))
        m.editEntry(old); m.back()              // opened «Поправить капли», changed their mind
        assertEquals("", m.draft.text)
        m.go(Route.Checkin); m.text("Тревога"); m.saveDraft()
        waitFor("a new entry") { entriesNow().size == 2 }
        m.editEntry(old); m.root(Route.Tabs(app.mushin.ui.components.Tab.Now)) // left through a widget
        m.go(Route.Checkin); m.text("Устал"); m.saveDraft()
        waitFor("one more entry") { entriesNow().size == 3 }
        assertTrue(entriesNow().any { it.text == "Всё хорошо" })
    }

    @Test fun visitNoteIsNotAMoodEntry() {
        openApp()
        val m = AppModel(ctx)
        m.root(Route.Tabs(app.mushin.ui.components.Tab.Me))
        m.startNote(Route.Note("visit", "После приёма", "")); m.noteText = "Следующий приём через месяц"; m.saveNote("visit")
        waitFor("note saved") { m.extras.value.notes.any { it.about == "visit" && it.text == "Следующий приём через месяц" } }
        assertEquals(0, entriesNow().size)
        assertTrue(m.route is Route.Tabs)
    }

    @Test fun breathingEndsByItself() {
        var closed = false
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.SosScreen("", onClose = { closed = true }, onCallClose = {}, onCall112 = {}, start = "breath") }
        step(1000); assertTrue(has("Вдох"))
        step(100_000); assertTrue(!has("Готово"))
        step(14_000); assertTrue("breathing must end", has("Готово"))
        tapText("Закончить"); assertTrue(closed)
    }


    @Test fun homeWithSleepQuestionShot() = shot("30-now-more") {
        app.mushin.ui.screens.NowScreen(app.mushin.data.Entry(1, System.currentTimeMillis(), "", listOf(app.mushin.data.Felt("Тревога", 80), app.mushin.data.Felt("Спокойствие", 40))), null, { _, _ -> }, {}, {}, {}, {})
    }
    @Test fun homeWithEarlierDropsShot() = shot("33-now-earlier") {
        val f = { n: String, i: Int -> app.mushin.data.Felt(n, i) }
        app.mushin.ui.screens.NowScreen(app.mushin.data.Entry(1, System.currentTimeMillis(), "", listOf(f("Тревога", 80), f("Усталость", 40))), app.mushin.data.Sleep("2026-12-29", 4, 7), { _, _ -> }, {}, {}, {}, {},
            praise = "Ты ведёшь дневник уже неделю. Это правда много.", onSleepTip = {}, earlier = listOf(f("Спокойствие", 90), f("Радость", 60), f("Грусть", 40), f("Злость", 20)))
    }
    @Test fun earlierFeelingsOfTheDay() {
        val noon = java.time.LocalDate.of(2026, 12, 28).atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        fun e(id: Long, h: Int, vararg f: Pair<String, Int>) = app.mushin.data.Entry(id, noon + h * 3_600_000L, "", f.map { app.mushin.data.Felt(it.first, it.second) })
        val last = e(4, 5, "Тревога" to 80)
        val all = listOf(last, e(3, 2, "Спокойствие" to 30, "Тревога" to 20), e(2, 0, "Спокойствие" to 70, "Радость" to 90), e(1, -20, "Грусть" to 90))
        assertEquals(listOf("Радость" to 90, "Спокойствие" to 70), app.mushin.data.Insights.earlierToday(all, last).map { it.name to it.intensity })
        assertTrue(app.mushin.data.Insights.earlierToday(listOf(last), last).isEmpty())
    }
    /** Any phone and font size, any state of the Whisper card: words, drops and microphone never overlap. */
    @Test @org.robolectric.annotation.Config(sdk = [36], qualifiers = "w480dp-h1000dp-xhdpi") fun voiceScreenNeverOverlaps() {
        rule.mainClock.autoAdvance = false
        var c by androidx.compose.runtime.mutableStateOf(Triple(390 to 844, 1f, null as Pair<Float?, Boolean>?))
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, c.second)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(c.first.first.dp, c.first.second.dp)) {
                    androidx.compose.runtime.key(c) { app.mushin.ui.screens.VoiceScreen("ru", app.mushin.data.Learned(), app.mushin.data.VoiceBase(), false, {}, {}, {}, {}, previewOffer = c.third) }
                }
            }
        }
        for (size in listOf(320 to 568, 360 to 640, 360 to 800, 390 to 844, 403 to 874, 412 to 960)) for (font in listOf(1f, 1.3f))
            for (offer in listOf(null, Pair(null, false), Pair(.42f, false), Pair(null, true))) {
                c = Triple(size, font, offer); step(900)
                fun box(t: String) = rule.onNode(androidx.compose.ui.test.hasTestTag(t), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                val drops = box("voice-drops"); val mic = box("voice-mic"); val top = box("voice-top")
                assertTrue("$c: card $top over drops $drops", drops.isEmpty || top.bottom <= drops.top + 1)
                assertTrue("$c: drops $drops over mic $mic", drops.bottom <= mic.top + 1 && top.bottom <= mic.top + 1)
                if (font == 1f && size.second >= 844) assertTrue("$c: drops still visible", drops.height > 200)
                if (font == 1f && size in listOf(360 to 640, 403 to 874)) rule.onRoot().captureRoboImage("build/shots/40-voice-${size.second}-${offer?.let { "${it.first}-${it.second}" } ?: "plain"}.png")
            }
    }
    /** The home screen on any phone and font size: words never lie under the buttons, buttons never under the tabs. */
    @Test @org.robolectric.annotation.Config(sdk = [36], qualifiers = "w480dp-h1000dp-xhdpi") fun homeNeverOverlaps() {
        rule.mainClock.autoAdvance = false
        val f = { n: String, i: Int -> app.mushin.data.Felt(n, i) }
        val e = app.mushin.data.Entry(1, System.currentTimeMillis(), "", listOf(f("Тревога", 80), f("Усталость", 40)))
        var c by androidx.compose.runtime.mutableStateOf(Triple(390 to 844, 1f, 0))
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, c.second)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(c.first.first.dp, c.first.second.dp)) {
                    androidx.compose.runtime.key(c) {
                        val full = c.third == 2
                        app.mushin.ui.screens.NowScreen(if (c.third == 0) null else e, null, { _, _ -> }, {}, {}, {}, {}, praise = if (full) "Ты ведёшь дневник уже неделю. Это правда много." else null,
                            earlier = if (full) listOf(f("Спокойствие", 90), f("Радость", 60)) else emptyList())
                    }
                }
            }
        }
        for (size in listOf(360 to 640, 360 to 740, 390 to 844, 403 to 874)) for (font in listOf(1f, 1.15f)) for (kind in 0..2) {
            c = Triple(size, font, kind); step(900)
            fun box(t: String) = rule.onNode(androidx.compose.ui.test.hasTestTag(t), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val words = box("now-words"); val act = box("now-actions"); val px = 2f
            if (size.second >= 740) {
                assertTrue("$c: words $words over buttons $act", words.bottom <= act.top + 1)
                assertTrue("$c: buttons $act over the tabs", act.bottom <= (size.second - 26 - 78) * px)
            }
            if (font == 1f && size.first != 390) rule.onRoot().captureRoboImage("build/shots/42-now-${size.second}-$kind.png")
        }
    }
    private fun doctorData(n: Int): app.mushin.data.DoctorReport {
        val t = java.time.LocalDate.now(); val rnd = kotlin.random.Random(4); val f = { x: String, i: Int -> app.mushin.data.Felt(x, i) }
        val es = (0L until n).filter { it % 6 != 4L }.map { d ->
            val calm = d < 14
            app.mushin.data.Entry(d + 1, t.minusDays(d).atTime(19, 5).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(), if (d % 5 == 0L) "Долгий день, болит голова. " + "Гулял вечером и стало немного легче. ".repeat((d % 7).toInt() + 1) else "Обычный день, тошноты нет.",
                listOf(f(if (calm) "Спокойствие" else "Тревога", 40 + rnd.nextInt(50)), f(if (rnd.nextBoolean()) "Усталость" else "Радость", 20 + rnd.nextInt(50))))
        }
        val sleep = (0L until n).filter { it % 8 != 3L }.map { app.mushin.data.Sleep(t.minusDays(it).toString(), 3, 4 + rnd.nextInt(5)) }
        val ex = app.mushin.data.Extras(
            medLog = listOf(app.mushin.data.MedEvent(t.minusDays(15).toString(), "Витамин D"), app.mushin.data.MedEvent(t.minusDays(2).toString(), "Магний", "stop")),
            sideFx = listOf(app.mushin.data.SideFx(t.minusDays(3).toString(), "Сонливость"), app.mushin.data.SideFx(t.minusDays(9).toString(), "Сонливость")), questions = listOf(app.mushin.data.Question("Можно ли принимать утром?")),
        )
        return app.mushin.data.DoctorReport.build(app.mushin.data.Profile(name = "Имя"), es, sleep, listOf(app.mushin.data.Med(1, "Витамин D", "09:00")), ex, app.mushin.data.DoctorOptions(days = n.toLong(), entries = es.map { it.id }.toSet()), t)
    }
    // PdfDocument itself has no native code in Robolectric, so the pages are drawn on bitmaps here
    @Test fun doctorPdfPages() {
        for ((name, n) in listOf("50-pdf" to 31, "51-pdf-long" to 92)) {
            var bmp: android.graphics.Bitmap? = null; var k = 0
            val pages = app.mushin.data.DoctorPdf(ctx, doctorData(n)).draw({ i -> k = i; bmp = android.graphics.Bitmap.createBitmap(1190, 1684, android.graphics.Bitmap.Config.ARGB_8888); android.graphics.Canvas(bmp!!).apply { drawColor(-1); scale(2f, 2f) } },
                { java.io.File("build/shots").mkdirs(); if (n == 31) java.io.File("build/shots/$name-$k.png").outputStream().use { bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } })
            assertTrue("$name: $pages pages", pages in 2..12)
        }
        val e = app.mushin.data.DoctorReport.build(app.mushin.data.Profile(), emptyList(), emptyList(), emptyList(), app.mushin.data.Extras(), app.mushin.data.DoctorOptions())
        assertEquals(1, app.mushin.data.DoctorPdf(ctx, e).draw({ android.graphics.Canvas(android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)) }, {}))
    }
    @Test fun doctorPdfNothingIsChosenByItself() {
        var got: app.mushin.data.DoctorOptions? = null
        val es = (1L..3L).map { app.mushin.data.Entry(it, System.currentTimeMillis() - it * 1000, "Запись номер $it", listOf(app.mushin.data.Felt("Радость", 50))) }
        rule.setContent { app.mushin.ui.screens.DoctorPdfScreen(es, true, onBack = {}, make = { got = it; null }, onView = {}, onSend = {}, onSave = { _, _ -> }) }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/shots/52-pdf-screen.png")
        tapText("Посмотреть PDF"); rule.waitForIdle(); assertTrue(got!!.entries.isEmpty())
        tapText("Выбрать все"); rule.waitForIdle(); tapText("Посмотреть PDF"); rule.waitForIdle(); assertEquals(setOf(1L, 2L, 3L), got!!.entries)
    }
    @Test fun noiseHintShot() = shot("53-noise") { app.mushin.ui.screens.VoiceScreen("ru", app.mushin.data.Learned(), app.mushin.data.VoiceBase(), false, {}, {}, {}, {}, previewNoisy = true) }
    @Test fun learnLogShotAndSwitch() {
        val asked = mutableListOf<Boolean>(); var sent: String? = null
        rule.setContent { app.mushin.ui.screens.LearnLogScreen({}, make = { asked += it; app.mushin.data.LearnLog.text(listOf(app.mushin.data.Entry(1, 1, "полный текст, тревожно", listOf(app.mushin.data.Felt("Тревога", 60)))), app.mushin.data.Learned(), emptyList(), it, "0") }, onSend = { sent = it }, onSave = { _, _ -> }) }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/shots/54-log.png")
        tapText("Отправить журнал"); rule.waitForIdle(); assertTrue("полный текст" !in sent!!); assertEquals(listOf(false), asked)
        rule.onNode(androidx.compose.ui.test.hasContentDescription("Добавить тексты записей")).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.waitForIdle()
        tapText("Отправить журнал"); rule.waitForIdle(); assertTrue("полный текст" in sent!!)
    }
    @Test fun signalsLevelShots() {
        val t = System.currentTimeMillis()
        shot("55-signals") { app.mushin.ui.screens.SignalsScreen(app.mushin.data.Signals.report((1..9).map { app.mushin.data.Entry(it.toLong(), t - it * 86400000L, if (it < 6) "нет сил, грустно" else "обычный день", listOf(app.mushin.data.Felt("Усталость", 50))) }, emptySet()), {}, {}, {}, {}, {}) }
    }
    private val person = Profile(onboarded = true, name = "J", birth = "1999-05-04", goals = setOf("Лучше спать"), job = "Инженер", education = "Высшее", activity = "Прогулки и бытовые дела", closeName = "Друг", tremor = false)
    private fun answer(only: Int?, act: () -> Unit): Profile? {
        var got: Profile? = null
        rule.setContent { app.mushin.ui.screens.OnboardingScreen({ got = it }, initial = person, only = only, onClose = {}) }
        rule.waitForIdle(); act(); rule.waitForIdle(); return got
    }
    @Test fun oneAnswerIsCorrectedAndTheRestStays() {
        assertEquals(person.copy(education = "Колледж"), answer(6) { tapText("Колледж"); rule.waitForIdle(); tapText("Сохранить") })
    }
    /** Filling it in again used to lose goals, education and movement. */
    @Test fun fillingInAgainStartsFromTheOldAnswers() {
        val p = answer(null) { repeat(7) { tapText("Дальше"); rule.waitForIdle() }; tapText("Сохранить") }!!
        assertEquals(listOf(person.name, person.birth, person.goals, person.job, person.education, person.activity), listOf(p.name, p.birth, p.goals, p.job, p.education, p.activity))
    }
    @Test fun aboutMeCorrectsAndRemoves() {
        val t = System.currentTimeMillis()
        val es = listOf("Дедлайн по проекту, листаю ленту" to 80, "Был в зале, стало легче" to 30, "Опять дедлайн. Гулял, отпустило" to 75).mapIndexed { i, (x, v) -> app.mushin.data.Entry(i + 1L, t - (100 - i * 20) * 3600000L, x, listOf(app.mushin.data.Felt("Напряжение", v))) }
        var ed by androidx.compose.runtime.mutableStateOf(mapOf<String, String>())
        rule.setContent { app.mushin.ui.screens.AboutMeScreen(person, app.mushin.data.Patterns.facts(es, emptyList(), ed), app.mushin.data.AboutMe.marks(es, emptyList()), ed.filterValues { it.isEmpty() }.keys.toList(), {}, {}, {}, { k, v -> ed = if (v == null) ed - k else ed + (k to v) }) }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/shots/57-about-top.png")
        tapText("Завал на работе"); rule.waitForIdle()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextReplacement("Сдача проекта"); rule.waitForIdle()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performScrollTo(); rule.onRoot().captureRoboImage("build/shots/57-about-edit.png")
        tapText("Сохранить"); rule.waitForIdle(); assertEquals(mapOf("Завал на работе" to "Сдача проекта"), ed); assertTrue(has("Исправлено тобой"))
        tapText("Листаю ленту, залипаю"); rule.waitForIdle(); tapText("Это не про меня"); rule.waitForIdle()
        assertEquals("", ed["Листаю ленту, залипаю"]); assertTrue(has("Вернуть"))
        rule.onNodeWithText("Вернуть").performScrollTo(); rule.onRoot().captureRoboImage("build/shots/57-about-end.png")
        tapText("Вернуть"); rule.waitForIdle(); assertTrue("Листаю ленту, залипаю" !in ed)
    }
    @Test fun settingsShot() = shot("58-settings") { app.mushin.ui.screens.SettingsScreen(person, {}, {}) }
    @Test fun patternsShot() {
        val t = System.currentTimeMillis()
        val es = listOf("Дедлайн по проекту, думал об этом весь день" to 80, "Сходил в зал, стало легче" to 30, "Опять дедлайн, листаю ленту" to 75).mapIndexed { i, (x, v) -> app.mushin.data.Entry(i + 1L, t - (100 - i * 20) * 3600000L, x, listOf(app.mushin.data.Felt("Напряжение", v))) }
        shot("56-patterns") { app.mushin.ui.screens.MeScreen(Profile(name = "J"), es.size, app.mushin.data.Patterns.find(es, emptyList()), emptyList(), emptySet(), {}, {}, {}, {}, {}, {}) }
    }
    @Test fun licensesShot() = shot("43-licenses") { app.mushin.ui.screens.LicensesScreen {} }
    @Test fun everyLicenceTextIsShipped() {
        val c = app.mushin.ui.screens.Credits.run { speech + fonts + libraries }
        c.forEach { x -> assertTrue(x.name, java.io.File("src/main/assets/licenses/${x.file}.txt").readText().contains(Regex("copyright|licen", RegexOption.IGNORE_CASE))) }
        assertTrue("ICD-11 rows keep their WHO URI", java.io.File("src/main/assets/dx.tsv").readLines().filter { it.startsWith("11\t") }.all { it.split("\t").getOrNull(7).orEmpty().startsWith("http://id.who.int/icd/") })
    }
    @Test @org.robolectric.annotation.Config(sdk = [36], qualifiers = "w360dp-h740dp-xhdpi", fontScale = 1.15f) fun homeSmallPhoneShot() = shot("41-now-small") {
        val f = { n: String, i: Int -> app.mushin.data.Felt(n, i) }
        app.mushin.ui.screens.NowScreen(app.mushin.data.Entry(1, System.currentTimeMillis(), "", listOf(f("Тревога", 80), f("Усталость", 40))), null, { _, _ -> }, {}, {}, {}, {},
            praise = "Ты ведёшь дневник уже неделю. Это правда много.", earlier = listOf(f("Спокойствие", 90), f("Радость", 60)))
    }
    @Test fun noteShot() = shot("31-note") { app.mushin.ui.screens.NoteScreen("После приёма", "Что сказал врач? Что изменилось в лечении? Когда следующий приём?", "", {}, {}, {}, {}) }
    @Test fun breathDoneShot() {
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.SosScreen("", {}, {}, {}, start = "breath") }
        step(114_000); rule.onRoot().captureRoboImage("build/shots/32-breath-done.png")
    }

}
