package app.mushin.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * More reading for «Читать», without an app update: content/library.json in the public repository.
 * The app keeps the last copy on the phone, asks for a fresh one at most twice a day, and works
 * offline with what it has. Each text may carry its English version; it goes into the UI dictionary.
 */
object LibraryFeed {
    const val URL = "https://raw.githubusercontent.com/${Updater.REPO}/main/content/library.json"
    private const val EVERY_MS = 12 * 3600_000L
    private const val FILE = "library.json"

    data class Shelf(val articles: List<Library.Article> = emptyList(), val quotes: List<Library.Quote> = emptyList(), val exercises: List<Library.Exercise> = emptyList())

    @Serializable data class En(val title: String? = null, val tag: String? = null, val body: List<String> = emptyList(), val tryToday: String? = null,
                                val text: String? = null, val author: String? = null, val book: String? = null, val meta: String? = null, val steps: List<String> = emptyList())
    @Serializable data class Src(val site: String, val page: String, val url: String, val urlEn: String? = null)
    @Serializable data class A(val id: String, val title: String, val tag: String, val minutes: Int = 5, val color: String = "#5FA6ED", val feelings: List<String> = emptyList(),
                               val body: List<String>, val tryToday: String = "", val sources: List<Src> = emptyList(), val en: En? = null)
    @Serializable data class Q(val text: String, val author: String, val book: String = "", val color: String = "#F5D849", val en: En? = null)
    @Serializable data class X(val id: String, val title: String, val meta: String, val color: String = "#33D17A", val steps: List<String>, val en: En? = null)
    @Serializable data class Feed(val version: Int = 1, val minApp: Int = 0, val articles: List<A> = emptyList(), val quotes: List<Q> = emptyList(), val exercises: List<X> = emptyList())

    private val json = Json { ignoreUnknownKeys = true }

    fun color(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrElse { Color(0xFF5FA6ED) }

    /** The feed's text → the shelf and the English pairs it brings; null if it can't be read. */
    fun parse(text: String, hexColor: (String) -> Color = ::color): Pair<Shelf, Map<String, String>>? = runCatching {
        val f = json.decodeFromString(Feed.serializer(), text)
        val en = LinkedHashMap<String, String>()
        fun pair(ru: String?, e: String?) { if (!ru.isNullOrBlank() && !e.isNullOrBlank()) en[ru] = e }
        fun pairs(ru: List<String>, e: List<String>) { if (ru.size == e.size) ru.zip(e).forEach { (a, b) -> pair(a, b) } }
        val arts = f.articles.filter { it.id.isNotBlank() && it.body.isNotEmpty() }.map { a ->
            a.en?.let { pair(a.title, it.title); pair(a.tag, it.tag); pairs(a.body, it.body); pair(a.tryToday, it.tryToday) }
            val c = hexColor(a.color)
            Library.Article(a.id, a.title, a.tag, a.minutes, c, c, a.feelings.toSet(), a.body, a.tryToday, a.sources.map { Library.Source(it.site, it.page, it.url, it.urlEn) })
        }
        val qs = f.quotes.filter { it.text.isNotBlank() }.map { q ->
            q.en?.let { pair(q.text, it.text); pair(q.author, it.author); pair(q.book, it.book) }
            Library.Quote(q.text, q.author, q.book, hexColor(q.color))
        }
        val xs = f.exercises.filter { it.id.isNotBlank() && it.steps.isNotEmpty() }.map { x ->
            x.en?.let { pair(x.title, it.title); pair(x.meta, it.meta); pairs(x.steps, it.steps) }
            Library.Exercise(x.id, x.title, x.meta, hexColor(x.color), 7f, x.steps)
        }
        Shelf(arts, qs, xs) to en
    }.getOrNull()

    private fun apply(text: String): Boolean {
        val (shelf, en) = parse(text) ?: return false
        I18n.extend(en)
        Library.setExtra(shelf)
        return true
    }

    /** On start: the last downloaded copy, or the one that came with the app. */
    fun load(ctx: Context) {
        val f = File(ctx.filesDir, FILE)
        val text = runCatching { if (f.exists()) f.readText() else null }.getOrNull()
        if (text == null || !apply(text)) runCatching { ctx.assets.open(FILE).bufferedReader().readText() }.getOrNull()?.let(::apply)
    }

    /** Asks GitHub for a newer shelf (at most every 12 hours unless [force]). True if something new was taken. */
    suspend fun refresh(ctx: Context, force: Boolean = false): Boolean {
        val p = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - p.getLong("libCheck", 0) < EVERY_MS) return false
        p.edit().putLong("libCheck", now).apply()
        val text = Updater.get(URL) ?: return false
        val f = File(ctx.filesDir, FILE)
        if (runCatching { f.exists() && f.readText() == text }.getOrDefault(false)) return false
        if (!apply(text)) return false
        runCatching { f.writeText(text) }
        return true
    }
}
