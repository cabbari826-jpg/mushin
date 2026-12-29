package app.mushin.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updates from GitHub: reads latest.json on the public repository's «releases» branch, and if its version is newer,
 * downloads the APK and hands it to Android's installer. Sends nothing about the user, only a plain GET.
 */
object Updater {
    const val REPO = "cabbari826-jpg/mushin"
    private const val EVERY_MS = 12 * 3600_000L

    data class Release(val version: String, val apk: String, val notes: String)

    /** "v0.4.10" → [0, 4, 10]; anything not a number counts as 0. */
    fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V").split('.', '-').map { it.toIntOrNull() ?: 0 }

    fun newer(remote: String, local: String): Boolean {
        val a = parts(remote); val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) { val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }; if (x != y) return x > y }
        return false
    }

    /** Where the newest version is described: a small JSON file on the repository's «releases» branch. */
    const val LATEST = "https://raw.githubusercontent.com/$REPO/releases/latest.json"
    private const val BASE = "https://raw.githubusercontent.com/$REPO/releases/"

    /**
     * latest.json → the release. Accepts our own {"version","apk","notes"} (apk may be a file name next to
     * latest.json) and GitHub's «latest release» JSON with an .apk asset.
     */
    fun parse(json: String): Release? = runCatching {
        val o = Json.parseToJsonElement(json).jsonObject
        fun str(k: String) = o[k]?.jsonPrimitive?.contentOrNull
        str("version")?.let { v ->
            val apk = str("apk")?.takeIf { it.endsWith(".apk") } ?: return null
            return Release(v.removePrefix("v"), if (apk.startsWith("https://")) apk else BASE + apk, (str("notes") ?: "").trim())
        }
        val tag = str("tag_name") ?: return null
        val apk = o["assets"]?.jsonArray?.map { it.jsonObject }?.firstOrNull { (it["name"]?.jsonPrimitive?.contentOrNull ?: "").endsWith(".apk") }
            ?.get("browser_download_url")?.jsonPrimitive?.contentOrNull ?: return null
        Release(tag.removePrefix("v"), apk, (str("body") ?: "").trim())
    }.getOrNull()

    /** Set by tests instead of the network. */
    var fetch: (suspend (String) -> String?)? = null

    /** A plain GET of a public file; null on any failure. Tests replace it with [fetch]. */
    suspend fun get(url: String): String? = fetch?.let { return it(url) } ?: withContext(Dispatchers.IO) {
        runCatching {
            (URL(url).openConnection() as HttpURLConnection).run {
                connectTimeout = 10_000; readTimeout = 15_000
                setRequestProperty("User-Agent", "Mushin-app")
                if (responseCode != 200) null else inputStream.bufferedReader().readText()
            }
        }.getOrNull()
    }

    /** A newer release, or null. With [force] it ignores the 12-hour pause between checks. */
    suspend fun check(ctx: Context, current: String, force: Boolean = false): Release? {
        val p = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - p.getLong("updateCheck", 0) < EVERY_MS) return null
        p.edit().putLong("updateCheck", now).apply()
        val r = get(LATEST)?.let(::parse) ?: return null
        return r.takeIf { newer(it.version, current) }
    }

    /** Android 8+: the user allows installs from Mushin once in system settings. */
    fun canInstall(ctx: Context) = Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    fun askInstallPermission(ctx: Context) {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Downloads the APK into the app cache, reporting 0..1. Returns the file or null. */
    suspend fun download(ctx: Context, r: Release, progress: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(ctx.cacheDir, "update").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val f = File(dir, "mushin-${r.version}.apk")
            var url = r.apk
            var c: HttpURLConnection
            // GitHub sends release files through a redirect to its file host
            var hops = 0
            while (true) {
                c = (URL(url).openConnection() as HttpURLConnection).apply { instanceFollowRedirects = false; connectTimeout = 15_000; readTimeout = 30_000; setRequestProperty("User-Agent", "Mushin-app") }
                if (c.responseCode in 300..399 && hops++ < 5) { url = c.getHeaderField("Location"); c.disconnect(); continue }
                break
            }
            if (c.responseCode != 200) return@runCatching null
            val total = c.contentLengthLong.takeIf { it > 0 } ?: -1L
            c.inputStream.use { inp -> f.outputStream().use { out ->
                val buf = ByteArray(64 * 1024); var done = 0L
                while (true) { val n = inp.read(buf); if (n < 0) break; out.write(buf, 0, n); done += n; if (total > 0) progress(done.toFloat() / total) }
            } }
            f
        }.getOrNull()
    }

    fun install(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
