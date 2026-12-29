package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StitcherTest {
    private fun run(f: Stitcher.() -> Unit) = Stitcher().apply(f).text

    @Test fun growingPhraseIsNotRepeated() = assertEquals("сегодня мне было тревожно", run {
        partial("сегодня"); partial("сегодня мне"); partial("сегодня мне было"); result("сегодня мне было тревожно")
    })
    @Test fun emptyAnswerAfterAPauseLosesNothing() {
        assertEquals("я плохо спал", run { partial("я плохо спал"); partial(""); result("") })
        assertEquals("я плохо спал", run { partial("я плохо спал"); end() })
    }
    @Test fun newPhraseAfterAPauseIsAdded() = assertEquals("я плохо спал сегодня потом стало спокойнее", run {
        partial("я плохо спал сегодня"); partial("потом"); partial("потом стало"); result("потом стало спокойнее")
    })
    @Test fun wholeTextInTheResultIsNotDoubled() = assertEquals("я плохо спал сегодня потом стало спокойнее", run {
        partial("я плохо спал сегодня"); partial("потом стало"); result("я плохо спал сегодня потом стало спокойнее")
    })
    @Test fun sessionsAddUp() = assertEquals("утром было хорошо вечером накрыло", run {
        result("утром было хорошо"); end(); partial("вечером"); end(); partial("накрыло"); end()
    })
    @Test fun correctedWordReplaces() = assertEquals("мне сегодня очень грустно", run { partial("мне сегодня очень груз"); result("мне сегодня очень грустно") })
}
