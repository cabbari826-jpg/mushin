package app.mushin.data

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlin.math.sqrt

/** Speech to text, whichever engine: Google's recognizer ([Listener]) or Whisper on the phone ([WhisperListener]). */
interface SpeechInput {
    val tone: ToneMeter
    val startedAt: Long
    fun start()
    /** Stops the microphone and returns the whole text (Whisper may still be finishing the last piece). */
    suspend fun finish(): String
    /** Stops at once, text is not needed. */
    fun cancel()

    companion object {
        /** «whisper» (on the phone, default) or «google». */
        fun engine(ctx: Context) = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).getString("speech", "whisper") ?: "whisper"
        fun setEngine(ctx: Context, e: String) = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).edit().putString("speech", e).apply()
        /** For «Я → Распознавание речи». */
        fun label(ctx: Context) = when { engine(ctx) != "whisper" || !WhisperNative.ok -> "Google"; WhisperModel.present(ctx) -> "Whisper"; else -> "Whisper, не скачан" }
        /** Whisper is used when chosen, the phone can run it and the model is downloaded. */
        fun useWhisper(ctx: Context) = engine(ctx) == "whisper" && WhisperNative.ok && WhisperModel.present(ctx)
    }
}

/**
 * whisper.cpp through JNI (src/main/cpp). [ok] is false on phones the library wasn't built for: it uses
 * half-precision and dot-product instructions (ARMv8.2, most phones since 2018) and would crash without them.
 */
object WhisperNative {
    val ok: Boolean by lazy {
        runCatching { cpuFits(File("/proc/cpuinfo").readText()) && run { System.loadLibrary("mushin_whisper"); true } }.getOrDefault(false)
    }
    /** Every core must have both features: a thread can land on any of them. */
    fun cpuFits(cpuinfo: String): Boolean {
        val f = cpuinfo.lines().filter { it.startsWith("Features") }
        return f.isNotEmpty() && f.all { l -> val w = l.substringAfter(':').trim().split(' '); "asimddp" in w && "asimdhp" in w && "fphp" in w }
    }
    external fun init(path: String): Long
    external fun free(handle: Long)
    external fun transcribe(handle: Long, audio: FloatArray, lang: String, prompt: String): String
}

/**
 * The Whisper «small» model (multilingual, 5-bit, about 190 MB) from the whisper.cpp model page on
 * Hugging Face. It is downloaded once, on demand, checked by its SHA-256, and kept in app storage.
 */
object WhisperModel {
    const val NAME = "ggml-small-q5_1.bin"
    const val URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/$NAME"
    const val SIZE = 190_085_487L
    const val SHA256 = "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb"
    const val MB = 190

    fun file(ctx: Context) = File(File(ctx.filesDir, "whisper").apply { mkdirs() }, NAME)
    fun present(ctx: Context) = file(ctx).length() == SIZE

    /** 0..1 while downloading, null otherwise. The download belongs to the app, not to a screen. */
    val progress = kotlinx.coroutines.flow.MutableStateFlow<Float?>(null)
    val failed = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    fun startDownload(ctx: Context) {
        if (!progress.compareAndSet(null, 0f)) return
        failed.value = false
        val app = ctx.applicationContext
        scope.launch { val ok = download(app) { progress.value = it.coerceIn(0f, 1f) }; failed.value = !ok; progress.value = null }
    }

    /** Downloads with resume; progress 0..1. True when the file is complete and checked. */
    private suspend fun download(ctx: Context, progress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val done = file(ctx); if (present(ctx)) return@withContext true
        val part = File(done.path + ".part")
        runCatching {
            var url = URL; var hops = 0
            var have = part.length()
            while (have != SIZE) {
                val c = (java.net.URI(url).toURL().openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false; connectTimeout = 15_000; readTimeout = 30_000
                    setRequestProperty("User-Agent", "Mushin-app")
                    if (have > 0) setRequestProperty("Range", "bytes=$have-")
                }
                val code = c.responseCode
                if (code in 300..399 && hops++ < 6) { url = java.net.URI(url).resolve(c.getHeaderField("Location")).toString(); c.disconnect(); continue }
                if (code == 200) have = 0 else if (code != 206) return@runCatching false
                RandomAccessFile(part, "rw").use { out ->
                    out.setLength(have); out.seek(have)
                    c.inputStream.use { inp ->
                        val buf = ByteArray(1 shl 16); var got = have; var last = 0L
                        while (true) {
                            val n = inp.read(buf); if (n < 0) break
                            out.write(buf, 0, n); got += n
                            if (got - last > 1_000_000) { last = got; progress(got.toFloat() / SIZE) }
                        }
                    }
                }
                break
            }
            if (part.length() != SIZE) return@runCatching false
            val md = MessageDigest.getInstance("SHA-256")
            part.inputStream().use { i -> val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
            val hex = md.digest().joinToString("") { "%02x".format(it) }
            if (hex != SHA256) { part.delete(); return@runCatching false }
            part.renameTo(done)
        }.getOrDefault(false)
    }

    private val lock = Mutex()
    private var handle = 0L
    /** The loaded model, loaded once and kept while the app lives (loading takes a few seconds). */
    suspend fun handle(ctx: Context): Long = lock.withLock {
        if (handle == 0L && WhisperNative.ok && present(ctx)) handle = withContext(Dispatchers.IO) { WhisperNative.init(file(ctx).path) }
        handle
    }
    /** Frees the model's memory (about 400 MB) when the voice screen is closed. */
    fun releaseLater() { scope.launch { kotlinx.coroutines.delay(60_000); if (users == 0) lock.withLock { release() } } }
    @Volatile var users = 0
    private fun release() { synchronized(this) { if (handle != 0L) { WhisperNative.free(handle); handle = 0L } } }
    /** One piece of sound → text. Never runs at the same time as [release]. */
    fun transcribe(audio: FloatArray, lang: String, prompt: String): String? = synchronized(this) { if (handle == 0L) null else WhisperNative.transcribe(handle, audio, lang, prompt) }
}

/**
 * Whisper listens in pieces: the app records 16 kHz audio itself and, every few seconds at a pause
 * in speech, hands the new piece to Whisper. Text (and the drops' colours) arrive piece by piece.
 * Silent pieces are skipped: Whisper tends to invent captions for silence.
 */
class WhisperListener(private val ctx: Context, private val lang: String, private val onText: (String) -> Unit, private val onError: (String) -> Unit) : SpeechInput {
    override val tone = ToneMeter()
    override var startedAt = 0L; private set
    @Volatile private var active = false
    private var record: AudioRecord? = null
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "whisper").apply { isDaemon = true } }
    private val done = StringBuilder()
    private val pending = ArrayList<Float>(16000 * 10)
    private var noise = .004f
    private var quietMs = 0
    @Volatile private var jobs = 0
    private var thread: Thread? = null
    init { WhisperModel.users++ }
    private var closed = false
    private var idle = CompletableDeferred(Unit)

    val text: String get() = synchronized(done) { done.toString() }

    @SuppressLint("MissingPermission")
    override fun start() {
        synchronized(done) { done.setLength(0) }
        pending.clear(); quietMs = 0
        val rate = 16000
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val r = runCatching { AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 4) }.getOrNull()
        if (r == null || r.state != AudioRecord.STATE_INITIALIZED) { onError("Нужен доступ к микрофону."); return }
        active = true; startedAt = System.currentTimeMillis()
        r.startRecording(); record = r
        thread = Thread {
            val buf = ShortArray(1600) // 100 ms
            while (active && record === r) {
                val n = r.read(buf, 0, buf.size); if (n <= 0) { if (n < 0) break else continue }
                tone.feed(buf, n)
                var e = 0.0
                for (i in 0 until n) { val v = buf[i] / 32768f; pending.add(v); e += v * v }
                val rms = sqrt(e / n).toFloat()
                // a slowly adapting floor of room noise; speech is well above it
                noise = if (rms < noise) noise * .9f + rms * .1f else noise * .995f + rms * .005f
                quietMs = if (rms < noise * 2.5f + .002f) quietMs + 100 else 0
                val sec = pending.size / 16000f
                // while Whisper is still busy the piece grows (its window is 30 s), so a slow phone never falls behind
                if ((jobs == 0 && ((sec >= 4f && quietMs >= 300) || sec >= 12f)) || sec >= 28f) cut()
            }
        }.apply { isDaemon = true; start() }
    }

    private fun cut() {
        if (pending.isEmpty()) return
        val piece = pending.toFloatArray(); pending.clear(); quietMs = 0
        if (!Speech.hasVoice(piece)) return
        synchronized(this) { if (jobs++ == 0) idle = CompletableDeferred() }
        worker.execute {
            try {
                val h = kotlinx.coroutines.runBlocking { WhisperModel.handle(ctx) }
                if (h == 0L) { onError("Не получилось загрузить модель распознавания."); return@execute }
                val prompt = text.takeLast(120)
                val t = Speech.clean(WhisperModel.transcribe(piece, if (lang == "en") "en" else "ru", prompt).orEmpty())
                if (t.isNotBlank()) { synchronized(done) { if (done.isNotEmpty()) done.append(' '); done.append(t) }; onText(text) }
            } finally { synchronized(this) { if (--jobs == 0) idle.complete(Unit) } }
        }
    }

    override suspend fun finish(): String {
        if (active) {
            active = false
            withContext(Dispatchers.IO) { thread?.join(1000) } // the last read must land in the piece
            stopMic(); cut()
        }
        idle.await()
        return text.trim()
    }

    private fun stopMic() { runCatching { record?.stop() }; runCatching { record?.release() }; record = null }

    override fun cancel() {
        if (closed) return
        closed = true; active = false
        stopMic(); worker.shutdown()
        WhisperModel.users--; WhisperModel.releaseLater()
    }
}

/** Pure helpers for the Whisper path (tested on the JVM). */
object Speech {
    /** Whisper's usual inventions on silence or noise, in Russian and English. */
    private val junk = listOf(
        "продолжение следует", "субтитры", "редактор субтитров", "спасибо за просмотр", "подписывайтесь на канал", "корректор",
        "thanks for watching", "thank you for watching", "subtitles by", "please subscribe",
    )

    /** Drops bracketed sound tags ([музыка], (смех)) and known silence phrases; tidies spaces. */
    fun clean(s: String): String {
        var t = s.replace(Regex("\\[[^\\]]*]|\\([^)]*\\)|♪+|\\*[^*]*\\*"), " ").replace(Regex("\\s+"), " ").trim()
        val low = t.lowercase()
        if (junk.any { low.contains(it) } && t.length < 80) t = ""
        return t.trim(' ', '.', '…').let { if (it.isEmpty()) "" else t }
    }

    /** At least a third of a second of sound clearly above the quietest part of the piece. */
    fun hasVoice(pcm: FloatArray): Boolean {
        if (pcm.size < 16000 / 2) return false
        val frames = pcm.toList().chunked(320).map { f -> sqrt(f.sumOf { (it * it).toDouble() } / f.size).toFloat() }.sorted()
        val floor = frames[frames.size / 10].coerceAtLeast(.001f)
        val loud = frames.count { it > floor * 4f && it > .01f }
        return loud * 20 >= 330
    }
}
