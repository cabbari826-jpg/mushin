package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTest {
    @Test fun roundTrip() {
        var p = Personal(); p = p.train("созвон с начальником", listOf(Felt("Тревога", 70)))
        val b = Backup(
            profile = Profile(onboarded = true, name = "Alex", diagnoses = setOf("6A70")),
            entries = listOf(Entry(id = 3, at = 1L, text = "привет", felt = listOf(Felt("Радость", 40)), notes = listOf(Note(2L, "ещё")))),
            sleep = listOf(Sleep("2026-12-17", 4, 7)), meds = listOf(Med(1, "Буспирон", "09:00")), taken = listOf(Taken("2026-12-17", 1)),
            learned = Learned(blocked = setOf("x|Радость"), personal = p),
        )
        assertEquals(b, Backups.decode(Backups.encode(b)))
    }
}
