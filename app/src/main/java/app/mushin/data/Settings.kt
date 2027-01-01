package app.mushin.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Gentle reminders (prototype screen 20). Times in minutes after midnight. */
@Serializable
data class Reminders(
    val on: List<Boolean> = listOf(true, true, false),
    val time: List<Int> = listOf(9 * 60, 21 * 60, 14 * 60),
    /** 0 = мягко, 1 = коротко, 2 = тихо */
    val tone: Int = 0,
    /** skip if already wrote today; ask again after a heavy entry; no streaks */
    val rules: List<Boolean> = listOf(true, true, true),
    val quietFrom: Int = 23 * 60,
    val quietTo: Int = 8 * 60,
    val lastNudge: Long = 0,
)

/** Questions for the doctor, kept between visits. */
@Serializable
data class Question(val text: String, val done: Boolean = false)

/** A worry put aside for the evening (exercise «Время для тревог»). state: open, act, drop. */
@Serializable
data class Worry(val text: String, val state: String = "open", val action: String = "", val day: String = "")

@Serializable
data class Extras(
    val reminders: Reminders = Reminders(), val questions: List<Question> = emptyList(), val lastVisit: String = "",
    val savedQuotes: Set<Int> = emptySet(), val worries: List<Worry> = emptyList(),
    /** read progress per article, 0..100 */
    val read: Map<String, Int> = emptyMap(),
    /** «Что я замечаю»: "theme|entryId" the user said were wrong. */
    val dismissed: Set<String> = emptySet(),
    val tremor: TremorPrefs = TremorPrefs(),
    val voice: VoiceBase = VoiceBase(),
    /** drops of the month collected so far */
    val drops: List<MonthDrop> = emptyList(),
    /** when each medicine was started or stopped, for the «Лекарства и самочувствие» timeline */
    val medLog: List<MedEvent> = emptyList(),
    /** side effects marked with one tap, per day */
    val sideFx: List<SideFx> = emptyList(),
    /** «Время для тревог»: a daily reminder at this minute of the day */
    val worryOn: Boolean = false,
    val worryTime: Int = 19 * 60,
    /** plain notes that are not mood entries: after a visit, under an article or an exercise */
    val notes: List<PlainNote> = emptyList(),
    /** what the app noticed about the user → their own wording; empty text = «это не про меня», see [Patterns.facts] */
    val factEdits: Map<String, String> = emptyMap(),
)

/** [about]: "visit", "article:id" or "exercise:id". */
@Serializable
data class PlainNote(val at: Long, val about: String, val text: String)

/** Screen 11/12: hand tremor noticed while the app is open. freq: 0 every time, 1 once a day, 2 once a week. */
@Serializable
data class TremorPrefs(
    val walkQuiet: Boolean = true, val freq: Int = 1, val lastAsk: Long = 0, val quietDay: String = "",
    /** hours of day when the user said it was coffee or cold */
    val coffeeHours: Set<Int> = emptySet(),
)

private val Context.extras by preferencesDataStore("extras")

class ExtrasStore(private val ctx: Context) {
    private val key = stringPreferencesKey("v1")
    private val json = Json { ignoreUnknownKeys = true }
    val flow: Flow<Extras> = ctx.extras.data.map { p -> p[key]?.let { runCatching { json.decodeFromString<Extras>(it) }.getOrNull() } ?: Extras() }
    suspend fun get(): Extras = flow.first()
    suspend fun update(f: (Extras) -> Extras) = ctx.extras.edit { p ->
        val cur = p[key]?.let { runCatching { json.decodeFromString<Extras>(it) }.getOrNull() } ?: Extras()
        p[key] = json.encodeToString(Extras.serializer(), f(cur))
    }
}

object Tone {
    val names = listOf("Мягко", "Коротко", "Тихо")
    val texts = listOf(
        listOf("Доброе утро. Как спалось?", "Как ты сейчас? Одно слово тоже запись.", "Минутка для себя? Можно просто выбрать цвет."),
        listOf("Сон: 1–5?", "Какого цвета день?", "Цвет сейчас?"),
        listOf("", "", ""),
    )
    // slot order in the UI: morning, evening, day → texts index
    val slotText = listOf(0, 1, 2)
    fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
}
