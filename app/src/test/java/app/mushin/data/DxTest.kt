package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class DxTest {
    companion object {
        @BeforeClass @JvmStatic fun load() { Dx.load(File("src/main/assets/dx.tsv").readText()) }
    }
    private fun first(q: String, sys: Int = 11) = Dx.search(q, sys).firstOrNull()?.code
    private fun top(q: String, sys: Int = 11, n: Int = 5) = Dx.search(q, sys).take(n).map { it.code }

    @Test fun fullLists() {
        assertTrue(Dx.items.count { it.sys == 11 && it.code.startsWith("6") } > 800)
        assertEquals(78, Dx.items.count { it.sys == 10 && it.code.length == 3 })
        // every ICD-10 three-character category F00–F99 of the WHO list is there, with both titles
        assertTrue(Dx.items.filter { it.sys == 10 }.all { it.ru.isNotBlank() && it.en.isNotBlank() })
    }

    @Test fun byCodeAnyWay() {
        assertEquals("6B00", first("6B00"))
        assertEquals("6B00", first("6b00"))
        assertEquals("6B00", first("6В00")) // Cyrillic В
        assertEquals("F41.1", first("F41.1", 10))
        assertEquals("F41.1", first("f411", 10))
        assertEquals("F41.1", first("а41.1", 10)) // Russian keyboard layout
        assertEquals("F41", first("F41", 10))
        assertTrue(top("F41", 10, 6).containsAll(listOf("F41.0", "F41.1", "F41.2")))
        // an ICD-10 code typed on the ICD-11 tab finds the ICD-11 match
        assertEquals("6B00", first("F41.1"))
        assertEquals("F41.1", first("6B00", 10))
    }

    @Test fun byAbbreviation() {
        assertEquals("6B40", first("ПТСР")); assertEquals("6B40", first("птср")); assertEquals("6B40", first("PTSD"))
        assertEquals("6B20", first("ОКР")); assertEquals("6A05", first("СДВГ")); assertEquals("6A05", first("adhd"))
        assertEquals("6A22", first("ШТРЛ")); assertEquals("6D11.5", first("ПРЛ")); assertEquals("6B41", first("КПТСР"))
        assertEquals("F43.1", first("ПТСР", 10)); assertEquals("F42", first("ОКР", 10)?.take(3))
    }

    @Test fun byNameAndTypos() {
        assertEquals("6B00", first("генерализованное тревожное"))
        assertEquals("6B00", first("генерализованое тревожное")) // one letter missing
        assertEquals("6B00", first("generalised anxiety"))
        assertTrue(top("тревож").contains("6B00"))
        assertTrue(top("дистимя").contains("6A72")) // typo
        assertTrue(top("depresive", 11, 8).any { it.startsWith("6A7") })
        assertTrue(top("биполяр").containsAll(listOf("6A60", "6A61")))
        assertTrue(top("бессоница").contains("7A00")) // common misspelling
        assertTrue(top("дистимия", 10).contains("F34.1"))
        assertTrue(Dx.search("абырвалг", 11).isEmpty())
    }

    @Test fun storedIdsAndLegacyNames() {
        assertEquals("6B00", Dx.find("11:6B00")?.code)
        assertEquals("F41.1", Dx.find("10:F41.1")?.code)
        assertEquals("6A72", Dx.find("Дистимия")?.code) // saved by the first version of the app
        assertEquals("6B00 Генерализованное тревожное расстройство (F41.1)", Dx.label("11:6B00", "ru"))
        assertEquals("6B00 Generalised anxiety disorder (F41.1)", Dx.label("11:6B00", "en"))
        assertEquals("что-то своё", Dx.label("что-то своё"))
    }
}
