package app.mushin.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("profile")

/** What the user told us in onboarding. Stays on the phone. */
@kotlinx.serialization.Serializable
data class Profile(
    val onboarded: Boolean = false,
    val name: String = "",
    val birth: String = "",
    val diagnoses: Set<String> = emptySet(),
    val goals: Set<String> = emptySet(),
    val job: String = "",
    val education: String = "",
    val activity: String = "",
    val lang: String = "ru",
    val since: String = "",
    val tremor: Boolean = true,
    val closeName: String = "",
    val closePhone: String = "",
    val remindMorning: String = "09:30",
    val remindEvening: String = "21:30",
    val remindOn: Boolean = true,
    val quietFrom: String = "23:00",
    val quietTo: String = "08:00",
)

class ProfileStore(private val ctx: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val name = stringPreferencesKey("name")
        val birth = stringPreferencesKey("birth")
        val dx = stringSetPreferencesKey("dx")
        val goals = stringSetPreferencesKey("goals")
        val job = stringPreferencesKey("job")
        val edu = stringPreferencesKey("edu")
        val act = stringPreferencesKey("act")
        val lang = stringPreferencesKey("lang")
        val since = stringPreferencesKey("since")
        val tremor = booleanPreferencesKey("tremor")
        val closeName = stringPreferencesKey("closeName")
        val closePhone = stringPreferencesKey("closePhone")
        val rm = stringPreferencesKey("remindMorning")
        val re = stringPreferencesKey("remindEvening")
        val ron = booleanPreferencesKey("remindOn")
        val qf = stringPreferencesKey("quietFrom")
        val qt = stringPreferencesKey("quietTo")
    }

    val profile: Flow<Profile> = ctx.store.data.map { p ->
        Profile(
            onboarded = p[K.onboarded] ?: false, name = p[K.name] ?: "", birth = p[K.birth] ?: "",
            diagnoses = p[K.dx] ?: emptySet(), goals = p[K.goals] ?: emptySet(), job = p[K.job] ?: "",
            education = p[K.edu] ?: "", activity = p[K.act] ?: "", lang = p[K.lang] ?: "ru",
            since = p[K.since] ?: "", tremor = p[K.tremor] ?: true, closeName = p[K.closeName] ?: "", closePhone = p[K.closePhone] ?: "",
            remindMorning = p[K.rm] ?: "09:30", remindEvening = p[K.re] ?: "21:30", remindOn = p[K.ron] ?: true,
            quietFrom = p[K.qf] ?: "23:00", quietTo = p[K.qt] ?: "08:00",
        )
    }

    suspend fun save(pr: Profile) = ctx.store.edit { p ->
        p[K.onboarded] = pr.onboarded; p[K.name] = pr.name; p[K.birth] = pr.birth; p[K.dx] = pr.diagnoses
        p[K.goals] = pr.goals; p[K.job] = pr.job; p[K.edu] = pr.education; p[K.act] = pr.activity; p[K.lang] = pr.lang
        p[K.since] = pr.since.ifEmpty { java.time.LocalDate.now().toString() }; p[K.tremor] = pr.tremor
        p[K.closeName] = pr.closeName; p[K.closePhone] = pr.closePhone; p[K.rm] = pr.remindMorning; p[K.re] = pr.remindEvening
        p[K.ron] = pr.remindOn; p[K.qf] = pr.quietFrom; p[K.qt] = pr.quietTo
    }
}

private val Context.learnStore by preferencesDataStore("learned")

/** The detector's lessons from the user's edits (word → feeling pairs, no entry text). */
class LearnStore(private val ctx: Context) {
    private val key = stringPreferencesKey("v1")
    val learned: Flow<Learned> = ctx.learnStore.data.map { p ->
        p[key]?.let { runCatching { kotlinx.serialization.json.Json.decodeFromString<Learned>(it) }.getOrNull() } ?: Learned()
    }
    suspend fun save(l: Learned) = ctx.learnStore.edit { it[key] = kotlinx.serialization.json.Json.encodeToString(Learned.serializer(), l) }
}
