package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test fun versions() {
        assertTrue(Updater.newer("0.4.4", "0.4.3"))
        assertTrue(Updater.newer("v0.10.0", "0.9.9"))
        assertTrue(Updater.newer("1.0", "0.9.12"))
        assertFalse(Updater.newer("0.4.3", "0.4.3"))
        assertFalse(Updater.newer("v0.4.2", "0.4.3"))
        assertFalse(Updater.newer("0.4", "0.4.0"))
    }

    @Test fun parsesGithubRelease() {
        val json = """{"tag_name":"v0.4.4","body":"Что нового:\n- виджет","assets":[{"name":"notes.txt","browser_download_url":"https://x/notes.txt"},
            {"name":"mushin-0.4.4.apk","browser_download_url":"https://github.com/cabbari826-jpg/mushin/releases/download/v0.4.4/mushin-0.4.4.apk"}]}"""
        val r = Updater.parse(json)!!
        assertEquals("0.4.4", r.version)
        assertTrue(r.apk.endsWith("mushin-0.4.4.apk"))
        assertEquals("Что нового:\n- виджет", r.notes)
        assertNull(Updater.parse("""{"tag_name":"v1","assets":[]}"""))
        assertNull(Updater.parse("not json"))
    }

    @Test fun parsesLatestJson() {
        val r = Updater.parse("""{"version":"0.4.5","apk":"mushin-0.4.5.apk","notes":"Новое"}""")!!
        assertEquals("0.4.5", r.version)
        assertEquals("https://raw.githubusercontent.com/cabbari826-jpg/mushin/releases/mushin-0.4.5.apk", r.apk)
        assertEquals("Новое", r.notes)
        assertNull(Updater.parse("""{"version":"0.4.5","apk":"x.zip"}"""))
    }

    @Test fun libraryFeedParsesAndBringsEnglish() {
        val text = java.io.File("../content/library.json").takeIf { it.exists() }?.readText() ?: java.io.File("content/library.json").readText()
        val (shelf, en) = LibraryFeed.parse(text) { androidx.compose.ui.graphics.Color.Red }!!
        assertTrue(shelf.articles.size >= 7 && shelf.quotes.size >= 5 && shelf.exercises.size >= 4)
        assertTrue(shelf.articles.all { it.sources.isNotEmpty() && it.sources.all { s -> s.url.startsWith("https://") } })
        assertTrue(shelf.articles.all { a -> a.feelings.all { it in Emotions.all.map { e -> e.name } } })
        assertEquals("A panic attack: what happens and how to ride the wave", en["Паническая атака: что происходит и как переждать волну"])
        val asset = java.io.File("src/main/assets/library.json").takeIf { it.exists() } ?: java.io.File("app/src/main/assets/library.json")
        assertEquals("the app ships the same shelf as the repository", text, asset.readText())
        assertNull(LibraryFeed.parse("{broken"))
        // ids from the feed replace built-in ones, and the shelf turns each day
        val d = java.time.LocalDate.of(2026, 12, 17)
        assertEquals(Library.ofDay(listOf(1, 2, 3), d).toSet(), setOf(1, 2, 3))
        assertTrue(Library.ofDay(listOf(1, 2, 3), d) != Library.ofDay(listOf(1, 2, 3), d.plusDays(1)))
    }
}
