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
}
