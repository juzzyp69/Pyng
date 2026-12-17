package com.jpetrydesign.pyng.ui.screens

import com.jpetrydesign.pyng.ui.kit.Springs

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jpetrydesign.pyng.ui.kit.glassSource
import com.jpetrydesign.pyng.ui.kit.LocalGlass
import com.jpetrydesign.pyng.ui.kit.pane
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jpetrydesign.pyng.data.Conv
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.Route
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.Hairline
import com.jpetrydesign.pyng.ui.kit.semanticsLabel
import com.jpetrydesign.pyng.ui.kit.CountBadge
import com.jpetrydesign.pyng.ui.kit.enterOnce
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalHaze
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.SheetAction
import com.jpetrydesign.pyng.ui.kit.SheetGroup
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.TypingDots
import com.jpetrydesign.pyng.ui.kit.cardEdge
import com.jpetrydesign.pyng.ui.kit.edge
import com.jpetrydesign.pyng.ui.kit.enter
import com.jpetrydesign.pyng.ui.kit.frost
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.LocalTok
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** One pinned chat as the pinned layouts draw it. */
private class Pin(val c: Conv, val who: Who, val count: Int, val typing: Boolean, val preview: String)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(nav: Nav, wide: Boolean) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val haze = remember { HazeState() }
    // The peek itself is drawn by the app above every pane (so on a Fold it centers over the whole screen).
    val peek = com.jpetrydesign.pyng.ui.LocalPeek.current
    var menuFor by peek::conv
    // Edit pins: the pinned chats wiggle, drag to reorder, tap the minus to unpin, Done to finish.
    // Outside it, holding a chat only opens its menu, so it's always clear when you're editing.
    var editPins by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = editPins) { editPins = false }
    val now = System.currentTimeMillis()

    // The full list is fetched at most every 10 minutes; in between, reconnecting catches up the newest chats.
    LaunchedEffect(Unit) {
        if (repo.convs.isEmpty() || System.currentTimeMillis() - repo.lastFullRefresh > 10 * 60_000L) repo.refresh()
        else if (!repo.hub.engine.isConnected) repo.hub.io { e -> if (e.isPaired) e.start() }
    }
    val ctx = LocalContext.current
    var askPerms by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!repo.demo && p.permsAsked < 1 && missingPerms(ctx).isNotEmpty()) { kotlinx.coroutines.delay(700); askPerms = true }
        when (repo.demoOpen) {
            "rowmenu" -> menuFor = repo.convs["c6"] ?: repo.convs["g1"]
            "editpins" -> editPins = true
            "strip" -> nav.strip = true
            "perms" -> askPerms = true
            "select" -> Selecting.ids = setOf("c1", "c3", "c6").filter { it in repo.convs }.toSet()
        }
        if (repo.demoOpen !in LATER_OPENS) repo.demoOpen = null
    }

    val all = repo.convs.values.toList()
    val layout = p.pinLayout
    // A person with more than one number shows once, as the chat with their newest message.
    val joins = repo.joins.state
    LaunchedEffect(joins) { repo.joins.remember() }
    LaunchedEffect(Unit) { repo.watchContacts() }
    fun unreadOf(c: Conv): Boolean = (joins.group[c.id] ?: listOf(c.id)).any { id -> repo.convs[id]?.let { it.unread || it.id in p.markedUnread } == true }
    fun countOf(c: Conv): Int {
        if (!unreadOf(c)) return 0
        val list = repo.msgs[c.id] ?: return 1
        return list.takeLastWhile { !it.fromMe }.size.coerceIn(1, 99)
    }
    fun typingOf(c: Conv) = (repo.typing[c.id] ?: 0L) > now
    val spamLocal = all.filter { c ->
        c.status == "active" && c.id !in p.notSpam && !c.fromMe && ((p.on("spam") && spamCheck(c, c.preview) != null) || repo.hasBlockedWord(c.preview))
    }.map { it.id }.toSet()
    val trashed = repo.trashedChats()
    val snoozedNow = p.snoozed.filterValues { it > now }.keys
    val active = all.filter { it.status == "active" && it.id !in spamLocal && it.id !in trashed && it.id !in snoozedNow && (joins.group[it.id]?.firstOrNull() ?: it.id) == it.id }
    // Texts from numbers you don't know: a slim card offers to review them. Nothing is hidden.
    val unknownIds = if (p.on("unknownFilter")) active.filter { c -> !c.known && !c.business && !c.fromMe && unreadOf(c) && c.id !in p.dismissedUnknown }.map { it.id } else emptyList()
    var unknownSheet by remember { mutableStateOf(false) }
    // Categories along the top (optional): Priority, Primary, Favorites and your own.
    val catsOn = p.on("cats")
    var catPick by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("primary") }
    val catList = buildList {
        if (p.on("catPriority")) add("priority" to "Priority")
        add("primary" to "Primary")
        if (p.on("catFavs")) add("favorites" to "Favorites")
        p.categories.forEach { add(it.id to it.name) }
    }
    val cat = if (catsOn && catList.any { it.first == catPick }) catPick else "primary"
    val awayFromPrimary = p.categories.filter { !it.alsoPrimary }.flatMap { it.chats }.toSet()
    // Worked out once per change to your chats, not on every frame (Priority reads each preview).
    val unreadNow = active.count { unreadOf(it) }
    val priorityIds = remember(catsOn, active.size, active.maxOfOrNull { it.ts }, unreadNow, p.favs) {
        if (!catsOn) emptySet() else active.filter { c ->
            c.id in p.favs || (unreadOf(c) && !c.business && (c.known || detect(c.preview).code != null)) ||
                (unreadOf(c) && c.known && (c.preview.trimEnd().endsWith("?") || detect(c.preview).date != null))
        }.mapTo(HashSet()) { it.id }
    }
    fun inCat(c: Conv, id: String): Boolean = when (id) {
        "primary" -> !catsOn || c.id !in awayFromPrimary
        "priority" -> c.id in priorityIds
        "favorites" -> c.id in p.favs
        else -> p.categories.firstOrNull { it.id == id }?.chats?.contains(c.id) == true
    }
    val unreadByCat = remember(catList, priorityIds, active.size, unreadNow, p.categories, p.favs) {
        catList.associate { (id, _) -> id to active.count { unreadOf(it) && inCat(it, id) } }
    }
    fun catUnread(id: String) = unreadByCat[id] ?: 0
    var newCatSheet by remember { mutableStateOf(false) }

    var profileMenu by remember { mutableStateOf(false) }
    // Screenshots can open these too (demo only).
    LaunchedEffect(Unit) {
        when (repo.demoOpen) {
            "profile" -> profileMenu = true
            "unknown" -> unknownSheet = true
            "snooze" -> SnoozeFor.conv = repo.convs["c6"] ?: repo.convs["g1"]
            "newcat" -> newCatSheet = true
        }
        if (repo.demoOpen in LATER_OPENS) repo.demoOpen = null
    }
    val pinnedIds = p.pinned.filter { id -> active.any { it.id == id } }

    // Dragging: a pinned chat (to reorder or drag out) or a list row (to drag up into pins).
    val listState = rememberLazyListState()
    var barH by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val dh = remember { DragHolder() }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragFromRow by remember { mutableStateOf(false) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var dragMoved by remember { mutableStateOf(false) }
    var inZone by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val ghostLift = with(density) { 46.dp.toPx() }
    val previewIds = dragId.takeIf { dragMoved }.let { id ->
        if (id == null) pinnedIds
        else {
            val without = pinnedIds - id
            if (inZone && (!dragFromRow || without.size < 8)) without.toMutableList().apply { add(target.coerceIn(0, size), id) } else without
        }
    }
    val pins = (if (cat == "primary") previewIds else emptyList()).mapNotNull { id -> active.firstOrNull { it.id == id } }.map { c ->
        Pin(c, whoOf(c, repo, t), countOf(c), typingOf(c), (if (c.fromMe) "You: " else if (c.group && c.sender.isNotBlank()) c.sender.substringBefore(' ') + ": " else "") + repo.previewOf(c))
    }
    val rows = if (cat != "primary") active.filter { inCat(it, cat) }.sortedByDescending { it.ts }
        else (if (layout == "List") pins.map { it.c } else emptyList()) + active.filter { it.id !in pinnedIds && inCat(it, "primary") }.sortedByDescending { it.ts }
    val archCount = all.count { it.status == "archived" }
    val spamCount = all.count { it.status == "spam" || it.status == "blocked" } + spamLocal.size
    val newCount = active.count { unreadOf(it) && !p.isMuted(it.id) }

    // Hold = menu. Only once the finger moves does the chat lift and follow it (like the home screen).
    val dragScope = rememberCoroutineScope()
    val ghostPos = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val ghostScale = remember { Animatable(1f) }
    val ghostAlpha = remember { Animatable(1f) }
    var ghostId by remember { mutableStateOf<String?>(null) }
    var ghostSize by remember { mutableStateOf(64.dp) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val shake = remember { Animatable(0f) }
    val slop = with(density) { 10.dp.toPx() }

    fun liftAt(id: String, at: Offset, center: Offset, size: androidx.compose.ui.unit.Dp, fromRow: Boolean) {
        dragId = id; dragFromRow = fromRow; dragMoved = false
        dragPointer = at; dragStart = at
        grab = center - at; origin = center; ghostSize = size
        inZone = !fromRow
        target = pinnedIds.indexOf(id).coerceAtLeast(0)
        dh.active = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuFor = if (editPins) null else repo.convs[id]
    }
    fun startDrag(id: String) {
        dragMoved = true
        menuFor = null
        ghostId = id
        dh.animUntil = Long.MAX_VALUE
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        dragScope.launch {
            ghostPos.snapTo(dragPointer + grab)
            ghostAlpha.snapTo(1f)
            launch { ghostScale.snapTo(1f); ghostScale.animateTo(1.12f, spring(dampingRatio = Springs.JellyD, stiffness = Springs.JellyS)) }
            launch { ghostAlpha.animateTo(0.94f, tween(140)) }
        }
    }
    dh.onMove = move@{ at ->
        val id = dragId ?: return@move
        dragPointer = at
        if (!dragMoved) { if (editPins && (at - dragStart).getDistance() > slop) startDrag(id) else return@move }
        val g = at + grab
        dragScope.launch { ghostPos.snapTo(g) }
        val z = dh.zone
        // The pinned area reaches a little past its edges, so it's easy to hit.
        val now = z != null && z.inflate(with(density) { 20.dp.toPx() }).contains(g)
        if (now != inZone) {
            inZone = now
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (now && dragFromRow && pinnedIds.size >= 8) dragScope.launch { shake.snapTo(0f); for (x in listOf(10f, -9f, 7f, -5f, 3f, 0f)) shake.animateTo(x, tween(45)) }
        }
        if (now) {
            val n = (pinnedIds - id).size + 1
            // Move only once the chat's center is inside another slot: no flicker on the boundaries.
            val inside = (0 until n).firstOrNull { i -> dh.slots[i]?.contains(g) == true }
            val next = inside ?: if (!dh.hadSlot) (0 until n).mapNotNull { i -> dh.slots[i]?.let { i to (it.center - g).getDistanceSquared() } }.minByOrNull { it.second }?.first else null
            if (next != null) dh.hadSlot = true
            if (next != null && next != target) { target = next; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        } else dh.hadSlot = false
    }
    dh.onDrop = drop@{
        val id = dragId ?: return@drop
        dh.active = false
        dh.hadSlot = false
        if (!dragMoved) { dragId = null; return@drop } // the menu is already open
        dh.animUntil = System.currentTimeMillis() + 900
        val order = previewIds
        val cur = repo.prefs.state.pinned
        val full = pinnedIds.size >= 8 && id !in pinnedIds
        val landing = dh.slots[target]?.center
        var vanish = false
        var dest: Offset = origin
        when {
            dragFromRow && inZone && !full -> {
                repo.prefs.edit { it.copy(pinned = order + cur.filter { x -> x !in order }) }
                repo.toast("Pinned") { repo.prefs.edit { it.copy(pinned = cur) } }
                dest = landing ?: origin
            }
            dragFromRow && inZone -> repo.toast("Unpin a chat first (8 max)")
            dragFromRow -> {}
            inZone -> {
                if (order != pinnedIds) repo.prefs.edit { it.copy(pinned = order + cur.filter { x -> x !in order }) }
                dest = landing ?: origin
            }
            else -> {
                repo.prefs.edit { it.copy(pinned = cur.filter { x -> x != id }) }
                repo.toast("Unpinned") { repo.prefs.edit { it.copy(pinned = cur) } }
                vanish = true
            }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        dragId = null
        // The lifted chat glides into place (or back home, or fades away when unpinned).
        dragScope.launch {
            if (vanish) {
                launch { ghostScale.animateTo(0.6f, tween(200)) }
                ghostAlpha.animateTo(0f, tween(200))
            } else {
                launch { ghostScale.animateTo(1f, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) }
                ghostPos.animateTo(dest, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS))
            }
            ghostId = null
        }
    }
    if (layout == "List") dh.zone = null
    // Scroll the list while a dragged chat is held near the top or bottom edge.
    LaunchedEffect(dragId) {
        if (dragId == null) return@LaunchedEffect
        val edge = with(density) { 150.dp.toPx() }
        while (dragId != null) {
            withFrameNanos { }
            val y = dragPointer.y
            if (y < edge) listState.scrollBy(-(edge - y) / 10f)
            else if (dh.height > 0 && y > dh.height - edge) listState.scrollBy((y - (dh.height - edge)) / 10f)
        }
    }
    LaunchedEffect(pinnedIds.isEmpty()) { if (pinnedIds.isEmpty()) editPins = false }
    val pinCtl = PinCtl(
        dh = dh, dragId = ghostId, open = { id -> nav.openChat(id) }, lift = { id, at, center -> liftAt(id, at, center, 72.dp, false) },
        dropActive = dragId != null && dragMoved && inZone, shake = shake.value, editing = editPins,
        unpin = { id ->
            val cur = repo.prefs.state.pinned
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            dh.animUntil = System.currentTimeMillis() + 900
            repo.prefs.edit { it.copy(pinned = cur.filter { x -> x != id }) }
            repo.toast("Unpinned") { repo.prefs.edit { it.copy(pinned = cur) } }
        },
    )

    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { dh.home = it; dh.height = it.size.height.toFloat() }
            // While something is lifted, this box follows the finger before anything else sees it.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (!dh.active) continue
                        val ch = e.changes.firstOrNull() ?: continue
                        if (ch.pressed) { dh.onMove(ch.position); ch.consume() } else { ch.consume(); dh.onDrop() }
                    }
                }
            },
    ) {
        // With pins at the top, the chats sit on a sheet that slides up over them and snaps open or shut.
        val sheetMode = pins.isNotEmpty() && layout != "List" && layout != "Dock"
        // The list sits flat on the screen's own background, so the whole page reads as one surface.
        val sheetBg = t.bg
        var pinsH by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        var revealTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        LaunchedEffect(sheetMode) {
            if (!sheetMode) return@LaunchedEffect
            var last = 0
            var dir = 0
            var armed = false
            snapshotFlow { Triple(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, listState.isScrollInProgress) }.collect { (idx, off, moving) ->
                val h = pinsH.takeIf { it > 0 } ?: return@collect
                val y = if (idx == 0) off else h
                if (y != last) { dir = if (y > last) 1 else -1; last = y }
                val pr = y.toFloat() / h
                // Once the pins were covered, uncovering them plays the jelly rise.
                // Covered: the pins hide (a negative tick), so they stay hidden until they pop back in.
                if (pr > 0.85f && !armed) { armed = true; revealTick = -(kotlin.math.abs(revealTick) + 1) }
                if (armed && pr < 0.7f) { armed = false; revealTick = kotlin.math.abs(revealTick) + 1 }
                if (!moving && idx == 0 && off in 1 until h) {
                    val collapse = when { pr > 0.85f -> true; pr < 0.15f -> false; else -> dir > 0 }
                    if (collapse && !listState.canScrollForward) return@collect
                    launch { if (collapse) listState.animateScrollToItem(1) else listState.animateScrollToItem(0) }
                }
            }
        }
        val onSheet = if (sheetMode) Modifier.fillMaxWidth().background(sheetBg).padding(horizontal = 18.dp) else Modifier
        val glide = com.jpetrydesign.pyng.ui.kit.LocalMotion.current
        Box(Modifier.fillMaxSize()) {
        // Everything under the top bar is one flat surface, whichever way the pins are laid out.
        Box(Modifier.fillMaxSize().background(t.bg))
        androidx.compose.runtime.CompositionLocalProvider(LocalHaze provides haze) {
            LazyColumn(
                Modifier.fillMaxSize().glassSource(haze),
                state = listState,
                contentPadding = PaddingValues(start = if (sheetMode) 0.dp else 18.dp, end = if (sheetMode) 0.dp else 18.dp, top = with(density) { if (barH > 0) barH.toDp() else WindowInsets.statusBars.getTop(this).toDp() + 66.dp } + 14.dp, bottom = 150.dp),
            ) {
                if (sheetMode) {
                    item("pins") {
                        // Held in place while the sheet scrolls over it, dimming slightly as it's covered.
                        Box(
                            Modifier.fillMaxWidth().onSizeChanged { pinsH = it.height }.graphicsLayer {
                                // Once the sheet is all the way up the pins stay hidden, so they never drift up behind the top bar.
                                val covered = listState.firstVisibleItemIndex != 0
                                val off = if (!covered) listState.firstVisibleItemScrollOffset.toFloat() else pinsH.toFloat()
                                val pr = if (covered) 1f else if (pinsH > 0) (off / pinsH).coerceIn(0f, 1f) else 0f
                                val tail = ((pr - 0.75f) / 0.25f).coerceIn(0f, 1f)
                                translationY = off
                                alpha = (1f - 0.35f * pr) * (1f - tail * tail * (3f - 2f * tail))
                                scaleX = 1f - 0.04f * pr
                                scaleY = 1f - 0.04f * pr
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                            }.padding(horizontal = if (layout == "Grid" || layout == "Large") 12.dp else 18.dp),
                        ) { PinnedArea(layout, pins, pinCtl, p.pinStyle, revealTick) }
                    }
                    item("sheetTop") {
                        // No card edge: the list's top fades in, and a slim line in the theme color marks where it starts.
                        Box(
                            Modifier.fillMaxWidth().height(22.dp)
                                .background(Brush.verticalGradient(0f to sheetBg.copy(alpha = 0f), 0.6f to sheetBg)),
                            contentAlignment = Alignment.TopCenter,
                        ) { Box(Modifier.padding(top = 9.dp).size(56.dp, 3.dp).clip(RoundedCornerShape(1.5.dp)).background(t.p.copy(alpha = if (t.dark) 0.30f else 0.26f))) }
                    }
                } else if (pins.isEmpty() && rows.isNotEmpty()) {
                    item("nopins") {
                        DisposableEffect(Unit) { onDispose { dh.zone = null } }
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                .onGloballyPositioned { c -> dh.home?.let { h -> runCatching { dh.zone = h.localBoundingBoxOf(c) } } }
                                .clip(RoundedCornerShape(26.dp)).pane(RoundedCornerShape(26.dp)).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.pinned, t.p, 20.dp) }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                T("Pin your favorite people", size = 14.5.sp, weight = FontWeight.SemiBold)
                                T("Hold a chat and drag it here, or tap Pin.", size = 12.5.sp, color = t.soft, lineHeight = 17.sp)
                            }
                        }
                    }
                }
                if (rows.isEmpty() && repo.loading && all.isEmpty()) item("skeleton") { Box(onSheet) { SkeletonRows(t) } }
                if (rows.isEmpty() && !repo.loading) {
                    item("empty") {
                        Column(onSheet.fillMaxWidth().padding(vertical = 64.dp, horizontal = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(84.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(if (repo.loadError != null) Icons.warn else Icons.message, t.p, 36.dp, 1.7f) }
                            Spacer(Modifier.height(12.dp))
                            T(if (repo.loadError != null) "Couldn't load your chats" else "Nothing here yet", size = 18.sp, weight = FontWeight.SemiBold)
                            T(
                                if (repo.loadError != null) "Your phone may be asleep or offline. Opening Google Messages on it usually helps."
                                else "Start a conversation and it'll show up here.",
                                size = 13.5.sp, color = t.soft, align = TextAlign.Center, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp),
                            )
                            Spacer(Modifier.height(16.dp))
                            T(
                                if (repo.loadError != null) "Try again" else "Start a chat", size = 14.5.sp, weight = FontWeight.SemiBold, color = t.onFill,
                                modifier = Modifier.clip(RoundedCornerShape(22.dp)).background(t.fill)
                                    .clickable { if (repo.loadError != null) repo.refresh() else nav.go(Route.NewChat()) }.padding(horizontal = 22.dp, vertical = 11.dp),
                            )
                        }
                    }
                }
                if (unknownIds.isNotEmpty() && !editPins) item("unknown") { Box(onSheet) { UnknownCard(unknownIds.size) { unknownSheet = true } } }
                items(rows, key = { "r:" + it.id }, contentType = { "row" }) { c ->
                    val i = rows.indexOf(c)
                    Box((if (glide) Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) else Modifier).then(onSheet)) { ConvRow(
                        c = c, index = i, pinMark = layout == "List" && c.id in pinnedIds, count = countOf(c), unread = unreadOf(c),
                        typing = typingOf(c), selected = wide && (nav.top as? Route.Thread)?.id == c.id,
                        onOpen = { nav.openChat(c.id) }, onMenu = { menuFor = c },
                        onOpenFrom = if (wide) null else ({ m -> nav.openChat(c.id, from = m) }),
                        lifted = ghostId == c.id,
                        onLift = if (layout == "List") null else ({ at, center, size -> liftAt(c.id, at, center, size, true) }), home = dh,
                        onSwipe = { side -> swipeAct(repo, c, if (side > 0) p.opt("swipeR") else p.opt("swipe")) },
                        onPick = if (editPins) null else ({
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Selecting.ids = Selecting.ids + c.id
                        }),
                        picked = if (Selecting.ids.isNotEmpty()) c.id in Selecting.ids else null,
                        onToggle = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Selecting.ids = if (c.id in Selecting.ids) Selecting.ids - c.id else Selecting.ids + c.id
                        },
                    )
                    }
                }
                // Older chats load as you reach the bottom of the list.
                if (repo.moreConvs == true && !editPins) item("older") {
                    LaunchedEffect(rows.size) { repo.loadOlderConvs() }
                    Box(onSheet.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(color = t.soft, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    }
                }
                // Snoozed, Archived and Spam share one quiet line under the chats instead of a row each.
                val folders = listOfNotNull(
                    if (snoozedNow.isNotEmpty() && cat == "primary") Triple(Icons.clock, "Snoozed ${snoozedNow.size}", "snoozed") else null,
                    if (archCount > 0) Triple(Icons.archive, "Archived $archCount", "archived") else null,
                    if (spamCount > 0) Triple(Icons.shield, "Spam $spamCount", "spam") else null,
                )
                if (folders.isNotEmpty()) item("folders") { Box(onSheet) { FolderLine(folders) { nav.go(Route.Lists(it)) } } }
                item("hint") { Box(if (sheetMode) onSheet.heightIn(min = 400.dp) else Modifier.fillMaxWidth()) {
                    // The swipe tip shows the first two times Home opens, then it's gone for good.
                    val tipRuns = remember { repo.prefs.state.opts["swipeTipRuns"]?.toIntOrNull() ?: 0 }
                    LaunchedEffect(Unit) { if (tipRuns < 2) repo.prefs.setOpt("swipeTipRuns", (tipRuns + 1).toString()) }
                    val v = mapOf("Read/Unread" to "mark read", "Archive" to "archive", "Delete" to "delete", "Pin" to "pin", "Mute" to "mute")
                    val parts = listOfNotNull(v[p.opt("swipeR")]?.let { "swipe right to $it" }, v[p.opt("swipe")]?.let { "swipe left to $it" })
                    if (tipRuns < 2 && parts.isNotEmpty() && rows.isNotEmpty()) T(
                        parts.joinToString(", ").replaceFirstChar { it.uppercase() }, size = 11.5.sp, color = t.faint, align = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                } }
            }

            // The title bar stays pinned at the top; the chats slide under its frost.
            com.jpetrydesign.pyng.ui.kit.TopBar(haze, Modifier.align(Alignment.TopCenter).onSizeChanged { barH = it.height }) {
              Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 4.dp, bottom = if (catsOn && !editPins) 10.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        // The big title eases down a size as the chats scroll under it, the One UI way.
                        T("Messages", size = 28.sp, weight = FontWeight.Bold, letterSpacing = (-0.9).sp, lineHeight = 32.sp, modifier = Modifier.graphicsLayer {
                            val k = if (listState.firstVisibleItemIndex > 0) 1f else (listState.firstVisibleItemScrollOffset / (140.dp.toPx())).coerceIn(0f, 1f)
                            val sc = 1f - 0.18f * k
                            scaleX = sc; scaleY = sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        })
                        // "12 unread messages" or "You're all caught up" greets you, then tucks away after a few
                        // seconds and the chats slide up into the space. Anything you need to act on stays.
                        val status by repo.hub.connection.collectAsState()
                        var greet by remember { mutableStateOf(true) }
                        LaunchedEffect(Unit) { kotlinx.coroutines.delay(6500); greet = false }
                        val urgent = (repo.loading && all.isEmpty()) || status == "relink" || status == "phone_not_responding" || status == "reconnecting" || status == "connecting" || cat != "primary"
                        val unreadMsgs = remember(newCount, repo.msgs.size) {
                            active.filter { unreadOf(it) && !p.isMuted(it.id) }.sumOf { c ->
                                repo.msgs[c.id]?.filter { it.visible && !it.isSys }?.takeLastWhile { !it.fromMe }?.size?.coerceAtLeast(1) ?: 1
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            greet || urgent,
                            enter = androidx.compose.animation.expandVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), expandFrom = Alignment.Top) + fadeIn(tween(220)),
                            exit = androidx.compose.animation.shrinkVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), shrinkTowards = Alignment.Top) + fadeOut(tween(200)),
                        ) {
                        Column {
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = when {
                            status == "relink" -> Modifier.clickable { nav.go(Route.Setup()) }
                            // Tap "12 unread messages" to read them all.
                            !urgent && unreadMsgs > 0 -> Modifier.clip(RoundedCornerShape(10.dp)).clickable { repo.markAllRead() }
                            else -> Modifier
                        }) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(t.dot))
                            Spacer(Modifier.width(8.dp))
                            T(
                                when {
                                    repo.loading && all.isEmpty() -> "Loading your chats…"
                                    status == "relink" -> "Tap to link Google Messages again"
                                    status == "phone_not_responding" -> "Your phone isn't responding"
                                    status == "reconnecting" || status == "connecting" -> "Connecting…"
                                    cat != "primary" -> catList.firstOrNull { it.first == cat }?.second.orEmpty() + " · " + catUnread(cat).let { if (it > 0) "$it unread" else "all read" }
                                    unreadMsgs > 0 -> "$unreadMsgs unread message" + if (unreadMsgs > 1) "s" else ""
                                    else -> "You’re all caught up"
                                },
                                size = 13.sp, weight = FontWeight.Medium, color = t.soft,
                            )
                        }
                        }
                        }
                    }
                    val photo = p.profilePhoto.ifEmpty { null }
                    Box(Modifier.align(Alignment.Top)) {
                        Box(Modifier.size(44.dp).edge(CircleShape, elevation = 8.dp).clip(CircleShape).press(0.92f) { profileMenu = true }) {
                            Avatar(photo, com.jpetrydesign.pyng.ui.kit.initialsOf(p.profileName.ifBlank { "Me" }), 44.dp, t.tone, t.p)
                        }
                        ProfileMenu(profileMenu, nav, trashCount = p.trash.size) { profileMenu = false }
                    }
                }
                if (catsOn && !editPins) CategoryBar(catList, cat, ::catUnread, onPick = { catPick = it }, onAdd = { newCatSheet = true })
              }
            }

            if (layout == "Dock" && pins.isNotEmpty()) {
                Row(
                    Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 18.dp, bottom = 28.dp, end = 168.dp)
                        .onGloballyPositioned { c -> dh.home?.let { h -> runCatching { dh.zone = h.localBoundingBoxOf(c); dh.area = c } } }
                        .height(60.dp).edge(RoundedCornerShape(30.dp)).frost(RoundedCornerShape(30.dp), t.fab)
                        .horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    pins.forEachIndexed { i, pin ->
                        PinItem(pin, i, pinCtl, Modifier.enterOnce("pin:$layout:" + pin.c.id, i, pop = true)) {
                            val badgeHaze = remember { dev.chrisbanes.haze.HazeState() }
                            Box(Modifier.size(46.dp)) {
                                Box(if (pin.count > 0) Modifier.hazeSource(badgeHaze) else Modifier) { WhoAvatar(pin.who, 46.dp, 15.sp) }
                                if (pin.count > 0) {
                                    CountBadge(pin.count, h = 20.dp, modifier = Modifier.align(Alignment.TopEnd).offset(4.dp, (-3).dp), haze = badgeHaze)
                                }
                            }
                        }
                    }
                }
            }

            val fabAlpha by androidx.compose.animation.core.animateFloatAsState(if ((dragId != null && dragMoved) || editPins) 0f else 1f, label = "fab")
            // Rows fade out before they reach the buttons, so no preview text sits under them.
            // Only a faint haze at the very bottom; the buttons' own shadows lift them off the list.
            val fadeTo = if (sheetMode) sheetBg else t.bg
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(52.dp).graphicsLayer { alpha = fabAlpha }
                    .background(Brush.verticalGradient(0f to fadeTo.copy(alpha = 0f), 1f to fadeTo.copy(alpha = 0.5f))),
            )
            // Selecting chats: a frosted bar with what you can do to all of them.
            val picking = Selecting.ids.isNotEmpty()
            androidx.activity.compose.BackHandler(enabled = picking) { Selecting.ids = emptySet() }
            val pickK by animateFloatAsState(if (picking) 1f else 0f, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), label = "pickBar")
            if (pickK > 0.01f) SelectBar(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 22.dp)
                    .graphicsLayer { alpha = pickK.coerceIn(0f, 1f); translationY = (1f - pickK) * 120.dp.toPx() },
                rows,
            )
            Row(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 28.dp)
                    .graphicsLayer { alpha = fabAlpha * (1f - pickK).coerceIn(0f, 1f); translationY = pickK * 40.dp.toPx() },
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                // Frosted glass: light blur, mostly see-through, with a bright rim instead of a heavy shadow.
                val searchAt = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
                val newAt = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
                // Search and New message grow out of their buttons.
                fun fromBtn(c: androidx.compose.ui.layout.LayoutCoordinates?) = c?.takeIf { it.isAttached }?.boundsInRoot()?.let { com.jpetrydesign.pyng.ui.Morph(it, it.width / 2) }
                Box(
                    Modifier.size(60.dp).onGloballyPositioned { searchAt[0] = it }.shadow(14.dp, CircleShape, clip = false, ambientColor = t.shadow.copy(alpha = 0.22f), spotColor = t.shadow.copy(alpha = 0.28f))
                        .glassRim(CircleShape).frost(CircleShape, if (t.solid) t.fab else t.fab.copy(alpha = if (t.dark) 0.14f else 0.2f), 9.dp).press(0.9f) { nav.go(Route.Search, fromBtn(searchAt[0])) },
                    contentAlignment = Alignment.Center,
                ) {
                    SolidSearch(t.ink, 24.dp)
                    // A soft glowing dot when today has a moment: a birthday, a plan or a package.
                    val ctx0 = LocalContext.current
                    // Worked out off the main thread (it reads contacts and scans recent texts), so Home never stutters.
                    val dot by androidx.compose.runtime.produceState(false, repo.msgs.size, repo.convs.values.maxOfOrNull { it.ts }, p.opt("momentsHide")) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { Moments.worthADot(ctx0, repo) }.getOrDefault(false) }
                    }
                    if (dot) {
                        // One soft pulse when it appears, then it rests (nothing animating forever on Home).
                        val g = remember { Animatable(1f) }
                        val pulse = com.jpetrydesign.pyng.ui.kit.LocalMotion.current
                        LaunchedEffect(Unit) { if (pulse) { g.animateTo(0.5f, tween(450)); g.animateTo(1f, tween(450)) } }
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(top = 11.dp, end = 11.dp).size(11.dp)
                                .graphicsLayer { alpha = g.value }
                                .shadow(6.dp, CircleShape, ambientColor = t.p, spotColor = t.p).clip(CircleShape).background(t.p)
                                .border(1.5.dp, t.bg.copy(alpha = 0.8f), CircleShape),
                        )
                    }
                }
                Box(
                    Modifier.size(60.dp).onGloballyPositioned { newAt[0] = it }.shadow(16.dp, CircleShape, clip = false, ambientColor = t.plusFlat.copy(alpha = 0.35f), spotColor = t.plusFlat.copy(alpha = 0.45f))
                        .glassRim(CircleShape).frost(CircleShape, if (t.solid) t.plusFlat else t.plusFlat.copy(alpha = if (t.dark) 0.3f else 0.34f), 9.dp).press(0.9f) { nav.go(Route.NewChat(), fromBtn(newAt[0])) },
                    contentAlignment = Alignment.Center,
                ) { SolidCompose(if (t.solid) t.plusInk else t.ink, if (t.solid) t.plusFlat else t.plusFlat, 27.dp) }
            }
        }

        ghostId?.let { id -> repo.convs[id] }?.let { c ->
            val w = whoOf(c)
            val half = with(density) { ghostSize.toPx() / 2 }
            Box(
                Modifier.zIndex(30f)
                    .offset { IntOffset((ghostPos.value.x - half).roundToInt(), (ghostPos.value.y - half).roundToInt()) }
                    .size(ghostSize)
                    .graphicsLayer { scaleX = ghostScale.value; scaleY = ghostScale.value; alpha = ghostAlpha.value }
                    .edge(CircleShape, elevation = 18.dp).clip(CircleShape),
            ) { WhoAvatar(w, ghostSize, 21.sp) }
        }
        // While dragging: a hint at the bottom says what letting go will do.
        val hint = when {
            dragId == null || !dragMoved -> null
            dragFromRow && inZone -> if (pinnedIds.size >= 8) "Pinned is full (8 max)" else "Release to pin"
            dragFromRow -> "Drag up to pin"
            !inZone -> "Release to unpin"
            else -> "Release to place"
        }
        androidx.compose.animation.AnimatedVisibility(
            hint != null,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 34.dp),
            enter = fadeIn(tween(150)) + androidx.compose.animation.slideInVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) { it / 2 },
            exit = fadeOut(tween(150)),
        ) {
            var lastHint by remember { mutableStateOf("") }
            if (hint != null) lastHint = hint
            val danger = lastHint == "Release to unpin" || lastHint.startsWith("Pinned is full")
            androidx.compose.runtime.CompositionLocalProvider(LocalHaze provides haze) {
            Row(
                Modifier.height(46.dp).glassRim(RoundedCornerShape(23.dp)).frost(RoundedCornerShape(23.dp), if (danger) t.danger.copy(alpha = 0.16f) else t.fab.copy(alpha = if (t.dark) 0.2f else 0.32f), 10.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(if (danger) Icons.trash else Icons.pinned, if (danger) t.danger else t.p, 17.dp, 2f)
                Spacer(Modifier.width(8.dp))
                T(lastHint, size = 14.sp, weight = FontWeight.SemiBold, color = if (danger) t.danger else t.ink)
            }
            }
        }

        // Editing pins: a frosted bar with what you can do and a Done button.
        androidx.compose.animation.AnimatedVisibility(
            editPins && hint == null,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp),
            enter = fadeIn(tween(160)) + androidx.compose.animation.slideInVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) { it / 2 },
            exit = fadeOut(tween(140)),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(LocalHaze provides haze) {
                Row(
                    Modifier.height(52.dp).glassRim(RoundedCornerShape(26.dp)).frost(RoundedCornerShape(26.dp), t.fab.copy(alpha = if (t.dark) 0.2f else 0.32f), 10.dp)
                        .padding(start = 18.dp, end = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    T("Drag to reorder · tap − to unpin", size = 13.5.sp, color = t.soft)
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(t.fill).clickable { editPins = false }.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) { T("Done", size = 14.sp, weight = FontWeight.SemiBold, color = t.onFill) }
                }
            }
        }

        }
        androidx.compose.runtime.SideEffect { peek.onEditPins = { editPins = true } }
        PermissionSheet(askPerms) { askPerms = false; repo.prefs.edit { it.copy(permsAsked = 1) } }
        UnknownSheet(unknownSheet, unknownIds.mapNotNull { repo.convs[it] }, nav) { unknownSheet = false }
        NewCategorySheet(newCatSheet) { name -> newCatSheet = false; if (name != null) { val id = "c" + System.currentTimeMillis(); repo.prefs.edit { it.copy(categories = it.categories + com.jpetrydesign.pyng.data.Category(id, name)) }; catPick = id; repo.toast("Hold a chat and tap Move to add it to $name") } }
        MoveToCategorySheet(CatMove.conv) { CatMove.conv = null }
        SnoozeSheet(SnoozeFor.conv) { SnoozeFor.conv = null }
        // After an update: a short card with what's new, once.
        val fresh = RELEASES.firstOrNull()?.takeIf { it.version == com.jpetrydesign.pyng.BuildConfig.VERSION_NAME }
        WhatsNewSheet(if (fresh != null && p.setupDone && !askPerms && p.seenVersion != fresh.version) fresh else null, onAll = { nav.go(Route.Section("versions")) }) {
            repo.prefs.edit { it.copy(seenVersion = com.jpetrydesign.pyng.BuildConfig.VERSION_NAME) }
        }
    }
}

fun swipeAct(repo: com.jpetrydesign.pyng.data.Repo, c: Conv, action: String) {
    val p = repo.prefs.state
    when (action) {
        "Archive" -> { repo.setArchived(c.id, true); repo.toast("Chat archived") { repo.setArchived(c.id, false) } }
        "Delete" -> repo.confirm("Delete this conversation?", "It goes to Trash for 30 days, then it's deleted from Google Messages too.") { repo.deleteConversation(c.id) }
        "Pin" -> if (repo.togglePin(c.id)) repo.toast(if (p.isPinned(c.id)) "Unpinned" else "Pinned to top")
        "Mute" -> { if (p.isMuted(c.id)) { repo.setMuted(c.id, false); repo.toast("Notifications on") } else MuteFor.ids = listOf(c.id) }
        "Read/Unread" -> { val was = c.unread || c.id in p.markedUnread; repo.toggleUnread(c.id); repo.toast(if (was) "Marked as read" else "Marked as unread") }
    }
}

/** Snoozed, Archived and Spam as small pills on one line, centered under the chats. */
@Composable
private fun FolderLine(items: List<Triple<String, String, String>>, onOpen: (String) -> Unit) {
    val t = LocalTok.current
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        items.forEach { (icon, label, route) ->
            Row(
                Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(t.neutral.copy(alpha = 0.7f)).clickable { onOpen(route) }.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(icon, t.soft, 15.dp)
                Spacer(Modifier.width(7.dp))
                T(label, size = 13.sp, weight = FontWeight.Medium, color = t.soft)
            }
        }
    }
}

/** A conversation row with swipe actions, long-press menu, typing and code chips. */
@Composable
fun ConvRow(
    c: Conv,
    index: Int,
    pinMark: Boolean,
    count: Int,
    unread: Boolean,
    typing: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onSwipe: (Int) -> Unit,
    lifted: Boolean = false,
    onLift: ((Offset, Offset, androidx.compose.ui.unit.Dp) -> Unit)? = null,
    home: DragHolder? = null,
    /** Opens the chat growing out of this row (the row's box and its photo, in window pixels). */
    onOpenFrom: ((com.jpetrydesign.pyng.ui.Morph) -> Unit)? = null,
    /** Tapping the photo picks the chat, to act on several at once. */
    onPick: (() -> Unit)? = null,
    /** While picking chats: whether this one is picked (null when not picking). A tap anywhere then toggles it. */
    picked: Boolean? = null,
    onToggle: () -> Unit = {},
) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val ctx = LocalContext.current
    val who = whoOf(c)
    val muted = p.isMuted(c.id)
    val hot = unread && !muted
    val bold = p.on("boldText")
    val draft = p.drafts[c.id]?.takeIf { it.isNotBlank() }
    val compact = p.density == "Compact"
    val nameSize = 16.5f
    val prevSize = 14.5f
    val av = if (compact) 46.dp else 56.dp
    val density = LocalDensity.current
    // You can drag a row all the way across; past the trigger point, letting go does the action.
    val maxPx = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val inset = 12.dp
    val trigger = with(density) { 90.dp.toPx() }
    val leftOn = p.opt("swipe") != "Off"; val rightOn = p.opt("swipeR") != "Off"
    val dx = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val det = if (!c.fromMe && p.on("otpChip")) detect(c.preview) else Detected()
    val preview = when {
        typing -> if (c.group) LocalRepo.current.typingPeople(c).let { who ->
            when (who.size) { 0 -> "Someone is typing…"; 1 -> "${who[0].short} is typing…"; 2 -> "${who[0].short} and ${who[1].short} are typing…"; else -> "${who.size} people are typing…" }
        } else "typing…"
        draft != null -> draft
        else -> (if (c.fromMe) "You: " else if (c.group && c.sender.isNotBlank()) c.sender.substringBefore(' ') + ": " else "") +
            repo.previewOf(c).let { com.jpetrydesign.pyng.data.Tapbacks.summary(it) ?: it }
    }.replace(Regex("\\s*\\n\\s*"), " ")
    val action = if (dx.value > 0) p.opt("swipeR") else p.opt("swipe")
    val cfg = swipeCfg(action, c, p.isPinned(c.id), p.isMuted(c.id), unread, t)
    val pickingNow by rememberUpdatedState(picked != null)
    val toggleNow by rememberUpdatedState(onToggle)
    val pickBg by animateColorAsState(if (picked == true) t.tone else Color.Transparent, tween(200), label = "pickBg")

    val rowCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val liftNow by androidx.compose.runtime.rememberUpdatedState(onLift)
    val menuNow by androidx.compose.runtime.rememberUpdatedState(onMenu)
    val openNow by androidx.compose.runtime.rememberUpdatedState(onOpen)
    val openFromNow by androidx.compose.runtime.rememberUpdatedState(onOpenFrom)
    val pickNow by androidx.compose.runtime.rememberUpdatedState(onPick)
    val seen = remember { SeenRows.contains(c.id) }
    androidx.compose.runtime.SideEffect { SeenRows.add(c.id) }
    Column(
        Modifier.then(if (index < 10 && !seen) Modifier.enter(index) else Modifier).fillMaxWidth()
            .onGloballyPositioned { rowCoords[0] = it }
            .graphicsLayer { alpha = if (lifted) 0.4f else 1f },
    ) {
        // The swipe area reaches a little past the list's edges, so the sliding card has room for its
        // rounded corners and the photo never gets clipped.
        Box(
            Modifier.fillMaxWidth()
                .layout { m, cons ->
                    val extra = inset.roundToPx()
                    val pl = m.measure(cons.copy(minWidth = cons.maxWidth + extra * 2, maxWidth = cons.maxWidth + extra * 2))
                    layout(cons.maxWidth, pl.height) { pl.place(-extra, 0) }
                }
                .clip(RoundedCornerShape(22.dp)),
        ) {
            if (dx.value != 0f) {
                Row(
                    Modifier.matchParentSize().background(cfg.third).padding(horizontal = 22.dp),
                    horizontalArrangement = if (dx.value > 0) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.graphicsLayer { alpha = (abs(dx.value) / trigger).coerceIn(0f, 1f) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Ico(cfg.first, Color.White, 18.dp, 2f)
                            Spacer(Modifier.width(8.dp))
                            T(cfg.second, size = 13.sp, weight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().offset { IntOffset(dx.value.roundToInt(), 0) }
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (dx.value != 0f) t.bg else if (selected) t.tone else pickBg)
                    .pointerInput(c.id) {
                        detectTapGestures(onTap = { at ->
                            if (pickingNow) { toggleNow(); return@detectTapGestures }
                            // The photo (and a little around it) picks the chat; the rest of the row opens it.
                            val pick = pickNow
                            if (pick != null && at.x < (inset + av + 8.dp).toPx()) { pick(); return@detectTapGestures }
                            val rc = rowCoords[0]; val from = openFromNow
                            if (from != null && rc != null && rc.isAttached) {
                                val b = rc.boundsInRoot(); val ins = inset.toPx(); val avPx = av.toPx()
                                val padV = (if (compact) 9.dp else 14.dp).toPx()
                                from(com.jpetrydesign.pyng.ui.Morph(
                                    androidx.compose.ui.geometry.Rect(b.left - ins, b.top, b.right + ins, b.bottom), 22.dp.toPx(),
                                    androidx.compose.ui.geometry.Rect(b.left, b.top + padV, b.left + avPx, b.top + padV + avPx),
                                    c.id,
                                ))
                            } else openNow()
                        }, onLongPress = { at ->
                            if (pickingNow) { toggleNow(); return@detectTapGestures }
                            val h = home?.home; val rc = rowCoords[0]; val lift = liftNow
                            if (lift != null && h != null && rc != null) runCatching {
                                val b = h.localBoundingBoxOf(rc)
                                val avPx = with(this) { av.toPx() }
                                lift(h.localPositionOf(rc, at), Offset(b.left + avPx / 2, b.center.y), av)
                            }.onFailure { menuNow() }
                            else menuNow()
                        })
                    }
                    .pointerInput(c.id, leftOn, rightOn) {
                        val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = { vt.resetTracking() },
                            onDragEnd = {
                                val v = dx.value
                                // A quick flick counts too, as long as it's gone a little way in that direction.
                                val fling = vt.calculateVelocity().x
                                val flick = kotlin.math.abs(fling) > 1100f && kotlin.math.abs(v) > trigger * 0.35f && kotlin.math.sign(fling) == kotlin.math.sign(v)
                                val dir = if (v > trigger || (flick && v > 0)) 1 else if (v < -trigger || (flick && v < 0)) -1 else 0
                                scope.launch {
                                    if (dir != 0) {
                                        // Slide it the rest of the way, do the action, then bring it back if it's still here.
                                        dx.animateTo(dir * maxPx, androidx.compose.animation.core.tween(170))
                                        onSwipe(dir)
                                        kotlinx.coroutines.delay(160)
                                    }
                                    dx.animateTo(0f, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS))
                                }
                            },
                            onDragCancel = { scope.launch { dx.animateTo(0f) } },
                        ) { ch, d ->
                            ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position)
                            val next = (dx.value + d).coerceIn(if (leftOn) -maxPx else 0f, if (rightOn) maxPx else 0f)
                            scope.launch { dx.snapTo(next) }
                        }
                    },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = inset).padding(vertical = if (compact) 9.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Hidden while its copy is flying into (or back out of) the chat, so it's only ever seen once.
                    Box(Modifier.graphicsLayer { alpha = if (com.jpetrydesign.pyng.ui.FlyingAvatar.key == c.id) 0f else 1f }) {
                        // Picking: the photo turns over to a check when picked; unpicked ones wear an empty ring on its corner.
                        val flip by animateFloatAsState(if (picked == true) 1f else 0f, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS), label = "pickFlip")
                        Box(Modifier.graphicsLayer { val sc = 1f - 0.12f * kotlin.math.sin(flip * Math.PI.toFloat()); scaleX = sc; scaleY = sc }) {
                            WhoAvatar(who, av, 17.sp)
                            if (flip > 0.01f) Box(
                                Modifier.size(av).graphicsLayer { alpha = flip.coerceIn(0f, 1f); val sc = 0.6f + 0.4f * flip; scaleX = sc; scaleY = sc }
                                    .clip(CircleShape).background(t.fill),
                                contentAlignment = Alignment.Center,
                            ) { Ico(Icons.check, t.onFill, av * 0.42f, 2.6f) }
                        }
                        val ring by animateFloatAsState(if (picked == false) 1f else 0f, tween(180), label = "pickRing")
                        if (ring > 0.01f) Box(
                            Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(22.dp)
                                .graphicsLayer { alpha = ring; scaleX = 0.6f + 0.4f * ring; scaleY = 0.6f + 0.4f * ring }
                                .clip(CircleShape).background(t.bg).padding(2.5.dp).border(2.dp, t.soft.copy(alpha = 0.7f), CircleShape),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                T(c.title, size = nameSize.sp, weight = if (hot || bold) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                                if (pinMark) { Spacer(Modifier.width(6.dp)); Ico(Icons.pinned, t.p, 13.dp, 1.6f, fill = t.p) }
                                if (muted) { Spacer(Modifier.width(6.dp)); Ico(Icons.bellOff, t.faint, 13.dp, 2.2f) }
                            }
                            Spacer(Modifier.width(14.dp))
                            T(listTime(c.ts), size = 12.5.sp, color = if (hot) t.p else t.soft, weight = if (hot) FontWeight.SemiBold else FontWeight.Normal)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (c.read && !typing && draft == null) { Ico(Icons.read, t.p, 16.dp, 2.2f); Spacer(Modifier.width(6.dp)) }
                            if (draft != null && !typing) { T("Draft:", size = 14.sp, weight = FontWeight.SemiBold, color = t.danger); Spacer(Modifier.width(6.dp)) }
                            T(
                                preview, size = prevSize.sp, maxLines = 1,
                                color = if (typing) t.p else if (hot) t.ink else t.soft,
                                weight = if (hot || typing || bold) FontWeight.Medium else FontWeight.Normal,
                                // Ends with "…" well before the badge and time column.
                                modifier = Modifier.weight(1f).padding(end = 14.dp),
                            )
                            if (count > 0) CountBadge(count, if (muted) t.neutral else t.badgeBg, if (muted) t.soft else t.badgeInk, 22.dp)
                        }
                    }
                }
                if (det.code != null) {
                    Row(Modifier.padding(start = av + 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(t.tone).clickable {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Code", det.code))
                                repo.toast("Code ${det.code} copied")
                            }.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Ico(Icons.copy, t.p, 15.dp, 2f)
                            Spacer(Modifier.width(7.dp))
                            T("Copy ${det.code}", size = 13.sp, weight = FontWeight.SemiBold, color = t.p)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
    }
}

private fun swipeCfg(a: String, c: Conv, pinned: Boolean, muted: Boolean, unread: Boolean, t: com.jpetrydesign.pyng.ui.theme.Tok): Triple<String, String, Color> = when (a) {
    "Archive" -> Triple(Icons.archive, "Archive", t.fill)
    "Delete" -> Triple(Icons.trash, "Delete", t.danger)
    "Pin" -> Triple(Icons.pinned, if (pinned) "Unpin" else "Pin", Color(0xFFB7791F))
    "Mute" -> Triple(if (muted) Icons.bell else Icons.bellOff, if (muted) "Unmute" else "Mute", Color(0xFF5B6272))
    "Read/Unread" -> Triple(if (unread) Icons.read else Icons.unread, if (unread) "Read" else "Unread", t.pal.plus ?: Color(0xFF2E8B6E))
    else -> Triple(Icons.archive, "", Color.Transparent)
}

// ---------- pinned layouts ----------

/** Plain holders shared by the drag code; none of these trigger recomposition. */
class DragHolder {
    var home: LayoutCoordinates? = null
    var height = 0f
    var area: LayoutCoordinates? = null
    var zone: Rect? = null
    val slots = HashMap<Int, Rect>()
    val lastPos = HashMap<String, Offset>()
    var active = false
    var animUntil = 0L
    var hadSlot = false
    var onMove: (Offset) -> Unit = {}
    var onDrop: () -> Unit = {}
}

/** A thin bright edge and a soft, light shadow: reads as glass rather than a solid disc. */
@androidx.compose.runtime.Composable
internal fun Modifier.glassRim(shape: androidx.compose.ui.graphics.Shape): Modifier = this.then(Modifier.run {
    val t = LocalTok.current
    // Liquid Glass and Frost light their own edge.
    if (!t.solid) return@run this.shadow(3.dp, shape, clip = false, ambientColor = t.shadow, spotColor = t.shadow)
    this.shadow(3.dp, shape, clip = false, ambientColor = t.shadow, spotColor = t.shadow)
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = if (t.dark) 0.28f else 0.75f), Color.White.copy(alpha = if (t.dark) 0.06f else 0.2f))), shape)
})

private class PinCtl(
    val dh: DragHolder,
    val dragId: String?,
    val open: (String) -> Unit,
    val lift: (String, Offset, Offset) -> Unit,
    val dropActive: Boolean = false,
    val shake: Float = 0f,
    val editing: Boolean = false,
    val unpin: (String) -> Unit = {},
)

/** Set while editing pins: each pinned avatar shows a minus that unpins it. */
private val LocalPinMinus = androidx.compose.runtime.compositionLocalOf<(() -> Unit)?> { null }

/** How pinned chats look: photo shape, new-message sign, names and what sits behind them. Set in Style studio. */
data class PinLook(val shape: String = "Circle", val sign: String = "Badges", val names: String = "Below", val back: String = "None")
val LocalPinLook = androidx.compose.runtime.staticCompositionLocalOf { PinLook() }

fun pinLookOf(p: com.jpetrydesign.pyng.data.AppPrefs) = PinLook(
    shape = p.opt("pinShape").ifEmpty { "Circle" }, sign = p.pinStyle, names = p.opt("pinNames").ifEmpty { "Below" }, back = p.opt("pinBack").ifEmpty { "None" },
)

/** The photo shape for pinned chats. */
fun pinShapeOf(name: String): androidx.compose.ui.graphics.Shape = when (name) {
    "Squircle" -> RoundedCornerShape(34)
    "Rounded" -> RoundedCornerShape(22)
    "Bubble" -> BubbleShape
    else -> CircleShape
}

/** A chat bubble with its tail at the bottom left, so a photo can sit inside the Pyng bubble. */
object BubbleShape : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val sx = size.width / 100f; val sy = size.height / 100f
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(50 * sx, 4 * sy)
            cubicTo(24 * sx, 4 * sy, 4 * sx, 22 * sy, 4 * sx, 46 * sy)
            cubicTo(4 * sx, 59 * sy, 10 * sx, 70 * sy, 20 * sx, 78 * sy)
            lineTo(16 * sx, 94 * sy); lineTo(33 * sx, 85 * sy)
            cubicTo(38 * sx, 87 * sy, 44 * sx, 88 * sy, 50 * sx, 88 * sy)
            cubicTo(76 * sx, 88 * sy, 96 * sx, 70 * sy, 96 * sx, 46 * sy)
            cubicTo(96 * sx, 22 * sy, 76 * sx, 4 * sy, 50 * sx, 4 * sy)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(p)
    }
}

/** Wraps one pinned slot: records where it sits, opens on tap, lifts on long-press, and glides when the order changes. */
@Composable
private fun PinItem(pin: Pin, index: Int, ctl: PinCtl, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val id = pin.c.id
    val dh = ctl.dh
    val placeholder = ctl.dragId == id
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val shift = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val open by androidx.compose.runtime.rememberUpdatedState(ctl.open)
    val lift by androidx.compose.runtime.rememberUpdatedState(ctl.lift)
    val editing by androidx.compose.runtime.rememberUpdatedState(ctl.editing)
    // A gentle wiggle while editing, each pin slightly out of step with its neighbours.
    val wiggle = if (ctl.editing && !placeholder) {
        val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "wiggle")
        tr.animateFloat(
            -1f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(tween(130 + (index % 3) * 18, easing = androidx.compose.animation.core.LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "w",
        ).value
    } else 0f
    Box(
        modifier
            .onGloballyPositioned { c ->
                coords[0] = c
                val h = dh.home ?: return@onGloballyPositioned
                runCatching {
                    dh.slots[index] = h.localBoundingBoxOf(c)
                    val area = dh.area
                    if (area != null) {
                        val pos = area.localPositionOf(c, Offset.Zero)
                        val prev = dh.lastPos[id]
                        dh.lastPos[id] = pos
                        if (prev != null && System.currentTimeMillis() < dh.animUntil && (prev - pos).getDistance() > 2f) {
                            scope.launch {
                                shift.snapTo(shift.value + (prev - pos))
                                shift.animateTo(Offset.Zero, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS))
                            }
                        }
                    }
                }
            }
            .pointerInput(id) {
                detectTapGestures(onTap = { if (!editing) open(id) }, onLongPress = { at ->
                    val h = dh.home; val c = coords[0]
                    if (h != null && c != null) runCatching { lift(id, h.localPositionOf(c, at), h.localBoundingBoxOf(c).center) }
                })
            }
            .graphicsLayer {
                translationX = shift.value.x; translationY = shift.value.y
                rotationZ = wiggle * 2.4f
                alpha = if (placeholder) 0.28f else 1f
            },
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPinMinus provides if (ctl.editing) ({ ctl.unpin(id) }) else null) { content() }
    }
}

@Composable
private fun PinFace(pin: Pin, av: Dp, iniSize: Float, style: String, badgeH: Dp = 21.dp, ringHot: Boolean = false) {
    val t = LocalTok.current
    val hot = pin.count > 0 || pin.typing
    // The photo is what the badge's frosted glass blurs.
    val badgeHaze = remember { dev.chrisbanes.haze.HazeState() }
    Box(Modifier.size(av)) {
        // While they type, their photo turns into a soft wave that keeps moving (like Google Messages).
        val wave = if (pin.typing && LocalMotion.current) {
            val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "typing")
            tr.animateFloat(0f, (2 * Math.PI).toFloat(), androidx.compose.animation.core.infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "wave")
        } else null
        val look = LocalPinLook.current
        val faceShape = pinShapeOf(look.shape)
        val accent = t.pal.plus ?: t.p
        // A new text while you're looking: one soft ring of light breathes out from their photo, then rests.
        val ping = remember { Animatable(1f) }
        val seenCount = remember { intArrayOf(pin.count) }
        val motionOn = LocalMotion.current
        LaunchedEffect(pin.count) {
            if (pin.count > seenCount[0] && motionOn) { ping.snapTo(0f); ping.animateTo(1f, tween(900, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
            seenCount[0] = pin.count
        }
        if (ping.value < 1f) Box(Modifier.size(av).drawBehind {
            val k = ping.value
            drawCircle(accent.copy(alpha = 0.5f * (1f - k)), radius = size.minDimension / 2f * (1f + 0.35f * k), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx() * (1f - k * 0.6f)))
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.3f * (1f - k)), accent.copy(alpha = 0f)), center = center, radius = size.minDimension * 0.75f), radius = size.minDimension * 0.75f)
        })
        // Glow: a soft colored light behind the photo.
        if (style == "Glow" && pin.count > 0) Box(Modifier.size(av).drawBehind {
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0f)), center = center, radius = this.size.minDimension * 0.78f), radius = this.size.minDimension * 0.78f)
        })
        Box(
            (if (pin.count > 0 && style == "Badges") Modifier.hazeSource(badgeHaze) else Modifier)
                .then(if (look.shape == "Framed") Modifier.shadow(6.dp, CircleShape).border(3.dp, if (t.dark) Color(0xFF2A2F3B) else Color.White, CircleShape) else Modifier)
                .then(if (wave != null) Modifier.graphicsLayer {
                    val ph = wave.value
                    shape = WavyShape(ph); clip = true
                    val k = 1f + 0.03f * kotlin.math.sin(ph * 2f); scaleX = k; scaleY = k
                } else Modifier),
        ) {
            WhoAvatar(pin.who, av, iniSize.sp, halo = if ((style == "Rings" || (ringHot && style == "Badges")) && pin.count > 0) accent else null, shape = faceShape)
            // Names on the photo: a soft shade at the bottom with the name over it.
            if (look.names == "Over" && av >= 56.dp) Box(Modifier.size(av).clip(faceShape).background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.5f))), contentAlignment = Alignment.BottomCenter) {
                T(if (pin.typing) "Typing…" else pin.c.shortTitle, size = (av.value / 7f).coerceIn(10f, 14f).sp, weight = FontWeight.SemiBold, color = Color.White, maxLines = 1,
                    modifier = Modifier.padding(bottom = av * 0.16f, start = 6.dp, end = 6.dp))
            }
        }
        if (pin.count > 0 && style == "Dot") Box(
            Modifier.align(Alignment.BottomEnd).offset((-av.value * 0.02f).dp, (-av.value * 0.02f).dp).size((av.value * 0.2f).coerceAtLeast(12f).dp)
                .border(3.dp, t.bg, CircleShape).padding(2.dp).clip(CircleShape).background(accent),
        )
        if (pin.count > 0 && (style == "Badges" || style !in setOf("Rings", "Glow", "Dot", "Pill"))) {
            val bh = badgeH + 2.dp
            CountBadge(pin.count, h = bh, modifier = Modifier.align(Alignment.TopEnd).offset(6.dp, (-4).dp), haze = badgeHaze)
        }
        LocalPinMinus.current?.let { unpin ->
            Box(
                Modifier.align(Alignment.TopStart).offset((-4).dp, (-4).dp).size(26.dp).shadow(3.dp, CircleShape).clip(CircleShape)
                    .background(if (t.dark) Color(0xFF3A3F4C) else Color.White).clickable(onClick = unpin),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(11.dp, 2.5.dp).clip(RoundedCornerShape(2.dp)).background(t.ink)) }
        }
        if (pin.typing) {
            Box(
                Modifier.align(Alignment.BottomEnd).offset(8.dp, 1.dp).height(20.dp).clip(RoundedCornerShape(10.dp)).background(t.glassStrong).padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center,
            ) { TypingDots(t.p) }
        }
    }
}

@Composable
private fun PinName(pin: Pin, size: Float, max: Dp) {
    val hot = pin.count > 0 || pin.typing
    val t = LocalTok.current
    val look = LocalPinLook.current
    if (look.names == "Hidden" || look.names == "Over") return
    // Name pill: the name itself turns into a colored pill with the count.
    if (look.sign == "Pill" && pin.count > 0 && !pin.typing) {
        val pillBg = t.pal.plus ?: t.p
        val pillInk = com.jpetrydesign.pyng.ui.theme.inkOn(pillBg)
        Row(Modifier.clip(RoundedCornerShape(10.dp)).background(pillBg).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            T(pin.c.shortTitle, size = size.sp, weight = FontWeight.SemiBold, color = pillInk, maxLines = 1, modifier = Modifier.widthIn(max = max - 26.dp))
            Spacer(Modifier.width(4.dp))
            T(pin.count.toString(), size = size.sp, weight = FontWeight.Bold, color = pillInk.copy(alpha = 0.85f))
        }
        return
    }
    if (look.names == "Chip") {
        Box(Modifier.shadow(2.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).pane(RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
            T(if (pin.typing) "Typing…" else pin.c.shortTitle, size = size.sp, weight = if (hot) FontWeight.SemiBold else FontWeight.Medium, color = if (pin.typing) t.p else t.ink, maxLines = 1, modifier = Modifier.widthIn(max = max - 16.dp))
        }
        return
    }
    if (look.names == "Bold" && !pin.typing) {
        T(pin.c.shortTitle, size = (size + 0.5f).sp, weight = if (hot) FontWeight.Bold else FontWeight.Normal, color = if (hot) t.ink else t.faint, maxLines = 1, align = TextAlign.Center, modifier = Modifier.widthIn(max = max))
        return
    }
    if (pin.typing) T("Typing…", size = size.sp, weight = FontWeight.SemiBold, color = t.p, maxLines = 1, align = TextAlign.Center,
        italic = true, modifier = Modifier.widthIn(max = max))
    else T(pin.c.shortTitle, size = size.sp, weight = if (hot) FontWeight.SemiBold else FontWeight.Medium, color = if (hot) t.ink else t.soft, maxLines = 1, align = TextAlign.Center, modifier = Modifier.widthIn(max = max))
}

/** A soft, wavy circle; [phase] moves the waves around. */
private class WavyShape(private val phase: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val cx = size.width / 2f; val cy = size.height / 2f; val r = kotlin.math.min(cx, cy)
        val path = androidx.compose.ui.graphics.Path()
        val n = 96
        for (i in 0..n) {
            val a = i / n.toFloat() * (2 * Math.PI).toFloat()
            val rr = r * (0.93f + 0.045f * kotlin.math.sin(a * 8f + phase * 2f) + 0.015f * kotlin.math.sin(a * 3f - phase))
            val x = cx + rr * kotlin.math.cos(a); val y = cy + rr * kotlin.math.sin(a)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun PinnedArea(layout: String, all: List<Pin>, ctl: PinCtl, style: String, reveal: Int = 0) {
    val t = LocalTok.current
    val cardShape = RoundedCornerShape(32.dp)
    // Pages and Carousel sit flat like the rest of Home (a backing card is still there under Background, if you want one).
    val cardMod = Modifier.fillMaxWidth().padding(bottom = 14.dp)
    val look = pinLookOf(LocalRepo.current.prefs.state)
    val limit = mapOf("Grid" to 8, "Large" to 6, "Cards" to 6, "Spotlight" to 7, "Honeycomb" to 7)[layout] ?: 12
    val pins = all.take(limit)
    val dh = ctl.dh
    DisposableEffect(Unit) { onDispose { dh.zone = null; dh.area = null } }
    val glow by androidx.compose.animation.core.animateFloatAsState(if (ctl.dropActive) 1f else 0f, tween(160), label = "drop")
    Box(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { c -> dh.area = c; dh.home?.let { h -> runCatching { dh.zone = h.localBoundingBoxOf(c) } } }
            .graphicsLayer { translationX = ctl.shake * density; val k = 1f + 0.015f * glow; scaleX = k; scaleY = k }
            // Lights up while a dragged chat is over it.
            .then(if (glow > 0.01f) Modifier.border(2.dp, LocalTok.current.p.copy(alpha = 0.55f * glow), RoundedCornerShape(30.dp)) else Modifier),
    ) {
    androidx.compose.runtime.CompositionLocalProvider(LocalPinLook provides look) {
    when (layout) {
        "Large", "Grid", "Honeycomb" -> {
            val honey = layout == "Honeycomb"
            val cols = if (layout == "Large") 3 else 4
            val av = if (layout == "Large") 92.dp else if (honey) 78.dp else 84.dp
            val tiles = look.back == "Tiles"
            val accent = t.pal.plus ?: t.p
            // What sits behind the faces: nothing, a frosted card, a tinted tray, or a color band reaching up behind the title.
            val backMod = when (look.back) {
                "Frosted" -> Modifier.clip(cardShape).background(t.glassStrong).cardEdge(cardShape).padding(top = 14.dp, bottom = 6.dp)
                "Tray" -> Modifier.clip(cardShape).background(t.tone).padding(top = 14.dp, bottom = 6.dp)
                "Band" -> Modifier.drawBehind {
                    val up = 260.dp.toPx()
                    drawRect(Brush.verticalGradient(listOf(accent.copy(alpha = 0.32f), accent.copy(alpha = 0.18f), accent.copy(alpha = 0f)), startY = -up, endY = size.height + 30.dp.toPx()),
                        topLeft = androidx.compose.ui.geometry.Offset(-40.dp.toPx(), -up), size = androidx.compose.ui.geometry.Size(size.width + 80.dp.toPx(), size.height + up + 30.dp.toPx()))
                }
                else -> Modifier
            }
            // Honeycomb: rows of 4 and 3, the short rows shifted half a step so they nest.
            val rows = if (honey) buildList { var i = 0; var four = true; while (i < pins.size) { val n = if (four) 4 else 3; add(pins.subList(i, minOf(pins.size, i + n))); i += n; four = !four } } else pins.chunked(cols)
            Column(
                Modifier.fillMaxWidth().padding(bottom = 22.dp).then(backMod).padding(top = 6.dp, bottom = if (look.back == "Frosted" || look.back == "Tray") 8.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(if (honey) 2.dp else if (tiles) 8.dp else 14.dp),
            ) {
                val rowsN = rows.size
                var idx = 0
                rows.forEachIndexed { r, row ->
                    val short = honey && r % 2 == 1
                    Row(Modifier.fillMaxWidth().padding(horizontal = if (tiles) 4.dp else 0.dp), horizontalArrangement = if (tiles) Arrangement.spacedBy(8.dp) else Arrangement.Start) {
                        if (short) Spacer(Modifier.weight(0.5f))
                        row.forEach { pin ->
                            val n = idx++
                            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                PinItem(pin, n, ctl, Modifier.enterOnce("pin:$layout:" + pin.c.id, n, pop = true)) {
                                    Column(
                                        (if (tiles) Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).pane(RoundedCornerShape(22.dp)).padding(vertical = 10.dp) else Modifier),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        val faceAv = if (tiles) av * 0.82f else av
                                        Box(Modifier.jellyRise(reveal, n, cols, rowsN)) { PinFace(pin, faceAv, if (layout == "Large") 28f else 24f, style, ringHot = true) }
                                        if (look.names != "Hidden" && look.names != "Over") {
                                            Spacer(Modifier.height(8.dp))
                                            Box(Modifier.jellyRise(reveal, n, cols, rowsN, name = true)) {
                                                PinName(pin, if (layout == "Large") 14f else 12.5f, if (layout == "Large") 108.dp else 88.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val want = if (honey) (if (short) 3 else 4) else cols
                        repeat(want - row.size) { Spacer(Modifier.weight(1f)) }
                        if (short) Spacer(Modifier.weight(0.5f))
                    }
                }
            }
        }
        "Pages" -> {
            val pages = pins.chunked(4)
            val state = rememberPagerState { pages.size }
            Column(cardMod.padding(top = 20.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalPager(state, Modifier.fillMaxWidth()) { pg ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        pages[pg].forEachIndexed { i, pin ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                PinItem(pin, pg * 4 + i, ctl, Modifier.enterOnce("pin:$layout:" + pin.c.id, i, pop = true)) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        PinFace(pin, 72.dp, 22f, style); Spacer(Modifier.height(8.dp)); PinName(pin, 13f, 82.dp)
                                    }
                                }
                            }
                        }
                        repeat(4 - pages[pg].size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(pages.size) { i ->
                        val on = state.currentPage == i
                        Box(Modifier.size(if (on) 22.dp else 7.dp, 7.dp).clip(RoundedCornerShape(4.dp)).background(if (on) t.p else t.faint))
                    }
                }
            }
        }
        "Carousel", "Compact" -> {
            val compact = layout == "Compact"
            val mod = if (compact) Modifier.fillMaxWidth().padding(bottom = 20.dp) else cardMod.padding(vertical = 18.dp)
            Row(mod.horizontalScroll(rememberScrollState()).padding(horizontal = if (compact) 2.dp else 10.dp), horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 4.dp)) {
                pins.forEachIndexed { i, pin ->
                    PinItem(pin, i, ctl, Modifier.width(if (compact) 56.dp else 80.dp).enterOnce("pin:$layout:" + pin.c.id, i, pop = true)) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            PinFace(pin, if (compact) 52.dp else 64.dp, if (compact) 17f else 20f, style)
                            Spacer(Modifier.height(8.dp))
                            PinName(pin, if (compact) 11.5f else 13f, if (compact) 58.dp else 80.dp)
                        }
                    }
                }
            }
        }
        "Chips" -> {
            FlowRow(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pins.forEachIndexed { i, pin ->
                    PinItem(pin, i, ctl, Modifier.enterOnce("pin:$layout:" + pin.c.id, i, pop = true)) {
                        Row(
                            Modifier.clip(RoundedCornerShape(999.dp)).pane(RoundedCornerShape(999.dp)).padding(start = 5.dp, end = 16.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PinFace(pin, 34.dp, 12f, style, 16.dp)
                            Spacer(Modifier.width(9.dp))
                            PinName(pin, 14f, 120.dp)
                        }
                    }
                }
            }
        }
        else -> { // Cards and Spotlight
            val spot = layout == "Spotlight"
            Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val first = if (spot) pins.firstOrNull() else null
                if (first != null) {
                    PinItem(first, 0, ctl, Modifier.fillMaxWidth().enterOnce("pin:$layout:" + first.c.id, 0, pop = true)) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).pane(RoundedCornerShape(24.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            PinFace(first, 62.dp, 18f, style, 20.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                T(first.c.title, size = 14.5.sp, weight = FontWeight.Bold, maxLines = 1)
                                T(first.preview, size = 12.5.sp, color = t.soft, maxLines = 2, lineHeight = 17.sp)
                            }
                        }
                    }
                }
                val rest = if (spot) pins.drop(1) else pins
                val cols = if (spot) 3 else 2
                rest.chunked(cols).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEachIndexed { i, pin ->
                            PinItem(pin, (if (spot) 1 else 0) + r * cols + i, ctl, Modifier.weight(1f).enterOnce("pin:$layout:" + pin.c.id, 1 + r * cols + i, pop = true)) {
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).pane(RoundedCornerShape(24.dp))
                                        .padding(if (spot) PaddingValues(horizontal = 6.dp, vertical = 14.dp) else PaddingValues(14.dp)),
                                    horizontalAlignment = if (spot) Alignment.CenterHorizontally else Alignment.Start,
                                ) {
                                    PinFace(pin, if (spot) 50.dp else 44.dp, 16f, style, 20.dp)
                                    Spacer(Modifier.height(10.dp))
                                    T(pin.c.shortTitle, size = 14.5.sp, weight = FontWeight.Bold, maxLines = 1, align = if (spot) TextAlign.Center else null)
                                    if (!spot) T(pin.preview, size = 12.5.sp, color = t.soft, maxLines = 2, lineHeight = 17.sp)
                                }
                            }
                        }
                        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    }
    }
}

// ---------- long-press menu ----------

/**
 * Hold a chat to peek: the last few messages, a reply box, and its actions (pin, read, mute,
 * archive, open, edit pins, block, delete) together over the blurred Home screen.
 */
/** Chats picked on Home to act on together (mark read, archive, delete…). Empty when you're not selecting. */
object Selecting {
    var ids by mutableStateOf(emptySet<String>())
}

@Composable
fun RowMenu(c: Conv?, onDismiss: () -> Unit, onEditPins: (() -> Unit)? = null) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val nav = com.jpetrydesign.pyng.ui.LocalNav.current
    val motion = com.jpetrydesign.pyng.ui.kit.LocalMotion.current
    var last by remember { mutableStateOf(c) }
    if (c != null) last = c
    androidx.activity.compose.BackHandler(enabled = c != null, onBack = onDismiss)
    Box(Modifier.fillMaxSize().zIndex(25f)) {
        androidx.compose.animation.AnimatedVisibility(c != null, enter = fadeIn(tween(180)), exit = androidx.compose.animation.fadeOut(tween(160))) {
            Box(
                Modifier.fillMaxSize().background(if (t.dark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1A1C22).copy(alpha = 0.28f))
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            c != null,
            // The cards bring their own springy entrance (see PeekBody); this just fades the layer.
            enter = fadeIn(tween(if (motion) 90 else 0)),
            exit = androidx.compose.animation.fadeOut(tween(140)) + androidx.compose.animation.scaleOut(tween(140), targetScale = 0.94f),
        ) {
            val cur = last ?: return@AnimatedVisibility
            Box(Modifier.fillMaxSize()) {
                PeekBody(cur, repo, t, motion, onDismiss, onEditPins, open = { onDismiss(); nav?.openChat(cur.id) })
                // A small floating close button, clear of the status bar.
                Box(
                    Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 8.dp, end = 16.dp)
                        .size(40.dp).clip(CircleShape).pane(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Ico(Icons.close, t.ink, 16.dp, 2.4f) }
            }
        }
    }
}

/** A springy jelly pop: a little wider than tall at first, settling with a soft wobble. */
private class Jelly(motion: Boolean) {
    val x = Animatable(if (motion) 0f else 1f)
    val y = Animatable(if (motion) 0f else 1f)
    suspend fun play() = kotlinx.coroutines.coroutineScope {
        launch { x.animateTo(1f, spring(dampingRatio = Springs.JellyD, stiffness = Springs.JellyS)) }
        launch { y.animateTo(1f, spring(dampingRatio = Springs.JellyD, stiffness = Springs.JellyS)) }
    }
}

private fun Modifier.jelly(j: Jelly, rise: Dp, originY: Float = 0.5f) = graphicsLayer {
    scaleX = 0.84f + 0.16f * j.x.value
    scaleY = 0.76f + 0.24f * j.y.value
    translationY = (1f - j.y.value) * rise.toPx()
    alpha = j.x.value.coerceIn(0f, 1f)
    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, originY)
}

@Composable
private fun PeekBody(cur: Conv, repo: com.jpetrydesign.pyng.data.Repo, t: com.jpetrydesign.pyng.ui.theme.Tok, motion: Boolean, onDismiss: () -> Unit, onEditPins: (() -> Unit)?, open: () -> Unit) {
    val p = repo.prefs.state
    val who = whoOf(cur)
    LaunchedEffect(cur.id) { if (repo.msgs[cur.id] == null) repo.loadMessages(cur.id) }
    val all = repo.msgs[cur.id]
    val unread = cur.unread || cur.id in p.markedUnread
    val newCount = if (unread) all.orEmpty().filter { it.visible && !it.isSys }.takeLastWhile { !it.fromMe }.size.coerceAtLeast(1) else 0
    // Only what's new: their latest message. With nothing new, just a way into the chat.
    // Nothing new: the last message either way, so you can still reply right here.
    val latest = if (newCount > 0) all.orEmpty().lastOrNull { !it.fromMe && it.visible && !it.isSys } else all.orEmpty().lastOrNull { it.visible && !it.isSys }
    var reply by remember(cur.id) { mutableStateOf("") }
    // Fully opaque cards: the blurred screen behind should never show through the text.
    val card = if (t.dark) Color(0xFF1B1E26) else Color.White
    val cardShape = RoundedCornerShape(28.dp)
    val top = remember(cur.id) { Jelly(motion) }
    val bottom = remember(cur.id) { Jelly(motion) }
    LaunchedEffect(cur.id) {
        if (!motion) return@LaunchedEffect
        launch { top.play() }
        kotlinx.coroutines.delay(70)
        bottom.play()
    }
    // Tapping or swiping the empty space around the cards closes them. Touches that start on a card
    // (or its buttons) are left alone, so a near-miss on a button never closes it.
    val outer = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val cards = remember { arrayOfNulls<LayoutCoordinates>(2) }
    val drag = remember(cur.id) { Animatable(0f) }
    val dismissNow by androidx.compose.runtime.rememberUpdatedState(onDismiss)
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize()
            .onGloballyPositioned { outer[0] = it }
            .pointerInput(cur.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val oc = outer[0]
                    val pad = 8.dp.toPx()
                    val onCard = oc == null || !oc.isAttached || cards.any { cc ->
                        cc != null && cc.isAttached && oc.localBoundingBoxOf(cc).inflate(pad).contains(down.position)
                    }
                    if (onCard) return@awaitEachGesture
                    val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    vt.addPosition(down.uptimeMillis, down.position)
                    var total = 0f
                    var moved = false
                    var lifted = false
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) { lifted = true; break }
                        val dy = ch.position.y - ch.previousPosition.y
                        total += dy
                        if (!moved && abs(total) > viewConfiguration.touchSlop) moved = true
                        if (moved) {
                            ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position)
                            scope.launch { drag.snapTo(drag.value + dy) }
                        }
                    }
                    if (!moved) { if (lifted) dismissNow() }
                    else {
                        val v = vt.calculateVelocity().y
                        val far = abs(drag.value) > 96.dp.toPx() || (abs(v) > 1200f && kotlin.math.sign(v) == kotlin.math.sign(drag.value))
                        if (far) {
                            val away = kotlin.math.sign(drag.value) * size.height * 0.6f
                            scope.launch { drag.animateTo(away, androidx.compose.animation.core.tween(200)) }
                            dismissNow()
                        } else scope.launch { drag.animateTo(0f, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) }
                    }
                }
            }
            .graphicsLayer {
                translationY = drag.value
                alpha = 1f - (abs(drag.value) / (size.height * 0.5f)).coerceIn(0f, 0.85f)
            }
            .statusBarsPadding().navigationBarsPadding().imePaddingCompat()
            .verticalScrollCompat().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = 460.dp).fillMaxWidth().onGloballyPositioned { cards[0] = it }.jelly(top, 28.dp, originY = 1f)
                .shadow(22.dp, cardShape, clip = false, ambientColor = t.shadow.copy(alpha = 0.18f), spotColor = t.shadow.copy(alpha = 0.22f))
                .clip(cardShape).background(card).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = open).padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WhoAvatar(who, 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(cur.title, size = 17.sp, weight = FontWeight.Bold, maxLines = 1)
                    if (newCount > 0) T(if (newCount == 1) "1 new message" else "$newCount new messages", size = 12.5.sp, weight = FontWeight.SemiBold, color = t.p, maxLines = 1)
                    else T("No new messages · last one " + listTime(cur.ts).ifEmpty { "earlier" }, size = 12.5.sp, color = t.soft, maxLines = 1)
                }
                Ico(Icons.chev, t.soft, 18.dp)
            }
            if (latest != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (newCount > 1) T("+${newCount - 1} earlier", size = 12.sp, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                    val pic = latest.media.firstOrNull { it.isImage || it.isVideo }
                    if (pic != null) {
                        LaunchedEffect(pic.id) { repo.ensureMedia(pic, thumb = pic.isVideo) }
                        val path = pic.localPath.ifEmpty { repo.media[pic.id] ?: repo.media[pic.thumbId] ?: pic.previewPath }
                        Box(
                            Modifier.widthIn(max = 220.dp).fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)).background(t.inBg).clickable(onClick = open),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (path.isNotEmpty()) coil.compose.AsyncImage(java.io.File(path), null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Ico(if (pic.isVideo) Icons.play else Icons.gallery, t.soft, 26.dp)
                        }
                    }
                    if (latest.text.isNotBlank() || pic == null) {
                        Box(
                            Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(21.dp)).background(t.inBg).clickable(onClick = open).padding(horizontal = 15.dp, vertical = 10.dp),
                        ) { T((if (latest.fromMe) "You: " else "") + latest.text.ifBlank { latest.summary }, size = 15.sp, color = t.inInk, maxLines = 5, lineHeight = 21.sp) }
                    }
                    T((if (latest.fromMe) "Sent " else "Received ") + listTime(latest.ts).ifEmpty { clock(latest.ts) }.let { if (it == clock(latest.ts)) it else "$it · " + clock(latest.ts) }, size = 12.sp, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                }
            }
            if (all == null) T("Loading…", size = 13.5.sp, color = t.soft, modifier = Modifier.padding(4.dp))
            else {
                // Reply right from here, new messages or not.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).background(t.field).padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                        if (reply.isEmpty()) T("Reply to " + cur.shortTitle, size = 15.sp, color = t.soft, maxLines = 1)
                        androidx.compose.foundation.text.BasicTextField(
                            reply, { reply = it },
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.jpetrydesign.pyng.ui.theme.Geist, fontSize = 15.sp, color = t.ink),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(t.p), maxLines = 4, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        Modifier.size(46.dp).clip(CircleShape).background(if (reply.isBlank()) t.tone else t.fill).clickable(enabled = reply.isNotBlank()) {
                            repo.send(cur.id, reply); reply = ""; repo.toast("Sent to " + cur.shortTitle); onDismiss()
                        },
                        contentAlignment = Alignment.Center,
                    ) { Ico(Icons.send, if (reply.isBlank()) t.p else t.onFill, 20.dp, 2f) }
                }
            }
        }
        // Actions: the everyday four, then the rest in one compact row.
        Column(
            Modifier.widthIn(max = 460.dp).fillMaxWidth().onGloballyPositioned { cards[1] = it }.jelly(bottom, 40.dp, originY = 0f)
                .shadow(22.dp, cardShape, clip = false, ambientColor = t.shadow.copy(alpha = 0.16f), spotColor = t.shadow.copy(alpha = 0.2f))
                .clip(cardShape).background(card).padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val pinned = p.isPinned(cur.id)
            val muted = p.isMuted(cur.id)
            val archived = cur.status == "archived"
            Row(Modifier.fillMaxWidth()) {
                @Composable fun big(label: String, icon: String, go: () -> Unit) {
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { go(); onDismiss() }.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(icon, t.p, 19.dp) }
                        T(label, size = 12.sp, weight = FontWeight.Medium, maxLines = 1)
                    }
                }
                big(if (pinned) "Unpin" else "Pin", Icons.pinned) { if (repo.togglePin(cur.id)) repo.toast(if (pinned) "Unpinned" else "Pinned to top") }
                big(if (unread) "Mark read" else "Unread", if (unread) Icons.read else Icons.unread) { repo.toggleUnread(cur.id) }
                big(if (muted) "Unmute" else "Mute", if (muted) Icons.bell else Icons.bellOff) { if (muted) { repo.setMuted(cur.id, false); repo.toast("Notifications on") } else MuteFor.ids = listOf(cur.id) }
                big(if (archived) "Unarchive" else "Archive", Icons.archive) {
                    repo.setArchived(cur.id, !archived)
                    repo.toast(if (!archived) "Chat archived" else "Moved back to your inbox", if (!archived) ({ repo.setArchived(cur.id, false) }) else null)
                }
            }
            if (p.on("cats")) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val fav = cur.id in p.favs
                listOf(
                    Triple(if (fav) "Unfavorite" else "Favorite", Icons.star) {
                        repo.prefs.edit { it.copy(favs = if (fav) it.favs - cur.id else it.favs + cur.id) }
                        repo.toast(if (fav) "Removed from Favorites" else "Added to Favorites")
                    },
                    Triple("Move to…", Icons.box) { onDismiss(); CatMove.conv = cur },
                ).forEach { (label, icon, go) ->
                    Row(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(t.surface).clickable(onClick = go),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico(icon, t.ink, 16.dp, 2f)
                        Spacer(Modifier.width(7.dp))
                        T(label, size = 13.sp, weight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable fun small(label: String, icon: String, danger: Boolean = false, go: () -> Unit) {
                    Row(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                            .background(if (danger) t.danger.copy(alpha = if (t.dark) 0.16f else 0.09f) else t.surface).clickable(onClick = go),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico(icon, if (danger) t.danger else t.ink, 16.dp, 2f)
                        Spacer(Modifier.width(7.dp))
                        T(label, size = 13.sp, weight = FontWeight.SemiBold, color = if (danger) t.danger else t.ink, maxLines = 1)
                    }
                }
                if (onEditPins != null && pinned) small("Edit pins", Icons.pencil) { onDismiss(); onEditPins() }
                small("Snooze", Icons.clock) { onDismiss(); SnoozeFor.conv = cur }
                if (!cur.group) small("Block", Icons.block) { onDismiss(); repo.setBlocked(cur.id, true); repo.toast("Blocked ${cur.shortTitle}") { repo.setBlocked(cur.id, false) } }
                small("Delete", Icons.trash, danger = true) {
                    onDismiss()
                    repo.confirm("Delete this conversation?", "It goes to Trash for 30 days, then it's deleted from Google Messages too.") { repo.deleteConversation(cur.id) }
                }
            }
        }
    }
}

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.verticalScroll(rememberScrollState())

private fun Modifier.imePaddingCompat(): Modifier = this.imePadding()

@Suppress("unused")
private fun Modifier.ring(on: Boolean, color: Color) = if (on) this.border(2.dp, color, CircleShape) else this

/** A filled chat bubble with a plus cut through it, centered in its box. */
@Composable
fun SolidCompose(ink: Color, hole: Color, size: Dp) {
    // Drawn on its own layer so the plus can be punched out of the bubble.
    androidx.compose.foundation.Canvas(Modifier.size(size).graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            val bubble = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M12 3.2c-4.9 0-8.8 3.6-8.8 8.1 0 2 .8 3.9 2.1 5.3l-.9 3.6 3.9-1.6c1.1.5 2.4.8 3.7.8 4.9 0 8.8-3.6 8.8-8.1S16.9 3.2 12 3.2z").toPath()
            drawPath(bubble, ink)
            val st = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(hole, Offset(12f, 7.8f), Offset(12f, 14.8f), strokeWidth = st.width, cap = st.cap, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
            drawLine(hole, Offset(8.5f, 11.3f), Offset(15.5f, 11.3f), strokeWidth = st.width, cap = st.cap, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
        }
    }
}

/** A bold magnifier with a filled lens ring. */
@Composable
fun SolidSearch(ink: Color, size: Dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawCircle(ink, radius = 6.6f, center = Offset(10.5f, 10.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.8f))
            drawLine(ink, Offset(15.4f, 15.4f), Offset(20.2f, 20.2f), strokeWidth = 3f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/** Rows that already played their entrance this session, so scrolling doesn't replay it. */
object SeenRows {
    private val ids = HashSet<String>()
    fun contains(id: String) = id in ids
    fun add(id: String) { ids += id }
}


/**
 * Jelly rise: when the pins come back into view, the faces float up from the list's edge and land
 * with a squish (the same jelly as sending), bottom row first, each on its own timing and bounce.
 * Names lift in just after their face.
 */
@Composable
private fun Modifier.jellyRise(tick: Int, index: Int, cols: Int, rows: Int, name: Boolean = false): Modifier {
    val motion = LocalMotion.current
    val prog = remember { Animatable(if (tick < 0) 0f else 1f) }
    val row = index / cols
    val col = index % cols
    val amp = intArrayOf(1, 2, 0, 1, 2, 0, 1, 2)[index % 8]
    LaunchedEffect(tick) {
        if (tick < 0) { prog.snapTo(0f); return@LaunchedEffect }
        if (tick == 0 || !motion) { prog.snapTo(1f); return@LaunchedEffect }
        val order = (rows - 1 - row) * cols + col
        val jitter = intArrayOf(0, 35, -15, 20, 10, -20, 30, 0)[index % 8]
        var d = (order * 55 + jitter + if (row < rows - 1) 50 else 0).coerceAtLeast(0).toLong()
        if (name) d += 170 + if (amp == 2) 60 else 0
        prog.snapTo(0f)
        kotlinx.coroutines.delay(d)
        prog.animateTo(1f, tween(if (name) 460 else intArrayOf(620, 740, 840)[amp], easing = LinearEasing))
    }
    return graphicsLayer {
        val f = prog.value
        if (f >= 1f) return@graphicsLayer
        // Fade each draw directly instead of through an offscreen layer the size of the photo, which
        // would cut off the unread ring and badge that sit just outside it.
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        if (name) {
            val k = jellyFrames(f, NAME_FRAMES)
            translationY = k[0] * density
            alpha = k[3]
        } else {
            val k = jellyFrames(f, JELLY_FRAMES[amp])
            translationY = k[0] * density
            scaleX = k[1]
            scaleY = k[2]
            alpha = k[3]
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
        }
    }
}

// Keyframes: time, then rise (dp), squash across, squash down, opacity.
private val JELLY_FRAMES = arrayOf(
    arrayOf(floatArrayOf(0f, 80f, 0.92f, 1.08f, 0f), floatArrayOf(0.5f, -4f, 1.05f, 0.95f, 1f), floatArrayOf(1f, 0f, 1f, 1f, 1f)),
    arrayOf(floatArrayOf(0f, 100f, 0.86f, 1.16f, 0f), floatArrayOf(0.45f, -7f, 1.1f, 0.9f, 1f), floatArrayOf(0.66f, 2f, 0.96f, 1.04f, 1f), floatArrayOf(1f, 0f, 1f, 1f, 1f)),
    arrayOf(floatArrayOf(0f, 120f, 0.8f, 1.25f, 0f), floatArrayOf(0.42f, -12f, 1.16f, 0.84f, 1f), floatArrayOf(0.6f, 3f, 0.92f, 1.08f, 1f), floatArrayOf(0.78f, 0f, 1.04f, 0.96f, 1f), floatArrayOf(1f, 0f, 1f, 1f, 1f)),
)
private val NAME_FRAMES = arrayOf(floatArrayOf(0f, 10f, 1f, 1f, 0f), floatArrayOf(0.7f, -1.5f, 1f, 1f, 1f), floatArrayOf(1f, 0f, 1f, 1f, 1f))

private fun jellyFrames(t: Float, frames: Array<FloatArray>): FloatArray {
    val i = frames.indexOfLast { it[0] <= t }.coerceIn(0, frames.size - 2)
    val a = frames[i]
    val b = frames[i + 1]
    val f = androidx.compose.animation.core.FastOutSlowInEasing.transform(((t - a[0]) / (b[0] - a[0])).coerceIn(0f, 1f))
    return FloatArray(4) { k -> a[k + 1] + (b[k + 1] - a[k + 1]) * f }
}

/** The slim card above your chats when texts come in from numbers you don't know. */
@Composable
private fun UnknownCard(n: Int, onReview: () -> Unit) {
    val t = LocalTok.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clip(RoundedCornerShape(20.dp)).pane(RoundedCornerShape(20.dp)).clickable(onClick = onReview)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { T("?", size = 14.sp, weight = FontWeight.Bold, color = t.p) }
        Spacer(Modifier.width(12.dp))
        T(if (n == 1) "1 text from a number you don't know" else "$n texts from numbers you don't know", size = 14.sp, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
        T("Review", size = 14.sp, weight = FontWeight.SemiBold, color = t.p)
    }
}

/** Each unknown sender with Report and Delete, plus the same for all of them at once. */
@Composable
private fun UnknownSheet(visible: Boolean, list: List<Conv>, nav: Nav, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    LaunchedEffect(visible, list.size) { if (visible && list.isEmpty()) onDismiss() }
    PadSheet(visible, onDismiss) {
        T("Unknown senders", size = 20.sp, weight = FontWeight.SemiBold)
        T("From numbers not in your contacts.", size = 13.5.sp, color = t.soft, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        list.forEach { c ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(20.dp)).pane(RoundedCornerShape(20.dp)).clickable { onDismiss(); nav.openChat(c.id) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WhoAvatar(whoOf(c), 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(c.title, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1)
                    T(c.preview, size = 13.sp, color = t.soft, maxLines = 1)
                }
                Box(Modifier.size(38.dp).clip(CircleShape).background(t.neutral).clickable { repo.setBlocked(c.id, true, true); repo.toast("${c.shortTitle} reported as spam and blocked") }, contentAlignment = Alignment.Center) {
                    Ico(Icons.shield, t.ink, 18.dp)
                }
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(38.dp).clip(CircleShape).background(t.danger.copy(alpha = 0.13f)).clickable { repo.deleteConversation(c.id) }, contentAlignment = Alignment.Center) {
                    Ico(Icons.trash, t.danger, 18.dp)
                }
            }
        }
        val many = list.size > 1
        Spacer(Modifier.height(6.dp))
        com.jpetrydesign.pyng.ui.kit.PillButton(if (many) "Move all to Primary" else "Move to Primary", onClick = {
            repo.prefs.edit { p -> p.copy(dismissedUnknown = p.dismissedUnknown + list.map { it.id }) }; onDismiss(); repo.toast("Moved to Primary")
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                (if (many) "Report all as spam" else "Report as spam") to { list.forEach { repo.setBlocked(it.id, true, true) }; onDismiss(); repo.toast(if (many) "Reported and blocked" else "Reported and blocked") },
                (if (many) "Delete all" else "Delete") to { list.forEach { repo.deleteConversation(it.id) }; onDismiss() },
            ).forEachIndexed { i, (label, go) ->
                Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(if (i == 1) t.danger.copy(alpha = 0.13f) else t.neutral).clickable(onClick = go), contentAlignment = Alignment.Center) {
                    T(label, size = 13.5.sp, weight = FontWeight.SemiBold, color = if (i == 1) t.danger else t.ink)
                }
            }
        }
        T("Hide this banner", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp, bottom = 6.dp)
            .clickable { repo.prefs.toggle("unknownFilter"); onDismiss(); repo.toast("Banner hidden. Turn it back on in Privacy & safety.") })
    }
}

/** Your photo opens this: you at the top with a settings gear, then the places you go most. */
@Composable
private fun ProfileMenu(open: Boolean, nav: Nav, trashCount: Int, onClose: () -> Unit) {
    // Drawn over the whole app (not in a separate window) so it can frost what's behind it.
    var anchor by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    Box(Modifier.size(44.dp).onGloballyPositioned { anchor = it.boundsInRoot() })
    val close by androidx.compose.runtime.rememberUpdatedState(onClose)
    val count by androidx.compose.runtime.rememberUpdatedState(trashCount)
    DisposableEffect(open) {
        if (open) com.jpetrydesign.pyng.ui.Floating.content = { ProfileCard(anchor, nav, count) { close() } }
        onDispose { com.jpetrydesign.pyng.ui.Floating.content = null }
    }
}

@Composable
private fun ProfileCard(anchor: androidx.compose.ui.geometry.Rect, nav: Nav, trashCount: Int, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val p = repo.prefs.state
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.activity.compose.BackHandler(onBack = onClose)
    val pop = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) }
    val shape = RoundedCornerShape(26.dp)
    Box(Modifier.fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = onClose)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = 272.dp
            val right = with(density) { anchor.right.toDp() }
            val x = (right - w).coerceIn(12.dp, (maxWidth - w - 12.dp).coerceAtLeast(12.dp))
            val y = with(density) { anchor.bottom.toDp() } + 8.dp
            Column(
                Modifier.offset(x, y).width(w)
                    .graphicsLayer {
                        val s = 0.86f + 0.14f * pop.value
                        scaleX = s; scaleY = s; alpha = pop.value.coerceIn(0f, 1f)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)
                    }
                    .shadow(18.dp, shape, ambientColor = t.shadow, spotColor = t.shadow)
                    .frost(shape, if (t.solid) t.sheet else t.sheet.copy(alpha = if (t.dark) 0.46f else 0.56f), 32.dp)
                    .then(if (com.jpetrydesign.pyng.ui.kit.LocalGlass.current || t.solid) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = if (t.dark) 0.08f else 0.6f), shape))
                    .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { }
                    .padding(vertical = 6.dp),
            ) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.profilePhoto.ifEmpty { null }, com.jpetrydesign.pyng.ui.kit.initialsOf(p.profileName.ifBlank { "Me" }), 40.dp, t.tone, t.p, 14.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onClose(); nav.go(Route.Profile) }) {
                        T(p.profileName.ifBlank { "Your profile" }, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1)
                        T("Name and photo", size = 12.5.sp, color = t.soft)
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { onClose(); nav.go(Route.Settings) }.semantics { contentDescription = "Settings" }, contentAlignment = Alignment.Center) {
                        Ico(Icons.settings, t.ink, 21.dp)
                    }
                }
                Hairline()
                val anyUnread = repo.convs.values.any { it.status == "active" && (it.unread || it.id in p.markedUnread) }
                val rows = listOfNotNull(
                    if (anyUnread) Triple(Icons.read, "Mark all as read") { repo.markAllRead() } else null,
                    Triple(Icons.star, "Starred") { nav.go(Route.Lists("starred")) },
                    Triple(Icons.archive, "Archived") { nav.go(Route.Lists("archived")) },
                    Triple(Icons.clock, "Scheduled") { nav.go(Route.Lists("scheduled")) },
                    Triple(Icons.shield, "Spam & blocked") { nav.go(Route.Lists("spam")) },
                    Triple(Icons.trash, if (trashCount > 0) "Trash · $trashCount" else "Trash") { nav.go(Route.Lists("trash")) },
                    Triple(Icons.spark, "What's new") { nav.go(Route.Section("versions")) },
                    Triple(Icons.message, "Send feedback") {
                        runCatching { ctx.startActivity(com.jpetrydesign.pyng.ui.screens.outside(android.net.Uri.parse("https://github.com/juzzyp69/Pyng/issues/new")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    },
                )
                rows.forEach { (icon, label, go) ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp).clip(RoundedCornerShape(16.dp)).clickable { onClose(); go() }.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico(icon, t.p, 19.dp)
                        Spacer(Modifier.width(14.dp))
                        T(label, size = 15.sp)
                    }
                }
            }
        }
    }
}

/** Which chat the "Move to…" sheet is for. */
object CatMove { var conv by mutableStateOf<Conv?>(null) }

/**
 * Words along a soft track; the picked one sits on a lit pill that springs across, leading edge first.
 * Scrolls sideways when there are more than fit. No icons or dots, just the names.
 */
@Composable
private fun CategoryBar(items: List<Pair<String, String>>, cur: String, unread: (String) -> Int, onPick: (String) -> Unit, onAdd: () -> Unit) {
    val t = LocalTok.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pos = remember { androidx.compose.runtime.mutableStateMapOf<String, Pair<Float, Float>>() }
    val scroll = rememberScrollState()
    val target = pos[cur]
    val left = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(cur, target) {
        val (x, w) = target ?: return@LaunchedEffect
        if (!placed) { left.snapTo(x); right.snapTo(x + w); placed = true; return@LaunchedEffect }
        // The edge in the direction of travel moves first; the other catches up, so the pill stretches a little.
        val goingRight = x > left.value
        val fast = androidx.compose.animation.core.spring<Float>(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)
        val slow = androidx.compose.animation.core.spring<Float>(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)
        launch { left.animateTo(x, if (goingRight) slow else fast) }
        launch { right.animateTo(x + w, if (goingRight) fast else slow) }
        // Keep the picked one in view.
        val vp = scroll.viewportSize
        if (vp > 0) {
            val pad = with(density) { 24.dp.toPx() }
            if (x - pad < scroll.value) scroll.animateScrollTo((x - pad).toInt().coerceAtLeast(0))
            else if (x + w + pad > scroll.value + vp) scroll.animateScrollTo((x + w + pad - vp).toInt())
        }
    }
    val track = if (t.dark) Color.White.copy(alpha = 0.07f) else t.ink.copy(alpha = 0.05f)
    Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp).clip(RoundedCornerShape(24.dp)).background(track)) {
        Box(Modifier.horizontalScroll(scroll).padding(4.dp)) {
            if (placed) Box(
                Modifier.offset { androidx.compose.ui.unit.IntOffset(left.value.toInt(), 0) }
                    .width(with(density) { (right.value - left.value).coerceAtLeast(0f).toDp() }).height(38.dp)
                    .shadow(10.dp, RoundedCornerShape(19.dp), clip = false, ambientColor = t.p.copy(alpha = 0.3f), spotColor = t.p.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(19.dp))
                    .background(Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(t.fill, Color.White, 0.16f), t.fill))),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                items.forEach { (id, name) ->
                    val on = id == cur
                    val ink by androidx.compose.animation.animateColorAsState(if (on) t.onFill else t.soft, tween(220), label = "catInk")
                    Box(
                        Modifier.height(38.dp).widthIn(min = 64.dp).clip(RoundedCornerShape(19.dp))
                            .onGloballyPositioned { c -> pos[id] = c.positionInParent().x to c.size.width.toFloat() }
                            .clickable { if (!on) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPick(id) } }
                            .padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val n = unread(id)
                        T(if (n > 0 && !on && id != "primary") "$name $n" else name, size = 14.sp, weight = FontWeight.SemiBold, color = ink, maxLines = 1)
                    }
                }
                Box(
                    Modifier.padding(start = 2.dp).size(38.dp).clip(CircleShape).clickable(onClick = onAdd).semanticsLabel("New category"),
                    contentAlignment = Alignment.Center,
                ) { Ico(Icons.plus, t.soft, 17.dp, 2.2f) }
            }
        }
    }
}

/** Names a new category. Returns null when you back out. */
@Composable
private fun NewCategorySheet(visible: Boolean, onDone: (String?) -> Unit) {
    val t = LocalTok.current
    var name by remember(visible) { mutableStateOf("") }
    PadSheet(visible, { onDone(null) }) {
        T("New category", size = 20.sp, weight = FontWeight.SemiBold)
        T("Then hold any chat and tap Move.", size = 13.5.sp, color = t.soft, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).pane(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
            androidx.compose.foundation.text.BasicTextField(
                name, { if (it.length <= 24) name = it }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = t.ink, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(t.p),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (name.isNotBlank()) onDone(name.trim()) }),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner -> Box { if (name.isEmpty()) T("Work, Family, Climbing…", size = 16.sp, color = t.faint); inner() } },
            )
        }
        Spacer(Modifier.height(14.dp))
        com.jpetrydesign.pyng.ui.kit.PillButton("Create", onClick = { if (name.isNotBlank()) onDone(name.trim()) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
    }
}

/** Puts a chat in one of your categories, or takes it out. */
@Composable
private fun MoveToCategorySheet(c: Conv?, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    var shown by remember { mutableStateOf<Conv?>(null) }
    if (c != null) shown = c
    val cur = shown
    PadSheet(c != null, onDismiss) {
        if (cur == null) return@PadSheet
        T("Move ${cur.shortTitle} to…", size = 20.sp, weight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(12.dp))
        if (p.categories.isEmpty()) T("No categories yet. Tap + at the end of the category bar.", size = 14.sp, color = t.soft, lineHeight = 20.sp)
        else com.jpetrydesign.pyng.ui.kit.Card {
            val inAny = p.categories.any { cur.id in it.chats }
            p.categories.forEachIndexed { i, k ->
                if (i > 0) Hairline()
                val here = cur.id in k.chats
                com.jpetrydesign.pyng.ui.kit.ListRow(k.name, if (k.alsoPrimary) "Also shows in Primary" else null, onClick = {
                    // A chat lives in one category of yours at a time.
                    repo.prefs.edit { pr -> pr.copy(categories = pr.categories.map { x -> x.copy(chats = if (x.id == k.id && !here) x.chats + cur.id else x.chats - cur.id) }) }
                    repo.toast(if (here) "Taken out of ${k.name}" else "Moved to ${k.name}"); onDismiss()
                }, trailing = { if (here) Ico(Icons.check, t.p, 18.dp, 2.4f) })
            }
            if (inAny) {
                Hairline()
                com.jpetrydesign.pyng.ui.kit.ListRow("Just Primary", null, onClick = {
                    repo.prefs.edit { pr -> pr.copy(categories = pr.categories.map { x -> x.copy(chats = x.chats - cur.id) }) }
                    repo.toast("Back in Primary"); onDismiss()
                }, trailing = null)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Which chats the mute sheet is for. */
object MuteFor { var ids by mutableStateOf<List<String>>(emptyList()) }

/** How long to mute: an hour, eight hours, until tomorrow morning, or always. */
fun muteTimes(now: java.util.Calendar = java.util.Calendar.getInstance()): List<Pair<String, Long>> {
    val morning = (now.clone() as java.util.Calendar).apply {
        add(java.util.Calendar.DAY_OF_YEAR, 1); set(java.util.Calendar.HOUR_OF_DAY, 8); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0)
    }.timeInMillis
    return listOf("1 hour" to now.timeInMillis + 3_600_000L, "8 hours" to now.timeInMillis + 8 * 3_600_000L, "Until tomorrow, 8 AM" to morning, "Always" to 0L)
}

/** Mute one chat or several, for a while or for good. Shown over everything, from Home or a contact page. */
@Composable
fun MuteSheet() {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ids = MuteFor.ids
    var shown by remember { mutableStateOf<List<String>>(emptyList()) }
    if (ids.isNotEmpty()) shown = ids
    com.jpetrydesign.pyng.ui.kit.Sheet(ids.isNotEmpty(), { MuteFor.ids = emptyList() }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 6.dp)) {
            val name = if (shown.size == 1) repo.convs[shown[0]]?.shortTitle.orEmpty() else "${shown.size} chats"
            T("Mute $name", size = 20.sp, weight = FontWeight.SemiBold, maxLines = 1)
            T("No sound or alerts. Texts still come in.", size = 13.5.sp, color = t.soft, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            com.jpetrydesign.pyng.ui.kit.Card {
                muteTimes().forEachIndexed { i, (label, until) ->
                    if (i > 0) Hairline()
                    com.jpetrydesign.pyng.ui.kit.ListRow(label, null, icon = if (until == 0L) Icons.bellOff else Icons.clock, onClick = {
                        val list = shown
                        list.forEach { repo.setMuted(it, true, until) }
                        repo.toast(when { until == 0L -> "Muted"; label.startsWith("Until") -> "Muted until tomorrow morning"; else -> "Muted for $label" }) {
                            list.forEach { repo.setMuted(it, false) }
                        }
                        MuteFor.ids = emptyList()
                    }, trailing = null)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Which chat the snooze sheet is for. */
object SnoozeFor { var conv by mutableStateOf<Conv?>(null) }

/** The times a chat can be snoozed until, from [now]: label, then when. */
fun snoozeTimes(now: java.util.Calendar = java.util.Calendar.getInstance()): List<Pair<String, Long>> {
    fun at(daysAhead: Int, hour: Int) = (now.clone() as java.util.Calendar).apply {
        add(java.util.Calendar.DAY_OF_YEAR, daysAhead); set(java.util.Calendar.HOUR_OF_DAY, hour); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0)
    }.timeInMillis
    val h = now.get(java.util.Calendar.HOUR_OF_DAY)
    val toMonday = ((java.util.Calendar.MONDAY - now.get(java.util.Calendar.DAY_OF_WEEK) + 7) % 7).let { if (it == 0) 7 else it }
    return buildList {
        add("In 3 hours" to now.timeInMillis + 3 * 3_600_000L)
        if (h < 18) add("This evening, 6 PM" to at(0, 18))
        add("Tomorrow, 8 AM" to at(1, 8))
        add("Next week, Monday 8 AM" to at(toMonday, 8))
    }
}

/** Puts a chat away until later; it comes back to the top of your list at that time. */
@Composable
private fun SnoozeSheet(c: Conv?, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    var shown by remember { mutableStateOf<Conv?>(null) }
    if (c != null) shown = c
    val cur = shown
    PadSheet(c != null, onDismiss) {
        if (cur == null) return@PadSheet
        T("Snooze ${cur.shortTitle}", size = 20.sp, weight = FontWeight.SemiBold, maxLines = 1)
        T("It leaves your list until then, and comes back when someone texts.", size = 13.5.sp, color = t.soft, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        com.jpetrydesign.pyng.ui.kit.Card {
            snoozeTimes().forEachIndexed { i, (label, until) ->
                if (i > 0) Hairline()
                com.jpetrydesign.pyng.ui.kit.ListRow(label, null, icon = Icons.clock, onClick = {
                    repo.prefs.edit { it.copy(snoozed = it.snoozed + (cur.id to until)) }
                    repo.toast("Snoozed") { repo.prefs.edit { it.copy(snoozed = it.snoozed - cur.id) } }
                    onDismiss()
                }, trailing = null)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** What's new in this update: the headlines, then a count of fixes. Shown once per update. */
/** A bottom sheet with the app's usual side margins. */
@Composable
private fun PadSheet(visible: Boolean, onDismiss: () -> Unit, maxHeightFraction: Float = 0.9f, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    com.jpetrydesign.pyng.ui.kit.Sheet(visible, onDismiss, maxHeightFraction) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 6.dp), content = content)
    }
}

private val LATER_OPENS = setOf("profile", "unknown", "snooze", "newcat")


/** What you can do to the chats you picked: read, unread, archive, mute or delete, plus select all. */
@Composable
private fun SelectBar(modifier: Modifier, rows: List<Conv>) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ids = Selecting.ids
    val picked = rows.filter { it.id in ids }
    fun done() { Selecting.ids = emptySet() }
    Column(
        modifier.widthIn(max = 520.dp).fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(30.dp), clip = false, ambientColor = t.shadow.copy(alpha = 0.2f), spotColor = t.shadow.copy(alpha = 0.26f))
            .glassRim(RoundedCornerShape(30.dp)).frost(RoundedCornerShape(30.dp), t.sheet.copy(alpha = if (t.solid) 1f else 0.78f), 22.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).clickable { done() }, contentAlignment = Alignment.Center) { Ico(Icons.close, t.ink, 15.dp, 2.4f) }
            Spacer(Modifier.width(6.dp))
            T("${ids.size} selected", size = 15.5.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            val all = rows.isNotEmpty() && rows.all { it.id in ids }
            T(if (all) "Select none" else "Select all", size = 14.sp, weight = FontWeight.SemiBold, color = t.p,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { Selecting.ids = if (all) emptySet() else rows.mapTo(HashSet()) { it.id } }.padding(horizontal = 12.dp, vertical = 8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            @Composable fun act(label: String, icon: String, danger: Boolean = false, go: () -> Unit) {
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable(enabled = ids.isNotEmpty(), onClick = go).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(if (danger) t.danger.copy(alpha = if (t.dark) 0.18f else 0.1f) else t.tone), contentAlignment = Alignment.Center) {
                        Ico(icon, if (danger) t.danger else t.p, 18.dp)
                    }
                    T(label, size = 11.5.sp, weight = FontWeight.Medium, color = if (danger) t.danger else t.ink, maxLines = 1)
                }
            }
            val anyUnread = picked.any { it.unread || it.id in repo.prefs.state.markedUnread }
            act(if (anyUnread) "Read" else "Unread", if (anyUnread) Icons.read else Icons.unread) {
                picked.forEach { c ->
                    val u = c.unread || c.id in repo.prefs.state.markedUnread
                    if (u == anyUnread) repo.toggleUnread(c.id)
                }
                repo.toast(if (anyUnread) "Marked ${picked.size} as read" else "Marked ${picked.size} as unread"); done()
            }
            act("Archive", Icons.archive) {
                val list = picked.map { it.id }
                list.forEach { repo.setArchived(it, true) }
                repo.toast("Archived ${list.size}") { list.forEach { repo.setArchived(it, false) } }; done()
            }
            act("Mute", Icons.bellOff) {
                MuteFor.ids = picked.map { it.id }; done()
            }
            act("Delete", Icons.trash, danger = true) {
                val list = picked.map { it.id }
                repo.confirm("Delete ${list.size} conversation" + (if (list.size > 1) "s?" else "?"), "They go to Trash for 30 days, then they're deleted from Google Messages too.") {
                    repo.deleteConversations(list); done()
                }
            }
        }
    }
}
