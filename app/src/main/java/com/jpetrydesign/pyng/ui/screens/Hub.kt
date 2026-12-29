package com.jpetrydesign.pyng.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.data.Conv
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.Geist
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.hex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

// ---------- who reached out: people as floating bubbles ----------

/** Three dots that take turns hopping, in a small bubble. */
@Composable
private fun TypingDots(ink: Color, dot: Dp = 6.dp) {
    val tr = rememberInfiniteTransition(label = "dots")
    val motion = LocalMotion.current && "float" !in com.jpetrydesign.pyng.ui.kit.DebugFlags.off
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { i ->
            val k = if (motion) tr.animateFloat(0f, 1f, infiniteRepeatable(tween(420, delayMillis = 260, easing = FastOutSlowInEasing), RepeatMode.Reverse, androidx.compose.animation.core.StartOffset(i * 140)), label = "d$i") else null
            Box(Modifier.graphicsLayer { val v = k?.value ?: 0.5f; translationY = -v * 4.dp.toPx(); alpha = 0.45f + 0.55f * v }.size(dot).clip(CircleShape).background(ink))
        }
    }
}

@Composable
private fun Count(n: Int, modifier: Modifier = Modifier) {
    val t = LocalTok.current
    Box(modifier.heightIn(min = 24.dp).widthIn(min = 24.dp).clip(RoundedCornerShape(12.dp)).background(t.ink).padding(horizontal = 7.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
        T(if (n > 99) "99+" else "$n", size = 13.sp, weight = FontWeight.Bold, color = if (t.dark) Color(0xFF1A1E34) else Color.White, maxLines = 1)
    }
}

/** Where each bubble floats: center across (0–1), center down, and size. The first is always the biggest. */
private class Spot(val x: Float, val y: Int, val d: Int)
private fun spotsFor(n: Int): Pair<Int, List<Spot>> = when {
    n <= 1 -> 226 to listOf(Spot(0.20f, 128, 112))
    n == 2 -> 238 to listOf(Spot(0.20f, 132, 112), Spot(0.74f, 164, 82))
    n == 3 -> 276 to listOf(Spot(0.20f, 132, 112), Spot(0.80f, 142, 74), Spot(0.52f, 196, 78))
    n == 4 -> 304 to listOf(Spot(0.20f, 132, 112), Spot(0.82f, 128, 72), Spot(0.51f, 193, 78), Spot(0.80f, 236, 60))
    else -> 304 to listOf(Spot(0.20f, 132, 112), Spot(0.82f, 128, 72), Spot(0.51f, 193, 78), Spot(0.80f, 236, 60), Spot(0.19f, 252, 46))
}

/** Someone in the card: their chat, how many messages are waiting, and whether they're typing now. */
internal class Reacher(val conv: Conv, val count: Int, val typing: Boolean)

/** People first by how much is waiting, then by who wrote last. Anyone typing joins in, even with nothing unread. */
internal fun reachers(repo: Repo, missed: List<Missed>, now: Long): List<Reacher> {
    val live = repo.typing.filterValues { it > now }.keys
    val list = missed.filter { !automated(it.conv, it.conv.preview) }.sortedWith(compareByDescending<Missed> { it.count.coerceAtMost(12) }.thenByDescending { it.conv.ts })
        .map { Reacher(it.conv, it.count, it.conv.id in live) }
    val have = list.map { it.conv.id }.toSet()
    return list + live.filter { it !in have }.mapNotNull { repo.convs[it] }.filter { it.status == "active" }.map { Reacher(it, 0, true) }
}

@Composable
internal fun ReachCard(people: List<Reacher>, look: TodayLook, nav: Nav, modifier: Modifier, companies: Boolean, startOpen: Boolean = false, onAll: () -> Unit) {
    var openId by remember { mutableStateOf(if (startOpen) people.firstOrNull()?.conv?.id else null) }
    val open = people.firstOrNull { it.conv.id == openId }
    val motion = LocalMotion.current
    TodayCard(look, modifier, radius = 32) {
        AnimatedContent(
            if (people.isEmpty()) "" else open?.conv?.id ?: "all",
            transitionSpec = {
                val e = if (motion) fadeIn(tween(200, 60)) + scaleIn(spring(0.78f, 420f), initialScale = 0.92f) else fadeIn(tween(120))
                val x = if (motion) fadeOut(tween(120)) + scaleOut(tween(160), targetScale = 0.97f) else fadeOut(tween(90))
                (e togetherWith x) using SizeTransform(clip = false) { _, _ -> spring(0.82f, 420f) }
            }, label = "reach",
        ) { id ->
            when (id) {
                "" -> Quiet(companies)
                "all" -> Bubbles(people, onAll) { openId = it }
                else -> people.firstOrNull { it.conv.id == id }?.let { r ->
                    OpenPerson(r, people, nav, onPick = { openId = it }) { openId = null }
                } ?: Spacer(Modifier.fillMaxWidth().height(1.dp))
            }
        }
    }
}

@Composable
private fun Bubbles(people: List<Reacher>, onAll: () -> Unit, onOpen: (String) -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val motion = LocalMotion.current && "float" !in com.jpetrydesign.pyng.ui.kit.DebugFlags.off
    val (h, spots) = spotsFor(people.size)
    val tr = rememberInfiniteTransition(label = "float")
    Box(Modifier.fillMaxWidth().height(h.dp)) {
        Box(Modifier.padding(start = 18.dp, end = 12.dp, top = 14.dp)) {
            val unread = people.any { it.count > 0 }
            CardLabel("Who reached out", if (unread) (if (people.size > spots.size) "See all ${people.size}" else "See all") else null, onAll)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth
            people.take(spots.size).forEachIndexed { i, r ->
                val s = spots[i]
                val left = (w * s.x - (s.d / 2).dp).coerceIn(10.dp, w - s.d.dp - 10.dp)
                // Each bubble drifts a few points at its own pace. Only its layer moves, so nothing is laid out again.
                val k = if (motion) tr.animateFloat(0f, 1f, infiniteRepeatable(tween(2700 + i * 420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f$i") else null
                val dx = listOf(4, -5, 4, 3, -3)[i]; val dy = listOf(-6, 5, 7, -6, 5)[i]
                val drift = Modifier.graphicsLayer { val v = k?.value ?: 0f; translationX = dx * v * density; translationY = dy * v * density }
                Box(Modifier.offset(x = left, y = (s.y - s.d / 2).dp).then(drift).size(s.d.dp)) {
                    Box(Modifier.shadow(6.dp, CircleShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.14f)).clip(CircleShape).press(0.93f) { onOpen(r.conv.id) }) {
                        WhoAvatar(whoOf(r.conv, repo, t), s.d.dp, (s.d * 0.32f).sp)
                    }
                    if (r.typing) Box(Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-10).dp).clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 6.dp)).background(t.plusFlat).padding(horizontal = 11.dp, vertical = 10.dp)) { TypingDots(t.plusInk) }
                    else if (r.count > 0) Count(r.count, if (s.d > 100) Modifier.align(Alignment.BottomEnd).offset((-2).dp, (-2).dp) else Modifier.align(Alignment.TopEnd).offset(if (s.d < 50) 11.dp else 5.dp, if (s.d < 50) (-8).dp else 0.dp))
                }
                // The name sits still under the drifting bubble.
                Box(Modifier.offset(x = left - 24.dp, y = (s.y + s.d / 2 + 6).dp).width(s.d.dp + 48.dp), contentAlignment = Alignment.Center) {
                    T(if (r.conv.group) r.conv.title else r.conv.shortTitle, size = 13.5.sp, weight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            // What the first person said, from their bubble.
            val first = people.firstOrNull()
            if (first != null && first.count > 0 && !first.typing) {
                val s = spots[0]
                val x = w * s.x + (s.d / 2 - 14).dp
                val next = if (spots.size > 1) w * spots[1].x - (spots[1].d / 2).dp - 4.dp else w - 14.dp
                val text = repo.previewOf(first.conv).ifBlank { "Sent something" }
                Box(
                    Modifier.offset(x = x, y = if (spots.size == 1) 86.dp else 62.dp).widthIn(max = (next - x).coerceIn(110.dp, 300.dp))
                        .clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 7.dp)).background(t.ink).clickable { onOpen(first.conv.id) }.padding(horizontal = 14.dp, vertical = 10.dp),
                ) { T(text, size = 14.sp, weight = FontWeight.Medium, lineHeight = 18.sp, color = if (t.dark) Color(0xFF1A1E34) else Color.White, maxLines = if (spots.size == 1) 3 else 2) }
            }
        }
    }
}

/** One person opened in place: their latest messages, quick replies and a reply box. Swipe sideways for the next person. */
@Composable
private fun OpenPerson(r: Reacher, people: List<Reacher>, nav: Nav, onPick: (String) -> Unit, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = r.conv
    val dx = remember { Animatable(0f) }
    LaunchedEffect(c.id) { if (repo.msgs[c.id].isNullOrEmpty()) repo.loadMessages(c.id) }
    val at = people.indexOfFirst { it.conv.id == c.id }
    val chip = t.ink.copy(alpha = if (t.dark) 0.14f else 0.07f)
    fun next(): String? = people.getOrNull(at + 1)?.conv?.id ?: people.firstOrNull { it.conv.id != c.id }?.conv?.id
    fun sent() { repo.markRead(c.id); repo.toast("Sent to ${c.shortTitle}"); onClose() }
    Column(
        Modifier.fillMaxWidth().graphicsLayer { translationX = dx.value; alpha = 1f - (kotlin.math.abs(dx.value) / size.width).coerceIn(0f, 0.5f) }
            .pointerInput(c.id, people.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val far = kotlin.math.abs(dx.value) > size.width * 0.18f
                        val to = if (dx.value < 0) people.getOrNull(at + 1) else people.getOrNull(at - 1)
                        if (far && to != null) onPick(to.conv.id)
                        scope.launch { dx.animateTo(0f, spring(0.7f, 500f)) }
                    },
                    onDragCancel = { scope.launch { dx.animateTo(0f, spring(0.7f, 500f)) } },
                ) { ch, d -> ch.consume(); scope.launch { dx.snapTo(dx.value + d * 0.6f) } }
            }.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).press(0.94f) { nav.openChat(c.id) }) { WhoAvatar(whoOf(c, repo, t), 58.dp, 19.sp) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                T(if (c.group) c.title else c.shortTitle, size = 20.sp, weight = FontWeight.Bold, letterSpacing = (-0.4).sp, maxLines = 1)
                T(if (r.typing) "Typing…" else if (r.count > 0) "${r.count} new · ${listTime(c.ts)}" else listTime(c.ts), size = 13.5.sp, color = t.soft, maxLines = 1)
            }
            @Composable fun round(icon: String, go: () -> Unit) = Box(Modifier.size(42.dp).clip(CircleShape).background(chip).press(0.9f, go), contentAlignment = Alignment.Center) { Ico(icon, t.ink, 18.dp, 2f) }
            round(Icons.message) { nav.openChat(c.id) }
            Spacer(Modifier.width(8.dp))
            round(Icons.close, onClose)
        }
        // Everything new from them (up to four), or the last few if you're caught up.
        val all = (repo.msgs[c.id] ?: emptyList()).filter { it.visible && !it.isSys }
        val list = all.takeLast(r.count.coerceIn(2, 4))
        var reactOn by remember { mutableStateOf<String?>(null) }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (list.isEmpty()) T(repo.previewOf(c), size = 15.5.sp, lineHeight = 21.sp, maxLines = 6, modifier = Modifier.clip(RoundedCornerShape(22.dp)).background(chip).padding(horizontal = 16.dp, vertical = 10.dp))
            list.forEachIndexed { i, m ->
                Column(Modifier.align(if (m.fromMe) Alignment.End else Alignment.Start)) {
                    val pic = m.media.firstOrNull { it.isImage || it.isVideo }
                    if (pic != null) MediaTile(m, pic, c.copy(group = false), Modifier.size(168.dp, 118.dp), radius = 20) { openMedia(ctx, repo, nav, pic) }
                    if (m.text.isNotBlank() || pic == null) T(
                        if (m.text.isNotBlank()) m.text else msgPreview(m), size = 15.5.sp, lineHeight = 21.sp, color = if (m.fromMe) t.outInk else t.ink, maxLines = 6,
                        modifier = Modifier.padding(top = if (pic != null) 5.dp else 0.dp).widthIn(max = 300.dp).clip(if (i == list.lastIndex && !m.fromMe) RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp) else RoundedCornerShape(22.dp))
                            .background(if (m.fromMe) Brush.verticalGradient(listOf(t.outTop, t.outBottom)) else SolidColor(chip))
                            .pointerInput(m.key) { detectTapGestures(onLongPress = { reactOn = if (reactOn == m.key) null else m.key }, onTap = { reactOn = null }) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    AnimatedVisibility(reactOn == m.key) {
                        Row(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(20.dp)).background(chip).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            listOf("❤️", "😂", "👍", "😮", "😢", "🙏").forEach { e -> T(e, size = 20.sp, modifier = Modifier.clip(CircleShape).clickable { repo.react(m, e); reactOn = null }.padding(6.dp)) }
                        }
                    }
                }
            }
        }
        val last = all.lastOrNull { !it.fromMe }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            quickReplies(last?.text ?: c.preview).forEach { q -> Chip(q, chip) { repo.send(c.id, q); sent() } }
            if (last != null) listOf("❤️", "😂").forEach { e -> Chip(e, chip) { repo.react(last, e); repo.markRead(c.id); onClose() } }
        }
        var text by remember(c.id) { mutableStateOf("") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).background(chip).padding(horizontal = 17.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) T("Message ${if (c.group) c.title else c.shortTitle}", size = 15.sp, color = t.soft, maxLines = 1)
                BasicTextField(text, { text = it }, textStyle = TextStyle(fontFamily = Geist, fontSize = 15.sp, color = t.ink), cursorBrush = SolidColor(t.ink), maxLines = 4, modifier = Modifier.fillMaxWidth())
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(if (text.isBlank()) chip else t.plusFlat).press(0.9f) { if (text.isNotBlank()) { repo.send(c.id, text.trim()); sent() } }, contentAlignment = Alignment.Center) {
                Ico("M12 19V6M6 11l6-6 6 6", if (text.isBlank()) t.faint else t.plusInk, 19.dp, 2.2f)
            }
        }
        // Everyone else waits below; tap a face to switch.
        val rest = people.filter { it.conv.id != c.id }
        if (rest.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp, start = 2.dp, end = 10.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            rest.forEach { o ->
                Box {
                    Box(Modifier.clip(CircleShape).press(0.92f) { onPick(o.conv.id) }) { WhoAvatar(whoOf(o.conv, repo, t), 46.dp) }
                    if (o.typing) Box(Modifier.align(Alignment.TopEnd).offset(10.dp, (-6).dp).clip(RoundedCornerShape(10.dp)).background(t.plusFlat).padding(horizontal = 7.dp, vertical = 6.dp)) { TypingDots(t.plusInk, 4.dp) }
                    else if (o.count > 0) Count(o.count, Modifier.align(Alignment.TopEnd).offset(8.dp, (-6).dp).graphicsLayer { scaleX = 0.84f; scaleY = 0.84f })
                }
            }
        }
    }
}

internal fun quickReplies(text: String): List<String> = if (text.trim().endsWith("?")) listOf("Yes!", "Let me check", "Not sure 🤔") else listOf("Sounds good!", "Haha yes", "On it 👍")

@Composable
private fun Chip(text: String, bg: Color, ink: Color = LocalTok.current.ink, onClick: () -> Unit) =
    Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(bg).press(0.94f, onClick).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) { T(text, size = 14.sp, weight = FontWeight.SemiBold, color = ink, maxLines = 1) }

/** Nothing waiting: the little character naps. */
@Composable
private fun Quiet(companies: Boolean) {
    val t = LocalTok.current
    val motion = LocalMotion.current
    Column(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Buddy(132.dp, asleep = true)
            if (motion) {
                val tr = rememberInfiniteTransition(label = "zz")
                repeat(3) { i ->
                    val k by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = androidx.compose.animation.core.LinearEasing), initialStartOffset = androidx.compose.animation.core.StartOffset(i * 1200)), label = "z$i")
                    T("z", size = (16 + i * 3).sp, weight = FontWeight.Bold, color = t.ink, modifier = Modifier.align(Alignment.TopEnd).graphicsLayer {
                        translationX = (6f + 14f * k) * density; translationY = (18f - 34f * k) * density
                        alpha = (if (k < 0.3f) k / 0.3f else (1f - k) / 0.7f) * 0.75f
                    })
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        T(if (companies) "Nothing new from people" else "You’re all caught up", size = 20.sp, weight = FontWeight.Bold, letterSpacing = (-0.5).sp)
    }
}

// ---------- photos people sent, as a slow slideshow ----------

@Composable
internal fun PhotoShow(list: List<SharedPhoto>, look: TodayLook, nav: Nav, modifier: Modifier, onAll: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    val shots = list.take(6)
    var i by remember { mutableIntStateOf(0) }
    if (i >= shots.size) i = 0
    val motion = LocalMotion.current
    LaunchedEffect(shots.size, i) { if (shots.size > 1 && motion) { delay(5200); i = (i + 1) % shots.size } }
    val cur = shots.getOrNull(i) ?: return
    if ("show" in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) { Box(modifier); return }
    fun pathOf(s: SharedPhoto) = s.ref.localPath.ifEmpty { repo.media[s.ref.id].orEmpty() }.ifEmpty { repo.media[s.ref.thumbId].orEmpty() }.ifEmpty { s.ref.previewPath }
    LaunchedEffect(shots.map { it.ref.id }) { shots.forEach { s -> if (s.ref.localPath.isEmpty() && repo.media[s.ref.id].isNullOrEmpty()) repo.ensureMedia(s.ref, background = true) } }
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(look.card).clickable { openMedia(ctx, repo, nav, cur.ref) }) {
        Crossfade(cur, animationSpec = tween(if (motion) 900 else 150), label = "show") { s ->
            val path = pathOf(s)
            // Each photo eases in a touch while it's up.
            val z = remember { Animatable(1f) }
            LaunchedEffect(Unit) { if (motion) z.animateTo(1.07f, tween(6200)) }
            if (path.isNotEmpty()) AsyncImage(
                coil.request.ImageRequest.Builder(ctx).data(File(path)).size(900).build(), null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = z.value; scaleY = z.value },
            ) else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Ico(Icons.gallery, t.soft, 26.dp) }
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.22f), 0.26f to Color.Transparent, 0.52f to Color.Transparent, 1f to Color(0xFF050814).copy(alpha = 0.62f))))
        if (shots.size > 1) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            shots.indices.forEach { k -> Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = if (k == i) 0.95f else 0.38f))) }
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val who = if (cur.conv.group) cur.conv.people.firstOrNull { it.id == cur.msg.participantId }?.let { personWho(it, repo, t) } else null
            WhoAvatar(who ?: whoOf(cur.conv, repo, t), 32.dp)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(onClick = onAll)) {
                T(if (cur.conv.group) cur.msg.senderFirst.ifBlank { cur.conv.title } else cur.conv.shortTitle, size = 14.5.sp, weight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                T("${list.size} photo" + if (list.size > 1) "s" else "", size = 12.5.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            }
            val loved = cur.msg.reactions.any { it.emoji == "❤️" && (repo.convs[cur.msg.convId]?.me?.id ?: "me") in it.by }
            val pop = remember { Animatable(1f) }
            val scope = rememberCoroutineScope()
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).clickable {
                    // The message as it is now, so a second tap takes the heart back.
                    val m = repo.msgs[cur.msg.convId]?.firstOrNull { it.key == cur.msg.key } ?: cur.msg
                    repo.react(m, "❤️"); if (motion) scope.launch { pop.snapTo(0.7f); pop.animateTo(1f, spring(0.4f, 500f)) }
                }.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                contentAlignment = Alignment.Center,
            ) { Ico(Icons.heart, if (loved) hex("#FF6B88") else Color.White, 19.dp, 2f, fill = if (loved) hex("#FF6B88") else null) }
        }
    }
}

// ---------- small tiles: a code to copy, and a countdown ----------

@Composable
internal fun CodeTile(c: Code, look: TodayLook, modifier: Modifier) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val clip = LocalClipboardManager.current
    TodayCard(look, modifier, onClick = { clip.setText(AnnotatedString(c.code)); repo.toast("Copied") }) {
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 13.dp, top = 13.dp, bottom = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            T(if (c.conv.name.any { it.isLetter() }) "Code · ${c.conv.name}" else "Code", size = 13.sp, weight = FontWeight.SemiBold, color = t.soft, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(if (c.code.length == 6) c.code.chunked(3).joinToString(" ") else c.code, size = 22.sp, weight = FontWeight.Bold, letterSpacing = 0.6.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Box(Modifier.size(36.dp).clip(CircleShape).background(t.plusFlat), contentAlignment = Alignment.Center) { Ico(Icons.copy, t.plusInk, 17.dp) }
            }
        }
    }
}

/** The next big day (a birthday, a holiday or a date you saved), counted down. */
internal fun nextBigDay(list: List<Upcoming>): Upcoming? = list.firstOrNull { it.kind == "bday" || it.kind == "saved" } ?: list.firstOrNull { it.kind == "holiday" }

@Composable
internal fun CountTile(u: Upcoming, look: TodayLook, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTok.current
    TodayCard(look, modifier, onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 13.dp, bottom = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            T(u.title, size = 13.sp, weight = FontWeight.SemiBold, color = t.soft, maxLines = 1)
            val n = daysTo(u.day)
            if (n <= 1) T(if (n <= 0) "Today" else "Tomorrow", size = 22.sp, weight = FontWeight.Bold, letterSpacing = (-0.5).sp, maxLines = 1)
            else Row(verticalAlignment = Alignment.Bottom) {
                T("$n", size = 27.sp, weight = FontWeight.Bold, letterSpacing = (-0.8).sp)
                Spacer(Modifier.width(6.dp))
                T("days", size = 15.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

// ---------- waiting on you: questions you've read but haven't answered ----------

internal class Ask(val conv: Conv, val text: String) { val id get() = "ask|${conv.id}|${conv.ts}" }

internal fun waitingOn(repo: Repo, missed: List<Missed>, now: Long): List<Ask> {
    val p = repo.prefs.state
    val new = missed.map { it.conv.id }.toSet()
    val gone = p.lines("todayDismissed").toSet()
    val trashed = repo.trashedChats()
    return repo.convs.values.filter { c ->
        c.status == "active" && c.known && !c.fromMe && c.id !in new && !p.isMuted(c.id) && c.id !in trashed && now - c.ts < 10 * 86_400_000L &&
            repo.previewOf(c).trim().endsWith("?") && !automated(c, c.preview) && !isSnoozed(p, c)
    }.map { Ask(it, repo.previewOf(it).trim()) }.filter { it.id !in gone }.sortedByDescending { it.conv.ts }
}

@Composable
internal fun WaitingCard(list: List<Ask>, look: TodayLook, nav: Nav, modifier: Modifier) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val chip = t.ink.copy(alpha = if (t.dark) 0.14f else 0.07f)
    TodayCard(look, modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardLabel("Waiting on you")
            list.take(2).forEachIndexed { i, a ->
                SwipeRow("Done", Icons.check, { dismissUpcoming(repo, a.id) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Box(Modifier.clip(CircleShape).press(0.93f) { nav.openChat(a.conv.id) }) { WhoAvatar(whoOf(a.conv, repo, t), 38.dp) }
                            Spacer(Modifier.width(10.dp))
                            T(a.text, size = 15.5.sp, lineHeight = 21.sp, maxLines = 3, modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp)).background(chip).clickable { nav.openChat(a.conv.id) }.padding(horizontal = 16.dp, vertical = 10.dp))
                        }
                        // Quick answers for the newest one; tap an older one to open it.
                        if (i == 0) Row(Modifier.padding(start = 48.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("Yes!", "Let me check").forEach { q -> Chip(q, chip) { repo.send(a.conv.id, q); repo.toast("Sent to ${a.conv.shortTitle}") } }
                            Box(Modifier.size(36.dp).clip(CircleShape).background(chip).press(0.9f) { nav.openChat(a.conv.id) }, contentAlignment = Alignment.Center) { Ico(Icons.message, t.ink, 16.dp, 2f) }
                        }
                    }
                }
            }
        }
    }
}

// ---------- companies: deals, orders and everything else ----------

/** One text from a company, sorted: a deal (with its code and when it ends), an order (how far along), or an update. */
internal class Biz(val conv: Conv, val brand: String, val kind: String, val head: String, val sub: String, val code: String = "", val step: Int = 0, val url: String = "", val new: Boolean = false, val soon: Boolean = false, val text: String = "")

private val BrandRx = Regex("^\\s*\\[?([A-Z0-9][\\w&'’. -]{1,22}?)\\]?\\s*[:|]\\s")
private val OffRx = Regex("(?i)\\b(?:up to )?(\\d{1,2})\\s?% off|\\$(\\d{1,3}) off|\\b(free shipping|free delivery|buy one,? get one|bogo)\\b")
private val EndsRx = Regex("(?i)\\b(ends? (?:tonight|today|tomorrow|soon|sunday|monday|tuesday|wednesday|thursday|friday|saturday)|today only|tonight only|last day|last chance|final hours|(?:until|thru|through|expires|exp\\.?) (?:midnight|tonight|today|tomorrow|sunday|monday|tuesday|wednesday|thursday|friday|saturday|\\d{1,2}/\\d{1,2}))\\b")
private val PromoRx = Regex("(?:(?i:code|promo|use|enter)):?\\s+[\"“']?([A-Z][A-Z0-9]{3,13})\\b")

internal fun companyTexts(repo: Repo, now: Long): List<Biz> {
    val p = repo.prefs.state
    val trashed = repo.trashedChats()
    val gone = p.lines("todayDismissed").toSet()
    return repo.convs.values.filter { c ->
        c.status == "active" && !c.fromMe && !c.group && c.id !in trashed && !p.isMuted(c.id) && now - c.ts < 3 * 86_400_000L && "biz|${c.id}|${c.ts}" !in gone && automated(c, repo.previewOf(c))
    }.sortedByDescending { it.ts }.mapNotNull { c ->
        val text = repo.msgs[c.id]?.lastOrNull { !it.fromMe && it.visible && !it.isSys && it.text.isNotBlank() }?.text ?: repo.previewOf(c)
        // A fresh code has its own tile, and anything that looks like a scam stays out.
        val code = detect(text).code
        if (text.isBlank() || (code != null && now - c.ts < 10 * 60_000L) || spamCheck(c, text) != null) return@mapNotNull null
        val brand = (if (c.known || c.name.any { it.isLetter() }) c.shortTitle.let { if (it.any(Char::isLetter)) c.title else "" } else "").ifBlank { BrandRx.find(text)?.groupValues?.get(1)?.trim().orEmpty() }.ifBlank { c.number.ifBlank { c.title } }
        val new = c.unread || c.id in p.markedUnread
        val low = text.lowercase()
        val url = detect(text).url.orEmpty()
        val body = text.replace(BrandRx, "").trim()
        fun biz(kind: String, head: String, sub: String, code: String = "", step: Int = 0, soon: Boolean = false) = Biz(c, brand, kind, head, sub, code, step, url, new, soon, body)
        if (code != null) return@mapNotNull biz("update", brand, body)
        val order = when {
            "out for delivery" in low || Regex("arriv\\w* today|delivered by today|delivery today").containsMatchIn(low) -> biz("order", "Arriving today", brand, step = 3)
            Regex("(has been|was|were|is) delivered|\\bdelivered\\b").containsMatchIn(low) && "will be" !in low -> biz("order", "Delivered", brand, step = 4)
            Regex("ready (for|to) (pick ?up|collect)").containsMatchIn(low) -> biz("order", "Ready for pickup", brand, step = 4)
            Regex("arriv\\w* tomorrow").containsMatchIn(low) -> biz("order", "Arriving tomorrow", brand, step = 2)
            Regex("has shipped|on (its|the) way|order shipped|in transit").containsMatchIn(low) -> biz("order", "On the way", brand, step = 2)
            Regex("order (is )?(confirmed|received|placed)|thanks for your order").containsMatchIn(low) -> biz("order", "Order confirmed", brand, step = 1)
            else -> null
        }
        order ?: OffRx.find(text)?.let { m ->
            val head = when { m.groupValues[1].isNotEmpty() -> "${m.groupValues[1]}% off"; m.groupValues[2].isNotEmpty() -> "$${m.groupValues[2]} off"; else -> m.groupValues[3].lowercase().replaceFirstChar { it.uppercase() }.let { if (it.startsWith("Bogo") || it.startsWith("Buy")) "Buy one, get one" else it } }
            val e = EndsRx.find(text)?.value.orEmpty()
            val ends = e.lowercase().replaceFirstChar { it.uppercase() }.replace(Regex("^(Thru|Through)"), "Until").replace(Regex("(sun|mon|tues|wednes|thurs|fri|satur)day")) { d -> d.value.replaceFirstChar { it.uppercase() } }
            biz("deal", head, ends.ifBlank { listTime(c.ts) }, PromoRx.find(text)?.groupValues?.get(1).orEmpty(), soon = Regex("(?i)tonight|today|last|final|midnight").containsMatchIn(e))
        } ?: biz("update", brand, body)
    }
}

private val BRANDS = listOf("#E8A25C" to "#B8612A", "#6FA58E" to "#35664F", "#9C86D8" to "#5D469E", "#5E83C9" to "#2F4F92", "#D9788F" to "#93364F", "#5FA9B5" to "#2B6470")
private fun brandColors(name: String) = BRANDS[Math.floorMod(name.lowercase().hashCode(), BRANDS.size)].let { hex(it.first) to hex(it.second) }

/** Companies get a rounded square with their first letter, so they never look like people. */
@Composable
internal fun BrandMark(b: Biz, size: Dp) {
    val (x, y) = brandColors(b.brand)
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(Brush.linearGradient(listOf(x, y))), contentAlignment = Alignment.Center) {
        T(b.brand.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#", size = (size.value * 0.42f).sp, weight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
internal fun CompaniesCard(list: List<Biz>, look: TodayLook, modifier: Modifier, onOpen: (String) -> Unit) {
    val t = LocalTok.current
    val deals = list.filter { it.kind == "deal" }; val orders = list.filter { it.kind == "order" }; val other = list.filter { it.kind == "update" }
    TodayCard(look, modifier, onClick = { onOpen("") }) {
        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            val n = list.count { it.new }
            Box(Modifier.padding(horizontal = 16.dp)) { CardLabel("From companies", if (n > 0) "$n new" else "See all") { onOpen("") } }
            if (deals.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                deals.take(8).forEach { d ->
                    val (x, y) = brandColors(d.brand)
                    Column(
                        Modifier.width(146.dp).height(126.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(x.copy(alpha = if (t.dark) 0.36f else 0.26f), y.copy(alpha = if (t.dark) 0.30f else 0.18f))))
                            .clickable { onOpen("deal") }.padding(13.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) { BrandMark(d, 28.dp); Spacer(Modifier.width(8.dp)); T(d.brand, size = 13.5.sp, weight = FontWeight.SemiBold, maxLines = 1) }
                        Column { T(d.head, size = if (d.head.length < 10) 22.sp else 17.sp, weight = FontWeight.Bold, letterSpacing = (-0.5).sp, maxLines = 1); T(d.sub, size = 13.sp, color = t.soft, maxLines = 1) }
                    }
                }
            }
            orders.take(2).forEach { o ->
                Row(Modifier.fillMaxWidth().clickable { onOpen("order") }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(o, 42.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { T(o.head, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1); T(o.sub, size = 13.sp, color = t.soft, maxLines = 1) }
                    Steps(o.step)
                }
            }
            if (deals.isEmpty() || orders.isEmpty()) other.take(if (deals.isEmpty() && orders.isEmpty()) 2 else 1).forEach { u ->
                Row(Modifier.fillMaxWidth().clickable { onOpen("update") }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(u, 42.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { T(u.brand, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1); T(u.text, size = 13.sp, color = t.soft, maxLines = 1) }
                }
            }
        }
    }
}

/** How far along an order is: confirmed, shipped, out for delivery, there. */
@Composable
private fun Steps(n: Int) {
    val t = LocalTok.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(4) { i -> Box(Modifier.size(20.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(if (i < n) t.plusFlat else t.ink.copy(alpha = 0.14f))) } }
}

@Composable
internal fun CompaniesSheet(open: String?, list: List<Biz>, nav: Nav, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val clip = LocalClipboardManager.current
    val links = androidx.compose.ui.platform.LocalUriHandler.current
    val kinds = listOf("deal" to "Deals", "order" to "Orders", "update" to "Updates").filter { (k, _) -> list.any { it.kind == k } }
    var tab by remember { mutableStateOf("deal") }
    LaunchedEffect(open) { if (open != null) tab = open.takeIf { o -> kinds.any { it.first == o } } ?: kinds.firstOrNull()?.first ?: "deal" }
    Sheet(open != null, onClose, 0.88f) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                T("From companies", size = 23.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp, modifier = Modifier.weight(1f))
                if (list.any { it.new }) T("Mark all read", size = 14.sp, weight = FontWeight.SemiBold, color = t.p, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { list.filter { it.new }.forEach { repo.markRead(it.conv.id) } }.padding(8.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                kinds.forEach { (k, label) ->
                    val on = k == tab
                    Chip("$label ${list.count { it.kind == k }}", if (on) t.fill else t.ink.copy(alpha = 0.07f), if (on) t.onFill else t.ink) { tab = k }
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                list.filter { it.kind == tab }.forEach { b ->
                    SwipeRow("Hide", Icons.close, { repo.markRead(b.conv.id); dismissUpcoming(repo, "biz|${b.conv.id}|${b.conv.ts}") }) {
                        val (x, y) = brandColors(b.brand)
                        val chip = t.ink.copy(alpha = if (t.dark) 0.14f else 0.08f)
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (b.kind == "deal") Brush.linearGradient(listOf(x.copy(alpha = if (t.dark) 0.42f else 0.30f), y.copy(alpha = if (t.dark) 0.32f else 0.20f))) else SolidColor(t.ink.copy(alpha = if (t.dark) 0.06f else 0.04f)))
                                .clickable { nav.openChat(b.conv.id) }.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandMark(b, 38.dp); Spacer(Modifier.width(10.dp))
                                T(b.brand, size = 15.5.sp, weight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                if (b.kind == "deal") Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (b.soon) t.ink else chip).padding(horizontal = 11.dp, vertical = 5.dp)) { T(b.sub, size = 12.5.sp, weight = FontWeight.SemiBold, color = if (b.soon) t.bg else t.ink, maxLines = 1) }
                                else T(listTime(b.conv.ts), size = 12.5.sp, color = t.soft)
                            }
                            when (b.kind) {
                                "deal" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    T(b.head, size = if (b.head.length < 10) 31.sp else 23.sp, weight = FontWeight.Bold, letterSpacing = (-1).sp, maxLines = 1, modifier = Modifier.weight(1f))
                                    if (b.code.isNotEmpty()) Row(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(chip).clickable { clip.setText(AnnotatedString(b.code)); repo.toast("Copied ${b.code}") }.padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                                        T(b.code, size = 14.5.sp, weight = FontWeight.Bold, letterSpacing = 0.6.sp, maxLines = 1); Spacer(Modifier.width(9.dp)); Ico(Icons.copy, t.ink, 16.dp)
                                    }
                                    else if (b.url.isNotEmpty()) Chip("Open", chip) { runCatching { links.openUri(if (b.url.startsWith("http")) b.url else "https://${b.url}") } }
                                }
                                "order" -> Row(verticalAlignment = Alignment.CenterVertically) { T(b.head, size = 21.sp, weight = FontWeight.Bold, letterSpacing = (-0.5).sp, maxLines = 1, modifier = Modifier.weight(1f)); Steps(b.step) }
                                else -> T(b.text, size = 14.5.sp, lineHeight = 20.sp, color = t.soft, maxLines = 4)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- say hi: people you haven't talked to in a while ----------

internal fun quietFriends(repo: Repo, now: Long): List<Conv> {
    val p = repo.prefs.state
    val trashed = repo.trashedChats()
    return repo.convs.values.filter { c ->
        c.status == "active" && !c.group && c.known && !automated(c, c.preview) && !p.isMuted(c.id) && c.id !in trashed && now - c.ts in 5 * 86_400_000L..150 * 86_400_000L
    }.sortedWith(compareByDescending<Conv> { it.id in p.pinned || it.id in p.favs }.thenByDescending { it.ts }).take(4)
}

@Composable
internal fun SayHiCard(list: List<Conv>, look: TodayLook, nav: Nav, modifier: Modifier) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    TodayCard(look, modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            CardLabel("Say hi")
            Row(Modifier.fillMaxWidth()) {
                list.forEach { c ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).press(0.95f) { nav.openChat(c.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        WhoAvatar(whoOf(c, repo, t), 58.dp, 19.sp)
                        Spacer(Modifier.height(7.dp))
                        T(c.shortTitle, size = 13.5.sp, weight = FontWeight.SemiBold, maxLines = 1)
                        val d = ((System.currentTimeMillis() - c.ts) / 86_400_000L).toInt()
                        T(if (d < 14) "$d days" else if (d < 60) "${d / 7} weeks" else "${d / 30} months", size = 12.5.sp, color = t.soft, maxLines = 1)
                    }
                }
                repeat((4 - list.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
