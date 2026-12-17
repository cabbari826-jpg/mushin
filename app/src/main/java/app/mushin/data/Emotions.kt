package app.mushin.data

import androidx.compose.ui.graphics.Color

data class Emotion(val name: String, val color: Color, val family: Family)
data class Family(val name: String, val color: Color, val items: List<Pair<String, Color>>)

/** Emotion families and colours, exactly as in the prototype's check-in screen. */
object Emotions {
    val families = listOf(
        Family("Радость", Color(0xFFF5D849), listOf("Счастье" to Color(0xFFF5D849), "Радость" to Color(0xFFF7E27A), "Благодарность" to Color(0xFFEFC93A))),
        Family("Энергия", Color(0xFFF59A49), listOf("Энергия" to Color(0xFFF59A49), "Воодушевление" to Color(0xFFF7B26F), "Интерес" to Color(0xFFF08A33))),
        Family("Спокойствие", Color(0xFF82BAF1), listOf("Спокойствие" to Color(0xFF5FA6ED), "Облегчение" to Color(0xFF82BAF1), "Безопасность" to Color(0xFF4A90E0))),
        Family("Грусть", Color(0xFFA18BF3), listOf("Грусть" to Color(0xFF8A6FF0), "Одиночество" to Color(0xFFA18BF3), "Пустота" to Color(0xFF7458E8))),
        Family("Тревога", Color(0xFFDE82E8), listOf("Тревога" to Color(0xFFD45FE0), "Напряжение" to Color(0xFFDE82E8), "Страх" to Color(0xFFC447D3))),
        Family("Злость", Color(0xFFF77A6F), listOf("Злость" to Color(0xFFF55549), "Раздражение" to Color(0xFFF77A6F), "Обида" to Color(0xFFE8413A))),
        Family("Усталость", Color(0xFF5EDD95), listOf("Усталость" to Color(0xFF33D17A), "Апатия" to Color(0xFF5EDD95), "Сонливость" to Color(0xFF1FBF66))),
    )
    val all: List<Emotion> = families.flatMap { f -> f.items.map { (n, c) -> Emotion(n, c, f) } }
    private val byName = all.associateBy { it.name }
    fun color(name: String): Color = byName[name]?.color ?: Color.White
    fun family(name: String): Family? = byName[name]?.family

    /** Intensity word, as in the prototype. */
    fun word(v: Int) = when {
        v < 20 -> "едва"; v < 45 -> "слегка"; v < 70 -> "заметно"; v < 90 -> "сильно"; else -> "переполняет"
    }
}
