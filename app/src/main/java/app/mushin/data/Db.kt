package app.mushin.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Note(val at: Long, val text: String)

@Serializable
data class Felt(val name: String, val intensity: Int, val fromAi: Boolean = false)

/** One diary entry: what was written or said, and the feelings with their size (1..100). */
@Serializable
@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val text: String,
    val felt: List<Felt>,
    val voice: Boolean = false,
    val voiceSeconds: Int = 0,
    val notes: List<Note> = emptyList(),
)

/** Morning sleep check: 1..5 and hours. */
@Serializable
@Entity(tableName = "sleep")
data class Sleep(@PrimaryKey val day: String, val mark: Int, val hours: Int)

/** A medicine the user takes, with its usual time ("09:00"). */
@Serializable
@Entity(tableName = "meds")
data class Med(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val time: String, val note: String = "")

/** A dose marked as taken on a day. */
@Serializable
@Entity(tableName = "taken", primaryKeys = ["day", "med"])
data class Taken(val day: String, val med: Long)

class Converters {
    @TypeConverter fun feltToJson(v: List<Felt>): String = Json.encodeToString(v)
    @TypeConverter fun feltFromJson(s: String): List<Felt> = Json.decodeFromString(s)
    @TypeConverter fun notesToJson(v: List<Note>): String = Json.encodeToString(v)
    @TypeConverter fun notesFromJson(s: String): List<Note> = Json.decodeFromString(s)
}

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY at DESC") fun all(): Flow<List<Entry>>
    @Query("SELECT * FROM entries WHERE id = :id") suspend fun get(id: Long): Entry?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: Entry): Long
    @Query("DELETE FROM entries WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM sleep WHERE day = :day") fun sleep(day: String): Flow<Sleep?>
    @Query("SELECT * FROM sleep WHERE day >= :from ORDER BY day") fun sleepSince(from: String): Flow<List<Sleep>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSleep(s: Sleep)
    @Query("SELECT * FROM meds ORDER BY time") fun meds(): Flow<List<Med>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putMed(m: Med): Long
    @Query("DELETE FROM meds WHERE id = :id") suspend fun deleteMed(id: Long)
    @Query("SELECT * FROM taken WHERE day = :day") fun taken(day: String): Flow<List<Taken>>
    @Query("SELECT * FROM taken WHERE day >= :from") fun takenSince(from: String): Flow<List<Taken>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun take(t: Taken)
    @Query("DELETE FROM taken WHERE day = :day AND med = :med") suspend fun untake(day: String, med: Long)
    @Query("DELETE FROM sleep WHERE day = :day") suspend fun clearSleep(day: String)

    // backup
    @Query("SELECT * FROM entries") suspend fun allEntries(): List<Entry>
    @Query("SELECT * FROM sleep") suspend fun allSleep(): List<Sleep>
    @Query("SELECT * FROM meds") suspend fun allMeds(): List<Med>
    @Query("SELECT * FROM taken") suspend fun allTaken(): List<Taken>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putEntries(v: List<Entry>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSleeps(v: List<Sleep>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putMeds(v: List<Med>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putTakens(v: List<Taken>)
    @Query("DELETE FROM entries") suspend fun clearEntries()
    @Query("DELETE FROM sleep") suspend fun clearAllSleep()
    @Query("DELETE FROM meds") suspend fun clearMeds()
    @Query("DELETE FROM taken") suspend fun clearTaken()
}

@Database(entities = [Entry::class, Sleep::class, Med::class, Taken::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class MushinDb : RoomDatabase() {
    abstract fun entries(): EntryDao

    companion object {
        @Volatile private var inst: MushinDb? = null
        fun get(ctx: Context): MushinDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, MushinDb::class.java, "mushin.db").build().also { inst = it }
        }
    }
}
