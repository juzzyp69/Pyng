package com.jpetrydesign.pyng.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import android.provider.ContactsContract.CommonDataKinds.Event as BdayEvent
import android.provider.ContactsContract.Data as BdayData
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.data.AppPrefs
import com.jpetrydesign.pyng.data.Conv
import com.jpetrydesign.pyng.data.MediaRef
import com.jpetrydesign.pyng.data.Msg
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.Route
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.CountBadge
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalHaze
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.edge
import com.jpetrydesign.pyng.ui.kit.enterOnce
import com.jpetrydesign.pyng.ui.kit.tintFrost
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Tok
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.io.File

/** Which home view is showing. Starts from your "Start on" setting; the house and star switch it. */
object HomeView {
    var today by mutableStateOf<Boolean?>(null)
}

/** Today is on unless you turned it off (or haven't picked yet, when Chats shows until you do). */
fun todayOn(p: AppPrefs) = p.opt("startOn") != "Off"

/** The look of Today's surfaces: frosted cards over a scene or a photo, see-through ones over the moving color. */
internal class TodayLook(val card: Color, val dock: Color, val ground: Color, val photo: Boolean, val scene: Boolean) {
    /** Something is behind the cards worth blurring. */
    val frosted get() = photo || scene
}

@Composable
private fun todayLook(t: Tok, mode: String, p: AppPrefs, part: String): TodayLook {
    if (mode in SCENES) return if (t.dark) TodayLook(Color(0xFF121426).copy(alpha = 0.34f), Color(0xFF121426).copy(alpha = 0.6f), sceneGround(part), photo = false, scene = true)
        else TodayLook(Color.White.copy(alpha = 0.52f), Color.White.copy(alpha = 0.74f), lerp(sceneGround(part), Color.White, 0.6f), photo = false, scene = true)
    val r = todayRamp(mode, p, t, 3f)
    val photo = mode == "Photo" && p.opt("todayPhoto").isNotEmpty()
    return if (t.dark) TodayLook(
        card = lerp(r.g, Color.Black, 0.35f).copy(alpha = if (photo) 0.42f else 0.36f),
        dock = lerp(r.g, Color.Black, 0.2f).copy(alpha = 0.55f),
        ground = r.g, photo = photo, scene = false,
    ) else TodayLook(
        card = Color.White.copy(alpha = if (photo) 0.55f else 0.62f),
        dock = Color.White.copy(alpha = 0.78f),
        ground = r.g, photo = photo, scene = false,
    )
}

/** Today's frost: what's behind, well blurred, under a light tint, with a very light shadow and no edge. */
@OptIn(dev.chrisbanes.haze.ExperimentalHazeApi::class)
@Composable
internal fun Modifier.todayFrost(shape: androidx.compose.ui.graphics.Shape, tint: Color, ground: Color): Modifier {
    LocalSceneFrost.current?.let { return this.shadow(5.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f)).clip(shape).sceneFrost(it, tint) }
    val hz = LocalHaze.current ?: return this.clip(shape).background(tint)
    return this.shadow(5.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f)).clip(shape)
        .hazeEffect(state = hz, style = dev.chrisbanes.haze.HazeStyle(backgroundColor = ground, tint = dev.chrisbanes.haze.HazeTint(tint), blurRadius = 30.dp, noiseFactor = 0f)) { inputScale = dev.chrisbanes.haze.HazeInputScale.Auto }
}

/** Shown over Home when the Today view is on; Chats stays underneath, so its place is kept. */
@Composable
fun TodayLayer(nav: Nav) {
    val repo = LocalRepo.current
    val p = repo.prefs.state
    val motion = LocalMotion.current
    if (HomeView.today == null) HomeView.today = p.opt("startOn") == "Today"
    val show = HomeView.today == true && todayOn(p)
    AnimatedVisibility(
        show,
        enter = if (motion) fadeIn(tween(200, 30)) + scaleIn(androidx.compose.animation.core.spring(0.8f, 420f), initialScale = 0.95f) else fadeIn(tween(120)),
        exit = if (motion) fadeOut(tween(160)) + scaleOut(tween(200), targetScale = 0.97f) else fadeOut(tween(100)),
    ) { TodayScreen(nav) }
    // On Chats after switching from Today, back goes to Today first.
    BackHandler(enabled = !show && todayOn(p) && p.opt("startOn") == "Today") { HomeView.today = true }
}

@Composable
fun TodayScreen(nav: Nav) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val ctx = LocalContext.current
    val motion = LocalMotion.current && !p.on("reduceMotion")
    val mode = todayMode(p)
    val part = rememberPart(p)
    val look = todayLook(t, mode, p, part)
    // Over a scene or photo, words are plain white (or your dark ink in light mode) so they read on any color.
    val on = if (t.dark && look.frosted) t.copy(ink = Color.White, soft = Color.White.copy(alpha = 0.76f), faint = Color.White.copy(alpha = 0.55f)) else if (look.frosted) t.copy(soft = t.ink.copy(alpha = 0.66f)) else t
    val haze = remember { HazeState() }
    var full by remember { mutableStateOf(with(ctx.resources.displayMetrics) { androidx.compose.ui.geometry.Size(widthPixels.toFloat(), heightPixels.toFloat()) }) }
    val glass = if (look.scene) rememberSceneFrost(mode, part, t, sceneTint(p, t), full) else null
    // Screenshots can open the sheets (sample data only); read before Home clears it.
    val demo = remember { repo.demoOpen }
    var missedOpen by remember { mutableStateOf(demo == "todaymissed") }
    var comingOpen by remember { mutableStateOf(demo == "todaycoming") }
    var sharedOpen by remember { mutableStateOf(demo == "todayshared") }
    var bizOpen by remember { mutableStateOf(if (demo == "todaycompanies") "" else null) }
    var profileMenu by remember { mutableStateOf(false) }
    var cardMenu by remember { mutableStateOf<String?>(null) }
    var more by remember { mutableStateOf<Conv?>(null) }
    var snoozing by remember { mutableStateOf<Conv?>(null) }
    var settings by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val sig = repo.msgs.size to repo.convs.values.maxOfOrNull { it.ts }
    val missed = remember(sig, p.markedUnread, p.muted, p.opt("missedSnooze"), p.opt("todayDismissed")) { missedOf(repo) }
    // Contacts and your calendar are read in the background, so opening Today never waits on them.
    val coming by androidx.compose.runtime.produceState(emptyList<Upcoming>(), sig, Moments.today(), p.opt("todayDismissed"), p.opt("remembered"), p.on("todayCalendar")) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { comingUp(ctx, repo, now) }
    }
    val shared = remember(sig) { sharedPhotos(repo, now) }
    val code = remember(sig) { latestCode(repo, now) }
    val biz = remember(sig, p.markedUnread, p.muted, p.opt("todayDismissed")) { companyTexts(repo, now) }
    val asks = remember(sig, missed, p.opt("todayDismissed")) { waitingOn(repo, missed, now) }
    val people = if (demo == "todayquiet") emptyList() else reachers(repo, missed, now).let { if (demo == "todaymany") it + getBackTo(repo, waitingOn(repo, missed, now), now) else it }
    // Nothing waiting: the same card suggests who to get back to.
    val back = remember(sig, people.isEmpty(), asks, p.opt("todayDismissed")) { if (people.isEmpty()) getBackTo(repo, if (cardShown(p, "waiting")) asks else emptyList(), now) else emptyList() }
    // The next big day has its own countdown, so Coming up doesn't repeat it.
    val big = nextBigDay(coming)
    val rest = coming.filter { it !== big }
    val list = rememberLazyListState()
    // Once the cards start sliding under it, the greeting shrinks into the same slim frosted bar as Messages.
    val collapsed by remember { derivedStateOf { list.firstVisibleItemIndex > 1 || (list.firstVisibleItemIndex == 1 && list.firstVisibleItemScrollOffset > 60) } }
    val swipe = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        Modifier.fillMaxSize().background(look.ground)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { scope.launch { if (swipe.value < -size.width * 0.22f) HomeView.today = false; swipe.animateTo(0f, androidx.compose.animation.core.spring(0.75f, 500f)) } },
                    onDragCancel = { scope.launch { swipe.animateTo(0f, androidx.compose.animation.core.spring(0.75f, 500f)) } },
                ) { _, d -> if (d < 0 || swipe.value < 0) scope.launch { swipe.snapTo((swipe.value + d).coerceAtMost(0f)) } }
            }
            .graphicsLayer { translationX = swipe.value * 0.35f; alpha = 1f - (-swipe.value / size.width).coerceIn(0f, 0.4f) },
    ) {
        // The background: your photo (softened if you like), or the moving color.
        Box(Modifier.fillMaxSize().onSizeChanged { full = androidx.compose.ui.geometry.Size(it.width.toFloat(), it.height.toFloat()) }.then(if (look.photo) Modifier.hazeSource(haze) else Modifier)) {
            if (look.photo) {
                val soft = p.on("todaySoften")
                AsyncImage(
                    File(p.opt("todayPhoto")), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(if (soft) Modifier.blur(18.dp) else Modifier),
                )
                Box(Modifier.fillMaxSize().background(if (t.dark) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f)))
                if (soft) Box(Modifier.fillMaxSize().drawWithContent { grain(0.55f) })
            } else if (look.scene) SceneBackground(mode, part, t, sceneTint(p, t), move = motion && p.on("todayMove"))
            else FlowBackground(mode, p, t, move = motion && p.on("todayMove"))
        }
        // A soft wash behind the greeting, so it reads even when a bright patch drifts under it.
        if (!look.scene) Box(Modifier.fillMaxWidth().height(260.dp).background(Brush.verticalGradient(listOf(look.ground.copy(alpha = if (t.dark) 0.62f else 0.55f), look.ground.copy(alpha = 0f)))))

        CompositionLocalProvider(LocalHaze provides (if (look.photo) haze else null), LocalSceneFrost provides glass, LocalTok provides on, LocalTodayList provides list) {
            // On a wide (unfolded) screen the cards keep a comfortable width in the middle.
            val side = maxOf(12.dp, (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - 640.dp) / 2)
            LazyColumn(
                Modifier.fillMaxSize().imePadding(), state = list,
                contentPadding = PaddingValues(start = side, end = side, top = 0.dp, bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item("top") { Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)) }
                item("hey") {
                    Box {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 22.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            // A longer greeting wraps onto two lines instead of being cut off.
                            T(greeting(p.profileName, now).replace(", ", ",\n").let { g -> if (g.length <= 14) g.replace(",\n", ", ") else g }, size = 34.sp, weight = FontWeight.Bold, letterSpacing = (-1.2).sp, lineHeight = 38.sp, maxLines = 2)
                            Spacer(Modifier.height(6.dp))
                            T("HERE’S YOUR DAY", size = 11.sp, weight = FontWeight.SemiBold, letterSpacing = 3.sp, color = t.ink.copy(alpha = 0.72f))
                        }
                        Box {
                            Box(Modifier.size(44.dp).clip(CircleShape).press(0.92f) { profileMenu = true }) {
                                Avatar(p.profilePhoto.ifEmpty { null }, com.jpetrydesign.pyng.ui.kit.initialsOf(p.profileName.ifBlank { "Me" }), 44.dp, t.tone, t.p)
                            }
                            CompositionLocalProvider(LocalTok provides t) { ProfileMenu(profileMenu, nav, trashCount = p.trash.size) { profileMenu = false } }
                        }
                    }
                    }
                }
                // Your cards, in your order, and only the ones with something to say. Hold one to hide it for today,
                // turn it off, or rearrange. A code that just arrived brings its row to the top.
                val has = { id: String -> cardShown(p, id) && when (id) {
                    "coming" -> rest.isNotEmpty(); "shared" -> shared.isNotEmpty(); "code" -> code != null
                    "companies" -> biz.isNotEmpty(); "waiting" -> asks.isNotEmpty() && (people.isNotEmpty() || !cardShown(p, "missed")); else -> true
                } }
                val count = big?.takeIf { cardShown(p, "coming") }
                // Photos, the code and the countdown share one row of tiles.
                val tileIds = listOf("shared", "code").filter(has)
                val showTiles = tileIds.isNotEmpty() || count != null
                val order = cardOrder(p).filter { it in tileIds || (it != "shared" && it != "code" && has(it)) }
                val slots = order.map { if (it in tileIds) "tiles" else it }.distinct().toMutableList()
                if (showTiles && "tiles" !in slots) slots.add(minOf(1, slots.size), "tiles")
                if (code != null && now - code.at < 3 * 60_000L && slots.remove("tiles")) slots.add(0, "tiles")
                fun hold(id: String) = Modifier.pointerInput(id) { detectTapGestures(onLongPress = { cardMenu = id }) }
                slots.forEachIndexed { i, id ->
                    item(id) {
                        val m = Modifier.animateItem().enterOnce("today:$id", i)
                        when (id) {
                            "missed" -> ReachCard(people, back, look, nav, m.then(hold(id)), companies = biz.any { it.new } && demo != "todayquiet", startOpen = demo == "todayperson" || demo == "todayreply", startAt = if (demo == "todaysecond") 1 else if (demo == "todaymany") 7 else 0, replyNow = demo == "todayreply", onMore = { more = it }) { missedOpen = true }
                            "tiles" -> Tiles(m, if ("shared" in tileIds) shared else emptyList(), code.takeIf { "code" in tileIds }, count, look, nav, ::hold, onPhotos = { sharedOpen = true }) { comingOpen = true }
                            "coming" -> ComingCard(rest, look, nav, m.then(hold(id))) { comingOpen = true }
                            "companies" -> CompaniesCard(biz, look, m.then(hold(id))) { bizOpen = it }
                            "waiting" -> WaitingCard(asks, look, nav, m.then(hold(id)))
                        }
                    }
                }
            }
        }

        // The slim bar, matching Messages.
        AnimatedVisibility(collapsed, enter = fadeIn(tween(180)) + androidx.compose.animation.slideInVertically(tween(220)) { -it / 3 }, exit = fadeOut(tween(140))) {
            val shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
            CompositionLocalProvider(LocalHaze provides (if (look.photo) haze else null), LocalSceneFrost provides glass, LocalTok provides on) {
                Row(
                    Modifier.fillMaxWidth().then(if (look.frosted) Modifier.todayFrost(shape, look.dock, look.ground) else Modifier.clip(shape).background(look.dock.copy(alpha = if (t.dark) 0.86f else 0.9f)))
                        .statusBarsPadding().padding(start = 24.dp, end = 18.dp, top = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    T("Today", size = 22.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp, modifier = Modifier.weight(1f).clickable { scope.launch { list.animateScrollToItem(0) } })
                    Box(Modifier.size(34.dp).clip(CircleShape).press(0.92f) { profileMenu = true }) {
                        Avatar(p.profilePhoto.ifEmpty { null }, com.jpetrydesign.pyng.ui.kit.initialsOf(p.profileName.ifBlank { "Me" }), 34.dp, t.tone, t.p)
                    }
                }
            }
        }

        CompositionLocalProvider(LocalHaze provides (if (look.photo) haze else null), LocalSceneFrost provides glass, LocalTok provides on) {
            HomeDock(nav, onToday = true, showSwitch = true, bg = if (look.frosted) look.dock else look.dock.copy(alpha = 0.94f), ground = look.ground, modifier = Modifier.align(Alignment.BottomEnd))
        }

        CardMenu(cardMenu, onRearrange = { settings = true }) { cardMenu = null }
        TodaySheet(settings, cardsFirst = true) { settings = false }
        MissedSheet(missedOpen, missed, nav, onSnooze = { snoozing = it }) { missedOpen = false }
        MissedMoreSheet(more, nav, onSnooze = { snoozing = it }) { more = null }
        MissedSnoozeSheet(snoozing) { snoozing = null }
        ComingSheet(comingOpen, coming, nav) { comingOpen = false }
        SharedSheet(sharedOpen, shared, nav) { sharedOpen = false }
        CompaniesSheet(bizOpen, biz, nav) { bizOpen = null }
    }
}

/** One row of tiles: photos beside a code and a countdown. Whatever's missing leaves its room to the others. */
@Composable
private fun Tiles(
    modifier: Modifier, photos: List<SharedPhoto>, code: Code?, day: Upcoming?, look: TodayLook, nav: Nav,
    hold: (String) -> Modifier, onPhotos: () -> Unit, onDay: () -> Unit,
) {
    val small = listOfNotNull(code, day)
    @Composable fun tile(x: Any, m: Modifier) { if (x is Code) CodeTile(x, look, m.then(hold("code"))) else if (x is Upcoming) CountTile(x, look, m.then(hold("coming")), onDay) }
    if (photos.isEmpty() && code == null && day != null) CountRow(day, look, modifier.then(hold("coming")), onDay)
    else if (photos.isEmpty()) Row(modifier.fillMaxWidth().height(93.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { small.forEach { tile(it, Modifier.weight(1f).fillMaxHeight()) } }
    else Row(modifier.fillMaxWidth().height(if (small.isEmpty()) 230.dp else 196.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PhotoShow(photos, look, nav, Modifier.weight(1.12f).fillMaxHeight().then(hold("shared")), onPhotos)
        if (small.isNotEmpty()) Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) { small.forEach { tile(it, Modifier.weight(1f).fillMaxWidth()) } }
    }
}

// ---------- cards ----------

@Composable
internal fun TodayCard(look: TodayLook, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, radius: Int = 28, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    val base = modifier.fillMaxWidth()
    val surf = if (look.frosted) base.todayFrost(shape, look.card, look.ground) else base.clip(shape).background(look.card)
    Box(if (onClick != null) surf.clickable(onClick = onClick) else surf) { content() }
}

@Composable
internal fun CardLabel(text: String, right: String? = null, onRight: (() -> Unit)? = null) {
    val t = LocalTok.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        T(text, size = 15.5.sp, weight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, modifier = Modifier.weight(1f))
        if (right != null) T(right, size = 13.5.sp, weight = FontWeight.SemiBold, color = t.soft,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).then(if (onRight != null) Modifier.clickable(onClick = onRight) else Modifier).padding(horizontal = 6.dp, vertical = 3.dp))
    }
}

@Composable
private fun Pill(text: String, primary: Boolean, icon: String? = null, onClick: () -> Unit) {
    val t = LocalTok.current
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (primary) t.fill else t.ink.copy(alpha = if (t.dark) 0.10f else 0.06f))
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Ico(icon, if (primary) t.onFill else t.ink, 17.dp); Spacer(Modifier.width(7.dp)) }
        T(text, size = 14.sp, weight = FontWeight.SemiBold, color = if (primary) t.onFill else t.ink, maxLines = 1)
    }
}

internal class Missed(val conv: Conv, val count: Int)

internal fun missedOf(repo: Repo): List<Missed> {
    val p = repo.prefs.state
    val gone = p.lines("todayDismissed").toSet()
    val trashed = repo.trashedChats()
    return repo.convs.values.filter { c ->
        c.status == "active" && (c.unread || c.id in p.markedUnread) && !p.isMuted(c.id) && c.id !in trashed && !c.fromMe &&
            !isSnoozed(p, c) && missedId(c) !in gone
    }.sortedByDescending { it.ts }.map { c ->
        Missed(c, repo.msgs[c.id]?.filter { it.visible && !it.isSys }?.takeLastWhile { !it.fromMe }?.size?.coerceAtLeast(1) ?: 1)
    }
}

// ---------- coming up ----------

class Upcoming(val day: Long, val at: Long?, val title: String, val sub: String, val kind: String, val convId: String? = null, val person: String? = null) {
    val id: String get() = "$kind|$day|$title"
}

/** Plans you've added to your calendar this session, so the button can say so. */
object Added { val ids = androidx.compose.runtime.mutableStateListOf<String>() }

internal fun daysTo(day: Long) = Math.round((day - dayStart(System.currentTimeMillis())) / 86_400_000.0).toInt()

private fun dayStart(ms: Long) = Calendar.getInstance().apply { timeInMillis = ms; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

/** "Friday at 7:00 PM" said in a message sent at [sent], as a real time: the next Friday on or after that day. */
internal fun resolveWhen(text: String, sent: Long): Long? {
    val m = Regex("(?i)^(today|tomorrow|tonight|monday|tuesday|wednesday|thursday|friday|saturday|sunday) at (\\d{1,2})(?::(\\d{2}))?\\s?(AM|PM)$").find(text.trim()) ?: return null
    val cal = Calendar.getInstance().apply { timeInMillis = dayStart(sent) }
    when (val d = m.groupValues[1].lowercase()) {
        "today", "tonight" -> {}
        "tomorrow" -> cal.add(Calendar.DAY_OF_YEAR, 1)
        else -> {
            val want = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday").indexOf(d) + 1
            while (cal.get(Calendar.DAY_OF_WEEK) != want) cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }
    var h = m.groupValues[2].toInt() % 12
    if (m.groupValues[4].uppercase() == "PM") h += 12
    cal.set(Calendar.HOUR_OF_DAY, h); cal.set(Calendar.MINUTE, m.groupValues[3].toIntOrNull() ?: 0)
    return cal.timeInMillis
}

private fun nthWeekday(year: Int, month: Int, dow: Int, n: Int): Long {
    val c = Calendar.getInstance().apply { clear(); set(year, month, 1) }
    var count = 0
    while (true) { if (c.get(Calendar.DAY_OF_WEEK) == dow && ++count == n) return c.timeInMillis; c.add(Calendar.DAY_OF_YEAR, 1) }
}

private fun holidays(year: Int): List<Pair<Long, String>> {
    fun d(m: Int, day: Int) = Calendar.getInstance().apply { clear(); set(year, m, day) }.timeInMillis
    return listOf(
        d(0, 1) to "New Year’s Day", d(1, 14) to "Valentine’s Day", d(2, 17) to "St. Patrick’s Day",
        nthWeekday(year, 4, Calendar.SUNDAY, 2) to "Mother’s Day", nthWeekday(year, 5, Calendar.SUNDAY, 3) to "Father’s Day",
        d(6, 4) to "Independence Day", d(9, 31) to "Halloween", nthWeekday(year, 10, Calendar.THURSDAY, 4) to "Thanksgiving",
        d(11, 24) to "Christmas Eve", d(11, 25) to "Christmas", d(11, 31) to "New Year’s Eve",
    )
}

/** Birthdays in your contacts within the next [days] days, as (day, name). Needs contacts access. */
private fun birthdaysAhead(ctx: android.content.Context, today: Long, days: Int): List<Pair<Long, String>> {
    if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return emptyList()
    return runCatching {
        ctx.contentResolver.query(
            BdayData.CONTENT_URI, arrayOf(BdayEvent.START_DATE, BdayData.DISPLAY_NAME, BdayData.CONTACT_ID),
            "${BdayData.MIMETYPE}=? AND ${BdayEvent.TYPE}=?", arrayOf(BdayEvent.CONTENT_ITEM_TYPE, BdayEvent.TYPE_BIRTHDAY.toString()), null,
        )?.use { c ->
            buildList {
                val year = Calendar.getInstance().get(Calendar.YEAR)
                while (c.moveToNext()) {
                    val s = c.getString(0)?.trim() ?: continue
                    if (s.length < 5) continue
                    val mm = s.takeLast(5).take(2).toIntOrNull() ?: continue
                    val dd = s.takeLast(2).toIntOrNull() ?: continue
                    for (y in listOf(year, year + 1)) {
                        val at = Calendar.getInstance().apply { clear(); set(y, mm - 1, dd) }.timeInMillis
                        if (at >= today && at < today + days * 86_400_000L) { add(at to (c.getString(1) ?: continue)); break }
                    }
                }
            }.distinctBy { it.second }
        } ?: emptyList()
    }.getOrDefault(emptyList())
}

private fun comingUp(ctx: android.content.Context, repo: Repo, now: Long): List<Upcoming> {
    val today = dayStart(now)
    val horizon = today + 14 * 86_400_000L
    val out = ArrayList<Upcoming>()
    birthdaysAhead(ctx, today, 14).forEach { (d, name) ->
        out += Upcoming(d, null, if (d == today) "${name.substringBefore(' ')}’s birthday is today" else "${name.substringBefore(' ')}’s birthday", "From your contacts", "bday", person = name)
    }
    val since = now - 7 * 86_400_000L
    val seen = HashSet<String>()
    repo.msgs.forEach { (cid, list) ->
        val c = repo.convs[cid] ?: return@forEach
        list.asReversed().takeWhile { it.ts > since }.forEach { m ->
            if (m.isSys || m.text.isBlank()) return@forEach
            val d = detect(m.text)
            val who = if (m.fromMe) "You" else c.name.substringBefore(' ')
            d.date?.let { w ->
                val at = resolveWhen(w, m.ts) ?: return@let
                if (at < now - 2 * 3600_000L || at > horizon) return@let
                val title = if (c.group) "Plans with ${c.name}" else "Plans with ${c.name.substringBefore(' ')}"
                if (seen.add(cid + "|" + at)) out += Upcoming(dayStart(at), at, title, SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(at)), "plan", cid)
            }
            if (d.track != null && m.ts > now - 3 * 86_400_000L && seen.add("pkg|" + d.track)) out += Upcoming(today, null, "Package on the way", "Tracking from ${if (m.fromMe) "your texts" else who}", "pkg", cid)
        }
    }
    val year = Calendar.getInstance().get(Calendar.YEAR)
    (holidays(year) + holidays(year + 1)).filter { it.first in today until horizon }.forEach { (d, n) -> out += Upcoming(d, null, n, "Holiday", "holiday") }
    if (repo.prefs.state.on("todayCalendar")) calendarEvents(ctx, today, 14).forEach { (at, title, allDay) ->
        out += Upcoming(dayStart(at), if (allDay) null else at, title, if (allDay) "All day · your calendar" else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(at)) + " · your calendar", "event")
    }
    remembered(repo.prefs.state).filter { it.at >= today && it.at < horizon + 60 * 86_400_000L }.forEach { r ->
        out += Upcoming(dayStart(r.at), null, r.title, "You saved this date", "saved", r.convId)
    }
    val gone = repo.prefs.state.lines("todayDismissed").toSet()
    return out.filter { it.id !in gone }.sortedWith(compareBy({ it.day }, { it.at ?: 0L }))
}

private fun dayLabel(day: Long, now: Long): String {
    val diff = ((day - dayStart(now)) / 86_400_000L).toInt()
    return when (diff) { 0 -> "Today"; 1 -> "Tomorrow"; else -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(day)) }
}

private fun addToCalendar(ctx: android.content.Context, u: Upcoming) {
    val at = u.at ?: u.day
    runCatching {
        ctx.startActivity(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, u.title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, at)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, at + if (u.at != null) 2 * 3600_000L else 86_400_000L)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, u.at == null))
    }
}

private fun textPerson(repo: Repo, nav: Nav, name: String, draft: String? = null) {
    val c = repo.convs.values.firstOrNull { !it.group && it.name.equals(name, ignoreCase = true) }
        ?: repo.convs.values.firstOrNull { !it.group && it.name.substringBefore(' ').equals(name.substringBefore(' '), ignoreCase = true) }
    if (c == null) { nav.go(Route.NewChat()); return }
    if (draft != null && p_draftEmpty(repo, c.id)) repo.prefs.edit { it.copy(drafts = it.drafts + (c.id to draft)) }
    nav.openChat(c.id)
}

private fun p_draftEmpty(repo: Repo, id: String) = repo.prefs.state.drafts[id].isNullOrBlank()

@Composable
private fun UpIcon(u: Upcoming, size: Dp = 44.dp) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val conv = u.convId?.let { repo.convs[it] }
    if (u.kind == "plan" && conv != null) WhoAvatar(whoOf(conv, repo, t), size)
    else Box(Modifier.size(size).clip(CircleShape).background(t.ink.copy(alpha = if (t.dark) 0.14f else 0.08f)), contentAlignment = Alignment.Center) {
        Ico(when (u.kind) { "bday" -> Icons.heart; "pkg" -> Icons.box; "holiday" -> Icons.spark; "saved" -> Icons.star; else -> Icons.cal }, t.ink, (size.value * 0.46f).dp)
    }
}

@Composable
private fun UpActions(u: Upcoming, nav: Nav, small: Boolean = false) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val added = u.id in Added.ids
    fun add() { addToCalendar(ctx, u); if (!added) Added.ids.add(u.id) }
    when (u.kind) {
        "plan", "saved" -> if (small) Pill(if (added) "Added" else "Add", false, if (added) Icons.check else null) { add() } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(if (added) "Added" else "Add to calendar", !added, if (added) Icons.check else Icons.cal) { add() }
            Pill("Open message", false) { u.convId?.let { nav.openChat(it) } }
        }
        "bday" -> Pill("Text", false) { u.person?.let { textPerson(repo, nav, it, "Happy birthday!") } }
        "pkg" -> Pill("Open", false) { u.convId?.let { nav.openChat(it) } }
    }
}

@Composable
private fun ComingCard(list: List<Upcoming>, look: TodayLook, nav: Nav, modifier: Modifier, onAll: () -> Unit) {
    val t = LocalTok.current
    val now = System.currentTimeMillis()
    TodayCard(look, modifier) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardLabel("Coming up", if (list.size > 2) "See all" else null, onAll)
            val repo = LocalRepo.current
            list.take(2).forEachIndexed { i, u ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(t.ink.copy(alpha = 0.07f)))
                SwipeRow("Hide", Icons.close, { dismissUpcoming(repo, u.id) }) { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UpIcon(u, 46.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        T(u.title, size = 16.5.sp, weight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, maxLines = 1)
                        T(dayLabel(u.day, now) + " · " + u.sub, size = 13.5.sp, color = t.soft, maxLines = 1)
                    }
                    if (i > 0 || u.kind != "plan") { Spacer(Modifier.width(8.dp)); UpActions(u, nav, small = true) }
                }
                if (i == 0 && u.kind == "plan") UpActions(u, nav)
                } }
            }
        }
    }
}

// ---------- shared with you ----------

class SharedPhoto(val conv: Conv, val msg: Msg, val ref: MediaRef)

private fun sharedPhotos(repo: Repo, now: Long): List<SharedPhoto> {
    val since = now - 7 * 86_400_000L
    return repo.msgs.flatMap { (cid, list) ->
        val c = repo.convs[cid] ?: return@flatMap emptyList()
        list.asReversed().takeWhile { it.ts > since }.filter { !it.fromMe }.flatMap { m -> m.media.filter { it.isImage && !it.waiting }.map { SharedPhoto(c, m, it) } }
    }.sortedByDescending { it.msg.ts }
}

@Composable
private fun SharedTile(s: SharedPhoto, nav: Nav, modifier: Modifier) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    Box(modifier) {
        MediaTile(s.msg, s.ref, s.conv.copy(group = false), Modifier.fillMaxSize(), radius = 16) { openMedia(ctx, repo, nav, s.ref) }
        // Who sent it, as a small face in the corner.
        val who = if (s.conv.group) s.conv.people.firstOrNull { it.id == s.msg.participantId }?.let { whoOf(it) } else null
        Box(Modifier.align(Alignment.BottomStart).padding(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)).padding(1.5.dp)) {
            WhoAvatar(who ?: whoOf(s.conv, repo, t), 22.dp)
        }
    }
}

// ---------- code ----------

class Code(val conv: Conv, val code: String, val at: Long)

private fun latestCode(repo: Repo, now: Long): Code? {
    val since = now - 10 * 60_000L
    return repo.msgs.flatMap { (cid, list) -> list.asReversed().takeWhile { it.ts > since }.filter { !it.fromMe }.mapNotNull { m -> detect(m.text).code?.let { Triple(cid, it, m.ts) } } }
        .maxByOrNull { it.third }?.let { (cid, code, at) -> repo.convs[cid]?.let { Code(it, code, at) } }
}

// ---------- sheets ----------

@Composable
private fun MissedSheet(open: Boolean, list: List<Missed>, nav: Nav, onSnooze: (Conv) -> Unit, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    var peek by remember { mutableStateOf<String?>(null) }
    var sentTo by remember { mutableStateOf<String?>(null) }
    Sheet(open, onClose, 0.85f) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 8.dp)) {
            val n = list.sumOf { it.count }
            T("$n new message" + if (n != 1) "s" else "", size = 24.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp)
            T("From ${list.size} chat" + (if (list.size == 1) "" else "s"), size = 14.sp, color = t.soft)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { m ->
                    // Swipe right: mark read. Swipe left: snooze for an hour. Tap: peek and reply right here.
                    val open = peek == m.conv.id
                    SwipeRow("Read", Icons.read, { repo.markRead(m.conv.id) }, left = Triple("Snooze", Icons.clock) { onSnooze(m.conv) }) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.ink.copy(alpha = if (open) (if (t.dark) 0.09f else 0.06f) else if (t.dark) 0.06f else 0.04f))
                            .animateContentSize(tween(260)).padding(12.dp),
                    ) {
                    Row(Modifier.fillMaxWidth().clickable { peek = if (open) null else m.conv.id }, verticalAlignment = Alignment.CenterVertically) {
                        WhoAvatar(whoOf(m.conv, repo, t), if (open) 40.dp else 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(m.conv.name, size = 16.sp, weight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                                T(listTime(m.conv.ts), size = 12.5.sp, weight = FontWeight.SemiBold, color = t.p)
                            }
                            if (!open) Row(verticalAlignment = Alignment.CenterVertically) {
                                T(repo.previewOf(m.conv), size = 14.sp, color = t.soft, maxLines = 1, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                CountBadge(m.count)
                            }
                        }
                    }
                    if (open) MissedPeek(m.conv.id, nav) { sentTo = m.conv.id; peek = null; repo.toast("Sent to ${m.conv.name.substringBefore(' ')}") }
                    }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(t.fill).clickable { repo.markAllRead(); onClose() }, contentAlignment = Alignment.Center) {
                    T("Mark all read", size = 15.sp, weight = FontWeight.SemiBold, color = t.onFill)
                }
                Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(t.ink.copy(alpha = 0.07f)).clickable { onClose(); HomeView.today = false }, contentAlignment = Alignment.Center) {
                    T("Open Chats", size = 15.sp, weight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ComingSheet(open: Boolean, list: List<Upcoming>, nav: Nav, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val now = System.currentTimeMillis()
    Sheet(open, onClose, 0.85f) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 8.dp)) {
            T("Coming up", size = 24.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp)
            T("The next two weeks", size = 14.sp, color = t.soft)
            Spacer(Modifier.height(10.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                list.groupBy { it.day }.forEach { (day, items) ->
                    T(dayLabel(day, now), size = 13.5.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp))
                    items.forEach { u ->
                        SwipeRow("Hide", Icons.close, { dismissUpcoming(repo, u.id) }, Modifier.padding(bottom = 8.dp)) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.ink.copy(alpha = if (t.dark) 0.06f else 0.04f)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UpIcon(u, 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                T(u.title, size = 15.5.sp, weight = FontWeight.SemiBold, maxLines = 1)
                                T(u.sub, size = 13.sp, color = t.soft, maxLines = 1)
                            }
                            Spacer(Modifier.width(8.dp))
                            UpActions(u, nav, small = true)
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedSheet(open: Boolean, list: List<SharedPhoto>, nav: Nav, onClose: () -> Unit) {
    val t = LocalTok.current
    var who by remember { mutableStateOf<String?>(null) }
    Sheet(open, onClose, 0.9f) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 8.dp)) {
            T("Shared with you", size = 24.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp)
            T("This week", size = 14.sp, color = t.soft)
            Spacer(Modifier.height(12.dp))
            val people = list.map { it.conv }.distinctBy { it.id }
            if (people.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<Conv?>(null) + people).forEach { c ->
                    val on = who == c?.id
                    T(c?.name?.substringBefore(' ') ?: "Everyone", size = 14.sp, weight = FontWeight.SemiBold, color = if (on) t.onFill else t.ink,
                        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) t.fill else t.ink.copy(alpha = 0.06f)).clickable { who = c?.id }.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            val shown = list.filter { who == null || it.conv.id == who }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.heightIn(max = 620.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown, key = { it.msg.key + it.ref.id }) { s -> SharedTile(s, nav, Modifier.fillMaxWidth().aspectRatio(1f)) }
            }
        }
    }
}


// ---------- the bottom bar ----------

/** One step off the page: lighter on dark, darker on light, so the bubble stands out even on a plain background. */
private fun dockTint(t: Tok): Color = lerp(t.bg, lerp(t.ink, t.p, 0.4f), if (!t.dark) 0.1f else if (t.bg == Color.Black) 0.35f else 0.22f)

/**
 * Bottom right: one frosted bubble holding the switch (a house on Today goes to Chats, a star on Chats goes
 * to Today) and Search, beside the + bubble. With Today turned off, the bubble holds only Search.
 */
@Composable
fun HomeDock(nav: Nav, onToday: Boolean, showSwitch: Boolean, bg: Color?, ground: Color? = null, modifier: Modifier = Modifier) {
    val t = LocalTok.current
    val motion = LocalMotion.current
    val searchAt = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    val newAt = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    fun fromBtn(c: androidx.compose.ui.layout.LayoutCoordinates?) = c?.takeIf { it.isAttached }?.boundsInRoot()?.let { com.jpetrydesign.pyng.ui.Morph(it, it.width / 2) }
    val pill = RoundedCornerShape(30.dp)
    // The + is your button color as frosted glass. Its icon switches to plain ink if the lighter tint stops it from standing out.
    // With nothing to blur with (a plain color behind Today), both stay solid, or shapes would show right through.
    val blurs = !t.solid && (LocalSceneFrost.current != null || LocalHaze.current != null)
    val plus = t.plusFlat.copy(alpha = if (blurs) 0.7f else 1f)
    val bar = if (bg == null || blurs) bg else bg.copy(alpha = 1f)
    val seen = plus.compositeOver(ground ?: t.bg)
    fun gap(a: Color, b: Color): Float { val x = a.luminance() + 0.05f; val y = b.luminance() + 0.05f; return maxOf(x, y) / minOf(x, y) }
    val plusInk = if (gap(t.plusInk, seen) >= 3.6f) t.plusInk else listOf(t.plusInk, Color.White, Color(0xFF12151F)).maxBy { gap(it, seen) }
    Row(modifier.navigationBarsPadding().padding(end = 18.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.height(60.dp).then(if (bar != null) Modifier.todayFrost(pill, bar, ground ?: bar) else Modifier.glassRim(pill).tintFrost(pill, dockTint(t), if (t.dark) 0.82f else 0.8f))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showSwitch) {
                Box(Modifier.size(48.dp).clip(CircleShape).press(0.88f) { HomeView.today = !onToday }, contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        onToday,
                        transitionSpec = {
                            if (motion) (fadeIn(tween(150, 40)) + scaleIn(androidx.compose.animation.core.spring(0.55f, 700f), initialScale = 0.7f)) togetherWith (fadeOut(tween(110)) + scaleOut(tween(140), targetScale = 0.7f))
                            else fadeIn(tween(90)) togetherWith fadeOut(tween(90))
                        },
                        label = "switch",
                    ) { today ->
                        if (today) Ico(Icons.house, t.ink, 23.dp, 1.9f)
                        else Ico(Icons.star, t.ink, 23.dp, 1.9f)
                    }
                    // On Chats, a dot says something's waiting on Today.
                    if (!onToday) {
                        val repo = LocalRepo.current
                        val waiting by remember { derivedStateOf { missedOf(repo).any { m -> !automated(m.conv, m.conv.preview) || spamCheck(m.conv, m.conv.preview) == null } } }
                        androidx.compose.animation.AnimatedVisibility(waiting, Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp), enter = scaleIn(androidx.compose.animation.core.spring(0.5f, 500f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(t.plusFlat))
                        }
                    }
                }
                Box(Modifier.width(1.dp).height(22.dp).background(t.ink.copy(alpha = 0.12f)))
            }
            Box(Modifier.size(48.dp).onGloballyPositioned { searchAt[0] = it }.clip(CircleShape).press(0.88f) { nav.go(Route.Search, fromBtn(searchAt[0])) }, contentAlignment = Alignment.Center) {
                SolidSearch(t.ink, 23.dp)
            }
        }
        Box(
            Modifier.size(60.dp).onGloballyPositioned { newAt[0] = it }
                .then(if (bg != null) Modifier.todayFrost(CircleShape, plus, ground ?: bg) else Modifier.glassRim(CircleShape).tintFrost(CircleShape, t.plusFlat, plus.alpha))
                .press(0.9f) { nav.go(Route.NewChat(), fromBtn(newAt[0])) },
            contentAlignment = Alignment.Center,
        ) { SolidCompose(plusInk, t.plusFlat, 27.dp) }
    }
}
