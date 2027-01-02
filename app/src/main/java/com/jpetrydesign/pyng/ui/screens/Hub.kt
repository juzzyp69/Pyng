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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.key
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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

// ---------- who reached out: one person at a time ----------

/** Today's list, so a card can move itself above the keyboard. */
internal val LocalTodayList = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }


/** Three dots that take turns hopping, in a small bubble. */
@Composable
private fun TypingDots(ink: Color, dot: Dp = 6.dp) {
    val tr = rememberInfiniteTransition(label = "dots")
    val motion = LocalMotion.current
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

/**
 * Someone in the card: their chat, how many messages are waiting, and whether they're typing now.
 * [why] is set for people worth getting back to once nothing is waiting; [doneId] is what clears them.
 */
internal class Reacher(val conv: Conv, val count: Int, val typing: Boolean, val why: String = "", val doneId: String = "")

/** People first by how much is waiting, then by who wrote last. Anyone typing joins in, even with nothing unread. */
internal fun reachers(repo: Repo, missed: List<Missed>, now: Long): List<Reacher> {
    val live = repo.typing.filterValues { it > now }.keys
    val list = missed.filter { !automated(it.conv, it.conv.preview) }.sortedWith(compareByDescending<Missed> { it.count.coerceAtMost(12) }.thenByDescending { it.conv.ts })
        .map { Reacher(it.conv, it.count, it.conv.id in live) }
    val have = list.map { it.conv.id }.toSet()
    return list + live.filter { it !in have }.mapNotNull { repo.convs[it] }.filter { it.status == "active" }.map { Reacher(it, 0, true) }
}

/** When nothing's waiting: questions you haven't answered, then people you haven't talked to in a while. */
internal fun getBackTo(repo: Repo, asks: List<Ask>, now: Long): List<Reacher> {
    val a = asks.take(3).map { Reacher(it.conv, 0, false, "Asked " + when (val d = daysAgo(it.conv.ts, now)) { 0 -> "today"; 1 -> "yesterday"; else -> "$d days ago" }, it.id) }
    val have = a.map { it.conv.id }.toSet()
    return (a + quietFriends(repo, now).filter { it.id !in have }.map { c ->
        val d = daysAgo(c.ts, now)
        Reacher(c, 0, false, (if (d < 14) "$d days" else if (d < 60) "${d / 7} weeks" else "${d / 30} months") + " since you talked", quietId(c))
    }).take(5)
}

private fun daysAgo(ts: Long, now: Long): Int {
    val z = java.time.ZoneId.systemDefault()
    fun day(x: Long) = java.time.Instant.ofEpochMilli(x).atZone(z).toLocalDate()
    return java.time.temporal.ChronoUnit.DAYS.between(day(ts), day(now)).toInt().coerceAtLeast(0)
}

/** Dismissed from Today, still unread in Messages. A newer message brings them back. */
internal fun missedId(c: Conv) = "miss|${c.id}|${c.ts}"
private fun quietId(c: Conv) = "hi|${c.id}|${c.ts}"

/** A name short enough for under a face. A number with no name keeps its ending, so two from one area code differ. */
private fun faceName(c: Conv): String {
    if (c.group || c.shortTitle.any { it.isLetter() }) return c.shortTitle
    val d = c.number.filter(Char::isDigit).takeLast(10)
    return if (d.length == 10) "(${d.take(3)})…${d.takeLast(4)}" else c.number.ifBlank { c.title }
}

private val Sites = listOf(
    "tiktok.com" to "TikTok", "youtube.com" to "YouTube", "youtu.be" to "YouTube", "instagram.com" to "Instagram", "facebook.com" to "Facebook", "fb.watch" to "Facebook",
    "x.com" to "X", "twitter.com" to "X", "reddit.com" to "Reddit", "redd.it" to "Reddit", "spotify.com" to "Spotify", "spotify.link" to "Spotify", "amazon.com" to "Amazon", "a.co" to "Amazon",
    "maps.app.goo.gl" to "Google Maps", "music.apple.com" to "Apple Music", "netflix.com" to "Netflix", "pinterest.com" to "Pinterest", "pin.it" to "Pinterest", "threads.net" to "Threads", "zillow.com" to "Zillow", "etsy.com" to "Etsy",
)

private fun hostOf(url: String) = url.substringAfter("://").substringBefore('/').substringBefore('?').lowercase().removePrefix("www.")
internal fun siteOf(url: String): String? = hostOf(url).let { h -> Sites.firstOrNull { h == it.first || h.endsWith("." + it.first) }?.second }

/** A message that's nothing but a link, in words ("TikTok link"), with where it goes. */
internal fun onlyLink(text: String): Pair<String, String>? {
    val s = text.trim()
    val (range, url) = WebLinks.find(s).singleOrNull() ?: return null
    if (s.length - (range.last - range.first + 1) > 1) return null
    return (siteOf(url)?.let { "$it link" } ?: hostOf(url)) to url
}

/** Long links inside a message become the site's name, so the words around them stay readable. */
internal fun shortLinks(text: String): String =
    WebLinks.find(text).sortedByDescending { it.first.first }.fold(text.trimEnd()) { s, (r, url) -> if (r.last < s.length) s.replaceRange(r, siteOf(url) ?: hostOf(url)) else s }

@Composable
internal fun ReachCard(people: List<Reacher>, back: List<Reacher>, look: TodayLook, nav: Nav, modifier: Modifier, companies: Boolean, startOpen: Boolean = false, startAt: Int = 0, replyNow: Boolean = false, onMore: (Conv) -> Unit, onAll: () -> Unit) {
    val motion = LocalMotion.current
    TodayCard(look, modifier, radius = 34) {
        AnimatedContent(
            if (people.isNotEmpty()) "missed" else if (back.isNotEmpty()) "back" else "",
            transitionSpec = {
                (if (motion) fadeIn(tween(220, 80)) + scaleIn(spring(0.8f, 420f), initialScale = 0.95f) else fadeIn(tween(120))) togetherWith fadeOut(tween(110)) using
                    SizeTransform(clip = false) { _, _ -> spring(0.86f, 420f) }
            }, label = "reach",
        ) { mode ->
            val caught = if (companies) "Nothing new from people" else "You’re all caught up"
            when (mode) {
                "" -> Box(Modifier.fillMaxWidth().padding(vertical = 34.dp), contentAlignment = Alignment.Center) { T(caught, size = 20.sp, weight = FontWeight.Bold, letterSpacing = (-0.5).sp) }
                "missed" -> Carousel(people, "Who reached out", nav, startOpen, startAt, replyNow, onMore, onAll)
                else -> Carousel(back, caught, nav, startOpen, startAt, replyNow, onMore, null)
            }
        }
    }
}

/** Which person each page shows. With three or more the pages go around, so there's always someone on both sides. */
private class Ring(var page: Int, var idx: Int, var ids: List<String>)

/**
 * One person at a time: their face and name big in the middle with everyone else to the sides, what they said
 * filling the card, what you can do on the bottom left and a dot for each person on the bottom right. Swipe, tap a
 * face or run a finger along the dots to move; tap the message to see more of it. Looking never marks anything
 * read: only answering, reacting, "Mark read" or opening the chat does.
 */
@Composable
private fun Carousel(now: List<Reacher>, title: String, nav: Nav, startOpen: Boolean, startAt: Int, replyNow: Boolean, onMore: (Conv) -> Unit, onAll: (() -> Unit)?) {
    // While the card fades to its next state the list is already empty, so the last one stays on screen.
    val kept = remember { arrayOf(now) }
    if (now.isNotEmpty()) kept[0] = now
    val people = kept[0]
    val focus = LocalFocusManager.current
    var open by remember { mutableStateOf(startOpen) }
    val on = remember { arrayOf(people.getOrNull(startAt)?.conv?.id ?: people.first().conv.id) }
    androidx.activity.compose.BackHandler(open) { open = false }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp)) {
        Box(Modifier.padding(start = 16.dp, end = 10.dp)) { CardLabel(title, if (open) "Close" else if (onAll != null) "See all" else null) { if (open) { open = false; focus.clearFocus() } else onAll?.invoke() } }
        Spacer(Modifier.height(10.dp))
        val loop = people.size >= 3
        key(loop) { Deck(people, loop, nav, on, open, replyNow, onMore) { open = it } }
    }
}

@Composable
private fun Deck(people: List<Reacher>, loop: Boolean, nav: Nav, on: Array<String>, open: Boolean, replyNow: Boolean, onMore: (Conv) -> Unit, setOpen: (Boolean) -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val motion = LocalMotion.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val n = people.size
    val live by rememberUpdatedState(people)
    val ring = remember { Ring(0, 0, emptyList()) }
    val pager = rememberPagerState(if (loop) 50_000 else people.indexOfFirst { it.conv.id == on[0] }.coerceAtLeast(0)) { if (loop) 100_000 else live.size }
    val ids = people.map { it.conv.id }
    if (ring.ids != ids) {
        // Someone joined or left: stay on whoever you were looking at, or on the next person if they're the one who left.
        val was = ring.ids.indexOf(on[0]).coerceAtLeast(0)
        ring.page = pager.currentPage; ring.idx = ids.indexOf(on[0]).let { if (it >= 0) it else was % n }; ring.ids = ids
    }
    fun who(page: Int) = if (loop) Math.floorMod(page - ring.page + ring.idx, live.size) else page.coerceIn(0, live.lastIndex)
    val page = pager.currentPage
    val cur = people[who(page).coerceAtMost(n - 1)]
    androidx.compose.runtime.SideEffect { on[0] = cur.conv.id }
    LaunchedEffect(cur.conv.id) { focus.clearFocus() }
    val drafts = remember { mutableStateMapOf<String, String>() }
    val heights = remember { mutableStateMapOf<String, Int>() }
    fun go(to: Int) { scope.launch { if (motion) pager.animateScrollToPage(to, animationSpec = spring(0.86f, 340f)) else pager.scrollToPage(to) } }

    var typeNow by remember { mutableStateOf(replyNow) }
    var busy by remember { mutableStateOf(false) }
    // Done with someone: slide to the next person, then let this one go.
    fun leave(r: Reacher, act: (Reacher) -> Unit) {
        if (busy) return
        busy = true; focus.clearFocus(); setOpen(false)
        scope.launch {
            try {
                val to = if (loop || pager.currentPage + 1 < n) pager.currentPage + 1 else pager.currentPage - 1
                if (n > 1) { if (motion) pager.animateScrollToPage(to, animationSpec = spring(0.9f, 420f)) else pager.scrollToPage(to) }
            } finally { act(r); busy = false }
        }
    }

    // The hand shows how to swipe until you've done it a few times.
    val swiped = repo.prefs.state.opt("reachSwipes").toIntOrNull() ?: 0
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    var from by remember { mutableIntStateOf(-1) }
    LaunchedEffect(dragged) { if (dragged) from = pager.currentPage }
    LaunchedEffect(pager.settledPage) { if (from >= 0 && pager.settledPage != from) { from = -1; if (swiped < 3) repo.prefs.setOpt("reachSwipes", "${swiped + 1}") } }

    // ---- faces: the one you're on is big and centered, the rest step back to the sides ----
    var wide by remember { mutableIntStateOf(0) }
    val float = rememberInfiniteTransition(label = "float")
    val drift = if (motion) float.animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift") else null
    Box(Modifier.fillMaxWidth().height(106.dp).onSizeChanged { wide = it.width }, contentAlignment = Alignment.Center) {
        for (p in page - 3..page + 3) {
            if (!loop && p !in 0 until n) continue
            key(p) {
                val r = people[who(p).coerceAtMost(n - 1)]
                val reach = if (loop) minOf(n / 2f, 2.5f) else 2.5f
                fun far() = p - (pager.currentPage + pager.currentPageOffsetFraction)
                fun size(a: Float) = if (a <= 1f) 1f - 0.4f * a else (0.6f - (a - 1f) * 0.14f).coerceAtLeast(0.3f)
                Box(
                    Modifier.zIndex(if (p == page) 1f else 0f).graphicsLayer {
                        val rel = far(); val a = kotlin.math.abs(rel)
                        val one = minOf(wide * 0.3f, 132.dp.toPx()); val two = minOf(wide * 0.46f, 216.dp.toPx())
                        translationX = kotlin.math.sign(rel) * (if (a <= 1f) a * one else one + (a - 1f) * (two - one))
                        translationY = (drift?.value ?: 0f) * (if (p % 2 == 0) -4 else 4) * density
                        scaleX = size(a); scaleY = scaleX
                        alpha = (if (a <= 1f) 1f - 0.2f * a else 0.8f - (a - 1f) * 0.35f).coerceIn(0f, 1f) * ((reach - a) / 0.5f).coerceIn(0f, 1f)
                    }.requiredSize(136.dp).padding(20.dp),  // room for the badge: a see-through layer cuts off anything past its edge
                ) {
                    Box(Modifier.shadow(6.dp, CircleShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.14f)).clip(CircleShape).press(0.94f) {
                        if (p == pager.currentPage) setOpen(!open) else if (kotlin.math.abs(far()) < reach) go(p)
                    }) { WhoAvatar(whoOf(r.conv, repo, t), 96.dp, 31.sp) }
                    // The badge shrinks less than the face does, so its number stays readable at the sides.
                    val badge = Modifier.align(Alignment.TopEnd).graphicsLayer { val k = 1f / size(kotlin.math.abs(far())); scaleX = 1f + (k - 1f) * 0.6f; scaleY = scaleX }
                    if (r.typing) Box(badge.offset(12.dp, (-4).dp).clip(RoundedCornerShape(14.dp, 14.dp, 14.dp, 5.dp)).background(t.plusFlat).padding(horizontal = 9.dp, vertical = 8.dp)) { TypingDots(t.plusInk, 5.dp) }
                    else if (r.count > 0) Count(r.count, badge.offset(1.dp, 0.dp))
                }
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).graphicsLayer {
            val o = pager.currentPageOffsetFraction
            alpha = (1f - kotlin.math.abs(o) * 2.2f).coerceIn(0f, 1f); translationX = -o * 64.dp.toPx()
        }, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        T(if (cur.conv.group || cur.conv.title.any { it.isLetter() }) cur.conv.title else cur.conv.number.ifBlank { cur.conv.title }, size = 23.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp, maxLines = 1, align = TextAlign.Center)
        Spacer(Modifier.height(1.dp))
        T(if (cur.typing) "Typing now" else cur.why.ifBlank { listTime(cur.conv.ts) }, size = 14.sp, color = t.soft, maxLines = 1)
    }
    Spacer(Modifier.height(4.dp))

    // ---- what they said ----
    val fill = t.ink.copy(alpha = if (t.dark) 0.13f else 0.07f)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).drawBehind {
            // The bubble and its tail are one shape, so the see-through color never doubles up.
            val top = 10.dp.toPx(); val r = 24.dp.toPx(); val w = 14.dp.toPx(); val x = size.width / 2
            drawPath(Path().apply {
                moveTo(r, top); lineTo(x - w, top)
                cubicTo(x - w * 0.45f, top, x - w * 0.3f, 0f, x, 0f)
                cubicTo(x + w * 0.3f, 0f, x + w * 0.45f, top, x + w, top)
                lineTo(size.width - r, top)
                arcTo(androidx.compose.ui.geometry.Rect(size.width - 2 * r, top, size.width, top + 2 * r), -90f, 90f, false)
                arcTo(androidx.compose.ui.geometry.Rect(size.width - 2 * r, size.height - 2 * r, size.width, size.height), 0f, 90f, false)
                arcTo(androidx.compose.ui.geometry.Rect(0f, size.height - 2 * r, 2 * r, size.height), 90f, 90f, false)
                arcTo(androidx.compose.ui.geometry.Rect(0f, top, 2 * r, top + 2 * r), 180f, 90f, false)
                close()
            }, fill)
        }.padding(top = 10.dp),
    ) {
        HorizontalPager(
            pager,
            Modifier.fillMaxWidth().layout { m, c ->
                // As tall as the person you're on, easing toward the next one's height as you slide.
                val o = pager.currentPageOffsetFraction
                fun h(p: Int) = heights[live[who(p)].conv.id] ?: 96.dp.roundToPx()
                val a = h(pager.currentPage); val b = h(pager.currentPage + if (o < 0) -1 else 1)
                val hh = (a + (b - a) * kotlin.math.abs(o)).toInt().coerceAtLeast(1)
                val p = m.measure(c.copy(minHeight = hh, maxHeight = hh))
                layout(p.width, hh) { p.place(0, 0) }
            }.clip(RoundedCornerShape(24.dp)),
            beyondViewportPageCount = 1, userScrollEnabled = n > 1, verticalAlignment = Alignment.Top,
        ) { p ->
            val r = live[who(p)]
            key(r.conv.id) {
                Said(r, open, nav, Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).onSizeChanged { heights[r.conv.id] = it.height }.then(if (motion) Modifier.animateContentSize(spring(0.86f, 420f)) else Modifier)) { setOpen(!open) }
            }
        }
    }

    // ---- answer ----
    AnimatedVisibility(open, enter = expandVertically(spring(0.86f, 420f)) + fadeIn(tween(180, 40)), exit = shrinkVertically(spring(0.95f, 500f)) + fadeOut(tween(110))) {
        Answer(cur, drafts[cur.conv.id].orEmpty(), { drafts[cur.conv.id] = it }, nav, fill, typeNow, { typeNow = false }) { text, react ->
            val id = cur.conv.id
            if (text != null) { repo.send(id, text); repo.toast("Sent to ${faceName(cur.conv)}") } else if (react != null) repo.react(react.first, react.second)
            drafts.remove(id); leave(cur) { if (it.count > 0) repo.markRead(id); if (it.doneId.isNotEmpty()) dismissUpcoming(repo, it.doneId) }
        }
    }

    // ---- what you can do, and where you are ----
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 20.dp, top = if (open) 0.dp else 3.dp).height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(!open) { Act(if (cur.doneId.startsWith("hi|")) "Say hi" else "Reply", Icons.reply) { typeNow = true; setOpen(true) } }
            if (cur.count > 0) Act("Mark read") {
                leave(cur) { r -> repo.markRead(r.conv.id); repo.toast("Marked as read") { repo.prefs.edit { it.copy(markedUnread = it.markedUnread + r.conv.id) } } }
            }
            if (cur.count > 0 || cur.doneId.isNotEmpty()) Act("Dismiss") {
                leave(cur) { r ->
                    val id = r.doneId.ifEmpty { missedId(r.conv) }
                    dismissUpcoming(repo, id)
                    repo.toast("Dismissed") { repo.setLines("todayDismissed", repo.prefs.state.lines("todayDismissed") - id) }
                }
            }
            if (cur.count > 0) Box(Modifier.size(38.dp, 44.dp).press(0.88f) { onMore(cur.conv) }, contentAlignment = Alignment.Center) { Ico("M5 12h.01M12 12h.01M19 12h.01", t.ink, 20.dp, 3f) }
            else Act("Open chat") { nav.openChat(cur.conv.id) }
        }
        if (n > 1) Box(contentAlignment = Alignment.Center) {
            Dots(n, t.ink, { val o = pager.currentPageOffsetFraction; if (loop) (who(pager.currentPage) + o + n) % n else pager.currentPage + o }) { i, drag ->
                val to = pager.currentPage + i - who(pager.currentPage)
                if (to != pager.currentPage) { if (drag) scope.launch { pager.scrollToPage(to) } else go(to) }
            }
            androidx.compose.animation.AnimatedVisibility(swiped < 3 && !open, Modifier.offset(y = 13.dp), enter = fadeIn(), exit = fadeOut()) { SwipeHint(t.ink) }
        }
    }
}

/** One thing you can do, as plain words. */
@Composable
private fun Act(text: String, icon: String? = null, onClick: () -> Unit) {
    val t = LocalTok.current
    Row(Modifier.height(44.dp).press(0.93f, onClick).padding(end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Ico(icon, t.ink, 17.dp, 2.3f); Spacer(Modifier.width(6.dp)) }
        T(text, size = 14.5.sp, weight = if (icon != null) FontWeight.Bold else FontWeight.SemiBold, color = if (icon != null) t.ink else t.ink.copy(alpha = 0.8f), maxLines = 1)
    }
}

/** A dot for each person. The one you're on stretches out, and it flows from dot to dot as you slide. */
@Composable
private fun Dots(n: Int, ink: Color, at: () -> Float, onPick: (Int, Boolean) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    // Every dot is 7 wide with a 6 gap, and the long one 20. A long list shrinks to fit.
    val full = n * 7 + (n - 1) * 6 + 13
    val k = minOf(1f, 104f / full)
    Box(
        Modifier.width((full * k).dp).height(44.dp)
            .pointerInput(n) { detectTapGestures { pick((it.x / size.width * n).toInt().coerceIn(0, n - 1), false) } }
            .pointerInput(n) { detectHorizontalDragGestures { ch, _ -> ch.consume(); pick((ch.position.x / size.width * n).toInt().coerceIn(0, n - 1), true) } }
            .drawBehind {
                val d = 7.dp.toPx() * k; val pos = at(); var x = 0f
                for (i in 0 until n) {
                    val off = kotlin.math.abs(i - pos).let { minOf(it, n - it) }
                    val near = (1f - off).coerceIn(0f, 1f)
                    val w = d + 13.dp.toPx() * k * near
                    drawRoundRect(ink.copy(alpha = 0.32f + 0.68f * near), Offset(x, (size.height - d) / 2), androidx.compose.ui.geometry.Size(w, d), CornerRadius(d / 2))
                    x += w + 6.dp.toPx() * k
                }
            },
    )
}

/** A little hand under the dots that presses and slides. */
@Composable
private fun SwipeHint(ink: Color) {
    val motion = LocalMotion.current
    val tr = rememberInfiniteTransition(label = "hint")
    val k = if (motion) tr.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = androidx.compose.animation.core.LinearEasing)), label = "h") else null
    // Fade in and press, slide left, lift off, rest.
    fun slide(v: Float) = FastOutSlowInEasing.transform(((v - 0.18f) / 0.37f).coerceIn(0f, 1f))
    fun show(v: Float) = (v / 0.12f).coerceIn(0f, 1f) * (1f - ((v - 0.56f) / 0.14f).coerceIn(0f, 1f))
    Box(Modifier.graphicsLayer {
        val v = k?.value ?: 0.35f
        translationX = (14f - slide(v) * 26f) * density; alpha = 0.9f * show(v)
        val press = 1.12f - 0.12f * (v / 0.18f).coerceIn(0f, 1f) + 0.12f * ((v - 0.56f) / 0.14f).coerceIn(0f, 1f); scaleX = press; scaleY = press
    }) { Ico("M8 13V4.8a1.5 1.5 0 0 1 3 0V12M11 11.5v-1.7a1.5 1.5 0 0 1 3 0V12M14 11.4v-.7a1.5 1.5 0 0 1 3 0V12M17 12.2a1.5 1.5 0 0 1 3 0V15a6 6 0 0 1-6 6h-1.9a6 6 0 0 1-5-2.7L4 13.9a1.55 1.55 0 0 1 2.5-1.8L8 13.8", ink, 23.dp, 1.8f) }
}

/** What one person said: the new messages, or the last thing between you. Opened, it shows more, and holding one reacts. */
@Composable
private fun Said(r: Reacher, open: Boolean, nav: Nav, modifier: Modifier, onTap: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val c = r.conv
    LaunchedEffect(c.id) { if (repo.msgs[c.id].isNullOrEmpty()) repo.loadMessages(c.id) }
    val all = (repo.msgs[c.id] ?: emptyList()).filter { it.visible && !it.isSys }
    val list = if (open) all.takeLast(r.count.coerceIn(4, 8)) else if (r.count > 0) all.filter { !it.fromMe }.takeLast(r.count.coerceAtMost(4)) else all.takeLast(1)
    var reactOn by remember(open) { mutableStateOf<String?>(null) }
    val soft = t.ink.copy(alpha = if (t.dark) 0.14f else 0.08f)
    Column(modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onTap).heightIn(min = 92.dp).padding(horizontal = 20.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically)) {
        if (list.isEmpty()) {
            val text = repo.previewOf(c)
            if (text.isNotBlank() || !r.typing) T((if (c.fromMe) "You: " else "") + (onlyLink(text)?.first ?: shortLinks(text)).ifBlank { "Sent something" }, size = 17.sp, lineHeight = 23.5.sp, maxLines = 6)
            else TypingDots(t.ink, 7.dp)
        }
        var before = ""
        list.forEachIndexed { i, m ->
            val sender = if (m.fromMe) "" else c.people.firstOrNull { it.id == m.participantId }?.short ?: m.senderFirst
            val named = c.group && sender.isNotBlank() && sender != before
            before = sender
            val lines = if (open) 12 else if (list.size == 1) 6 else 3
            Column(if (m.fromMe && open) Modifier.align(Alignment.End) else Modifier) {
                if (named) T(sender, size = 13.sp, weight = FontWeight.SemiBold, color = t.soft, maxLines = 1, modifier = Modifier.padding(bottom = 1.dp))
                val pic = m.media.firstOrNull { it.isImage || it.isVideo }
                // Closed, only the newest picture shows, so the bubble stays easy to scan.
                if (pic != null && (open || i == list.lastIndex)) MediaTile(m, pic, c.copy(group = false), Modifier.size(if (open) 220.dp else 190.dp, if (open) 156.dp else 130.dp), radius = 16) { if (open) openMedia(ctx, repo, nav, pic) else onTap() }
                val link = onlyLink(m.text)
                val hold = if (open) Modifier.pointerInput(m.key) { detectTapGestures(onLongPress = { reactOn = if (reactOn == m.key) null else m.key }, onTap = { if (reactOn != null) reactOn = null else onTap() }) } else Modifier
                if (link != null) Row(
                    Modifier.padding(top = if (pic != null) 6.dp else 0.dp).clip(RoundedCornerShape(14.dp)).background(soft).then(if (open) Modifier.clickable { runCatching { uri.openUri(if ("://" in link.second) link.second else "https://" + link.second) } } else Modifier).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) { Ico(Icons.link, t.ink, 16.dp, 2f); T(link.first, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1) }
                else if (m.text.isNotBlank() || pic == null) {
                    val text = shortLinks(m.text.ifBlank { msgPreview(m) })
                    val pad = Modifier.padding(top = if (pic != null) 6.dp else 0.dp)
                    if (m.fromMe && open) T(text, size = 15.5.sp, lineHeight = 21.sp, color = t.outInk, maxLines = lines, modifier = pad.widthIn(max = 260.dp).clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(t.outTop, t.outBottom))).then(hold).padding(horizontal = 14.dp, vertical = 8.dp))
                    else T(if (m.fromMe) "You: $text" else text, size = 17.sp, lineHeight = 23.5.sp, maxLines = lines, modifier = pad.then(hold))
                }
                AnimatedVisibility(reactOn == m.key) {
                    Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(soft).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        listOf("❤️", "😂", "👍", "😮", "😢", "🙏").forEach { e -> T(e, size = 20.sp, modifier = Modifier.clip(CircleShape).clickable { repo.react(m, e); reactOn = null }.padding(6.dp)) }
                    }
                }
            }
        }
    }
}

/** Quick replies, a heart and a reply box for whoever you're on. [onDone] gets what you wrote, or the reaction you picked. */
@Composable
private fun Answer(r: Reacher, draft: String, onDraft: (String) -> Unit, nav: Nav, chip: Color, typeNow: Boolean, onTyping: () -> Unit, onDone: (String?, Pair<com.jpetrydesign.pyng.data.Msg, String>?) -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val c = r.conv
    val last = (repo.msgs[c.id] ?: emptyList()).lastOrNull { it.visible && !it.isSys && !it.fromMe }
    val quiet = r.doneId.startsWith("hi|")
    val field = remember { FocusRequester() }
    // Tapping Reply goes straight to typing. Tapping the message only opens it.
    LaunchedEffect(typeNow) { if (typeNow) { delay(140); runCatching { field.requestFocus() }; onTyping() } }
    // The keyboard rises over the bottom of the card, so the reply box slides up to sit right above it.
    var typing by remember { mutableStateOf(false) }
    val ime = WindowInsets.ime.getBottom(LocalDensity.current)
    val view = LocalView.current
    val list = LocalTodayList.current
    val box = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val gap = with(LocalDensity.current) { 12.dp.toPx() }
    LaunchedEffect(typing, ime) {
        if (!typing || ime <= 0 || list == null) return@LaunchedEffect
        // Once as the keyboard settles, and again after the card has finished opening.
        for (wait in listOf(60L, 380L)) {
            delay(wait)
            val c = box[0]?.takeIf { it.isAttached } ?: continue
            val over = c.localToWindow(Offset(0f, c.size.height.toFloat())).y + gap - (view.rootView.height - ime)
            if (over > 1f) list.animateScrollBy(over)
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (!quiet && last != null) listOf("❤️", "😂").forEach { e -> Chip(e, chip) { onDone(null, last to e) } }
            (if (quiet) listOf("Hey, how have you been?", "Long time no talk 😄") else quickReplies(last?.text ?: c.preview)).forEach { q -> Chip(q, chip) { onDone(q, null) } }
        }
        Row(Modifier.onGloballyPositioned { box[0] = it }.padding(horizontal = 10.dp).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(chip).press(0.9f) { nav.openChat(c.id) }, contentAlignment = Alignment.Center) { Ico(Icons.message, t.ink, 19.dp, 2f) }
            Box(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).background(chip).padding(horizontal = 17.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (draft.isEmpty()) T("Message ${faceName(c)}", size = 15.sp, color = t.soft, maxLines = 1)
                BasicTextField(draft, onDraft, textStyle = TextStyle(fontFamily = Geist, fontSize = 15.sp, color = t.ink), cursorBrush = SolidColor(t.ink), maxLines = 4, modifier = Modifier.fillMaxWidth().focusRequester(field).onFocusChanged { typing = it.isFocused })
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(if (draft.isBlank()) chip else t.plusFlat).press(0.9f) { if (draft.isNotBlank()) onDone(draft.trim(), null) }, contentAlignment = Alignment.Center) {
                Ico("M12 19V6M6 11l6-6 6 6", if (draft.isBlank()) t.faint else t.plusInk, 19.dp, 2.2f)
            }
        }
    }
}

internal fun quickReplies(text: String): List<String> = if (text.trim().endsWith("?")) listOf("Yes!", "Let me check", "Not sure 🤔") else listOf("Sounds good!", "Haha yes", "On it 👍")

@Composable
private fun Chip(text: String, bg: Color, ink: Color = LocalTok.current.ink, onClick: () -> Unit) =
    Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(bg).press(0.94f, onClick).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) { T(text, size = 14.sp, weight = FontWeight.SemiBold, color = ink, maxLines = 1) }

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
    fun pathOf(s: SharedPhoto) = s.ref.localPath.ifEmpty { repo.media[s.ref.id].orEmpty() }.ifEmpty { repo.media[s.ref.thumbId].orEmpty() }.ifEmpty { s.ref.previewPath }
    LaunchedEffect(shots.map { it.ref.id }) { shots.forEach { s -> if (s.ref.localPath.isEmpty() && repo.media[s.ref.id].isNullOrEmpty()) repo.ensureMedia(s.ref, background = true) } }
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(look.card).clickable { openMedia(ctx, repo, nav, cur.ref) }) {
        Crossfade(cur, animationSpec = tween(if (motion) 900 else 150), label = "show") { s ->
            val path = pathOf(s)
            if (path.isNotEmpty()) AsyncImage(
                coil.request.ImageRequest.Builder(ctx).data(File(path)).size(1200).crossfade(false).build(), null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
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

/** The countdown on its own, with no photos or code beside it: one slim line instead of a mostly empty card. */
@Composable
internal fun CountRow(u: Upcoming, look: TodayLook, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTok.current
    TodayCard(look, modifier, onClick = onClick, radius = 24) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            T(u.title, size = 15.5.sp, weight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, maxLines = 1, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            val n = daysTo(u.day)
            T(if (n <= 0) "Today" else if (n == 1) "Tomorrow" else "$n days", size = 15.5.sp, weight = FontWeight.Bold, maxLines = 1)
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
private val OffRx = Regex("(?i)\\b(?:up to )?(\\d{1,2})\\s?% off|\\$(\\d{1,3}) off|\\b(free shipping|free delivery|buy (?:one|1),? get (?:one|1)|bogo)\\b|\\bsave (?:up to )?(\\d{1,2})\\s?%")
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
            val head = when { m.groupValues[4].isNotEmpty() -> "${m.groupValues[4]}% off"; m.groupValues[1].isNotEmpty() -> "${m.groupValues[1]}% off"; m.groupValues[2].isNotEmpty() -> "$${m.groupValues[2]} off"; else -> m.groupValues[3].lowercase().replaceFirstChar { it.uppercase() }.let { if (it.startsWith("Bogo") || it.startsWith("Buy")) "Buy one, get one" else it } }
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

// ---------- people you haven't talked to in a while ----------

internal fun quietFriends(repo: Repo, now: Long): List<Conv> {
    val p = repo.prefs.state
    val trashed = repo.trashedChats()
    val gone = p.lines("todayDismissed").toSet()
    return repo.convs.values.filter { c ->
        c.status == "active" && !c.group && c.known && !automated(c, c.preview) && !p.isMuted(c.id) && c.id !in trashed && now - c.ts in 5 * 86_400_000L..150 * 86_400_000L && quietId(c) !in gone
    }.sortedWith(compareByDescending<Conv> { it.id in p.pinned || it.id in p.favs }.thenByDescending { it.ts }).take(4)
}
