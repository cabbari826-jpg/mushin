package app.mushin

import app.mushin.data.I18n
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

class I18nTest {
    @Before fun setUp() {
        val m = LinkedHashMap<String, String>()
        File("src/main/assets/en.tsv").forEachLine { l -> val i = l.indexOf('\t'); m[l.substring(0, i).replace("\\n", "\n")] = l.substring(i + 1).replace("\\n", "\n") }
        I18n.load(m); I18n.lang = "en"
    }

    @Test fun exact() = assertEquals("How are you now?", I18n.tr("Как ты сейчас?"))
    @Test fun composed() {
        assertEquals("Tiredness, anxiety", I18n.tr("Усталость, тревога"))
        assertEquals("Anxiety · 9 December", I18n.tr("Тревога · 9 декабря"))
        assertEquals("Sleep: good · ≈ 7 h", I18n.tr("Сон: хорошо · ≈ 7 ч"))
        assertEquals("Lavender mist", I18n.tr("Сиреневый туман"))
        assertEquals("Your voice today is quieter and slower than usual.", I18n.tr("Голос сегодня тише и медленнее, чем обычно."))
    }
    @Test fun templates() {
        assertEquals("23 entries in 31 days", I18n.tr("23 записи за 31 день"))
        assertEquals("You marked it as “overwhelming”. After 2 days the same drop was smaller.", I18n.tr("Ты отметил её как «переполняет». Через 2 дня эта же капля была меньше."))
        assertEquals("December opens on the 31st", I18n.tr("Декабрь откроется 31-го"))
    }
    @Test fun russianStaysRussian() { I18n.lang = "ru"; assertEquals("Как ты сейчас?", I18n.tr("Как ты сейчас?")) }
}

class I18nCoverageTest {
    /** Every Russian text written in the screens must come out in English, with no Russian letters left. */
    @Test fun everyScreenStringIsTranslated() {
        val m = LinkedHashMap<String, String>()
        File("src/main/assets/en.tsv").forEachLine { l -> val i = l.indexOf('\t'); m[l.substring(0, i).replace("\\n", "\n")] = l.substring(i + 1).replace("\\n", "\n") }
        I18n.load(m); I18n.lang = "en"
        val lit = Regex("\"((?:[^\"\\\\$]|\\\\.)*[А-Яа-яЁё](?:[^\"\\\\$]|\\\\.)*)\"")
        val allowed = setOf("Русский")
        val cyr = Regex("[А-Яа-яЁё]")
        val missing = File("src/main/java/app/mushin/ui").walk().filter { it.extension == "kt" }.flatMap { f ->
            f.readLines().filterNot { it.trim().startsWith("//") || it.trim().startsWith("*") || it.contains("contentDescription") }
                .flatMap { line -> lit.findAll(line).map { it.groupValues[1].replace("\\n", "\n") } }
        }.filter { it !in allowed && cyr.containsMatchIn(I18n.tr(it)) }.distinct().toList()
        // texts that come from data: feelings, articles, quotes, exercises, signal cards
        val data = buildList {
            addAll(app.mushin.data.Emotions.all.map { it.name })
            app.mushin.data.Signals.themes.forEach { add(it.name) }
            app.mushin.data.Signals.extraThemes.forEach { add(it.theme.name); add(it.intro); add(it.note); add(it.advice) }
            app.mushin.data.Library.articles.forEach { a -> add(a.title); add(a.tag); addAll(a.body); add(a.tryToday); a.sources.forEach { add(it.page); add(it.site) } }
            app.mushin.data.Library.quotes.forEach { add(it.text); add(it.author); add(it.book) }
            app.mushin.data.Library.exercises.forEach { e -> add(e.title); add(e.meta); addAll(e.steps) }
        }.filter { cyr.containsMatchIn(I18n.tr(it)) }.distinct()
        I18n.lang = "ru"
        org.junit.Assert.assertTrue("Not translated:\n" + (missing + data).joinToString("\n"), missing.isEmpty() && data.isEmpty())
    }
}
