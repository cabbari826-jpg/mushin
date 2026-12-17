package app.mushin.data

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The real database and settings files on a (simulated) phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun entriesSurviveSaveEditDelete() = runBlocking {
        val dao = MushinDb.get(ctx).entries()
        dao.clearEntries()
        val id = dao.put(Entry(at = 1L, text = "привет", felt = listOf(Felt("Радость", 40)), notes = listOf(Note(2L, "ещё"))))
        assertEquals("привет", dao.get(id)!!.text)
        dao.put(dao.get(id)!!.copy(text = "исправил", felt = listOf(Felt("Грусть", 70, fromAi = true))))
        assertEquals(1, dao.allEntries().size); assertEquals("Грусть", dao.get(id)!!.felt.single().name)
        dao.delete(id); assertTrue(dao.allEntries().isEmpty())
    }

    @Test fun backupToFileAndBack() = runBlocking {
        val dao = MushinDb.get(ctx).entries()
        dao.clearEntries(); dao.clearAllSleep(); dao.clearMeds(); dao.clearTaken()
        dao.put(Entry(at = 5L, text = "оригинал", felt = listOf(Felt("Тревога", 60))))
        dao.putSleep(Sleep("2026-12-17", 3, 6)); dao.putMed(Med(name = "Буспирон", time = "09:00"))
        ProfileStore(ctx).save(Profile(onboarded = true, name = "J", lang = "en"))
        ExtrasStore(ctx).update { it.copy(drops = listOf(MonthDrop("2026-12", "Мятный туман", listOf(1, 2), listOf(1f, .5f)))) }
        val f = File(ctx.cacheDir, "b.json"); val uri = Uri.fromFile(f)
        Backups.save(ctx, uri)
        // wipe and change everything, then restore
        dao.clearEntries(); dao.put(Entry(at = 9L, text = "мусор", felt = emptyList()))
        ExtrasStore(ctx).update { Extras() }
        val n = Backups.load(ctx, uri)
        assertEquals(1, n)
        assertEquals("оригинал", dao.allEntries().single().text)
        assertEquals(1, dao.allSleep().size); assertEquals("Буспирон", dao.allMeds().single().name)
        assertEquals("Мятный туман", ExtrasStore(ctx).get().drops.single().name)
        assertEquals("en", ProfileStore(ctx).profile.first().lang)
    }

    @Test fun brokenBackupLeavesDiaryAlone() = runBlocking {
        val dao = MushinDb.get(ctx).entries()
        dao.clearEntries(); dao.put(Entry(at = 1L, text = "моё", felt = emptyList()))
        val f = File(ctx.cacheDir, "bad.json").apply { writeText("{\"app\":\"other\"}") }
        val r = runCatching { Backups.load(ctx, Uri.fromFile(f)) }
        assertTrue(r.isFailure)
        assertEquals("моё", dao.allEntries().single().text)
    }

    @Test fun oldSettingsStillLoad() {
        // settings saved by an older version (no drops, voice, tremor...) must not reset anything
        val old = """{"reminders":{"on":[true,false,false]},"questions":[{"text":"Спросить про сон"}],"savedQuotes":[1]}"""
        val x = Json { ignoreUnknownKeys = true }.decodeFromString(Extras.serializer(), old)
        assertEquals(listOf(true, false, false), x.reminders.on)
        assertEquals("Спросить про сон", x.questions.single().text)
        assertTrue(x.drops.isEmpty())
    }
}
