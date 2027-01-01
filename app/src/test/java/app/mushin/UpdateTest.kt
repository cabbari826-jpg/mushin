package app.mushin

import androidx.compose.runtime.Composable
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

/** The in-app update: offered once per version, checked by hand in «Я». Its own class: it needs a fresh app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UpdateTest {
    init { app.mushin.ui.screens.SleepClock.hour = { 9 } }
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun step(ms: Long = 400) { rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }
    private fun tapText(t: String) { rule.onAllNodesWithText(t)[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
    private fun has(t: String) = rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty()
    @Before fun setup() { I18n.lang = "ru"; Lock.set(ctx, false); androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx) }

    @Test fun updateIsOfferedOnceAndCanBeChecked() {
        val json = """{"tag_name":"v9.9.9","body":"Тестовая версия","assets":[{"name":"mushin-9.9.9.apk","browser_download_url":"https://example.invalid/m.apk"}]}"""
        app.mushin.data.Updater.fetch = { json }
        ctx.getSharedPreferences("mushin", android.content.Context.MODE_PRIVATE).edit().remove("updateCheck").remove("updateSkip").commit()
        try {
            runBlocking { ProfileStore(ctx).save(Profile(onboarded = true, name = "J")) }
            rule.mainClock.autoAdvance = false
            rule.setContent { MushinApp() }
            step(9000)
            repeat(200) { if (!has("Новая версия 9.9.9")) { Thread.sleep(50); step(200) } }
            assertTrue("update sheet not shown", has("Новая версия 9.9.9"))
            assertTrue(has("Тестовая версия"))
            tapText("Позже"); step(600)
            assertTrue(!has("Новая версия 9.9.9"))
            // checking by hand in «Я» shows it again even after «Позже»
            tapText("Я"); step(800)
            tapText("Настройки"); step(800)
            tapText("Обновления"); step(400)
            repeat(200) { if (!has("Новая версия 9.9.9")) { Thread.sleep(50); step(200) } }
            assertTrue(has("Новая версия 9.9.9"))
            // the quiet check on start waits 12 hours before asking GitHub again
            var asked = 0
            app.mushin.data.Updater.fetch = { asked++; json }
            runBlocking { app.mushin.data.Updater.check(ctx, "0.4.3") }
            assertEquals(0, asked)
        } finally { app.mushin.data.Updater.fetch = { null } }
    }
}
