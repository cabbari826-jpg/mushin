package app.mushin
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.mushin.data.Entry
import app.mushin.data.Felt
import app.mushin.ui.screens.CheckinScreen
import app.mushin.ui.screens.Draft
import app.mushin.ui.screens.NowScreen
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import app.mushin.ui.screens.TremorSheet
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
import app.mushin.data.Wrapped
import app.mushin.data.Sleep
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class WrappedShot {
    @get:Rule val rule = createComposeRule()
    @org.junit.Before fun lang() { EnMode.sfx() }

    private val month = YearMonth.of(2026, 12)
    private val story by lazy {
        val r = java.util.Random(7)
        val names = listOf("Усталость", "Тревога", "Спокойствие", "Радость", "Грусть", "Раздражение", "Облегчение")
        val texts = listOf("Спал часов пять, ждал ответа, стало легче после игр с друзьями.", "Долго гулял, голова тише.", "Работа выжала.", "Ждал ответа весь вечер. Поиграл с друзьями, помогло.")
        val skip = setOf(2, 6, 7, 13, 19, 20, 26, 27)
        val entries = (1..31).filter { it !in skip }.mapIndexed { i, d ->
            val at = month.atDay(d).atTime(9 + (i % 3) * 5, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val f = listOf(Felt(names[(d * 3) % 4], 30 + r.nextInt(50)), Felt(names[4 + d % 3], 20 + r.nextInt(30)))
            Entry(i + 1L, at, texts[d % 4], if (d == 9) listOf(Felt("Тревога", 95), Felt("Грусть", 30), Felt("Спокойствие", 15)) else f)
        }
        val sleep = (1..31).map { d -> Sleep(month.atDay(d).toString(), 3, if (d % 3 == 0) 8 else 5) }
        Wrapped.story(month, entries, sleep, emptyList())
    }

    private fun shot(i: Int) {
        rule.mainClock.autoAdvance = false
        rule.setContent { app.mushin.ui.screens.WrappedScreen(story, i, {}, {}) }
        rule.mainClock.advanceTimeBy(1500)
        rule.onRoot().captureRoboImage("build/shots/16-wrapped-$i${EnMode.sfx()}.png")
    }
    @Test fun s0() = shot(0)
    @Test fun s1() = shot(1)
    @Test fun s2() = shot(2)
    @Test fun s3() = shot(3)
    @Test fun s4() = shot(4)
    @Test fun s5() = shot(5)
    @Test fun s6() = shot(6)
    @Test fun s7() = shot(7)
}
