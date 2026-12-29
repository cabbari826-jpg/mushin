package app.mushin.data

import androidx.room.withTransaction

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Everything the app keeps, in one file the user can store anywhere and load on a new phone. */
@Serializable
data class Backup(
    val app: String = "mushin",
    val version: Int = 1,
    val at: Long = System.currentTimeMillis(),
    val profile: Profile = Profile(),
    val entries: List<Entry> = emptyList(),
    val sleep: List<Sleep> = emptyList(),
    val meds: List<Med> = emptyList(),
    val taken: List<Taken> = emptyList(),
    val learned: Learned = Learned(),
    val extras: Extras = Extras(),
)

object Backups {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun collect(ctx: Context): Backup {
        val dao = MushinDb.get(ctx).entries()
        return Backup(
            profile = ProfileStore(ctx).profile.first(), entries = dao.allEntries(), sleep = dao.allSleep(),
            meds = dao.allMeds(), taken = dao.allTaken(), learned = LearnStore(ctx).learned.first(), extras = ExtrasStore(ctx).get(),
        )
    }

    fun encode(b: Backup): String = json.encodeToString(Backup.serializer(), b)
    fun decode(s: String): Backup = json.decodeFromString(Backup.serializer(), s).also { require(it.app == "mushin") { "not a Mushin backup" } }

    suspend fun save(ctx: Context, to: Uri) {
        val text = encode(collect(ctx))
        ctx.contentResolver.openOutputStream(to, "wt")!!.use { it.write(text.toByteArray()) }
    }

    /** Replaces what is on the phone with the file. Returns how many entries came back. */
    suspend fun load(ctx: Context, from: Uri): Int {
        val b = decode(ctx.contentResolver.openInputStream(from)!!.use { it.readBytes().decodeToString() })
        val db = MushinDb.get(ctx); val dao = db.entries()
        // all or nothing: if anything fails half-way, the old diary stays
        db.withTransaction {
            dao.clearEntries(); dao.clearAllSleep(); dao.clearMeds(); dao.clearTaken()
            dao.putEntries(b.entries); dao.putSleeps(b.sleep); dao.putMeds(b.meds); dao.putTakens(b.taken)
        }
        ProfileStore(ctx).save(b.profile)
        I18n.set(ctx, b.profile.lang)
        LearnStore(ctx).save(b.learned)
        ExtrasStore(ctx).update { b.extras }
        return b.entries.size
    }

    fun fileName(): String = "mushin-" + java.time.LocalDate.now() + ".json"
}
