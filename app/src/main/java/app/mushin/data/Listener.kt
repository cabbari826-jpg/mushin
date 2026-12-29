package app.mushin.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.io.FileOutputStream

/**
 * Continuous speech to text. Android stops a recognition session after a pause or about a minute,
 * so this restarts it right away and stitches the text, until [stop]. It prefers the on-device
 * recognizer (offline packs), so the voice does not leave the phone.
 *
 * On Android 13+ the app records the microphone itself and feeds the same sound to the recognizer,
 * so it can also measure the tone of voice ([ToneMeter]). On older phones only loudness is known.
 */
class Listener(private val ctx: Context, private val lang: String, private val onText: (String) -> Unit, private val onError: (String) -> Unit) : SpeechInput {
    override val tone = ToneMeter()
    private val main = Handler(Looper.getMainLooper())
    private var sr: SpeechRecognizer? = null
    @Volatile private var active = false
    private val said = Stitcher()
    private var record: AudioRecord? = null
    private var thread: Thread? = null
    @Volatile private var pipe: FileOutputStream? = null
    private var feedOwn = Build.VERSION.SDK_INT >= 33
    private var sessions = 0; private var heardAny = false; private var noOnDevice = false
    private var errorsInRow = 0
    override var startedAt = 0L; private set

    val text: String get() = said.text

    override suspend fun finish() = stop()
    override fun cancel() { stop() }

    override fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { onError("На телефоне нет распознавания речи. Можно написать текстом."); return }
        // a new recording starts clean ("Начать заново" must not keep the old words)
        said.clear(); sessions = 0; heardAny = false; errorsInRow = 0
        active = true; startedAt = System.currentTimeMillis()
        if (feedOwn && !startRecord()) feedOwn = false
        session()
    }

    fun stop(): String {
        active = false
        runCatching { sr?.stopListening() }; runCatching { sr?.destroy() }; sr = null
        runCatching { pipe?.close() }; pipe = null
        runCatching { record?.stop() }; runCatching { record?.release() }; record = null
        thread = null
        said.end()
        return said.text
    }

    @SuppressLint("MissingPermission")
    private fun startRecord(): Boolean = runCatching {
        val rate = 16000
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val r = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 4)
        if (r.state != AudioRecord.STATE_INITIALIZED) return false
        r.startRecording(); record = r
        thread = Thread {
            val buf = ShortArray(1024); val bytes = ByteArray(2048)
            // stop as soon as this recorder is released (stop() or fallback to the plain microphone)
            while (active && record === r) {
                val n = r.read(buf, 0, buf.size)
                if (n < 0) break
                if (n == 0) continue
                tone.feed(buf, n)
                for (i in 0 until n) { bytes[2 * i] = (buf[i].toInt() and 0xff).toByte(); bytes[2 * i + 1] = (buf[i].toInt() shr 8).toByte() }
                runCatching { pipe?.write(bytes, 0, 2 * n) }
            }
        }.apply { isDaemon = true; start() }
        true
    }.getOrDefault(false)

    private fun session() {
        if (!active) return
        sessions++
        runCatching { sr?.destroy() }
        val onDevice = !noOnDevice && Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx)
        sr = if (onDevice) SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx) else SpeechRecognizer.createSpeechRecognizer(ctx)
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "en") "en-US" else "ru-RU")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        if (feedOwn && Build.VERSION.SDK_INT >= 33) {
            val (read, write) = ParcelFileDescriptor.createPipe()
            runCatching { pipe?.close() }
            pipe = ParcelFileDescriptor.AutoCloseOutputStream(write)
            i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, read)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000)
        }
        sr!!.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(db: Float) { if (!feedOwn) tone.feedRms(db) }
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(b: Bundle) {
                if (!active) return
                val p = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (p.isNotBlank()) { heardAny = true; errorsInRow = 0 }
                said.partial(p)
                onText(text)
            }
            override fun onResults(b: Bundle) {
                val r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (!active) return
                if (r.isNotBlank()) heardAny = true
                said.result(r) // an empty result keeps the partial words
                errorsInRow = 0
                onText(text)
                main.post { session() } // keep listening after a pause
            }
            override fun onError(e: Int) {
                if (!active) return
                said.end()
                when {
                    e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { active = false; onError("Нужен доступ к микрофону.") }
                    // our own audio feed is not supported here: fall back to the plain microphone
                    feedOwn && !heardAny && sessions <= 2 && e in setOf(SpeechRecognizer.ERROR_AUDIO, SpeechRecognizer.ERROR_CLIENT, 13 /* ERROR_LANGUAGE_NOT_SUPPORTED */) -> {
                        feedOwn = false; runCatching { record?.stop(); record?.release() }; record = null
                        main.postDelayed({ session() }, 200)
                    }
                    (e == 13 || e == 12) && !noOnDevice -> { noOnDevice = true; main.postDelayed({ session() }, 200) }
                    e == 13 || e == 12 -> { active = false; onError("Нет языкового пакета для распознавания. Его можно скачать в настройках голосового ввода Google.") }
                    e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> main.postDelayed({ session() }, 150) // silence: just start again
                    else -> {
                        // network, server or busy: retry with a growing pause, give up after a while
                        errorsInRow++
                        if (errorsInRow > 8) { active = false; onError("Распознавание сейчас не отвечает. Попробуй ещё раз или напиши текстом.") }
                        else main.postDelayed({ session() }, 300L * errorsInRow)
                    }
                }
            }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        runCatching { sr!!.startListening(i) }.onFailure { main.postDelayed({ session() }, 300) }
    }
}
