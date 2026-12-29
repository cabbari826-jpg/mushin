package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SideFxTextTest {
    private fun check(vararg c: Pair<String, Set<String>>) = c.forEach { (t, want) -> assertEquals(t, want, SideFxText.find(t)) }
    private val n = "тошнота"; private val d = "дрожь в руках"; private val h = "головная боль"; private val a = "нет аппетита"; private val b = "бессонница"

    @Test fun complaints() = check(
        "С утра тошнит" to setOf(n), "Весь день тошнота, болит голова" to setOf(n, h), "голова сильно болела" to setOf(h), "Руки трясутся" to setOf(d),
        "дрожь в пальцах" to setOf(d), "Тошнота не проходит" to setOf(n), "тошнота так и не прошла" to setOf(n), "Меня не только тошнит, но и кружится голова" to setOf(n, "головокружение"),
        "сухость во рту и сонливость" to setOf("сухость во рту", "сонливость днём"), "Не могу заснуть третью ночь" to setOf(b), "никак не мог нормально уснуть" to setOf(b), "Опять бессонница" to setOf(b),
        "Нет аппетита" to setOf(a), "аппетит совсем пропал" to setOf(a), "аппетита почти нет" to setOf(a), "плохой аппетит" to setOf(a), "не хочу ничего есть" to setOf(a),
        "Вчера была тошнота, сегодня нет" to setOf(n), "нет сил, тошнота" to setOf(n), "голова не перестаёт болеть" to setOf(h), "руки сильно дрожат" to setOf(d), "холодный пот" to setOf("потливость"),
    )
    @Test fun denied() = check(
        "Хороший аппетит" to emptySet(), "аппетит в норме" to emptySet(), "аппетит не пропал" to emptySet(), "нет проблем с аппетитом" to emptySet(),
        "Тошноты не было" to emptySet(), "не тошнит" to emptySet(), "совсем не тошнит" to emptySet(), "без тошноты и дрожи" to emptySet(), "Нет тошноты, дрожи и головной боли" to emptySet(),
        "голова не болит" to emptySet(), "Голова больше не кружится" to emptySet(), "Дрожь прошла" to emptySet(), "тремора нет" to emptySet(), "тошнота наконец отпустила" to emptySet(), "прошла тошнота" to emptySet(),
        "никакой сонливости" to emptySet(), "бессонницы не было" to emptySet(), "руки не дрожат" to emptySet(), "руки не трясутся" to emptySet(),
    )
    @Test fun otherWords() = check("купил дрожжи" to emptySet(), "дом дрожит от ветра" to emptySet(), "не страдаю от бессонницы" to emptySet(), "потом пошёл домой" to emptySet(), "сухость кожи" to emptySet(), "спал хорошо" to emptySet())

    @Test fun summaryForTheDoctorSkipsDenials() {
        val now = System.currentTimeMillis()
        fun items(vararg t: String) = VisitPrep.build(t.mapIndexed { i, s -> Entry(i + 1L, now - i * 60_000L, s, emptyList()) }, emptyList(), emptyList(), emptyList(), 14).let { s -> s.start + s.blocks.flatMap { it.items }.joinToString() }
        val ok = items("Хороший аппетит, тошноты не было", "голова не болит")
        listOf("аппетит", "тошнот", "боль", "Отмечал").forEach { org.junit.Assert.assertFalse("$it in $ok", it in ok) }
        org.junit.Assert.assertTrue("тошнота" in items("тошнит с утра"))
    }
}
