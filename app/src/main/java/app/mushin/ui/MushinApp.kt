package app.mushin.ui

import kotlinx.coroutines.flow.flatMapLatest
import app.mushin.data.PlainNote
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import app.mushin.Launch
import app.mushin.Lock
import app.mushin.MushinWidget
import app.mushin.data.*
import app.mushin.ui.screens.CareSheet
import app.mushin.ui.screens.LockOffer
import app.mushin.ui.screens.UpdateSheet
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.mushin.ui.screens.TremorWatch
import app.mushin.ui.screens.TremorSheet
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.mushin.data.Detector
import app.mushin.data.Entry
import app.mushin.data.LearnLogStore
import app.mushin.data.LearnStore
import app.mushin.data.Learned
import app.mushin.data.Felt
import app.mushin.data.MushinDb
import app.mushin.data.Profile
import app.mushin.data.ProfileStore
import app.mushin.data.Sleep
import app.mushin.ui.components.Tab
import app.mushin.ui.screens.CheckinScreen
import app.mushin.ui.screens.Draft
import app.mushin.ui.screens.NowScreen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Where the app is. Tabs are roots; the rest are pushed on top. */
sealed interface Route {
    data object Splash : Route
    data object Onboarding : Route
    data class Tabs(val tab: Tab) : Route
    data object Checkin : Route
    data object Voice : Route
    data object Sos : Route
    data object Breath : Route
    /** A plain note (after a visit, under an article or exercise), not a mood entry. */
    data class Note(val about: String, val title: String, val hint: String) : Route
    data object Dictate : Route
    data class EntryDetail(val id: Long) : Route
    data object Search : Route
    data object Signals : Route
    data object Wrapped : Route
    data class Visit(val period: Int = 1) : Route
    data class DoctorPdf(val period: Int = 1) : Route
    data object AddMed : Route
    data class EditMed(val id: Long) : Route
    data object Backup : Route
    data class Article(val id: String) : Route
    data class Exercise(val id: String) : Route
    data object Sensors : Route
    data object About : Route
    data object Licenses : Route
    data object LearnLog : Route
    data object Settings : Route
    data object AboutMe : Route
    /** One answer of the questionnaire, or all of it again when [step] is null. */
    data class EditProfile(val step: Int?) : Route
    data object Reminders : Route
    data object Close : Route
    data object MedTimeline : Route
}

class AppModel(app: Application) : AndroidViewModel(app) {
    private val db = MushinDb.get(app).entries()
    private val profiles = ProfileStore(app)

    val profile: StateFlow<Profile?> = profiles.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val entries: StateFlow<List<Entry>> = db.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    /** The current day; changes at midnight while the app is open, so yesterday's entry and sleep don't stay on «Сейчас». */
    private val day = kotlinx.coroutines.flow.flow { while (true) { emit(LocalDate.now()); kotlinx.coroutines.delay(30_000) } }.stateIn(viewModelScope, SharingStarted.Eagerly, LocalDate.now())
    val today: StateFlow<Entry?> = kotlinx.coroutines.flow.combine(entries, day) { list, d ->
        list.firstOrNull { Instant.ofEpochMilli(it.at).atZone(ZoneId.systemDefault()).toLocalDate() == d }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val sleep: StateFlow<Sleep?> = day.flatMapLatest { db.sleep(it.toString()) }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val sleepList: StateFlow<List<Sleep>> = db.sleepSince(LocalDate.now().minusDays(190).toString()).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val meds: StateFlow<List<Med>> = db.meds().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val taken: StateFlow<Set<Long>> = db.taken(LocalDate.now().toString()).map { l -> l.map { it.med }.toSet() }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    fun take(id: Long) = viewModelScope.launch {
        val d = LocalDate.now().toString()
        if (id in taken.value) db.untake(d, id) else db.take(Taken(d, id))
    }
    val takenAll: StateFlow<List<Taken>> = db.takenSince(LocalDate.now().minusDays(100).toString()).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val extrasStore = ExtrasStore(app)
    val extras: StateFlow<Extras> = extrasStore.flow.stateIn(viewModelScope, SharingStarted.Eagerly, Extras())
    fun setReminders(r: Reminders) = viewModelScope.launch {
        extrasStore.update { it.copy(reminders = r) }
        Notify.schedule(getApplication(), r)
    }
    init {
        Notify.channels(app)
        viewModelScope.launch { Notify.schedule(app, extrasStore.get().reminders) }
    }
    fun remindLabel(r: Reminders): String {
        val names = listOf("утро", "вечер", "днём").filterIndexed { i, _ -> r.on[i] }
        return if (names.isEmpty()) "Выкл" else names.joinToString(" и ").replaceFirstChar { it.uppercase() }
    }
    fun saveQuote(i: Int) = viewModelScope.launch { extrasStore.update { it.copy(savedQuotes = if (i in it.savedQuotes) it.savedQuotes - i else it.savedQuotes + i) } }
    /** Month stories: computes the month and keeps its drop of the month in the collection. */
    fun story(): MonthStory {
        val ex = extras.value
        val month = Wrapped.monthFor(LocalDate.now(), entries.value)
        val s = Wrapped.story(month, entries.value, sleepList.value, ex.drops, ex.factEdits)
        if (s.count > 0 && ex.drops.none { it == s.drop }) viewModelScope.launch {
            extrasStore.update { e -> e.copy(drops = (e.drops.filter { it.month != s.drop.month } + s.drop).sortedBy { it.month }) }
        }
        return s
    }
    fun setWorries(w: List<Worry>) = viewModelScope.launch { extrasStore.update { it.copy(worries = w) } }
    fun readProgress(id: String, p: Int) = viewModelScope.launch { extrasStore.update { if ((it.read[id] ?: 0) >= p) it else it.copy(read = it.read + (id to p)) } }
    fun tremorAsked() = viewModelScope.launch { extrasStore.update { it.copy(tremor = it.tremor.copy(lastAsk = System.currentTimeMillis())) } }
    fun tremorAnswer(a: String) = viewModelScope.launch {
        extrasStore.update { e -> when (a) {
            "quiet" -> e.copy(tremor = e.tremor.copy(quietDay = LocalDate.now().toString()))
            "coffee" -> e.copy(tremor = e.tremor.copy(coffeeHours = e.tremor.coffeeHours + java.time.LocalTime.now().hour))
            else -> e
        } }
    }
    fun setTremorPrefs(p: TremorPrefs) = viewModelScope.launch { extrasStore.update { it.copy(tremor = p) } }
    /** [text] null: as the app found it, empty: not about me, otherwise the user's own words. */
    fun editFact(key: String, text: String?) = viewModelScope.launch { extrasStore.update { it.copy(factEdits = if (text == null) it.factEdits - key else it.factEdits + (key to text.trim())) } }
    fun dismissSignal(k: String) = viewModelScope.launch { extrasStore.update { it.copy(dismissed = it.dismissed + k) } }
    fun call(number: String) {
        val ctx = getApplication<Application>()
        ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + number)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    fun setQuestions(q: List<Question>) = viewModelScope.launch { extrasStore.update { it.copy(questions = q) } }
    fun visit(period: Int) = VisitPrep.build(entries.value, sleepList.value, meds.value, takenAll.value, listOf(14L, 31L, 92L, 100000L)[period])

    fun addMed(name: String, time: String, started: LocalDate? = null) = viewModelScope.launch {
        db.putMed(Med(name = name, time = time))
        if (started != null) extrasStore.update { it.copy(medLog = it.medLog + MedEvent(started.toString(), name.trim())) }
    }
    /** Changes a medicine; a new name is carried over to its start days on the timeline. */
    fun editMed(id: Long, name: String, time: String) = viewModelScope.launch {
        val old = meds.value.firstOrNull { it.id == id } ?: return@launch
        db.putMed(old.copy(name = name, time = time))
        if (old.name != name) extrasStore.update { e -> e.copy(medLog = e.medLog.map { if (it.name == old.name) it.copy(name = name) else it }) }
    }
    fun deleteMed(id: Long) = viewModelScope.launch { db.deleteMed(id) }
    /** Times saved before the time check («1900») become «19:00». */
    init {
        viewModelScope.launch {
            db.allMeds().forEach { m -> val t = MedTime.normalize(m.time); if (t != null && t != m.time) db.putMed(m.copy(time = t)) }
        }
    }
    /** One tap on a side effect: on for today, tap again to take it back. */
    fun toggleFx(name: String, day: LocalDate = LocalDate.now()) = viewModelScope.launch {
        extrasStore.update { e ->
            val f = SideFx(day.toString(), name)
            e.copy(sideFx = if (f in e.sideFx) e.sideFx - f else e.sideFx + f)
        }
    }
    fun setWorryTime(on: Boolean, minute: Int) = viewModelScope.launch {
        extrasStore.update { it.copy(worryOn = on, worryTime = minute) }
        Notify.worry(getApplication(), on, minute)
    }

    fun addNote(id: Long, text: String) = viewModelScope.launch {
        val e = db.get(id) ?: return@launch
        db.put(e.copy(notes = e.notes + Note(System.currentTimeMillis(), text)))
    }

    val stack = mutableStateListOf<Route>(Route.Splash)
    val route: Route get() = stack.last()
    fun go(r: Route) { stack.add(r) }
    fun back(): Boolean = if (stack.size > 1) { if (stack.last() == Route.Checkin) dropEdit(); stack.removeAt(stack.lastIndex); true } else false
    fun root(r: Route) { dropEdit(); stack.clear(); stack.add(r) }
    /** A correction left without saving: forget it and its text. An unsaved new entry keeps its text. */
    private fun dropEdit() { if (editing != null) { editing = null; draft = Draft(); seen.clear() } }
    /** From the voice screen to the entry screen, back to the one already open if there is one. */
    private fun toCheckin() { stack.removeAt(stack.lastIndex); if (stack.lastOrNull() != Route.Checkin) go(Route.Checkin) }
    private fun typed() = if (stack.getOrNull(stack.lastIndex - 1) == Route.Checkin) draft.text.trim() else ""

    var noteText by mutableStateOf("")
    fun startNote(r: Route.Note, voice: Boolean = false) { noteText = ""; go(r); if (voice) go(Route.Dictate) }
    fun saveNote(about: String) {
        val t = noteText.trim(); if (t.isEmpty()) return
        viewModelScope.launch { extrasStore.update { it.copy(notes = it.notes + PlainNote(System.currentTimeMillis(), about, t)) } }
        noteText = ""; app.mushin.ui.components.Haptics.done(); back()
    }
    fun dropNote(n: PlainNote) = viewModelScope.launch { extrasStore.update { it.copy(notes = it.notes - n) } }

    var draft by mutableStateOf(Draft())
    /** Show the care sheet on «Сейчас» after an entry with words about not wanting to live. */
    var care by mutableStateOf(false)
    /** After the first saved entry, offer the lock once (it stays off unless the person says yes). */
    var offerLock by mutableStateOf(false)
    /** A newer release on GitHub, shown as a sheet over the tabs. */
    var update by mutableStateOf<Updater.Release?>(null)
    /** Runs in the caller's coroutine (the screen's), so it ends with the screen. */
    /** [ctx] comes from the screen, so the check always uses the running app's own preferences. */
    suspend fun checkUpdate(ctx: android.content.Context, force: Boolean) {
        val r = Updater.check(ctx, app.mushin.BuildConfig.VERSION_NAME, force)
        val skipped = ctx.getSharedPreferences("mushin", android.content.Context.MODE_PRIVATE).getString("updateSkip", "")
        if (r != null && (force || r.version != skipped)) update = r
        else if (force && r == null) android.widget.Toast.makeText(ctx, I18n.tr("Это последняя версия"), android.widget.Toast.LENGTH_SHORT).show()
    }
    fun skipUpdate() {
        update?.let { getApplication<Application>().getSharedPreferences("mushin", android.content.Context.MODE_PRIVATE).edit().putString("updateSkip", it.version).apply() }
        update = null
    }
    fun runUpdate(progress: (Float) -> Unit, failed: () -> Unit) = viewModelScope.launch {
        val ctx = getApplication<Application>()
        val r = update ?: return@launch
        if (!Updater.canInstall(ctx)) { Updater.askInstallPermission(ctx); failed(); return@launch }
        val f = Updater.download(ctx, r) { p -> viewModelScope.launch { progress(p) } }
        if (f == null) failed() else Updater.install(ctx, f)
    }

    fun setSleep(mark: Int?, hours: Int) = viewModelScope.launch {
        db.putSleep(Sleep(LocalDate.now().toString(), mark ?: 0, hours))
    }

    private val learning = LearnStore(app)
    private var learned = Learned()
    val learnedNow: Learned get() = learned
    /** Seconds of voice behind the draft being edited, if it came from the voice screen. */
    private var draftVoice = 0
    private var draftTone: Sound? = null

    // words typed before pressing the microphone stay, the spoken ones are added to them
    fun voiceToText(t: String) { draftVoice = 0; val before = typed(); text((before + " " + t).trim()); toCheckin() }
    fun editVoice(r: app.mushin.ui.screens.VoiceResult) {
        draftVoice = r.seconds; draftTone = r.tone
        r.sleep?.let { (h, mark) -> setSleep(mark, h) }
        spoken(r); toCheckin()
    }
    /** The spoken text on top of what was already typed or picked on the entry screen, if it is open below. */
    private fun spoken(r: app.mushin.ui.screens.VoiceResult) {
        val before = typed()
        if (stack.getOrNull(stack.lastIndex - 1) == Route.Checkin) text((before + " " + r.text).trim())
        else { editing = null; draft = Draft(text = r.text, suggested = r.suggested, order = r.suggested.map { it.name }) }
    }
    fun saveVoice(r: app.mushin.ui.screens.VoiceResult) {
        draftVoice = r.seconds; draftTone = r.tone
        r.sleep?.let { (h, mark) -> setSleep(mark, h) }
        spoken(r)
        saveDraft()
    }
    init { viewModelScope.launch { learning.learned.collect { learned = it } } }
    // keep the home-screen widget in step with the diary (new entry, edit, delete, restore)
    init { viewModelScope.launch { db.all().collect { MushinWidget.refresh(getApplication()) } } }

    /** Drops in the order they first appeared while this entry was written, for the learning log. */
    private val seen = LinkedHashMap<String, app.mushin.data.SeenDrop>()
    private val logs = LearnLogStore(app)
    private val lessons = kotlinx.coroutines.sync.Mutex()

    fun text(t: String) {
        // the word being typed is judged once it is finished or the typing pauses: «буду» on the way to «будут» is not a word yet
        typing?.cancel()
        val done = if (t.length == draft.text.length + 1 && t.last().let { it.isLetter() || it == '-' }) t.trimEnd { it.isLetter() || it == '-' || it == '\'' || it == '’' } else t
        if (done.length < t.length) typing = viewModelScope.launch { kotlinx.coroutines.delay(600); hint(draft.text, draft.text) }
        hint(t, done)
    }
    private var typing: kotlinx.coroutines.Job? = null

    /** Drops for [t], judged by its part [upTo]. */
    private fun hint(t: String, upTo: String) {
        val sug = Detector.suggest(upTo, learned)
        if (draft.text.isBlank()) seen.clear()
        app.mushin.data.LearnLog.appeared(draft.suggested, sug, t, learned).forEach { seen.putIfAbsent(it.name, it) }
        val order = draft.order + sug.map { it.name }.filter { it !in draft.order }
        draft = draft.copy(text = t, suggested = sug, order = order)
    }

    fun toggle(name: String) {
        val d = draft
        val on = d.felt.any { it.name == name }
        draft = if (on) d.copy(removed = d.removed + name, manual = d.manual - name, focus = if (d.focus == name) null else d.focus)
        else d.copy(removed = d.removed - name, manual = d.manual + (name to (d.suggested.find { it.name == name }?.intensity ?: 50)), focus = name, order = d.order - name + name)
    }

    fun intensity(v: Int) {
        val f = draft.focus ?: return
        draft = draft.copy(manual = draft.manual + (f to v))
    }

    /**
     * Entry being corrected ("Поправить капли"), if any. Cleared whenever the entry screen is left any other
     * way than saving: otherwise the next new entry would overwrite this one (that happened in 0.4.6).
     */
    private var editing: Entry? = null

    fun editEntry(e: Entry) {
        editing = e; seen.clear()
        draft = Draft(text = e.text, suggested = Detector.suggest(e.text, learned), manual = e.felt.associate { it.name to it.intensity },
            removed = Detector.suggest(e.text, learned).map { it.name }.filter { n -> e.felt.none { it.name == n } }.toSet(),
            order = e.felt.map { it.name })
        go(Route.Checkin)
    }

    fun saveDraft() = viewModelScope.launch {
        // saved before the pause was over: the last word counts too
        if (typing?.isActive == true) { typing?.cancel(); hint(draft.text, draft.text) }
        val d = draft
        val old = editing; editing = null
        if (d.text.isNotBlank() || d.felt.isNotEmpty()) {
            db.put(old?.copy(text = d.text.trim(), felt = d.felt) ?: Entry(at = System.currentTimeMillis(), text = d.text.trim(), felt = d.felt, voice = draftVoice > 0, voiceSeconds = draftVoice))
            draftTone?.let { t -> extrasStore.update { it.copy(voice = it.voice.add(t)) } }
            draftVoice = 0; draftTone = null
            // what was shown and what was kept, with the knowledge the app had at that moment
            app.mushin.data.LearnLog.appeared(emptyList(), d.suggested, d.text, learned).forEach { s -> if (s.name !in seen) seen[s.name] = s.copy(after = "") }
            val event = app.mushin.data.LearnEvent(System.currentTimeMillis(), seen.values.toList(), d.suggested.map { it.name }, d.removed.toList(), d.felt, old != null)
            seen.clear()
            // learning and its log are written behind the scenes: the home screen does not wait for them
            viewModelScope.launch { lessons.withLock { learning.save(Detector.learn(d.text, d.suggested, d.felt, learning.learned.first(), old)); runCatching { logs.add(event) } } }
            if (old == null) fillSleep(d.text)
            app.mushin.ui.components.Haptics.done()
            if (old == null && !care && !Lock.enabled && !Lock.offered(getApplication()) && Lock.available(getApplication())) offerLock = true
            if (Signals.isRisk(d.text + " " + d.felt.joinToString(" ") { it.name })) care = true
            // a heavy entry: ask again in two hours, if the user wants that
            val heavy = d.felt.any { it.name in setOf("Тревога", "Страх", "Грусть", "Пустота", "Одиночество", "Злость", "Напряжение") && it.intensity >= 70 }
            if (heavy && old == null && extras.value.reminders.rules[1]) Notify.askAgain(getApplication())
        }
        draft = Draft()
        if (old != null) back() else root(Route.Tabs(Tab.Now))
    }

    /** «Спал часов пять, не выспался» in a new entry fills today's «Как спалось?» if it isn't answered yet. */
    private suspend fun fillSleep(text: String) {
        val now = sleep.value
        if (now != null && now.mark > 0) return
        val p = SleepHeard.parse(text)
        val mark = p?.second ?: SleepHeard.mark(text)
        when {
            p != null -> db.putSleep(Sleep(LocalDate.now().toString(), mark ?: now?.mark ?: 0, p.first))
            mark != null && now != null -> db.putSleep(now.copy(mark = mark))
        }
    }

    fun saveProfile(p: Profile) = viewModelScope.launch { profiles.save(p) }

    /** Share a plain-text summary for the doctor (period: 0 = 2 weeks, 1 = month, 2 = 3 months, 3 = everything). */
    /** Draws the PDF on the phone; null when it could not be written. */
    suspend fun doctorPdf(o: app.mushin.data.DoctorOptions): java.io.File? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            app.mushin.data.DoctorPdf.write(getApplication(), app.mushin.data.DoctorReport.build(profile.value ?: Profile(), entries.value, sleepList.value, meds.value, extras.value, o))
        }.getOrNull()
    }
    private fun toast(s: String) = android.widget.Toast.makeText(getApplication(), I18n.tr(s), android.widget.Toast.LENGTH_LONG).show()
    /** Opens the PDF in a viewer, or the system's share sheet. The user picks where it goes. */
    fun openPdf(f: java.io.File, send: Boolean) {
        val ctx = getApplication<Application>()
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val grant = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
        val i = if (send) android.content.Intent.createChooser(
            android.content.Intent(android.content.Intent.ACTION_SEND).setType("application/pdf").putExtra(android.content.Intent.EXTRA_STREAM, uri)
                .apply { clipData = android.content.ClipData.newRawUri("", uri) }.addFlags(grant), I18n.tr("PDF для врача"))
        else android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf")
        runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or grant)) }.onFailure { toast("Нет приложения для просмотра PDF. Файл можно сохранить.") }
    }
    suspend fun learnLog(withText: Boolean): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        app.mushin.data.LearnLog.text(entries.value, learned, logs.all(), withText, app.mushin.BuildConfig.VERSION_NAME)
    }
    fun sendLog(text: String) {
        val ctx = getApplication<Application>()
        runCatching {
            val dir = java.io.File(ctx.cacheDir, "share/log").apply { mkdirs() }; dir.listFiles()?.forEach { it.delete() }
            val f = java.io.File(dir, "mushin-log-${LocalDate.now()}.txt").apply { writeText(text) }
            val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            ctx.startActivity(android.content.Intent.createChooser(
                android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    .apply { clipData = android.content.ClipData.newRawUri("", uri) }.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION), I18n.tr("Журнал обучения"),
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }.onFailure { toast("Не получилось сохранить файл") }
    }
    fun saveLog(text: String, to: android.net.Uri) = viewModelScope.launch {
        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { getApplication<Application>().contentResolver.openOutputStream(to, "wt")!!.use { it.write(text.toByteArray()) } }.isSuccess }
        toast(if (ok) "Журнал сохранён" else "Не получилось сохранить файл")
    }
    fun savePdf(f: java.io.File, to: android.net.Uri) = viewModelScope.launch {
        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { getApplication<Application>().contentResolver.openOutputStream(to, "wt")!!.use { o -> f.inputStream().use { it.copyTo(o) } } }.isSuccess }
        toast(if (ok) "PDF сохранён" else "Не получилось сохранить файл")
    }

    fun export(period: Int) {
        val ctx = getApplication<Application>()
        val days = listOf(14L, 31L, 92L, 100000L)[period]
        val text = Report.text(profile.value ?: Profile(), entries.value, sleepList.value, meds.value, days, extras.value)
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
            .putExtra(android.content.Intent.EXTRA_SUBJECT, I18n.tr("Mushin: сводка")).putExtra(android.content.Intent.EXTRA_TEXT, text)
        ctx.startActivity(android.content.Intent.createChooser(send, I18n.tr("Сводка")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private val visitNote = Route.Note("visit", "После приёма", "Что сказал врач? Что изменилось в лечении? Когда следующий приём?")

/** Asked once per app start, so the dialog doesn't come back on every tab switch. */
private object NotifAsk { var done = false }

@Composable
fun MushinApp(m: AppModel = viewModel(factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory(LocalContext.current.applicationContext as Application))) {
    val profile by m.profile.collectAsState()
    val today by m.today.collectAsState()
    val sleep by m.sleep.collectAsState()
    val entries by m.entries.collectAsState()
    val sleepList by m.sleepList.collectAsState()
    val meds by m.meds.collectAsState()
    val taken by m.taken.collectAsState()
    val ctx0 = LocalContext.current
    // take the saved language once, when the profile first loads; later the switch in «Я» sets it directly
    androidx.compose.runtime.LaunchedEffect(profile != null) { profile?.lang?.let { if (it != I18n.lang) I18n.set(ctx0, it) } }
    BackHandler(m.stack.size > 1) { m.back() }
    val view0 = androidx.compose.ui.platform.LocalView.current
    val uiScope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.DisposableEffect(view0) { app.mushin.ui.components.Haptics.view = view0; onDispose { if (app.mushin.ui.components.Haptics.view === view0) app.mushin.ui.components.Haptics.view = null } }
    // a widget button: «Мне плохо» opens at once, even over the splash; write/voice wait until the app is past it
    val pending = Launch.pending
    androidx.compose.runtime.LaunchedEffect(pending, m.route) {
        val p = pending ?: return@LaunchedEffect
        val r = m.route
        when {
            p == "sos" -> { Launch.pending = null; if (r != Route.Sos) m.go(Route.Sos) }
            r == Route.Splash || r == Route.Onboarding -> Unit
            else -> {
                Launch.pending = null
                if (r !is Route.Tabs) m.root(Route.Tabs(Tab.Now))
                m.go(when (p) { "voice" -> Route.Voice; "worries" -> Route.Exercise("worries"); "timeline" -> Route.MedTimeline; else -> Route.Checkin })
            }
        }
    }

    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
    val pill = app.mushin.ui.components.rememberPill((m.route as? Route.Tabs)?.tab)
    androidx.compose.runtime.CompositionLocalProvider(app.mushin.ui.components.LocalPill provides pill) {
    // One capsule over all the tabs: while they change it stays still and its glass is drawn once, not twice.
    // The care and lock sheets must cover it, so while they are open the screen draws its own underneath them.
    val shared = m.route is Route.Tabs && !(((m.route as Route.Tabs).tab == Tab.Now) && (m.care || m.offerLock))
    val under = remember { dev.chrisbanes.haze.HazeState() }
    androidx.compose.runtime.CompositionLocalProvider(app.mushin.ui.components.LocalSharedCapsule provides shared) {
    // the old screen is gone before the new one is fully in: two living screens at once were too much to draw
    AnimatedContent(m.route, if (shared) Modifier.hazeSource(under) else Modifier, transitionSpec = { fadeIn(tween(200, 60)) togetherWith fadeOut(tween(100)) }, label = "route") { r ->
        when (r) {
            Route.Splash -> SplashGate(profile) { onboarded -> if (m.route == Route.Splash) m.root(if (onboarded) Route.Tabs(Tab.Now) else Route.Onboarding) }
            Route.Onboarding -> OnboardingRoute(m)
            is Route.Tabs -> {
                // reminders are on by default: ask for the notification permission once, on the first open of the tabs
                val ctxN = LocalContext.current
                val askN = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (android.os.Build.VERSION.SDK_INT >= 33 && !NotifAsk.done && m.extras.value.reminders.on.any { it } &&
                        androidx.core.content.ContextCompat.checkSelfPermission(ctxN, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) { NotifAsk.done = true; askN.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                }
                when (r.tab) {
                Tab.Now -> androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    NowScreen(
                        today, sleep, { mark, h -> m.setSleep(mark, h) },
                        earlier = remember(entries, today) { today?.let { app.mushin.data.Insights.earlierToday(entries, it) }.orEmpty() },
                        onWrite = { m.go(Route.Checkin) }, onVoice = { m.go(Route.Voice) }, onSos = { m.go(Route.Sos) },
                        onTab = { m.root(Route.Tabs(it)) },
                        praise = if (m.care) null else remember(entries) { Praise.milestone(entries) },
                        onSleepTip = if (m.care || today == null || !remember(today, sleepList) { SleepHeard.needTip(today!!.text, sleepList) }) null
                            else { { m.go(Route.Article("sleep")) } },
                    )
                    if (m.offerLock && !m.care) LockOffer(
                        onYes = {
                            m.offerLock = false; Lock.markOffered(ctx0)
                            (ctx0 as? androidx.fragment.app.FragmentActivity)?.let { a -> Lock.prompt(a) { Lock.set(ctx0, true) } }
                        },
                        onNo = { m.offerLock = false; Lock.markOffered(ctx0) },
                    )
                    if (m.care) CareSheet(
                        profile?.closeName ?: "",
                        onSos = { m.care = false; m.go(Route.Sos) },
                        onCall = { m.care = false; val p = profile?.closePhone.orEmpty(); if (p.isBlank()) m.go(Route.Close) else m.call(p) },
                        onDismiss = { m.care = false },
                    )
                }
                Tab.Diary -> app.mushin.ui.screens.DiaryScreen(
                    entries, sleepList, onSearch = { m.go(Route.Search) }, onSignals = { m.go(Route.Signals) },
                    onEntry = { m.go(Route.EntryDetail(it)) }, onWrapped = { m.go(Route.Wrapped) }, onTab = { m.root(Route.Tabs(it)) },
                )
                Tab.Me -> {
                val exMe by m.extras.collectAsState()
                app.mushin.ui.screens.MeScreen(
                    profile ?: Profile(), entries.size, remember(entries, sleepList, exMe.factEdits) { Patterns.find(entries, sleepList, edits = exMe.factEdits) }, meds, taken,
                    onTake = m::take, onAddMed = { m.go(Route.AddMed) }, onEditMed = { m.go(Route.EditMed(it)) }, onVisit = { m.go(Route.Visit(it)) }, onExport = { m.export(it) }, onPdf = { m.go(Route.DoctorPdf(it)) },
                    onSetting = { m.go(Route.About) }, onAbout = { m.go(Route.AboutMe) }, onSettings = { m.go(Route.Settings) },
                    onTab = { m.root(Route.Tabs(it)) },
                    todayFx = exMe.sideFx.filter { it.day == java.time.LocalDate.now().toString() }.map { it.name }.toSet(), onFx = { m.toggleFx(it) },
                    onTimeline = { m.go(Route.MedTimeline) },
                )
                }
                Tab.Read -> {
                    val ex by m.extras.collectAsState()
                    app.mushin.ui.screens.ReaderScreen(
                        entries, ex.savedQuotes, ex.read, onSave = { m.saveQuote(it) }, onArticle = { m.go(Route.Article(it)) },
                        onExercise = { if (it == "breath") m.go(Route.Breath) else m.go(Route.Exercise(it)) }, onTab = { m.root(Route.Tabs(it)) },
                    )
                }
            }
            }
            Route.Reminders -> {
                val ex by m.extras.collectAsState()
                val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
                androidx.compose.runtime.LaunchedEffect(Unit) { if (android.os.Build.VERSION.SDK_INT >= 33) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                app.mushin.ui.screens.RemindersScreen(ex.reminders, onBack = { m.back() }) { m.setReminders(it) }
            }
            is Route.DoctorPdf -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.DoctorPdfScreen(
                    entries, ex.questions.any { !it.done }, r.period, onBack = { m.back() }, make = { m.doctorPdf(it) },
                    onView = { m.openPdf(it, send = false) }, onSend = { m.openPdf(it, send = true) }, onSave = { f, uri -> m.savePdf(f, uri) },
                )
            }
            is Route.Visit -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.VisitScreen(
                    m.visit(r.period), ex.questions, onBack = { m.back() }, onQuestions = { m.setQuestions(it) },
                    onPdf = { m.go(Route.DoctorPdf(r.period)) }, onWrite = { m.startNote(visitNote) }, onSpeak = { m.startNote(visitNote, voice = true) },
                    notes = ex.notes.filter { it.about == "visit" }, onDropNote = { m.dropNote(it) },
                )
            }
            is Route.Article -> {
                val a = Library.articles.first { it.id == r.id }
                val exA by m.extras.collectAsState()
                app.mushin.ui.screens.ArticleScreen(a, onBack = { m.back() }, onProgress = { m.readProgress(a.id, it) },
                    onTry = { m.startNote(Route.Note("article:" + a.id, "Попробуй сегодня", a.tryToday)) },
                    notes = exA.notes.filter { it.about == "article:" + a.id }, onDropNote = { m.dropNote(it) })
            }
            is Route.Exercise -> {
                val ex by m.extras.collectAsState()
                val askW = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
                if (r.id == "worries") app.mushin.ui.screens.WorriesScreen(ex.worries, onChange = { m.setWorries(it) }, onBack = { m.back() }, onRemind = { m.go(Route.Reminders) },
                    remindOn = ex.worryOn, remindAt = ex.worryTime, onRemindAt = { on, t ->
                        m.setWorryTime(on, t)
                        if (on && android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(ctx0, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                            askW.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    })
                else app.mushin.ui.screens.StepsScreen(Library.exercises.first { it.id == r.id }, onBack = { m.back() }, onWrite = { m.go(Route.Checkin) })
            }
            Route.Sos -> app.mushin.ui.screens.SosScreen(
                profile?.closeName ?: "", onClose = { m.back() },
                onCallClose = { val p = profile?.closePhone.orEmpty(); if (p.isBlank()) m.go(Route.Close) else m.call(p) }, onCall112 = { m.call("112") },
            )
            Route.Sensors -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.SensorsScreen(profile?.tremor ?: true, ex.tremor, onBack = { m.back() },
                    onToggle = { on -> profile?.let { m.saveProfile(it.copy(tremor = on)) } }, onPrefs = { m.setTremorPrefs(it) })
            }
            Route.Signals -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.SignalsScreen(
                    remember(entries, ex.dismissed) { Signals.report(entries, ex.dismissed) }, onBack = { m.back() }, onDismiss = { m.dismissSignal(it) }, onSos = { m.go(Route.Sos) },
                    onRead = { m.go(Route.Article("tired")) }, onDoctor = { m.export(0) },
                )
            }
            Route.Voice -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.VoiceScreen(
                    profile?.lang ?: "ru", m.learnedNow, ex.voice, sleepKnown = (sleep?.mark ?: 0) > 0,
                    onClose = { m.back() }, onToText = { m.voiceToText(it) }, onSave = { m.saveVoice(it) }, onEdit = { m.editVoice(it) },
                )
            }
            Route.Dictate -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.VoiceScreen(
                    profile?.lang ?: "ru", m.learnedNow, ex.voice, sleepKnown = true, onClose = { m.back() },
                    onToText = { m.noteText = (m.noteText.trim() + " " + it).trim(); m.back() }, onSave = {}, onEdit = {}, plain = true,
                )
            }
            is Route.Note -> app.mushin.ui.screens.NoteScreen(r.title, r.hint, m.noteText, { m.noteText = it }, onBack = { m.back() }, onVoice = { m.go(Route.Dictate) }, onSave = { m.saveNote(r.about) })
            Route.Breath -> app.mushin.ui.screens.SosScreen("", onClose = { m.back() }, onCallClose = {}, onCall112 = {}, start = "breath")
            Route.Settings -> {
                val ctx0 = LocalContext.current; val ex by m.extras.collectAsState()
                var speech by androidx.compose.runtime.remember { mutableStateOf(app.mushin.data.SpeechInput.label(ctx0)) }
                var hapticsOn by androidx.compose.runtime.remember { mutableStateOf(app.mushin.ui.components.Haptics.on) }
                app.mushin.ui.screens.SettingsScreen(
                    profile ?: Profile(), onBack = { m.back() },
                    onSetting = { st ->
                        when (st) {
                            app.mushin.ui.screens.Setting.Tremor -> m.go(Route.Sensors)
                            app.mushin.ui.screens.Setting.Close -> m.go(Route.Close)
                            app.mushin.ui.screens.Setting.Reminders -> m.go(Route.Reminders)
                            app.mushin.ui.screens.Setting.Word, app.mushin.ui.screens.Setting.About -> m.go(Route.About)
                            app.mushin.ui.screens.Setting.Lang -> profile?.let { p -> val l = if (I18n.lang == "en") "ru" else "en"; I18n.set(m.getApplication(), l); m.saveProfile(p.copy(lang = l)); MushinWidget.refresh(m.getApplication()) }
                            app.mushin.ui.screens.Setting.LearnLog -> m.go(Route.LearnLog)
                            app.mushin.ui.screens.Setting.Licenses -> m.go(Route.Licenses)
                            app.mushin.ui.screens.Setting.Privacy -> m.export(3)
                            app.mushin.ui.screens.Setting.Backup -> m.go(Route.Backup)
                            app.mushin.ui.screens.Setting.Worry -> m.go(Route.Exercise("worries"))
                            app.mushin.ui.screens.Setting.Update -> uiScope.launch { m.checkUpdate(ctx0, true) }
                            app.mushin.ui.screens.Setting.Speech -> {
                                if (!app.mushin.data.WhisperNative.ok) android.widget.Toast.makeText(ctx0, I18n.tr("Whisper на этом телефоне не запустится, слушает Google"), android.widget.Toast.LENGTH_LONG).show()
                                else {
                                    app.mushin.data.SpeechInput.setEngine(ctx0, if (app.mushin.data.SpeechInput.engine(ctx0) == "whisper") "google" else "whisper")
                                    speech = app.mushin.data.SpeechInput.label(ctx0)
                                    if (app.mushin.data.SpeechInput.engine(ctx0) == "whisper" && !app.mushin.data.WhisperModel.present(ctx0)) android.widget.Toast.makeText(ctx0, I18n.tr("Скачать модель можно на экране голоса"), android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                            app.mushin.ui.screens.Setting.Haptics -> { app.mushin.ui.components.Haptics.set(ctx0, !app.mushin.ui.components.Haptics.on); hapticsOn = app.mushin.ui.components.Haptics.on }
                            app.mushin.ui.screens.Setting.Lock -> {
                                val act = ctx0 as? androidx.fragment.app.FragmentActivity
                                when {
                                    Lock.enabled -> Lock.set(ctx0, false)
                                    !Lock.available(ctx0) -> android.widget.Toast.makeText(ctx0, I18n.tr("Сначала задай PIN, отпечаток или лицо в настройках телефона"), android.widget.Toast.LENGTH_LONG).show()
                                    act != null -> Lock.prompt(act) { Lock.set(ctx0, true) }
                                }
                            }
                        }
                    },
                    remindLabel = m.remindLabel(ex.reminders), lockOn = Lock.enabled, hapticsOn = hapticsOn, speechLabel = speech,
                    worryLabel = if (ex.worryOn) Tone.fmt(ex.worryTime) else "Выкл",
                )
            }
            Route.AboutMe -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.AboutMeScreen(
                    profile ?: Profile(), remember(entries, sleepList, ex.factEdits) { Patterns.facts(entries, sleepList, ex.factEdits) },
                    remember(entries, sleepList) { app.mushin.data.AboutMe.marks(entries, sleepList) }, ex.factEdits.filterValues { it.isEmpty() }.keys.toList(),
                    onBack = { m.back() }, onAnswer = { m.go(Route.EditProfile(it)) }, onAgain = { m.go(Route.EditProfile(null)) }, onFact = { k, v -> m.editFact(k, v) },
                )
            }
            is Route.EditProfile -> OnboardingRoute(m, r.step)
            Route.LearnLog -> app.mushin.ui.screens.LearnLogScreen(onBack = { m.back() }, make = { m.learnLog(it) }, onSend = { m.sendLog(it) }, onSave = { t, uri -> m.saveLog(t, uri) })
            Route.Licenses -> app.mushin.ui.screens.LicensesScreen(onBack = { m.back() })
            Route.About -> app.mushin.ui.screens.AboutScreen(onBack = { m.back() })
            Route.Close -> app.mushin.ui.screens.CloseScreen(profile?.closeName.orEmpty(), profile?.closePhone.orEmpty(), onBack = { m.back() }) { n, ph ->
                profile?.let { m.saveProfile(it.copy(closeName = n, closePhone = ph)) }; m.back()
            }
            Route.Backup -> app.mushin.ui.screens.BackupScreen(onBack = { m.back() })
            Route.AddMed -> app.mushin.ui.screens.AddMedScreen(onBack = { m.back() }, onSave = { n, t, d -> m.addMed(n, t, d); m.back() })
            is Route.EditMed -> {
                val med = meds.firstOrNull { it.id == r.id }
                if (med == null) androidx.compose.runtime.LaunchedEffect(Unit) { m.back() }
                else androidx.compose.runtime.key(med.id) {
                    app.mushin.ui.screens.AddMedScreen(onBack = { m.back() }, onSave = { n, t, _ -> m.editMed(med.id, n, t); m.back() }, initial = med, onDelete = { m.deleteMed(med.id); m.back() })
                }
            }
            Route.MedTimeline -> {
                val ex by m.extras.collectAsState()
                app.mushin.ui.screens.MedTimelineScreen(entries, sleepList, ex.medLog, ex.sideFx, onFx = { m.toggleFx(it) }, onBack = { m.back() }, onDoctor = { m.export(1) })
            }
            Route.Search -> app.mushin.ui.screens.SearchScreen(entries, onBack = { m.back() }, onEntry = { m.go(Route.EntryDetail(it)) })
            is Route.EntryDetail -> {
                val e = entries.find { it.id == r.id }
                if (e == null) ComingSoon(Tab.Diary) { m.root(Route.Tabs(it)) }
                else app.mushin.ui.screens.EntryScreen(
                    e, sleepList.find { it.day == Insights.day(e).toString() },
                    onBack = { m.back() }, onAddNote = { m.addNote(e.id, it) },
                    onEditDrops = { m.editEntry(e) }, onDoctor = { m.go(Route.Visit()) },
                )
            }
            Route.Checkin -> Box(Modifier.fillMaxSize()) {
                val ex by m.extras.collectAsState()
                var sheet by remember { mutableStateOf(false) }
                CheckinScreen(
                    m.draft, if (m.draft.suggested.isEmpty()) "Опиши словами, и капли подберутся сами. Или выбери ниже." else null,
                    onText = m::text,
                    onToggle = m::toggle, onFocus = { n -> val d = m.draft; m.draft = d.copy(focus = n, manual = if (n in d.manual) d.manual else d.manual + (n to (d.felt.find { it.name == n }?.intensity ?: 50))) },
                    onIntensity = m::intensity, onClose = { m.back() }, onVoice = { m.go(Route.Voice) }, onSave = { m.saveDraft() },
                )
                TremorWatch(profile?.tremor == true, ex.tremor) { sheet = true; m.tremorAsked() }
                if (sheet) TremorSheet(
                    onBreath = { sheet = false; m.go(Route.Breath) },
                    onMark = { sheet = false; if (m.draft.felt.none { it.name == "Тревога" }) m.toggle("Тревога") },
                    onAnswer = { m.tremorAnswer(it) }, onDismiss = { sheet = false },
                )
            }
            Route.Wrapped -> {
                val s = androidx.compose.runtime.remember { m.story() }
                app.mushin.ui.screens.WrappedScreen(s, onClose = { m.back() }, onDoctor = { m.export(1) })
            }
            else -> ComingSoon(Tab.Now) { m.root(Route.Tabs(it)) }
        }
    }
    }
    var lastTab by remember { mutableStateOf(Tab.Now) }
    (m.route as? Route.Tabs)?.let { lastTab = it.tab }
    androidx.compose.animation.AnimatedVisibility(shared, Modifier.align(androidx.compose.ui.Alignment.BottomCenter), enter = fadeIn(tween(200, 60)), exit = fadeOut(tween(100))) {
        androidx.compose.runtime.CompositionLocalProvider(app.mushin.ui.components.LocalHaze provides under) {
            app.mushin.ui.components.TabCapsule(lastTab, Modifier.padding(bottom = androidx.compose.ui.unit.Dp(26f))) { m.root(Route.Tabs(it)) }
        }
    }
    } // LocalPill
    // once per start, quietly: is there a newer Mushin on GitHub?
    val onTabs = m.route is Route.Tabs
    androidx.compose.runtime.LaunchedEffect(onTabs) { if (onTabs) { m.checkUpdate(ctx0.applicationContext, false); app.mushin.data.LibraryFeed.refresh(ctx0.applicationContext) } }
    val upd = m.update
    if (upd != null && (m.route is Route.Tabs || m.route == Route.Settings) && !Lock.shut && !m.care && !m.offerLock)
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            UpdateSheet(upd.version, upd.notes, onUpdate = { p, f -> m.runUpdate(p, f) }, onLater = { m.skipUpdate() })
        }
    // the lock covers everything but the splash and «Мне плохо»
    if (Lock.shut && m.route != Route.Splash && m.route != Route.Sos) {
        val act = ctx0 as? androidx.fragment.app.FragmentActivity
        app.mushin.ui.screens.LockScreen(onOpen = { if (act != null) Lock.prompt(act) { Lock.locked = false } }, onSos = { m.go(Route.Sos) }, auto = act != null)
    }
    }
}
