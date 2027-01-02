package com.jpetrydesign.pyng.ui

import com.jpetrydesign.pyng.ui.kit.Springs

import com.jpetrydesign.pyng.ui.kit.glassSource
import com.jpetrydesign.pyng.data.lookFor

import dev.chrisbanes.haze.hazeSource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.data.Toast
import com.jpetrydesign.pyng.ui.kit.Glow
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.ToastHost
import com.jpetrydesign.pyng.ui.screens.AppearanceScreen
import com.jpetrydesign.pyng.ui.screens.ChatThemeScreen
import com.jpetrydesign.pyng.ui.screens.ContactScreen
import com.jpetrydesign.pyng.ui.screens.HomeScreen
import com.jpetrydesign.pyng.ui.screens.ListScreen
import com.jpetrydesign.pyng.ui.screens.LogScreen
import com.jpetrydesign.pyng.ui.screens.NewChatScreen
import com.jpetrydesign.pyng.ui.screens.ShareScreen
import com.jpetrydesign.pyng.ui.screens.ProfileScreen
import com.jpetrydesign.pyng.ui.screens.ReactPickScreen
import com.jpetrydesign.pyng.ui.screens.SearchScreen
import com.jpetrydesign.pyng.ui.screens.SectionScreen
import com.jpetrydesign.pyng.ui.screens.SettingsScreen
import com.jpetrydesign.pyng.ui.screens.SetupScreen
import com.jpetrydesign.pyng.ui.screens.ThreadScreen
import com.jpetrydesign.pyng.ui.screens.ViewerScreen
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Palettes
import com.jpetrydesign.pyng.ui.theme.Tok
import com.jpetrydesign.pyng.ui.theme.tok
import kotlinx.coroutines.delay

sealed interface Route {
    data class Setup(val step: Int = 0) : Route
    data object Home : Route
    data object Search : Route
    /** [prefill]: people already in the To field, e.g. a group's members when making a new group from it. */
    data class NewChat(val group: Boolean = false, val prefill: List<com.jpetrydesign.pyng.data.Person> = emptyList()) : Route
    data object Share : Route
    data class Thread(val id: String, val highlight: String? = null, val search: Boolean = false) : Route
    data class Contact(val id: String) : Route
    data class Media(val id: String, val tab: String = "Media") : Route
    data class ChatTheme(val id: String) : Route
    data object Settings : Route
    data class Section(val key: String) : Route
    data object Appearance : Route
    data object Profile : Route
    data object ReactPick : Route
    data class Lists(val kind: String) : Route
    data class Viewer(val path: String, val mime: String) : Route
    data object Log : Route
}

/** The app's navigation, for the few deep places that need to open a chat (a shared contact's Message button). */
val LocalNav = androidx.compose.runtime.staticCompositionLocalOf<Nav?> { null }

/** The hold-to-peek preview. It's drawn above every pane, so on a Fold it centers over the whole screen. */
class PeekState {
    var conv by mutableStateOf<com.jpetrydesign.pyng.data.Conv?>(null)
    var onEditPins: (() -> Unit)? = null
}

val LocalPeek = androidx.compose.runtime.staticCompositionLocalOf { PeekState() }

/** A simple back stack with direction, so transitions slide the right way. */
class Nav(start: Route) {
    val stack = mutableStateListOf(start)
    var forward by mutableStateOf(true)
        private set
    val top get() = stack.last()

    /** The App appearance color page, shown over whatever's open. */
    var strip by mutableStateOf(false)

    fun openStrip() { strip = true }
    fun closeStrip() { strip = false }

    /** Screens that grew out of something you tapped, and so drain back into it. */
    val morphs = mutableMapOf<Route, Morph>()
    private fun noteMorph(r: Route, from: Morph?) {
        morphs.keys.retainAll(stack.toSet())
        if (from != null) { from.under = stack.getOrNull(stack.size - 2); morphs[r] = from } else morphs.remove(r)
    }

    fun go(r: Route, from: Morph? = null) { forward = true; stack.add(r); noteMorph(r, from) }
    fun replace(r: Route) { forward = true; stack.clear(); stack.add(r) }
    fun back(): Boolean {
        if (stack.size <= 1) return false
        forward = false
        stack.removeAt(stack.lastIndex)
        return true
    }
    fun home() { forward = false; while (stack.size > 1) stack.removeAt(stack.lastIndex); if (stack.first() != Route.Home) { stack.clear(); stack.add(Route.Home) } }

    /** Swaps the open chat for another one, sliding in from the side you swiped toward. */
    fun swapChat(id: String, next: Boolean) {
        forward = next
        while (stack.size > 1 && stack.last() !is Route.Home) stack.removeAt(stack.lastIndex)
        stack.add(Route.Thread(id))
    }

    /** Opens a chat, replacing any chat already open, so back goes to the list. */
    fun openChat(id: String, highlight: String? = null, from: Morph? = null) {
        forward = true
        while (stack.size > 1 && stack.last() !is Route.Home) stack.removeAt(stack.lastIndex)
        val r = Route.Thread(id, highlight)
        stack.add(r)
        noteMorph(r, from)
    }
}

/** Lets the color sheet show the light or dark look while you edit it, whatever the phone is set to. */
/** Pages that draw their own background (the photo viewer, the color page) set which status bar icons they need. */
object BarIcons { var light by androidx.compose.runtime.mutableStateOf<Boolean?>(null) }

/** A menu or card drawn over the whole app (instead of in its own window), so it can frost what's behind it. */
object Floating { var content by androidx.compose.runtime.mutableStateOf<(@androidx.compose.runtime.Composable () -> Unit)?>(null) }

object LookPreview { var dark by androidx.compose.runtime.mutableStateOf<Boolean?>(null) }

@Composable
fun rememberTok(repo: Repo): Tok {
    val p = repo.prefs.state
    val sysDark = isSystemInDarkTheme()
    // While you're editing one half of a split light/dark look, the app shows that half.
    val dark = LookPreview.dark ?: (p.mode == "Dark" || (p.mode == "Match system" && sysDark))
    val look = p.lookFor(dark)
    val pal = Palettes.byKey(look.key, look.c1, look.c2)
    // Solid glass (or Reduce transparency) draws plain surfaces instead of blurring what's behind.
    val solid = p.on("reduceBlur") || p.opt("glass") == "Solid"
    val black = p.on("pureBlack")
    return remember(pal, dark, solid, p.on("highContrast"), black) { tok(pal, dark, solid, p.on("highContrast"), black) }
}

@Composable
fun PyngRoot(repo: Repo, nav: Nav) {
    // Font choice is read before anything draws, so text never flashes in the wrong typeface.
    val fontPick = repo.prefs.state.opt("font")
    remember(fontPick) { com.jpetrydesign.pyng.ui.theme.AppFont.pick = fontPick; fontPick }
    val t = rememberTok(repo)
    // Motion follows both Pyng's own "Reduce motion" and Android's "Remove animations".
    val actx = androidx.compose.ui.platform.LocalContext.current
    val systemAnim = remember { runCatching { android.provider.Settings.Global.getFloat(actx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) > 0f }
    val motion = !repo.prefs.state.on("reduceMotion") && systemAnim
    // The motion style: Rise, Pour, Drop, Simple or Minimal. Reduce motion always means Minimal.
    val mo = if (!motion) com.jpetrydesign.pyng.ui.kit.Mo.Minimal else com.jpetrydesign.pyng.ui.kit.Mo.of(repo.prefs.state.opt("motion"))
    val scheme = if (t.dark) darkColorScheme(primary = t.p, background = t.bg, surface = t.bg, onBackground = t.ink, onSurface = t.ink)
    else lightColorScheme(primary = t.p, background = t.bg, surface = t.bg, onBackground = t.ink, onSurface = t.ink)
    var toast by remember { mutableStateOf<Toast?>(null) }
    var banner by remember { mutableStateOf<Pair<com.jpetrydesign.pyng.data.Conv, com.jpetrydesign.pyng.data.Msg>?>(null) }
    LaunchedEffect(Unit) { repo.banners.collect { banner = it } }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(repo.prefs.state.pinned, repo.convs.size, repo.convs.values.maxOfOrNull { it.ts }) { com.jpetrydesign.pyng.ui.screens.updateShortcuts(ctx, repo) }
    LaunchedEffect(Unit) {
        repo.toasts.collect {
            toast = it
        }
    }
    LaunchedEffect(toast) {
        val cur = toast ?: return@LaunchedEffect
        delay(if (cur.undo != null) 4500 else 2200)
        if (toast == cur) toast = null
    }
    LaunchedEffect(repo.paired) {
        if (!repo.paired && nav.top !is Route.Setup && nav.top !is Route.Log) nav.replace(Route.Setup(2))
    }
    // Status bar and gesture bar icons follow the app's light or dark look, not the phone's.
    val view = androidx.compose.ui.platform.LocalView.current
    val lightIcons = BarIcons.light ?: t.dark
    androidx.compose.runtime.SideEffect {
        (view.context as? android.app.Activity)?.window?.let { w ->
            androidx.core.view.WindowCompat.getInsetsController(w, view).apply { isAppearanceLightStatusBars = !lightIcons; isAppearanceLightNavigationBars = !lightIcons }
        }
    }
    MaterialTheme(colorScheme = scheme) {
        // Text size from Appearance scales every bit of text in the app, on top of Android's own setting.
        val baseDensity = androidx.compose.ui.platform.LocalDensity.current
        val textScale = com.jpetrydesign.pyng.ui.kit.textScaleOf(repo.prefs.state.textSize)
        val scaled = androidx.compose.ui.unit.Density(baseDensity.density, baseDensity.fontScale * textScale)
        val peek = remember { PeekState() }
        val linkCtx = androidx.compose.ui.platform.LocalContext.current
        CompositionLocalProvider(com.jpetrydesign.pyng.ui.kit.LocalGlass provides false, com.jpetrydesign.pyng.ui.kit.LocalGlassTune provides com.jpetrydesign.pyng.ui.kit.glassTune(repo.prefs.state.opt("glassStrength").toIntOrNull() ?: 60, repo.prefs.state.opt("glassBlur").toIntOrNull() ?: 20), LocalTok provides t, LocalRepo provides repo, LocalMotion provides motion, com.jpetrydesign.pyng.ui.kit.LocalMo provides mo, androidx.compose.ui.platform.LocalDensity provides scaled, LocalNav provides nav, LocalPeek provides peek, androidx.compose.ui.platform.LocalUriHandler provides remember { com.jpetrydesign.pyng.ui.screens.OutsideUriHandler(linkCtx) }) {
            // Everything on screen feeds the in-app banner's frosted glass, but only while a banner
            // is up (and a moment after, while it slides away), so normal scrolling costs nothing extra.
            val appHaze = remember { dev.chrisbanes.haze.HazeState() }
            var hazeOn by remember { mutableStateOf(false) }
            val floating = Floating.content
            LaunchedEffect(banner != null || floating != null) { if (banner != null || floating != null) hazeOn = true else { delay(450); hazeOn = false } }
            BoxWithConstraints(Modifier.fillMaxSize().background(t.bg)) {
                val wide = maxWidth >= 600.dp
                val fullW = maxWidth
                // While peeking, everything behind sinks back a little and blurs, so the preview reads clearly.
                val peeking = peek.conv != null
                val peekBlur by androidx.compose.animation.core.animateDpAsState(if (peeking) 30.dp else 0.dp, tween(260), label = "peekBlur")
                val peekSink by androidx.compose.animation.core.animateFloatAsState(
                    if (peeking) 0.94f else 1f,
                    if (motion) androidx.compose.animation.core.spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS) else tween(0), label = "peekSink",
                )
                Box(
                    Modifier.fillMaxSize()
                        // Read while drawing, not while building the screen: the fade-in redraws the blur only.
                        .graphicsLayer {
                            scaleX = peekSink; scaleY = peekSink
                            val px = peekBlur.toPx()
                            renderEffect = if (px > 0.5f) androidx.compose.ui.graphics.BlurEffect(px, px, androidx.compose.ui.graphics.TileMode.Clamp) else null
                            clip = px > 0.5f
                        }
                        .then(if (hazeOn) Modifier.glassSource(appHaze) else Modifier),
                ) {
                    if (wide) WideLayout(nav, fullW) else Pane(nav, Modifier.fillMaxSize(), wide = false)
                }
                com.jpetrydesign.pyng.ui.screens.RowMenu(peek.conv, onDismiss = { peek.conv = null }, onEditPins = peek.onEditPins)
                ToastHost(toast, onUndo = { toast?.undo?.invoke(); toast = null }, Modifier.align(Alignment.BottomCenter))
                com.jpetrydesign.pyng.ui.screens.MuteSheet()
                val tickView = androidx.compose.ui.platform.LocalView.current
                androidx.compose.runtime.DisposableEffect(tickView) {
                    repo.tick = { tickView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
                    onDispose { repo.tick = null }
                }
                com.jpetrydesign.pyng.ui.kit.AskDialog(repo.ask) { repo.ask = null }
                com.jpetrydesign.pyng.ui.screens.PhotoCropper(repo.crop) { repo.crop = null }
                if (nav.strip) com.jpetrydesign.pyng.ui.screens.AppColorPage { nav.closeStrip() }
                floating?.let { f -> CompositionLocalProvider(com.jpetrydesign.pyng.ui.kit.LocalHaze provides appHaze) { f() } }
                Box(Modifier.align(Alignment.TopCenter)) {
                    CompositionLocalProvider(com.jpetrydesign.pyng.ui.kit.LocalHaze provides appHaze) {
                    com.jpetrydesign.pyng.ui.screens.InAppBanner(banner, onOpen = { id -> banner = null; nav.openChat(id) }, onClose = { banner = null })
                    }
                }
            }
        }
    }
}

private fun transition(forward: Boolean, mo: com.jpetrydesign.pyng.ui.kit.Mo): ContentTransform {
    // Minimal: a quick fade. Simple: a short, gentle slide. The liquid styles each settle their own way.
    if (mo == com.jpetrydesign.pyng.ui.kit.Mo.Minimal) return fadeIn(tween(120)) togetherWith fadeOut(tween(90))
    val sp = when (mo) {
        com.jpetrydesign.pyng.ui.kit.Mo.Simple -> spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)
        com.jpetrydesign.pyng.ui.kit.Mo.Pour -> spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)
        com.jpetrydesign.pyng.ui.kit.Mo.Drop -> spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)
        else -> spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)
    }
    // Both screens move on the same curve so the slide reads as one smooth motion: the new one comes in a
    // short way and fades up quickly; the old one drifts back a little and fades under it.
    val far = if (mo == com.jpetrydesign.pyng.ui.kit.Mo.Simple) 12 else 6
    val outSp = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)
    return if (forward) (slideInHorizontally(sp) { it / far } + fadeIn(tween(160))) togetherWith
        (slideOutHorizontally(outSp) { -it / 12 } + fadeOut(tween(200)))
    else (slideInHorizontally(sp) { -it / 12 } + fadeIn(tween(160))) togetherWith
        (slideOutHorizontally(outSp) { it / far } + fadeOut(tween(180)))
}

/** Screens that grow out of what you tapped stay over (or under) the last one until they're done moving. */
private fun androidx.compose.animation.AnimatedContentTransitionScope<Route?>.navSpec(nav: Nav, mo: com.jpetrydesign.pyng.ui.kit.Mo, allowMorph: Boolean): ContentTransform {
    val into = targetState; val out = initialState
    val hold = { androidx.compose.animation.EnterTransition.None togetherWith fadeOut(tween(1, delayMillis = MORPH_HOLD)) }
    return when {
        allowMorph && mo.liquid && nav.forward && into != null && nav.morphs[into] != null -> hold()
        allowMorph && mo.liquid && !nav.forward && out != null && nav.morphs[out]?.under == nav.top -> hold().apply { targetContentZIndex = -1f }
        else -> transition(nav.forward, mo)
    }
}

/** The screen itself, grown out of what you tapped when it was opened that way. */
@Composable
private fun androidx.compose.animation.AnimatedVisibilityScope.NavScreen(r: Route, nav: Nav, wide: Boolean, allowMorph: Boolean) {
    val mo = com.jpetrydesign.pyng.ui.kit.LocalMo.current
    val m = remember(r) { if (allowMorph && mo.liquid) nav.morphs[r] else null }
    if (m == null) { Screen(r, nav, wide); return }
    // Grow only when it was just opened from what you tapped; drain back only when going back to where it came from.
    val grow = remember(r) { nav.forward && nav.top == r }
    val shrink = !nav.forward && nav.top == m.under
    val repo = LocalRepo.current
    val avatar: (@Composable (androidx.compose.ui.unit.Dp) -> Unit)? = (r as? Route.Thread)?.let { th ->
        { size -> repo.convs[th.id]?.let { com.jpetrydesign.pyng.ui.screens.WhoAvatar(com.jpetrydesign.pyng.ui.screens.whoOf(it), size, (size.value / 3.1f).sp) } }
    }
    MorphScreen(m, grow, shrink, avatar) { Screen(r, nav, wide) }
}

/** Renders the top of the back stack with a slide in the right direction. */
@Composable
private fun Pane(nav: Nav, modifier: Modifier, wide: Boolean) {
    val mo = com.jpetrydesign.pyng.ui.kit.LocalMo.current
    // Swipe back follows your thumb: the screen shrinks toward the edge with the last one showing behind
    // it, and lets go either way. (Back buttons and taps just go back.)
    var backP by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var backFromRight by remember { mutableStateOf(false) }
    var leavingP by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var leavingRight by remember { mutableStateOf(false) }
    val backScope = rememberCoroutineScope()
    androidx.activity.compose.PredictiveBackHandler(enabled = nav.stack.size > 1) { events ->
        try {
            events.collect { e -> backP = e.progress; backFromRight = e.swipeEdge == androidx.activity.BackEventCompat.EDGE_RIGHT }
            // Let go past the point of no return: the screen carries on from where your thumb left it.
            leavingP = backP; leavingRight = backFromRight; backP = 0f
            nav.back()
        } catch (c: kotlinx.coroutines.CancellationException) {
            val from = backP
            backScope.launch { androidx.compose.animation.core.animate(from, 0f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) { v, _ -> backP = v } }
        }
    }
    LaunchedEffect(nav.top) { if (nav.forward) leavingP = 0f }
    val under = if (backP > 0.001f) nav.stack.getOrNull(nav.stack.size - 2) else null
    // The screen you'd go back to, shown under the one you're swiping away.
    if (under != null) Box(modifier) { Screen(under, nav, wide) }
    // Going to another screen puts the keyboard away. A screen that wants it (like New message) asks again.
    val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(nav.top) { focus.clearFocus(); kb?.hide() }
    AnimatedContent<Route?>(nav.top, modifier, transitionSpec = { navSpec(nav, mo, allowMorph = true) }, label = "nav") { r ->
        if (r != null) {
            // Only while you're swiping back does the screen get its own layer to shrink in. An extra layer
            // around Liquid Glass the rest of the time made some graphics drivers (the emulator's) stall.
            val p = if (r == nav.top) backP else leavingP
            val right = if (r == nav.top) backFromRight else leavingRight
            Box(if (p > 0.001f) Modifier.fillMaxSize().graphicsLayer {
                val sc = 1f - 0.1f * p
                scaleX = sc; scaleY = sc
                translationX = (if (right) -1f else 1f) * p * 22.dp.toPx()
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (right) 0f else 1f, 0.5f)
            } else Modifier.fillMaxSize()) { NavScreen(r, nav, wide, allowMorph = true) }
        }
    }
}

/** Fold inner screen and tablets: the conversation list stays on the left. */
@Composable
private fun WideLayout(nav: Nav, width: androidx.compose.ui.unit.Dp) {
    val t = LocalTok.current
    val mo = com.jpetrydesign.pyng.ui.kit.LocalMo.current
    val top = nav.top
    val fullScreen = top is Route.Setup || top is Route.Viewer || top is Route.Log
    if (fullScreen) { Pane(nav, Modifier.fillMaxSize(), wide = true); return }
    val leftW = if (width > 900.dp) 420.dp else 360.dp
    val leftRoutes = setOf(Route.Home::class, Route.Settings::class, Route.Section::class, Route.Appearance::class, Route.Profile::class, Route.ReactPick::class, Route.Lists::class, Route.Search::class, Route.NewChat::class, Route.Share::class)
    val leftTop = nav.stack.lastOrNull { it::class in leftRoutes } ?: Route.Home
    val rightTop = nav.stack.lastOrNull { it !is Route.Home && it::class !in leftRoutes }
    BackHandler(enabled = nav.stack.size > 1) { nav.back() }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.width(leftW).fillMaxHeight()) {
            // Search and New message grow out of their buttons in the list pane too.
            AnimatedContent<Route?>(leftTop, transitionSpec = { navSpec(nav, mo, allowMorph = true) }, label = "left") { r -> if (r != null) NavScreen(r, nav, true, allowMorph = true) }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(t.hair))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            AnimatedContent(rightTop, transitionSpec = { navSpec(nav, mo, allowMorph = false) }, label = "right") { r ->
                if (r == null) WideEmpty() else Screen(r, nav, true)
            }
        }
    }
}

@Composable
private fun WideEmpty() {
    val t = LocalTok.current
    Box(Modifier.fillMaxSize()) {
        Glow()
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(84.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.message, t.p, 36.dp, 1.7f) }
            T("Pick a conversation", size = 18.sp, weight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            T("Your chats open here, side by side with the list.", size = 13.5.sp, color = t.soft, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun Screen(r: Route, nav: Nav, wide: Boolean) {
    when (r) {
        is Route.Setup -> SetupScreen(r.step, onDone = { nav.replace(Route.Home) }, onLog = { nav.go(Route.Log) })
        Route.Home -> HomeScreen(nav, wide)
        Route.Search -> SearchScreen(nav)
        is Route.NewChat -> NewChatScreen(nav, r.group, r.prefill)
        Route.Share -> ShareScreen(nav)
        is Route.Thread -> ThreadScreen(nav, r.id, r.highlight, r.search, wide)
        is Route.Contact -> ContactScreen(nav, r.id)
        is Route.Media -> com.jpetrydesign.pyng.ui.screens.ChatMediaScreen(nav, r.id, r.tab)
        is Route.ChatTheme -> ChatThemeScreen(nav, r.id)
        Route.Settings -> SettingsScreen(nav)
        is Route.Section -> SectionScreen(nav, r.key)
        Route.Appearance -> AppearanceScreen(nav)
        Route.Profile -> ProfileScreen(nav)
        Route.ReactPick -> ReactPickScreen(nav)
        is Route.Lists -> ListScreen(nav, r.kind)
        is Route.Viewer -> ViewerScreen(nav, r.path, r.mime)
        Route.Log -> LogScreen(nav)
    }
}
