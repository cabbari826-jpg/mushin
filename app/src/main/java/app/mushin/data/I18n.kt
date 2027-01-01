package app.mushin.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * English UI. Screens are written in Russian; every text drawn with T() goes through [tr]. In
 * English it looks the text up in assets/en.tsv, then tries sentence templates, then translates
 * the known pieces of a composed line (feelings, months, labels). Data stays in Russian inside.
 */
object I18n {
    var lang by mutableStateOf("ru")
    private var map: Map<String, String> = emptyMap()
    private var lower: Map<String, String> = emptyMap()
    private var upper: Map<String, String> = emptyMap()
    private var pieces: Regex? = null
    private val cache = HashMap<String, String>()

    fun init(ctx: Context) {
        if (!based) runCatching {
            val m = LinkedHashMap<String, String>()
            ctx.assets.open("en.tsv").bufferedReader().forEachLine { line ->
                val i = line.indexOf('\t'); if (i > 0) m[line.substring(0, i).replace("\\n", "\n")] = line.substring(i + 1).replace("\\n", "\n")
            }
            based = true
            load(m + added)
        }
        lang = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).getString("lang", "ru") ?: "ru"
    }

    fun load(m: Map<String, String>) {
        map = m
        lower = m.filterKeys { k -> k.none { it == ' ' } && k.firstOrNull()?.isUpperCase() == true }.entries
            .associate { (k, v) -> k.lowercase() to v.replaceFirstChar { c -> if (k.length > 1) c.lowercaseChar() else c } }
        upper = m.entries.filter { (k, _) -> k.uppercase() != k }.associate { (k, v) -> k.uppercase() to v.uppercase() }
        val keys = (m.keys + lower.keys + upper.keys).filter { k -> k.any { it in 'А'..'я' || it == 'ё' || it == 'Ё' } }.sortedByDescending { it.length }
        pieces = Regex(keys.joinToString("|") { k ->
            val q = Regex.escape(k)
            (if (k.first().isLetter()) "(?<!\\p{L})" else "") + q + (if (k.last().isLetter()) "(?!\\p{L})" else "")
        })
        cache.clear()
    }

    /** Adds translations that came with downloaded content. */
    fun extend(more: Map<String, String>) { if (more.isNotEmpty() && more.any { (k, v) -> map[k] != v }) { added = added + more; load(map + more) } }
    private var based = false
    private var added: Map<String, String> = emptyMap()

    fun set(ctx: Context, l: String) {
        lang = l
        ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).edit().putString("lang", l).apply()
    }

    val en get() = lang == "en"

    /** Translates [s] when the UI is English; otherwise returns it as is. */
    fun tr(s: String): String {
        if (lang != "en" || s.isEmpty() || s.none { it in 'А'..'я' || it == 'ё' || it == 'Ё' }) return s
        synchronized(cache) { cache[s]?.let { return it } }
        val out = map[s] ?: upper[s] ?: template(s) ?: piecewise(s)
        synchronized(cache) { cache[s] = out }
        return out
    }

    private fun piece(k: String) = map[k] ?: lower[k] ?: upper[k] ?: k
    private fun piecewise(s: String): String = pieces?.replace(s) { piece(it.value) } ?: s

    private fun ordinalEn(n: Int) = n.toString() + when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
    private fun plural(n: String, one: String, many: String) = if (n == "1") one else many

    private val templates: List<Pair<Regex, (MatchResult) -> String>> = listOf(
        Regex("^(\\d+) (?:запись|записи|записей) сегодня$") to { m -> "${m.groupValues[1]} ${plural(m.groupValues[1], "entry", "entries")} today" },
        Regex("^(\\d+) (?:день|дня|дней) с дневником\\. Спасибо, что продолжаешь\\.$") to { m -> "${m.groupValues[1]} days with the diary. Thank you for keeping on." },
        Regex("^(\\d+) (?:день|дня|дней) с дневником$") to { m -> "${m.groupValues[1]} ${plural(m.groupValues[1], "day", "days")} with the diary" },
        Regex("^в этом месяце (\\d+)$") to { m -> "this month ${m.groupValues[1]}" },
        Regex("^Сегодня (\\S+), (\\d+) (\\S+)$") to { m -> "Today is ${piece(m.groupValues[1])}, ${piece(m.groupValues[3])} ${m.groupValues[2]}" },
        Regex("^Каждый день в (\\d\\d:\\d\\d)$") to { m -> "Every day at ${m.groupValues[1]}" },
        Regex("^в (\\d\\d:\\d\\d)$") to { m -> "at ${m.groupValues[1]}" },
        Regex("^Твой\n(.+)$") to { m -> "Your\n${piece(m.groupValues[1]).replaceFirstChar { it.uppercase() }}" },
        Regex("^(\\d+) (?:запись|записи|записей) за (\\d+) (?:день|дня|дней)$") to { m -> "${m.groupValues[1]} ${plural(m.groupValues[1], "entry", "entries")} in ${m.groupValues[2]} days" },
        Regex("^Самая длинная серия: (\\d+) \\S+ подряд, с (\\d+) по (\\d+) (\\S+)\\.$") to { m -> "Longest streak: ${m.groupValues[1]} days in a row, ${piece(m.groupValues[4])} ${m.groupValues[2]}–${m.groupValues[3]}." },
        Regex("^Собрана из твоих цветов (\\S+)$") to { m -> "Made from your ${piece(m.groupValues[1])} colours" },
        Regex("^(\\S+) в коллекции\\.$") to { m -> "${piece(m.groupValues[1])} in the collection." },
        Regex("^На (\\S+)$") to { m -> "For ${piece(m.groupValues[1]).replaceFirstChar { it.uppercase() }}" },
        Regex("^Была в (\\d+) \\S+ из (\\d+)\\.(.*)$") to { m -> "Present in ${m.groupValues[1]} of ${m.groupValues[2]} entries." + piecewise(m.groupValues[3]) },
        Regex("^Ты отметил её как «(.+?)»\\.(.*)$") to { m -> "You marked it as “${piece(m.groupValues[1])}”." + piecewise(m.groupValues[2].replace(Regex("Через (\\d+) \\S+"), "After $1 days")) },
        Regex("^Тихие часы (\\S+)–(\\S+): ни одного уведомления\\. Если пропустишь неделю, Mushin напишет один раз и замолчит\\.$") to { m -> "Quiet hours ${m.groupValues[1]}–${m.groupValues[2]}: no notifications at all. If you skip a week, Mushin will write once and go quiet." },
        Regex("^Сон тоже услышал: около (\\d+) [а-я]+(.*)$") to { m -> "Heard your sleep too: about ${m.groupValues[1]} hours" + piecewise(m.groupValues[2]) },
        Regex("^Вдох 4 · пауза 4 · выдох 6\\. Цикл (\\d+) из 8$") to { m -> "In 4 · hold 4 · out 6. Cycle ${m.groupValues[1]} of 8" },
        Regex("^Держи ровно… (\\d+)$") to { m -> "Hold still… ${m.groupValues[1]}" },
        Regex("^По (\\d+) \\S+ за 2 недели\\. Это примерный сигнал, а не диагноз\\.$") to { m -> "Based on ${m.groupValues[1]} ${plural(m.groupValues[1], "entry", "entries")} over 2 weeks. It's a rough signal, not a diagnosis." },
        Regex("^(\\S+) уровень$") to { m -> "${piece(m.groupValues[1]).replaceFirstChar { it.uppercase() }} level" },
        Regex("^2 недели назад был (\\S+)$") to { m -> "2 weeks ago it was ${piece(m.groupValues[1])}" },
        Regex("^ Особенно про (.+): эта тема встречается чаще всего\\.$") to { m -> " Especially ${piece(m.groupValues[1])}: this topic comes up most often." },
        Regex("^(\\S+) откроется (\\d+)-го$") to { m -> "${piece(m.groupValues[1])} opens on the ${ordinalEn(m.groupValues[2].toInt())}" },
        Regex("^Осталось ≈ (\\d+) мин$") to { m -> "≈ ${m.groupValues[1]} min left" },
        Regex("^Ведёшь дневник с (\\d+) (\\S+) · (.*)$") to { m -> "Keeping a diary since ${piece(m.groupValues[2])} ${m.groupValues[1]} · " + piecewise(m.groupValues[3]) },
        Regex("^(\\d+) (?:раз|раза)$") to { m -> "${m.groupValues[1]} ${plural(m.groupValues[1], "time", "times")}" },
        Regex("^(\\d+) (?:раз|раза) за месяц$") to { m -> "${m.groupValues[1]} ${plural(m.groupValues[1], "time", "times")} this month" },
        Regex("^Насколько сильно: (.+)$") to { m -> "How strong: ${piece(m.groupValues[1])}" },
        Regex("^Спасибо, (.+)$") to { m -> "Thank you, ${m.groupValues[1]}" },
        Regex("^Убрать (.+)$") to { m -> "Remove ${piece(m.groupValues[1])}" },
    )

    private fun template(s: String): String? {
        for ((r, f) in templates) r.find(s)?.let { return f(it) }
        return null
    }
}
