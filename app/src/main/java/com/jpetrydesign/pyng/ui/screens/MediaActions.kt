package com.jpetrydesign.pyng.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.jpetrydesign.pyng.data.MediaRef
import com.jpetrydesign.pyng.data.Repo
import kotlinx.coroutines.delay
import java.io.File

/** Where a downloaded attachment lives, or "" if it isn't on the phone yet. */
fun Repo.pathOf(ref: MediaRef): String = ref.localPath.ifEmpty { media[ref.id].orEmpty() }

/**
 * The files behind [refs], downloading any that aren't here yet (waits up to a minute).
 * Returns the ones that made it, as (path, attachment).
 */
suspend fun Repo.filesFor(refs: List<MediaRef>, onWait: ((Float) -> Unit)? = null): List<Pair<String, MediaRef>> {
    val missing = refs.filter { pathOf(it).isEmpty() }
    if (missing.isNotEmpty()) {
        if (onWait == null) toast(if (missing.size == 1) "Downloading…" else "Downloading ${missing.size}…")
        missing.forEach { ensureMedia(it, manual = true) }
        var waited = 0
        while (refs.any { pathOf(it).isEmpty() } && waited < 60_000) {
            // Google doesn't say how far a download has got, so this part creeps up gently, and each
            // file that arrives moves it on.
            val have = refs.count { pathOf(it).isNotEmpty() }.toFloat() / refs.size
            onWait?.invoke(maxOf(have, 1f - kotlin.math.exp(-waited / 5000f)) * 0.35f)
            delay(200); waited += 200
        }
    }
    return refs.mapNotNull { r -> pathOf(r).takeIf { it.isNotEmpty() && File(it).exists() }?.let { it to r } }
}

/** One share sheet for one or many attachments. */
fun shareFiles(ctx: Context, files: List<Pair<String, MediaRef>>) {
    if (files.isEmpty()) return
    runCatching {
        val uris = ArrayList(files.map { (p, _) -> FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(p)) })
        val mimes = files.map { it.second.mime.ifBlank { "*/*" } }.distinct()
        val type = mimes.singleOrNull() ?: if (mimes.all { it.startsWith("image/") }) "image/*" else if (mimes.all { it.startsWith("image/") || it.startsWith("video/") }) "*/*" else "*/*"
        val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uris[0])
            else Intent(Intent.ACTION_SEND_MULTIPLE).setType(type).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        ctx.startActivity(Intent.createChooser(send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share"))
    }.onFailure { Toast.makeText(ctx, "Couldn't share", Toast.LENGTH_SHORT).show() }
}

/**
 * Saves to Pictures, Movies or Downloads (in a Messages folder), with one toast for the lot.
 * [onProgress] follows the real copying, by bytes, across every file.
 */
suspend fun saveFiles(ctx: Context, files: List<Pair<String, MediaRef>>, onProgress: ((Float) -> Unit)? = null, quiet: Boolean = false): Int {
    if (files.isEmpty()) { if (!quiet) Toast.makeText(ctx, "Couldn't save", Toast.LENGTH_SHORT).show(); return 0 }
    var ok = 0
    val total = files.sumOf { File(it.first).length() }.coerceAtLeast(1L)
    var done = 0L
    val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        files.mapNotNull { (p, r) ->
            saveOne(ctx, p, r.mime, r.name) { n -> done += n; val f = done.toFloat() / total; onProgress?.invoke(f) }?.let { r to it }
        }
    }
    ok = saved.size
    // Files (not photos or videos) land in Downloads with a notification to open them.
    saved.filter { (r, _) -> !r.isImage && !r.isVideo }.forEach { (r, uri) -> savedFileNotice(ctx, uri, r.mime, r.name.ifBlank { "File" }) }
    val kinds = files.map { it.second }
    val what = when {
        kinds.all { it.isImage } -> if (ok == 1) "photo" else "photos"
        kinds.all { it.isVideo } -> if (ok == 1) "video" else "videos"
        else -> if (ok == 1) "file" else "files"
    }
    if (!quiet || ok < files.size) Toast.makeText(ctx, if (ok == 0) "Couldn't save" else if (ok < files.size) "Saved $ok of ${files.size}" else "Saved $ok $what", Toast.LENGTH_SHORT).show()
    return ok
}

private fun savedFileNotice(ctx: Context, uri: Uri, mime: String, name: String) = runCatching {
    // Saved files go in the quiet channel, so they never add to the app icon's count.
    com.jpetrydesign.pyng.data.Notifier.channels(ctx)
    val open = android.app.PendingIntent.getActivity(
        ctx, uri.hashCode(), android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        android.app.PendingIntent.FLAG_IMMUTABLE,
    )
    val folder = android.app.PendingIntent.getActivity(
        ctx, uri.hashCode() + 1, android.content.Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        android.app.PendingIntent.FLAG_IMMUTABLE,
    )
    val n = androidx.core.app.NotificationCompat.Builder(ctx, com.jpetrydesign.pyng.data.Notifier.CH_QUIET)
        .setSmallIcon(com.jpetrydesign.pyng.R.drawable.ic_stat_check)
        .setContentTitle(name).setContentText("Saved to Downloads")
        .setContentIntent(open).setAutoCancel(true).setSilent(true)
        .addAction(0, "Open", open).addAction(0, "Show in folder", folder)
        .build()
    androidx.core.app.NotificationManagerCompat.from(ctx).notify(uri.hashCode(), n)
}

private fun saveOne(ctx: Context, path: String, mime: String, name: String, onBytes: ((Long) -> Unit)? = null): Uri? = runCatching {
    val video = mime.startsWith("video/")
    val image = mime.startsWith("image/")
    val ext = mime.substringAfter('/').substringBefore(';').substringBefore('+').ifBlank { if (video) "mp4" else "jpg" }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, if (!image && !video && name.isNotBlank()) name else "Messages-" + System.nanoTime() + "." + ext)
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        put(MediaStore.MediaColumns.RELATIVE_PATH, if (video) "Movies/Messages" else if (image) "Pictures/Messages" else "Download/Messages")
    }
    val where: Uri = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else if (image) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Downloads.EXTERNAL_CONTENT_URI
    val uri = ctx.contentResolver.insert(where, values)!!
    ctx.contentResolver.openOutputStream(uri)!!.use { out ->
        File(path).inputStream().use { inp ->
            val buf = ByteArray(128 * 1024)
            var since = 0L
            while (true) {
                val n = inp.read(buf); if (n < 0) break
                out.write(buf, 0, n); since += n
                // Report in steps, so a big video doesn't flood the screen with updates.
                if (since >= 512 * 1024) { onBytes?.invoke(since); since = 0 }
            }
            if (since > 0) onBytes?.invoke(since)
        }
    }
    uri
}.getOrNull()

/** Web links in a message's text, ready to open, without repeats. */
fun linksIn(text: String): List<String> = WebLinks.find(text).map { it.second }.distinct()

/** What in a message's text can be tapped, and what tapping it opens. */
object TapTargets {
    // US numbers ((303) 555-1234, 303-555-1234, +1 303 555 1234) and international ones that start with +.
    // Short codes and verification codes (4 to 8 digits) aren't phone numbers here.
    private val phone = Regex("""(?<![\w+])(?:\+?1[\s.-]?)?(?:\(\d{3}\)|\d{3})[\s.-]?\d{3}[\s.-]?\d{4}(?!\d)|(?<![\w+])\+\d{1,3}[\s.-]?\d[\d\s.-]{6,14}\d(?!\d)""")

    fun find(text: String): List<Pair<IntRange, String>> {
        if (text.isEmpty()) return emptyList()
        val out = ArrayList<Pair<IntRange, String>>()
        fun free(r: IntRange) = out.none { it.first.first <= r.last && r.first <= it.first.last }
        val em = android.util.Patterns.EMAIL_ADDRESS.matcher(text)
        while (em.find()) { val r = em.start() until em.end(); if (free(r)) out += r to "mailto:" + text.substring(r) }
        WebLinks.find(text).forEach { (r, url) -> if (free(r)) out += r to url }
        phone.findAll(text).forEach { m -> if (free(m.range)) out += m.range to "tel:" + m.value.filter { it.isDigit() || it == '+' } }
        AddressRx.findAll(text).forEach { m -> if (free(m.range)) out += m.range to "geo:0,0?q=" + android.net.Uri.encode(m.value) }
        return out.sortedBy { it.first.first }
    }
}

/**
 * Finds web links in text, with or without https:// (texts often send "bby.us/abc" or "www.site.com").
 * Each comes back with where it sits in the text and an address a browser can open.
 */
object WebLinks {
    private val common = setOf("com", "net", "org", "io", "co", "us", "me", "app", "dev", "ly", "gg", "tv", "ai", "edu", "gov", "ca", "uk", "info", "biz", "link", "page", "store", "shop", "site")
    private val trail = charArrayOf('.', ',', ')', '!', '?', ';', ':', '"', '\'', ']', '>')

    fun find(text: String): List<Pair<IntRange, String>> {
        if (text.isEmpty()) return emptyList()
        val out = ArrayList<Pair<IntRange, String>>()
        val m = android.util.Patterns.WEB_URL.matcher(text)
        while (m.find()) {
            var start = m.start(); var end = m.end()
            // Part of an email address, not a link.
            if (start > 0 && (text[start - 1] == '@' || text[start - 1].isLetterOrDigit())) continue
            var v = text.substring(start, end)
            val trimmed = v.trimEnd(*trail)
            end -= v.length - trimmed.length
            v = trimmed
            if (v.isEmpty()) continue
            val lower = v.lowercase()
            val scheme = lower.startsWith("http://") || lower.startsWith("https://")
            if (!scheme && lower.contains("://")) continue
            val host = lower.removePrefix("http://").removePrefix("https://").substringBefore('/').substringBefore('?').substringBefore(':')
            val tld = host.substringAfterLast('.', "")
            val path = lower.removePrefix("http://").removePrefix("https://").contains('/')
            // Bare words with a dot ("ready.View") only count when they look like a real address.
            if (!scheme && !host.startsWith("www.") && !path && tld !in common) continue
            if (host.count { it == '.' } == 0) continue
            out += (start until end) to (if (scheme) v else "https://$v")
        }
        return out
    }
}

/** How far along each message's save is (0 to 1), by message, so its save button can fill to match. */
object Saves {
    val progress = androidx.compose.runtime.mutableStateMapOf<String, Float>()
    val done = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
    /** Photos already saved, whose dot has popped away; remembered so it stays gone. */
    private val gone = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
    private var loaded = false
    private fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        ctx.getSharedPreferences("saved_media", Context.MODE_PRIVATE).getStringSet("keys", emptySet())?.forEach { gone[it] = true }
    }
    fun isGone(ctx: Context, key: String): Boolean { load(ctx); return gone[key] == true }
    fun markGone(ctx: Context, key: String) {
        load(ctx); gone[key] = true
        val sp = ctx.getSharedPreferences("saved_media", Context.MODE_PRIVATE)
        // Keep the newest few thousand so it never grows without end.
        val all = (sp.getStringSet("keys", emptySet()).orEmpty() + key).toList().takeLast(4000).toSet()
        sp.edit().putStringSet("keys", all).apply()
    }
}

/** Saves a message's photos and videos (or a whole photo group), tracking real progress under [key]. */
suspend fun Repo.saveTracked(ctx: Context, key: String, refs: List<MediaRef>) {
    if (Saves.progress.containsKey(key)) return
    Saves.progress[key] = 0.02f
    val files = filesFor(refs) { Saves.progress[key] = maxOf(0.02f, it) }
    val ok = saveFiles(ctx, files, onProgress = { Saves.progress[key] = 0.35f + 0.65f * it.coerceIn(0f, 1f) }, quiet = true)
    if (ok > 0) { Saves.progress[key] = 1f; Saves.done[key] = true } else Saves.progress.remove(key)
}

/**
 * A link, number or address handed to whatever app opens it (TikTok, Instagram, your browser, Maps…),
 * in that app's own window. Without the new-task flag Android opens the other app inside Pyng, and
 * you're stuck in it.
 */
fun outside(uri: android.net.Uri): android.content.Intent =
    android.content.Intent(android.content.Intent.ACTION_VIEW, uri).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)

/** Links tapped in message text go through here too. */
class OutsideUriHandler(private val ctx: android.content.Context) : androidx.compose.ui.platform.UriHandler {
    override fun openUri(uri: String) {
        runCatching { ctx.startActivity(outside(android.net.Uri.parse(uri))) }
    }
}
