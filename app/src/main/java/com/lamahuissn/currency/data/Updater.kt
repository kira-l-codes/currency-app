package com.lamahuissn.currency.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.lamahuissn.currency.BuildConfig
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.CancellationException
import kotlin.concurrent.thread

/** The newest release on GitHub that has the APK attached. */
data class ReleaseInfo(val version: String, val notes: String, val apkUrl: String, val size: Long, val sha256: String?)

enum class UpdatePhase { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, DOWNLOADING, NEEDS_PERMISSION, ERROR }

data class UpdateUiState(
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val info: ReleaseInfo? = null,
    val done: Long = 0L,
    val total: Long = 0L,
    val message: String = "",
    val lastCheckedMs: Long = 0L,
)

/** Pure rules, no Android: unit tested. */
object UpdateLogic {
    const val REPO = "kira-l-codes/currency-app"
    const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    const val DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"
    const val APK_NAME = "app-release.apk"
    /** Opening the app checks; a reopen inside this gap does not ask GitHub again. */
    const val MIN_GAP_MS = 3L * 60 * 1000
    const val MAX_APK_BYTES = 60L * 1024 * 1024

    /** "v1.2.0" or "1.2" to numbers; null when it is not a plain dotted version. */
    fun parseVersion(text: String): List<Int>? {
        val t = text.trim().removePrefix("v").removePrefix("V")
        if (t.isEmpty()) return null
        val parts = t.split(".")
        if (parts.size > 4) return null
        val nums = ArrayList<Int>()
        for (p in parts) {
            val n = p.toIntOrNull() ?: return null
            if (n < 0) return null
            nums.add(n)
        }
        return nums
    }

    fun isNewer(latest: String, current: String): Boolean {
        val a = parseVersion(latest) ?: return false
        val b = parseVersion(current) ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Every time the app opens, but not twice within a few minutes. */
    fun due(lastCheckedMs: Long, nowMs: Long): Boolean = lastCheckedMs <= 0L || nowMs - lastCheckedMs >= MIN_GAP_MS || nowMs < lastCheckedMs

    fun parseRelease(json: String): ReleaseInfo? {
        return try {
            val root = JSONObject(json)
            if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null
            val tag = if (root.isNull("tag_name")) "" else root.optString("tag_name", "")
            if (parseVersion(tag) == null) return null
            val assets = root.optJSONArray("assets") ?: return null
            val notes = if (root.isNull("body")) "" else root.optString("body", "")
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                if (a.optString("name", "") != APK_NAME) continue
                val url = if (a.isNull("browser_download_url")) "" else a.optString("browser_download_url", "")
                if (!url.startsWith(DOWNLOAD_PREFIX)) continue
                val digest = if (a.isNull("digest")) "" else a.optString("digest", "")
                val sha = if (digest.startsWith("sha256:")) digest.removePrefix("sha256:").lowercase() else null
                return ReleaseInfo(tag.trim().removePrefix("v").removePrefix("V"), notes, url, a.optLong("size", 0L), sha)
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    /** Up to six short lines for the card: the bullet lines of the release notes. */
    fun notesLines(notes: String): List<String> {
        val lines = notes.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val bullets = lines.filter { it.startsWith("- ") || it.startsWith("* ") }.map { it.drop(2).trim() }
        val picked = if (bullets.isNotEmpty()) bullets else lines.filter { !it.startsWith("#") }
        return picked.take(6).map { it.replace("**", "").replace("`", "") }.map { if (it.length > 140) it.take(137) + "..." else it }
    }

    fun mb(bytes: Long): String = "%.1f".format(java.util.Locale.US, bytes / 1_048_576.0)

    fun progressText(done: Long, total: Long): String =
        if (total > 0) "${mb(done)} of ${mb(total)} MB" else "${mb(done)} MB"

    fun fraction(done: Long, total: Long): Float =
        if (total <= 0) 0f else (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    fun timeText(hour: Int, minute: Int): String {
        val h12 = if (hour % 12 == 0) 12 else hour % 12
        return "%d:%02d %s".format(java.util.Locale.US, h12, minute, if (hour < 12) "AM" else "PM")
    }

    fun lastCheckedText(ms: Long, now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): String {
        if (ms <= 0L) return UpdateStrings.never
        val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone)
        val time = timeText(at.hour, at.minute)
        return if (at.toLocalDate() == now.toLocalDate()) "Today, $time" else "${at.dayOfMonth} ${months[at.monthValue - 1]}, $time"
    }
}

object UpdateStrings {
    const val title = "Updates"
    const val currentVersion = "Current version"
    const val auto = "Check for updates automatically"
    const val checkNow = "Check now"
    const val checking = "Checking\u2026"
    const val never = "Never"
    const val upToDate = "You have the latest version."
    const val footer = "The app contacts GitHub only to look for new versions. Nothing else leaves your phone."
    const val updateAvailable = "Update available"
    const val update = "Update"
    const val later = "Later"
    const val install = "Download and install"
    const val cancel = "Cancel"
    const val confirmNote = "Android will ask you to confirm the install."
    const val allowNote = "Allow this app to install updates in the settings screen that opened, then come back."
    const val checkFailed = "Could not check for updates. Try again later."
    const val downloadFailed = "The download failed. Try again."
    const val notValid = "The downloaded file is not a valid update for this app, so it was not installed."
    const val wrongSignature = "The downloaded file is not signed by the same key as this app, so it was not installed."
    const val notNewer = "The downloaded file is not newer than this version."
    fun available(version: String) = "Version $version is available"
    fun versionTitle(version: String) = "Version $version"
    fun downloading(done: Long, total: Long) = "Downloading " + UpdateLogic.progressText(done, total)
}

/** The two things the user can change, plus when we last looked. */
object UpdateStore {
    private const val PREFS = "currency_updates"

    fun auto(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("upd.auto", true)
    fun saveAuto(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("upd.auto", value).apply()
    }

    fun last(context: Context): Long = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("upd.last", 0L)
    fun saveLast(context: Context, value: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("upd.last", value).apply()
    }
}

/** Talks to GitHub, downloads the APK, checks it, hands it to Android's installer. */
object UpdateClient {
    fun fetchLatest(): ReleaseInfo? {
        val c = URL(UpdateLogic.LATEST_URL).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "Currency/" + BuildConfig.VERSION_NAME)
            if (c.responseCode != 200) return null
            val text = c.inputStream.bufferedReader().use { it.readText() }
            return UpdateLogic.parseRelease(text)
        } finally {
            c.disconnect()
        }
    }

    private fun dir(context: Context): File = File(context.cacheDir, "updates")

    fun cleanup(context: Context) {
        dir(context).listFiles()?.forEach { it.delete() }
    }

    fun download(context: Context, info: ReleaseInfo, cancel: AtomicBoolean, onProgress: (Long, Long) -> Unit): File {
        if (!info.apkUrl.startsWith(UpdateLogic.DOWNLOAD_PREFIX)) throw IOException("unexpected download address")
        val folder = dir(context)
        cleanup(context)
        folder.mkdirs()
        val target = File(folder, "currency-" + info.version + ".apk")
        val c = URL(info.apkUrl).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", "Currency/" + BuildConfig.VERSION_NAME)
            if (c.responseCode != 200) throw IOException("download answered " + c.responseCode)
            val total = if (c.contentLengthLong > 0) c.contentLengthLong else info.size
            if (total > UpdateLogic.MAX_APK_BYTES) throw IOException("file too large")
            val digest = MessageDigest.getInstance("SHA-256")
            var done = 0L
            var reported = 0L
            c.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (cancel.get()) throw CancellationException()
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        digest.update(buffer, 0, n)
                        done += n
                        if (done > UpdateLogic.MAX_APK_BYTES) throw IOException("file too large")
                        if (done - reported >= 64 * 1024) {
                            reported = done
                            onProgress(done, total)
                        }
                    }
                }
            }
            onProgress(done, total)
            if (info.size > 0 && done != info.size) throw IOException("size does not match")
            if (info.sha256 != null) {
                val got = digest.digest().joinToString("") { "%02x".format(it) }
                if (got != info.sha256) throw IOException("checksum does not match")
            }
            return target
        } catch (e: Exception) {
            target.delete()
            throw e
        } finally {
            c.disconnect()
        }
    }

    @Suppress("DEPRECATION")
    private fun certs(info: android.content.pm.PackageInfo): Set<String> {
        val raw: List<ByteArray> = if (Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() } ?: emptyList()
        } else {
            info.signatures?.map { it.toByteArray() } ?: emptyList()
        }
        return raw.map { b -> MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) } }.toSet()
    }

    /** Null when the file looks right; otherwise the sentence to show. Android re-checks the signature when installing. */
    @Suppress("DEPRECATION")
    fun verify(context: Context, file: File): String? {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(file.path, flags) ?: return UpdateStrings.notValid
        if (archive.packageName != context.packageName) return UpdateStrings.notValid
        val own = pm.getPackageInfo(context.packageName, flags)
        if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(own)) return UpdateStrings.notNewer
        val theirs = certs(archive)
        if (theirs.isNotEmpty() && theirs != certs(own)) return UpdateStrings.wrongSignature
        return null
    }

    fun launchInstaller(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/** One place that holds the update state, so a screen turn or leaving the screen does not lose a download. */
object UpdateController {
    var state by mutableStateOf(UpdateUiState())

    /** Counts app opens and returns: "Later" hides the card only until the next one. */
    var opens by mutableStateOf(0)
        private set
        private set
    private val cancel = AtomicBoolean(false)
    @Volatile private var busy = false

    /** Called when the app opens: clear old downloads, remember the last check, look if allowed. */
    fun start(context: Context) {
        val app = context.applicationContext
        if (state.phase != UpdatePhase.DOWNLOADING) UpdateClient.cleanup(app)
        state = state.copy(lastCheckedMs = UpdateStore.last(app))
        maybeCheck(app)
    }

    @Volatile private var lastAttemptMs = 0L

    /** The quiet check on every open (and on coming back to the app): a failure shows nothing. */
    private fun maybeCheck(app: Context) {
        val p = state.phase
        if (p == UpdatePhase.DOWNLOADING || p == UpdatePhase.NEEDS_PERMISSION || p == UpdatePhase.CHECKING) return
        if (UpdateStore.auto(app) && UpdateLogic.due(maxOf(state.lastCheckedMs, lastAttemptMs), System.currentTimeMillis())) check(app, manual = false)
    }

    fun check(context: Context, manual: Boolean) {
        val app = context.applicationContext
        if (busy || state.phase == UpdatePhase.DOWNLOADING) return
        busy = true
        lastAttemptMs = System.currentTimeMillis()
        if (manual) state = state.copy(phase = UpdatePhase.CHECKING, message = "")
        thread {
            try {
                val info = UpdateClient.fetchLatest()
                val now = System.currentTimeMillis()
                UpdateStore.saveLast(app, now)
                state = when {
                    info == null -> if (manual) state.copy(phase = UpdatePhase.ERROR, message = UpdateStrings.checkFailed, lastCheckedMs = now) else state.copy(lastCheckedMs = now)
                    UpdateLogic.isNewer(info.version, BuildConfig.VERSION_NAME) -> state.copy(phase = UpdatePhase.AVAILABLE, info = info, message = "", lastCheckedMs = now)
                    else -> state.copy(phase = UpdatePhase.UP_TO_DATE, info = null, message = "", lastCheckedMs = now)
                }
            } catch (e: Exception) {
                if (manual) state = state.copy(phase = UpdatePhase.ERROR, message = UpdateStrings.checkFailed)
            } finally {
                busy = false
            }
        }
    }

    fun install(context: Context) {
        val app = context.applicationContext
        val info = state.info ?: return
        if (state.phase == UpdatePhase.DOWNLOADING) return
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            state = state.copy(phase = UpdatePhase.NEEDS_PERMISSION)
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { app.startActivity(intent) } catch (e: Exception) { }
            return
        }
        cancel.set(false)
        state = state.copy(phase = UpdatePhase.DOWNLOADING, done = 0L, total = info.size, message = "")
        thread {
            try {
                val file = UpdateClient.download(app, info, cancel) { d, t -> state = state.copy(done = d, total = t) }
                val problem = UpdateClient.verify(app, file)
                if (problem != null) {
                    file.delete()
                    state = state.copy(phase = UpdatePhase.ERROR, message = problem)
                } else {
                    state = state.copy(phase = UpdatePhase.AVAILABLE)
                    UpdateClient.launchInstaller(app, file)
                }
            } catch (e: CancellationException) {
                state = state.copy(phase = UpdatePhase.AVAILABLE)
            } catch (e: Exception) {
                state = state.copy(phase = UpdatePhase.ERROR, message = UpdateStrings.downloadFailed)
            }
        }
    }

    fun cancelDownload() {
        cancel.set(true)
    }

    /** Back from the "install unknown apps" settings screen: go on if the user allowed it. */
    fun resumed(context: Context) {
        opens += 1
        if (state.phase == UpdatePhase.NEEDS_PERMISSION && Build.VERSION.SDK_INT >= 26 && context.packageManager.canRequestPackageInstalls()) {
            state = state.copy(phase = UpdatePhase.AVAILABLE)
            install(context)
        } else {
            maybeCheck(context.applicationContext)
        }
    }
}
