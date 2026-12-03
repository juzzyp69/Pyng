package com.jpetrydesign.pyng.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.data.Conv
import com.jpetrydesign.pyng.data.MediaRef
import com.jpetrydesign.pyng.data.Msg
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.Route
import com.jpetrydesign.pyng.ui.kit.Glow
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.PageTop
import com.jpetrydesign.pyng.ui.kit.Seg
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.glassSource
import com.jpetrydesign.pyng.ui.theme.LocalTok
import dev.chrisbanes.haze.HazeState
import java.io.File

/** Photos and videos in a chat, newest first. */
fun mediaOf(msgs: List<Msg>): List<Pair<Msg, MediaRef>> =
    msgs.flatMap { m -> m.media.filter { (it.isImage || it.isVideo) && !it.waiting }.map { m to it } }.asReversed()

fun linksOf(msgs: List<Msg>): List<Pair<Msg, String>> = msgs.mapNotNull { m -> detect(m.text).url?.let { m to it } }.asReversed()

fun filesOf(msgs: List<Msg>): List<Pair<Msg, MediaRef>> =
    msgs.flatMap { m -> m.media.filter { !it.isImage && !it.isVideo && !it.isAudio }.map { m to it } }.asReversed()

fun senderIn(c: Conv, m: Msg): String =
    if (m.fromMe) "You" else c.people.firstOrNull { it.id == m.participantId }?.short ?: m.sender.substringBefore(' ').ifBlank { "Them" }

/**
 * One photo or video, sharp. Photos fetch the full image as soon as the tile is on screen and show the
 * little preview only until it arrives; videos show their own first frame once the file is here.
 */
@Composable
fun MediaTile(m: Msg, ref: MediaRef, c: Conv, modifier: Modifier = Modifier, radius: Int = 12, onOpen: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val full = ref.localPath.ifEmpty { repo.media[ref.id].orEmpty() }
    val small = repo.media[ref.thumbId] ?: ref.previewPath
    // A video's own file draws its first frame; until it's here, Google's preview stands in.
    val show = when {
        ref.isVideo -> small.ifEmpty { full }
        else -> full.ifEmpty { small }
    }
    LaunchedEffect(ref.id, ref.thumbId) {
        if (ref.isImage && full.isEmpty()) repo.ensureMedia(ref, background = true)
        if (small.isEmpty()) repo.ensureMedia(ref, thumb = true)
    }
    var broken by remember(show) { mutableStateOf(false) }
    Box(modifier.clip(RoundedCornerShape(radius.dp)).background(t.tone).clickable(onClick = onOpen)) {
        Crossfade(show.takeIf { it.isNotEmpty() && !broken }, label = "tile") { p ->
            if (p != null) AsyncImage(
                coil.request.ImageRequest.Builder(LocalContext.current).data(File(p)).size(480).crossfade(false).build(),
                null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(), onError = { broken = true },
            )
            else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Ico(if (ref.isVideo) Icons.play else Icons.gallery, t.p.copy(alpha = 0.5f), 22.dp)
            }
        }
        if (ref.isVideo && show.isNotEmpty() && !broken) Box(Modifier.align(Alignment.Center).size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)), contentAlignment = Alignment.Center) {
            Ico(Icons.play, Color.White, 15.dp, 1f, fill = Color.White)
        }
        // Who sent it, in groups.
        if (c.group) T(
            senderIn(c, m), size = 10.5.sp, weight = FontWeight.SemiBold, color = Color.White, maxLines = 1,
            modifier = Modifier.align(Alignment.BottomStart).padding(5.dp).clip(RoundedCornerShape(9.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun LinkRow(c: Conv, m: Msg, url: String) {
    val t = LocalTok.current
    val ctx = LocalContext.current
    LaunchedEffect(url) { Links.load(url) }
    val meta = Links.cache[url]
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { runCatching { ctx.startActivity(com.jpetrydesign.pyng.ui.screens.outside(Uri.parse(url))) } }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(t.tone), contentAlignment = Alignment.Center) {
            if (meta?.image != null) AsyncImage(meta.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Ico(Icons.link, t.p, 18.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            T(meta?.title?.ifBlank { null } ?: url.removePrefix("https://").removePrefix("http://"), size = 14.sp, weight = FontWeight.SemiBold, maxLines = 1)
            T(meta?.host ?: runCatching { java.net.URL(url).host.removePrefix("www.") }.getOrDefault(""), size = 12.sp, color = t.soft, maxLines = 1)
            T((if (c.group || m.fromMe) "Sent by ${senderIn(c, m)} · " else "") + whenText(m.ts), size = 11.5.sp, color = t.faint, maxLines = 1)
        }
    }
}

@Composable
fun FileRow(c: Conv, m: Msg, ref: MediaRef, onOpen: () -> Unit) {
    val t = LocalTok.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen).padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.file, t.p, 18.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            T(ref.name.ifBlank { "Attachment" }, size = 14.sp, weight = FontWeight.SemiBold, maxLines = 1)
            T(sizeText(ref.size) + " · " + (if (c.group || m.fromMe) "Sent by ${senderIn(c, m)} · " else "") + whenText(m.ts), size = 12.sp, color = t.soft, maxLines = 1)
        }
    }
}

private val monthFmt = java.text.SimpleDateFormat("MMMM", java.util.Locale.getDefault())
private val monthYearFmt = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault())

private fun monthOf(ts: Long): String {
    val now = java.util.Calendar.getInstance()
    val then = java.util.Calendar.getInstance().apply { timeInMillis = ts }
    return if (now.get(java.util.Calendar.YEAR) == then.get(java.util.Calendar.YEAR)) monthFmt.format(java.util.Date(ts)) else monthYearFmt.format(java.util.Date(ts))
}

/**
 * Everything shared in a chat: photos and videos by month, links and files. It keeps reaching
 * further back in the chat as you scroll, until it reaches the start.
 */
@Composable
fun ChatMediaScreen(nav: Nav, convId: String, start: String) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val c = repo.convs[convId]
    BackHandler { nav.back() }
    if (c == null) { LaunchedEffect(Unit) { nav.back() }; return }
    // Someone with more than one number: everything from all of them.
    val ids = repo.joins.groupOf(convId)
    LaunchedEffect(convId) { ids.forEach { if (repo.msgs[it] == null) repo.loadMessages(it) } }
    val msgs = if (ids.size > 1) ids.flatMap { id -> val cut = repo.joins.cutOf(id); repo.msgs[id].orEmpty().filter { cut == 0L || it.ts <= cut } }.sortedBy { it.ts } else repo.msgs[convId].orEmpty()
    var tab by remember { mutableStateOf(start) }
    val media = remember(msgs) { mediaOf(msgs) }
    val links = remember(msgs) { linksOf(msgs) }
    val files = remember(msgs) { filesOf(msgs) }
    var viewing by remember { mutableStateOf<Pair<String, String>?>(null) }
    var forward by remember { mutableStateOf<Msg?>(null) }
    val haze = remember { HazeState() }
    var barH by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val top = if (barH > 0) with(density) { barH.toDp() } else WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val more = ids.any { repo.hasMore[it] != false }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassSource(haze)) {
            Glow()
            LazyVerticalGrid(
                GridCells.Fixed(3), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = top + 10.dp, bottom = bottom + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                item("tabs", span = { GridItemSpan(3) }) {
                    Seg(listOf("Media", "Links", "Files"), tab, { tab = it }, Modifier.padding(bottom = 8.dp))
                }
                when (tab) {
                    "Media" -> {
                        var lastMonth = ""
                        media.forEachIndexed { i, (m, ref) ->
                            val mo = monthOf(m.ts)
                            if (mo != lastMonth) {
                                lastMonth = mo
                                item("h:$mo", span = { GridItemSpan(3) }) {
                                    T(mo, size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp, top = if (i == 0) 2.dp else 14.dp, bottom = 6.dp))
                                }
                            }
                            item("m:" + m.key + ref.id + i, contentType = "tile") {
                                MediaTile(m, ref, c, Modifier.fillMaxWidth().aspectRatio(1f), radius = 8) { viewing = m.key to ref.id }
                            }
                        }
                        if (media.isEmpty() && !more) item("none", span = { GridItemSpan(3) }) { Empty("No photos or videos yet") }
                    }
                    "Links" -> {
                        items(links.size, key = { "l$it" }, span = { GridItemSpan(3) }) { i -> links[i].let { (m, u) -> LinkRow(c, m, u) } }
                        if (links.isEmpty() && !more) item("none", span = { GridItemSpan(3) }) { Empty("No links yet") }
                    }
                    else -> {
                        items(files.size, key = { "f$it" }, span = { GridItemSpan(3) }) { i ->
                            val (m, ref) = files[i]
                            val ctx = LocalContext.current
                            FileRow(c, m, ref) { openMedia(ctx, repo, nav, ref) }
                        }
                        if (files.isEmpty() && !more) item("none", span = { GridItemSpan(3) }) { Empty("No files yet") }
                    }
                }
                // Reaching the bottom asks for the chat's earlier messages, page after page.
                if (more) item("older", span = { GridItemSpan(3) }) { Older(repo, ids.filter { repo.hasMore[it] != false }, msgs.size) }
            }
        }
        PageTop("Shared in this chat", { nav.back() }, sub = c.title, haze = haze, modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { barH = it.height })
        ForwardSheet(forward) { target, m ->
            forward = null
            if (target != null) {
                val f = m.media.firstOrNull()?.let { ref -> ref.localPath.ifEmpty { repo.media[ref.id].orEmpty() } to ref }
                if (f != null && f.first.isNotEmpty()) { repo.send(target, m.text, attachments = listOf(com.jpetrydesign.pyng.data.Pending(f.first, f.second.mime, f.second.name))); repo.toast("Forwarded") }
                else repo.toast("Open the photo once to download it, then forward")
            }
        }
        PhotoViewer(viewing, media, c, c.me?.id.orEmpty(),
            onClose = { viewing = null },
            onReply = { m -> viewing = null; nav.go(Route.Thread(convId, highlight = m.id)) },
            onReact = { m, e -> repo.react(m, e) },
            onDelete = { m -> repo.confirm("Delete message?", "It'll be deleted from Google Messages on your phone too. The other person still has their copy.") { viewing = null; repo.deleteMessages(listOf(m)); repo.toast("Message deleted") } },
            onForward = { viewing = null; forward = it },
            showInChat = { m -> viewing = null; nav.go(Route.Thread(convId, highlight = m.id)) })
    }
}

@Composable
private fun Empty(text: String) {
    T(text, size = 14.sp, color = LocalTok.current.soft, modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
}

@Composable
private fun Older(repo: Repo, ids: List<String>, count: Int) {
    val t = LocalTok.current
    val failed = ids.any { repo.olderFailed[it] == true }
    LaunchedEffect(count, failed) { if (!failed) ids.forEach { repo.loadMessages(it, older = true) } }
    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
        if (failed) T("Load earlier", size = 14.sp, weight = FontWeight.SemiBold, color = t.p,
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { ids.forEach { repo.loadMessages(it, older = true) } }.padding(horizontal = 14.dp, vertical = 8.dp))
        else androidx.compose.material3.CircularProgressIndicator(color = t.soft, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
    }
}
