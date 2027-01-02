package com.jpetrydesign.pyng.ui.screens

import com.jpetrydesign.pyng.ui.kit.Springs

import com.jpetrydesign.pyng.ui.kit.glassSource
import com.jpetrydesign.pyng.ui.kit.pane
import com.jpetrydesign.pyng.ui.kit.frost
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.graphics.compositeOver
import com.jpetrydesign.pyng.data.splitLooks
import com.jpetrydesign.pyng.data.editLook
import com.jpetrydesign.pyng.data.lookFor
import androidx.compose.animation.slideInHorizontally
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.statusBarsPadding
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.kit.edge
import com.jpetrydesign.pyng.ui.theme.Tok
import androidx.compose.animation.fadeIn
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jpetrydesign.pyng.data.Hsl
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.Card
import com.jpetrydesign.pyng.ui.kit.Hairline
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Page
import com.jpetrydesign.pyng.ui.kit.PillButton
import com.jpetrydesign.pyng.ui.kit.SectionLabel
import com.jpetrydesign.pyng.ui.kit.Seg
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.Wallpaper
import com.jpetrydesign.pyng.ui.kit.enter
import com.jpetrydesign.pyng.ui.theme.Geist
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Palettes
import com.jpetrydesign.pyng.ui.theme.color
import com.jpetrydesign.pyng.ui.theme.hex
import com.jpetrydesign.pyng.ui.theme.hexString
import com.jpetrydesign.pyng.ui.theme.hsl
import com.jpetrydesign.pyng.ui.theme.swatchOf
import com.jpetrydesign.pyng.ui.theme.toHsl
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.min
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val TS = mapOf("S" to "Small", "M" to "Medium", "L" to "Large", "XL" to "Extra large")

@Composable
fun AppearanceScreen(nav: Nav) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val demo = remember { repo.demoOpen.also { repo.demoOpen = null } }
    var pick by remember { mutableStateOf(demo?.removePrefix("pick:")?.takeIf { demo.startsWith("pick:") }) }
    var studio by remember { mutableStateOf(demo?.removePrefix("studio:")?.substringBefore(':')?.takeIf { demo.startsWith("studio:") }) }
    remember { demo?.takeIf { it.startsWith("studio:") }?.split(':')?.getOrNull(2)?.let { StudioTab.pending = it } }
    // The arrow under Frost / Solid opens the glass sliders.
    var styleOpen by remember { mutableStateOf(false) }
    var todaySheet by remember { mutableStateOf(demo == "today") }
    val shownLook = p.lookFor(t.dark)
    val pal = Palettes.byKey(shownLook.key, shownLook.c1, shownLook.c2)
    Box(Modifier.fillMaxSize()) {
        Page("Appearance", { nav.back() }) {
            // A live look at your colors and glass, then Frost or Solid. Frost has an arrow that opens its sliders.
            val shape = RoundedCornerShape(28.dp)
            val solid = p.opt("glass") == "Solid"
            Column(Modifier.enter(0).fillMaxWidth().clip(shape).pane(shape).padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = if (solid) 16.dp else 0.dp)) {
                StylePreview()
                Column(Modifier.padding(start = 6.dp, end = 6.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    T("Style", size = 15.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                    Seg(listOf("Frost", "Solid"), if (solid) "Solid" else "Frost", { g -> repo.prefs.setOpt("glass", g) })
                }
                // How strong and how blurry the frost is, across the whole app.
                androidx.compose.animation.AnimatedVisibility(
                    !solid && styleOpen,
                    enter = androidx.compose.animation.expandVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), expandFrom = Alignment.Top) + fadeIn(tween(220, delayMillis = 60)),
                    exit = androidx.compose.animation.shrinkVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), shrinkTowards = Alignment.Top) + fadeOut(tween(140)),
                ) {
                    Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp)) {
                        @Composable fun slider(label: String, key: String, def: Int, max: Int, unit: String) {
                            var v by remember(key) { mutableStateOf((p.opt(key).toIntOrNull() ?: def).toFloat()) }
                            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                T(label, size = 15.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                T(v.roundToInt().toString() + unit, size = 13.5.sp, color = t.soft)
                            }
                            androidx.compose.material3.Slider(
                                value = v, onValueChange = { v = it; repo.prefs.setOpt(key, it.roundToInt().toString()) }, valueRange = 0f..max.toFloat(),
                                colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = t.p, inactiveTrackColor = t.p.copy(alpha = 0.18f)),
                            )
                        }
                        slider("Glass strength", "glassStrength", 60, 100, "%")
                        slider("Blur", "glassBlur", 20, 40, " dp")
                    }
                }
                androidx.compose.animation.AnimatedVisibility(!solid, enter = fadeIn() + androidx.compose.animation.expandVertically(), exit = fadeOut() + androidx.compose.animation.shrinkVertically()) {
                    val turn by androidx.compose.animation.core.animateFloatAsState(if (styleOpen) 180f else 0f, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), label = "arrow")
                    Box(
                        Modifier.fillMaxWidth().height(44.dp).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { styleOpen = !styleOpen },
                        contentAlignment = Alignment.Center,
                    ) {
                        Ico("M6 9l6 6 6-6", t.soft, 24.dp, 2.4f, modifier = Modifier.graphicsLayer { rotationZ = turn })
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Card(Modifier.enter(1)) {
                LookRow("App appearance", { nav.openStrip() }) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(swatchOf(pal)).border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape))
                }
                Hairline(72.dp)
                LookRow("Chat", { studio = "chat" }) { ChatThumb() }
                Hairline(72.dp)
                LookRow("Home", { studio = "home" }) { HomeThumb() }
                Hairline(72.dp)
                // Where Pyng opens, and Today's background.
                LookRow("Today", { todaySheet = true }) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))) { TodayThumb(todayMode(p), p, t) }
                }
                Hairline(72.dp)
                LookRow("App icon", { pick = "appIcon" }) { AppIconPreview(AppIcons.key(p.appIcon, AppIcons.colorFor(p, p.appIcon)), 40.dp) }
            }
        }
        StylePicker(pick) { pick = null }
        StyleStudio(studio) { studio = null }
        TodaySheet(todaySheet) { todaySheet = false }
    }
}

/** One row on Appearance: a small picture of the thing, its name and a chevron. */
@Composable
private fun LookRow(label: String, onClick: () -> Unit, lead: @Composable () -> Unit) {
    val t = LocalTok.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { lead() }
        Spacer(Modifier.width(14.dp))
        T(label, size = 16.5.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Ico(Icons.chev, t.faint, 16.dp, 2f)
    }
}

@Composable
private fun ChatThumb() {
    val t = LocalTok.current
    Column(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(t.bg).border(1.dp, t.hair, RoundedCornerShape(13.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
        Box(Modifier.size(22.dp, 7.dp).clip(RoundedCornerShape(4.dp)).background(t.inBg.compositeOver(t.bg)))
        Box(Modifier.align(Alignment.End).size(20.dp, 7.dp).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(listOf(t.outTop, t.outBottom))))
        Box(Modifier.align(Alignment.End).size(14.dp, 7.dp).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(listOf(t.outTop, t.outBottom))))
    }
}

@Composable
private fun HomeThumb() {
    val t = LocalTok.current
    val av = t.p.copy(alpha = 0.3f).compositeOver(t.bg)
    Column(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(t.bg).border(1.dp, t.hair, RoundedCornerShape(13.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(4) { i -> Box(Modifier.size(5.5.dp).clip(CircleShape).background(if (i == 0) t.plusFlat else av)) } }
        repeat(2) { i ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(av))
                Box(Modifier.size(if (i == 0) 16.dp else 20.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(t.ink.copy(alpha = 0.22f)))
                if (i == 0) Box(Modifier.size(4.dp).clip(CircleShape).background(t.plusFlat))
            }
        }
    }
}

/** Your colors and glass together: a bit of a chat under a glass header and message box, drawn the way the app draws them. */
@Composable
private fun StylePreview() {
    val t = LocalTok.current
    val hz = remember { dev.chrisbanes.haze.HazeState() }
    val shape = RoundedCornerShape(22.dp)
    val mid = androidx.compose.ui.graphics.lerp(t.outTop, t.outBottom, 0.5f)
    Box(Modifier.fillMaxWidth().height(300.dp).clip(shape).background(t.bg)) {
        // A photo runs under the header and another under the message box, so the glass has something to show.
        Column(
            Modifier.matchParentSize().glassSource(hz).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Spacer(Modifier.height(22.dp))
            Box(Modifier.size(170.dp, 96.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(t.bg, t.plusFlat, 0.7f), androidx.compose.ui.graphics.lerp(t.bg, t.fill, 0.85f)))))
            Box(Modifier.clip(RoundedCornerShape(18.dp)).background(t.inBg).padding(horizontal = 13.dp, vertical = 8.dp)) { T("Back from the trip!!", size = 14.sp, color = t.inInk, maxLines = 1) }
            Spacer(Modifier.weight(1f))
            Box(Modifier.align(Alignment.End).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(t.outTop, mid))).padding(horizontal = 13.dp, vertical = 8.dp)) { T("Ok these are so good", size = 14.sp, color = t.outInk, maxLines = 1) }
            Box(Modifier.align(Alignment.End).size(150.dp, 64.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(t.outTop, mid, androidx.compose.ui.graphics.lerp(t.bg, t.outBottom, 0.6f)))))
            Spacer(Modifier.height(20.dp))
        }
        androidx.compose.runtime.CompositionLocalProvider(com.jpetrydesign.pyng.ui.kit.LocalHaze provides hz) {
            Row(
                Modifier.align(Alignment.TopCenter).padding(8.dp).fillMaxWidth().height(50.dp)
                    .glassRim(RoundedCornerShape(25.dp)).frost(RoundedCornerShape(25.dp), t.fab.copy(alpha = if (t.solid) 1f else if (t.dark) 0.2f else 0.32f), 10.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(Icons.back, t.ink, 18.dp, 2.2f)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(30.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { T("M", size = 13.sp, weight = FontWeight.SemiBold, color = t.p) }
                Spacer(Modifier.width(10.dp))
                T("Maya", size = 15.sp, weight = FontWeight.SemiBold)
            }
            Row(
                Modifier.align(Alignment.BottomCenter).padding(8.dp).fillMaxWidth().height(48.dp)
                    .glassRim(RoundedCornerShape(24.dp)).frost(RoundedCornerShape(24.dp), t.fab.copy(alpha = if (t.solid) 1f else if (t.dark) 0.2f else 0.32f), 10.dp)
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T("Message", size = 14.5.sp, color = t.faint, modifier = Modifier.weight(1f))
                Box(Modifier.size(36.dp).clip(CircleShape).background(t.plusFlat), contentAlignment = Alignment.Center) { Ico("M12 19V6M6 11l6-6 6 6", t.plusInk, 18.dp, 2.4f) }
            }
        }
    }
}

// ---------- the style picker sheet ----------

@Composable
internal fun StylePicker(key: String?, onDone: () -> Unit) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val t = LocalTok.current
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(key) }
    if (key != null) last = key
    val pickWall = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val f = repo.importUri(uri) ?: return@launch
            val dest = repo.keepFile("wall"); java.io.File(f.path).copyTo(dest, overwrite = true)
            repo.prefs.edit { it.copy(defWall = "photo:" + dest.path) }
        }
    }
    Sheet(visible = key != null, onDismiss = onDone, maxHeightFraction = 0.82f) {
        val k = last ?: return@Sheet
        val p = repo.prefs.state
        val title = when (k) {
            "pinLayout" -> "Pinned layout"
            "pinStyle" -> "Pinned notifications"
            "pinShape" -> "Photo shape"
            "pinNames" -> "Names"
            "pinBack" -> "Backdrop"
            "bubble" -> "Bubble shape"
            "gradient" -> "Bubble gradient"
            "sendStyle" -> "Send animation"
            "reactStyle" -> "Reactions"
            "linkStyle" -> "Link previews"
            "textSize" -> "Text size"
            "font" -> "Font"
            "showPhotos" -> "Contact photos"
            "density" -> "List density"
            "motion" -> "Motion"
            "appIcon" -> "App icon"
            else -> "Default chat wallpaper"
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            T(title, size = 19.sp, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
            PillButton("Done", onDone, height = 42.dp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
            StyleTiles(k) { pickWall.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        }
    }
}

/** The choices for one style as a grid of tiles with little previews. Used by the picker sheet and the style studio. */
@Composable
fun StyleTiles(k: String, pickWall: () -> Unit) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val t = LocalTok.current
    val p = repo.prefs.state
    Column {
            data class Tile(val name: String, val sub: String?, val on: Boolean, val pick: () -> Unit, val preview: @Composable () -> Unit)
            val AV = t.p.copy(alpha = 0.35f)
            val LN = if (t.dark) Color.White.copy(alpha = 0.18f) else Color(0x1F15171D)
            fun dot(s: Dp, c: Color = AV): @Composable () -> Unit = { Box(Modifier.size(s).clip(CircleShape).background(c)) }
            val tiles: List<Tile>
            var cols = 2
            var pvH = 96.dp
            var heads: List<String>? = null
            when (k) {
                "pinLayout" -> tiles = listOf(
                    "Grid" to "2 rows of 4", "Large" to "Bigger, 3 across", "Pages" to "4 per page, swipe", "Carousel" to "One scrolling row", "Compact" to "Small row, no card",
                    "Chips" to "Name pills that wrap", "Cards" to "2 across, with previews", "Spotlight" to "Top chat big, rest small", "List" to "Pinned rows on top", "Dock" to "Floating bar at the bottom",
                    "Honeycomb" to "Rows that nest",
                ).map { (n, s) -> Tile(n, s, p.pinLayout == n, { repo.prefs.edit { it.copy(pinLayout = n) } }) { PinMini(n, AV, LN) } }
                "pinStyle" -> { cols = 3; pvH = 76.dp; tiles = listOf("Badges" to "Count", "Rings" to "Ring", "Glow" to "Soft light", "Dot" to "Small dot", "Pill" to "Name pill").map { (n, sub) ->
                    Tile(if (n == "Pill") "Name pill" else n, sub, p.pinStyle == n, { repo.prefs.edit { it.copy(pinStyle = n) } }) { PinSample(pinLookOf(p).copy(sign = n)) }
                } }
                "pinShape" -> { cols = 3; pvH = 76.dp; tiles = listOf("Circle", "Squircle", "Rounded", "Bubble", "Framed").map { n ->
                    Tile(if (n == "Bubble") "Chat bubble" else n, null, pinLookOf(p).shape == n, { repo.prefs.setOpt("pinShape", n) }) { PinSample(pinLookOf(p).copy(shape = n)) }
                } }
                "pinNames" -> { cols = 3; pvH = 76.dp; tiles = listOf("Below" to "Below", "Bold" to "Bold when new", "Chip" to "In a chip", "Over" to "On the photo", "Hidden" to "Hidden").map { (n, label) ->
                    Tile(label, null, pinLookOf(p).names == n, { repo.prefs.setOpt("pinNames", n) }) { PinSample(pinLookOf(p).copy(names = n)) }
                } }
                "pinBack" -> { cols = 3; pvH = 76.dp; tiles = listOf("None" to "None", "Frosted" to "Frosted card", "Tray" to "Tinted tray", "Tiles" to "Own tiles", "Band" to "Color band").map { (n, label) ->
                    Tile(label, null, pinLookOf(p).back == n, { repo.prefs.setOpt("pinBack", n) }) { PinSample(pinLookOf(p).copy(back = n)) }
                } }
                "bubble" -> {
                    cols = 3
                    tiles = listOf("Rounded", "Soft", "Pill").map { n ->
                        val r = when (n) { "Soft" -> RoundedCornerShape(5.dp) to RoundedCornerShape(5.dp); "Pill" -> RoundedCornerShape(11.dp) to RoundedCornerShape(11.dp)
                            else -> RoundedCornerShape(9.dp, 9.dp, 9.dp, 3.dp) to RoundedCornerShape(9.dp, 9.dp, 3.dp, 9.dp) }
                        Tile(n, null, p.bubble == n, { repo.prefs.edit { it.copy(bubble = n) } }) {
                            Column(Modifier.width(84.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(62.dp, 22.dp).clip(r.first).background(t.inBg).border(1.dp, LN, r.first))
                                Box(Modifier.align(Alignment.End).size(52.dp, 22.dp).clip(r.second).background(t.outBg))
                            }
                        }
                    }
                }
                "textSize" -> { cols = 4; pvH = 72.dp; tiles = listOf("S" to 14, "M" to 17, "L" to 21, "XL" to 26).map { (n, fs) ->
                    Tile(TS[n]!!, null, p.textSize == n, { repo.prefs.edit { it.copy(textSize = n) } }) { T("Aa", size = fs.sp, weight = FontWeight.SemiBold) }
                } }
                "font" -> { cols = 3; pvH = 72.dp; tiles = listOf(
                    Triple("Google", "Google Sans", com.jpetrydesign.pyng.ui.theme.GoogleSans),
                    Triple("Phone", "Your phone's", androidx.compose.ui.text.font.FontFamily.Default),
                    Triple("Pyng", "Geist", com.jpetrydesign.pyng.ui.theme.PyngFont),
                ).map { (n, label, fam) ->
                    Tile(label, null, p.opt("font") == n, { repo.prefs.setOpt("font", n) }) {
                        androidx.compose.material3.Text("Aa", style = androidx.compose.ui.text.TextStyle(fontFamily = fam, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = t.ink))
                    }
                } }
                "showPhotos" -> tiles = listOf("Show" to "Photos next to names", "Hide" to "Initials only, cleaner list").map { (n, s) ->
                    Tile(n, s, p.showPhotos == n, { repo.prefs.edit { it.copy(showPhotos = n) } }) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            repeat(3) { Row(verticalAlignment = Alignment.CenterVertically) { if (n == "Show") { dot(18.dp)(); Spacer(Modifier.width(8.dp)) }; Box(Modifier.size(if (n == "Show") 84.dp else 110.dp, 10.dp).clip(RoundedCornerShape(4.dp)).background(LN)) } }
                        }
                    }
                }
                "gradient" -> tiles = listOf(
                    "Across the screen" to "Lighter at the top, deeper below",
                    "Each bubble" to "Every bubble has its own",
                    "Off" to "One solid color",
                ).map { (n, s) ->
                    Tile(n, s, p.opt("gradient") == n, { repo.prefs.setOpt("gradient", n) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.End) {
                            listOf(0, 1, 2).forEach { i ->
                                val a = androidx.compose.ui.graphics.lerp(t.outTop, t.outBottom, i / 3f)
                                val b = androidx.compose.ui.graphics.lerp(t.outTop, t.outBottom, (i + 1) / 3f)
                                val fill = when (n) {
                                    "Across the screen" -> Brush.verticalGradient(listOf(a, b))
                                    "Each bubble" -> Brush.verticalGradient(listOf(t.outTop, t.outBottom))
                                    else -> Brush.linearGradient(listOf(t.outFlat, t.outFlat))
                                }
                                Box(Modifier.size(width = (54 + i * 10).dp, height = 18.dp).clip(RoundedCornerShape(9.dp)).background(fill))
                            }
                        }
                    }
                }
                "density" -> tiles = listOf("Comfortable" to "More room per chat", "Compact" to "See more at once").map { (n, s) ->
                    Tile(n, s, p.density == n, { repo.prefs.edit { it.copy(density = n) } }) {
                        Column(verticalArrangement = Arrangement.spacedBy(if (n == "Compact") 4.dp else 11.dp)) { repeat(if (n == "Compact") 6 else 4) { Box(Modifier.size(104.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(LN)) } }
                    }
                }
                "sendStyle" -> { cols = 2; pvH = 84.dp; heads = listOf("Classic", "Liquid")
                    // Two columns: classic styles on the left, liquid ones on the right.
                    tiles = SendStyles.classic.zip(SendStyles.liquid).flatMap { (a, b) -> listOf(a, b) }.map { n ->
                        Tile(n, SendStyles.about[n], SendStyles.of(p.opt("sendStyle")) == n, { repo.prefs.setOpt("sendStyle", n) }) { SendMini(n, t) }
                    } }
                "motion" -> { cols = 3; pvH = 84.dp; tiles = com.jpetrydesign.pyng.ui.kit.Mo.choices.map { n ->
                    Tile(n, com.jpetrydesign.pyng.ui.kit.Mo.about[n], com.jpetrydesign.pyng.ui.kit.Mo.name(p.opt("motion")) == n, { repo.prefs.setOpt("motion", n) }) {
                        MotionMini(com.jpetrydesign.pyng.ui.kit.Mo.of(n), t)
                    }
                } }
                "reactStyle" -> { cols = 3; pvH = 84.dp; tiles = listOf("Faces" to "Big emoji", "Cards" to "Grouped by emoji", "Tabs" to "A list with tabs").map { (n, sub) ->
                    Tile(n, sub, p.opt("reactStyle").ifBlank { "Faces" } == n, { repo.prefs.setOpt("reactStyle", n) }) { ReactMini(n, t) }
                } }
                "linkStyle" -> { cols = 2; pvH = 124.dp; tiles = LinkStyles.all.map { (n, sub) ->
                    Tile(n, sub, LinkStyles.of(p.opt("linkStyle")) == n, { repo.prefs.setOpt("linkStyle", n) }) { LinkMini(n, t) }
                } }
                "statusStyle" -> { cols = 3; pvH = 72.dp; tiles = listOf("Icon and text" to "Check, then Read", "Face" to "Their photo", "Checks" to "Ticks only", "Text" to "Words only", "Off" to "Tap to see").map { (n, sub) ->
                    Tile(n, sub, p.opt("statusStyle") == n, { repo.prefs.setOpt("statusStyle", n) }) { StatusSample(n, t) }
                } }
                "photoGroups" -> { cols = 2; pvH = 92.dp; tiles = listOf("Peek" to "Next photo peeks in", "Stack" to "Swipe to fan out", "Rail" to "Thumbnails beside", "Deck" to "Flick through").map { (n, sub) ->
                    Tile(n, sub, p.opt("photoGroups") == n, { repo.prefs.setOpt("photoGroups", n) }) { PhotoGroupMini(n, t) }
                } }
                "appIcon" -> { cols = 3; pvH = 84.dp; tiles = AppIcons.offered(p.appIcon).map { st ->
                    val color = AppIcons.colorFor(p, st)
                    Tile(st, null, p.appIcon == st, {
                        AppIcons.set(ctx, st, color); repo.prefs.edit { it.copy(appIcon = st) }
                        repo.toast("$st icon set on your home screen")
                    }) { AppIconPreview(AppIcons.key(st, color)) }
                } }
                else -> { cols = 3; pvH = 120.dp; tiles = listOf(Tile("Your photo", null, p.defWall.startsWith("photo:"), { pickWall() }) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (p.defWall.startsWith("photo:")) Wallpaper(p.defWall, t)
                        Box(Modifier.size(36.dp).clip(CircleShape).background(if (t.dark) Color(0xFF2A2D36) else Color.White), contentAlignment = Alignment.Center) { Ico(Icons.gallery, t.p, 17.dp) }
                    }
                }) + Palettes.walls.map { w -> Tile(w, null, p.defWall == w, { repo.prefs.edit { it.copy(defWall = w) } }) { Wallpaper(w, t) } } }
            }
            if (k == "motion" && com.jpetrydesign.pyng.ui.kit.LocalMo.current == com.jpetrydesign.pyng.ui.kit.Mo.Minimal && com.jpetrydesign.pyng.ui.kit.Mo.name(p.opt("motion")) != "Reduced") {
                T("Reduce motion is on (in Accessibility or your phone's settings), so Minimal is used for now.", size = 12.5.sp, color = t.soft, lineHeight = 17.sp, modifier = Modifier.padding(bottom = 10.dp, start = 4.dp, end = 4.dp))
            }
            heads?.let { hs ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    hs.forEach { h -> T(h, size = 13.sp, weight = FontWeight.SemiBold, color = t.soft, align = TextAlign.Center, modifier = Modifier.weight(1f)) }
                }
            }
            tiles.chunked(cols).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { i, tile ->
                        val shape = RoundedCornerShape(22.dp)
                        Column(
                            Modifier.weight(1f).enter(r * cols + i, pop = true).clip(shape).background(if (tile.on) t.tone else t.surface)
                                .then(if (tile.on) Modifier.border(2.dp, t.p, shape) else Modifier).clickable(onClick = tile.pick).padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.fillMaxWidth().height(pvH).clip(RoundedCornerShape(16.dp)).background(if (t.dark) Color.White.copy(alpha = 0.04f) else Color.White), contentAlignment = Alignment.Center) { tile.preview() }
                            Spacer(Modifier.height(8.dp))
                            T(tile.name, size = 13.5.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, maxLines = 1)
                            if (tile.sub != null) T(tile.sub, size = 11.sp, color = t.soft, align = TextAlign.Center, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            // Under the sizes: pinch in a chat to fine-tune the text, or turn that off.
            if (k == "textSize") {
                val pinch = p.on("pinchText")
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(22.dp)).background(t.surface)
                        .clickable {
                            repo.prefs.toggle("pinchText")
                            if (pinch) repo.prefs.setOpt("chatZoom", "1.00")
                        }.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        T("Pinch to resize text", size = 15.sp, weight = FontWeight.SemiBold)
                        T("Pinch in a chat to make messages bigger or smaller", size = 12.sp, color = t.soft, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    com.jpetrydesign.pyng.ui.kit.Toggle(pinch)
                }
            }
            // Soft and Duotone come in colors: a row of swatches under the grid.
            if (k == "appIcon") AppIcons.colors[p.appIcon]?.let { list ->
                val cur = AppIcons.colorFor(p, p.appIcon)
                Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    list.forEach { c ->
                        val on = c.name == cur
                        Box(
                            Modifier.size(34.dp).then(if (on) Modifier.border(2.dp, t.p, CircleShape).padding(4.dp) else Modifier).clip(CircleShape)
                                .background(Brush.linearGradient(0.5f to c.a, 0.5f to c.b, start = androidx.compose.ui.geometry.Offset.Zero, end = androidx.compose.ui.geometry.Offset.Infinite))
                                .clickable {
                                    repo.prefs.setOpt("iconColor:" + p.appIcon, c.name)
                                    AppIcons.set(ctx, p.appIcon, c.name)
                                    repo.toast("${p.appIcon} · ${c.name} icon set")
                                },
                        )
                    }
                }
            }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PinMini(n: String, AV: Color, LN: Color) {
    val t = LocalTok.current
    val cd = t.card
    @Composable fun c(s: Dp) = Box(Modifier.size(s).clip(CircleShape).background(AV))
    @Composable fun box(w: Dp, h: Dp, r: Dp, bg: Color = cd, line: Boolean = true) = Box(Modifier.size(w, h).clip(RoundedCornerShape(r)).background(bg).then(if (line) Modifier.border(1.dp, LN, RoundedCornerShape(r)) else Modifier))
    when (n) {
        "Grid", "Large" -> {
            val cols = if (n == "Grid") 4 else 3; val s = if (n == "Grid") 16.dp else 24.dp
            Column(Modifier.clip(RoundedCornerShape(12.dp)).background(cd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(cols) { c(s) } } }
            }
        }
        "Pages" -> Column(Modifier.clip(RoundedCornerShape(12.dp)).background(cd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(4) { c(18.dp) } }
            Box(Modifier.size(22.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(t.p))
        }
        "Carousel" -> Row(Modifier.width(122.dp).clip(RoundedCornerShape(12.dp)).background(cd).padding(start = 10.dp, top = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) { repeat(5) { c(22.dp) } }
        "Compact" -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(6) { c(14.dp) } }
        "Chips" -> androidx.compose.foundation.layout.FlowRow(Modifier.width(120.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(42, 30, 36, 46, 28).forEach { box(it.dp, 14.dp, 7.dp) }
        }
        "Cards" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(2) { box(44.dp, 28.dp, 7.dp) } } } }
        "Honeycomb" -> Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(4) { c(17.dp) } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { c(17.dp) } }
        }
        "Spotlight" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { box(96.dp, 28.dp, 8.dp); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { box(28.dp, 24.dp, 7.dp) } } }
        "List" -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { repeat(2) { box(110.dp, 11.dp, 4.dp, AV, false) }; repeat(3) { box(110.dp, 11.dp, 4.dp, LN, false) } }
        else -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { repeat(3) { box(110.dp, 9.dp, 4.dp, LN, false) }; box(84.dp, 18.dp, 9.dp) }
    }
}

// ---------- app icons ----------

object AppIcons {
    /** A color choice for Soft or Duotone, with the two colors its swatch shows. */
    class Color2(val name: String, val a: Color, val b: Color)

    val styles = listOf("Buddy", "Buddy night", "Besties", "Kitty", "Pup", "Dozy", "Jelly", "Ink", "Glass", "Soft", "Duotone")
    /** Earlier icons. Still offered to anyone using one, so an update never takes your icon away. */
    private val earlier = listOf("Frost", "Frost dark", "Mono")
    fun offered(cur: String) = styles + listOf(cur).filter { it in earlier }
    val colors = mapOf(
        "Soft" to listOf(
            Color2("Blue", hex("#D6E3FF"), hex("#4A86FF")), Color2("Rose", hex("#FFD9E5"), hex("#F0679A")),
            Color2("Peach", hex("#FFDCC8"), hex("#FF9161")), Color2("Mint", hex("#CFF1E2"), hex("#2FBF8A")),
            Color2("Lilac", hex("#E1D6FF"), hex("#8C6CF0")), Color2("Lemon", hex("#FFF0B8"), hex("#F2B92B")),
            Color2("Sky", hex("#CDEEFF"), hex("#2BA8E8")), Color2("Slate", hex("#DDE2EA"), hex("#5E6B82")),
        ),
        "Duotone" to listOf(
            Color2("Midnight", hex("#1C2B66"), hex("#7FB0FF")), Color2("Plum", hex("#4A1D4F"), hex("#FF8FC8")),
            Color2("Forest", hex("#123F33"), hex("#7CE3B5")), Color2("Ember", hex("#4F1E0C"), hex("#FFB27A")),
            Color2("Ocean", hex("#0E3A52"), hex("#7EE0FF")), Color2("Wine", hex("#5A1424"), hex("#FF8E9E")),
            Color2("Cocoa", hex("#3E2A1F"), hex("#F1C99B")), Color2("Graphite", hex("#2B2F38"), hex("#D7DEEA")),
        ),
    )

    fun colorFor(p: com.jpetrydesign.pyng.data.AppPrefs, style: String): String? =
        colors[style]?.let { list -> p.opt("iconColor:$style").takeIf { c -> list.any { it.name == c } } ?: list.first().name }

    /** The artwork name, e.g. "frost", "soft_rose", "duo_plum". */
    fun key(style: String, color: String?): String = when (style) {
        "Frost" -> "frost"
        "Frost dark" -> "frost_dark"
        "Glass" -> "glass"
        "Mono" -> "mono"
        "Soft" -> "soft_" + (color ?: "Blue").lowercase()
        in styles.take(8) -> style.lowercase().replace(' ', '_')
        else -> "duo_" + (color ?: "Midnight").lowercase()
    }

    /** Launcher entries. The first color of Soft and Duotone keep their original names, so updates never move your icon. */
    private fun alias(style: String, color: String?): String = when (style) {
        "Frost" -> ".IconClassic"
        "Frost dark" -> ".IconFrostDark"
        "Glass" -> ".IconGlass"
        "Mono" -> ".IconMono"
        "Buddy night" -> ".IconBuddyNight"
        in styles.take(8) -> ".Icon$style"
        "Soft" -> if (color == null || color == "Blue") ".IconSoft" else ".IconSoft$color"
        else -> if (color == null || color == "Midnight") ".IconDuotone" else ".IconDuo$color"
    }

    private val allAliases: List<String> get() = (styles + earlier).flatMap { st -> colors[st]?.map { alias(st, it.name) } ?: listOf(alias(st, null)) }

    fun set(ctx: android.content.Context, style: String, color: String? = null) {
        val pm = ctx.packageManager
        val want = alias(style, color)
        // Turn the new one on first, so there's never a moment with no icon at all.
        (listOf(want) + allAliases.filter { it != want }).forEach { a ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(ctx.packageName, ctx.packageName + a),
                    if (a == want) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}

@Composable
internal fun AppIconPreview(key: String, size: Dp = 58.dp) {
    // The real launcher artwork, drawn the way a round icon mask shows it.
    val ctx = LocalContext.current
    val res = ctx.resources
    val bg = remember(key) { res.getIdentifier("icon_${key}_bg", "drawable", ctx.packageName) }
    val fg = remember(key) { res.getIdentifier("icon_${key}_fg", "mipmap", ctx.packageName) }
    Box(Modifier.size(size).shadow(if (size > 48.dp) 6.dp else 3.dp, CircleShape).clip(CircleShape), contentAlignment = Alignment.Center) {
        if (bg != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(bg), null, modifier = Modifier.requiredSize(size * 1.5f))
        if (fg != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(fg), null, modifier = Modifier.requiredSize(size * 1.5f))
    }
}

/** Hue and softness on a wheel, a lightness slider, a hex field and quick colors. */
@Composable
fun ColorWheel(value: Hsl, onChange: (Hsl) -> Unit) {
    val t = LocalTok.current
    val density = LocalDensity.current
    val cur = value.color()
    var hexText by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val wheel = 168.dp
            val r = with(density) { wheel.toPx() / 2 }
            val live by androidx.compose.runtime.rememberUpdatedState(value)
            val change by androidx.compose.runtime.rememberUpdatedState(onChange)
            fun at(o: Offset) {
                val dx = o.x - r; val dy = o.y - r
                val dist = (hypot(dx, dy) / r).coerceIn(0f, 1f)
                // Same angle as the drawn colors: red at 3 o'clock, going clockwise.
                var h = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                if (h < 0) h += 360f
                change(live.copy(h = h, s = dist)); hexText = null
            }
            Box(
                Modifier.size(wheel).pointerInput(Unit) {
                    detectTapGestures { at(it) }
                }.pointerInput(Unit) { detectDragGestures(onDragStart = { at(it) }) { ch, _ -> ch.consume(); at(ch.position) } },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val hues = List(13) { i -> hsl(i * 30f, 100f, 50f) }
                    drawCircle(Brush.sweepGradient(hues, center))
                    drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0f)), center, size.minDimension / 2))
                    val l = value.l
                    if (l < 0.5f) drawCircle(Color.Black.copy(alpha = (0.5f - l) * 1.6f))
                    else if (l > 0.5f) drawCircle(Color.White.copy(alpha = (l - 0.5f) * 1.4f))
                }
                val rad = Math.toRadians(value.h.toDouble())
                val tx = r + cos(rad).toFloat() * value.s * r
                val ty = r + sin(rad).toFloat() * value.s * r
                val th = with(density) { 12.dp.toPx() }
                Box(Modifier.offset { IntOffset((tx - th).roundToInt(), (ty - th).roundToInt()) }.size(24.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(Color.White).padding(3.dp).clip(CircleShape).background(cur))
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(16.dp)).background(cur))
                Row(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp)).background(t.field).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("HEX", size = 11.5.sp, weight = FontWeight.Bold, color = t.soft, letterSpacing = 0.4.sp)
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        hexText ?: cur.hexString(), { v ->
                            val clean = ("#" + v.uppercase().filter { it in "0123456789ABCDEF" }).take(7)
                            hexText = clean
                            if (clean.length == 7) onChange(toHsl(hex(clean)))
                        },
                        singleLine = true, cursorBrush = SolidColor(t.p),
                        textStyle = TextStyle(fontFamily = Geist, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = t.ink),
                        modifier = Modifier.weight(1f),
                    )
                }
                T("Drag around the wheel for hue, toward the center for softer tones", size = 12.sp, color = t.soft, lineHeight = 16.sp)
            }
        }
        T("Dark to light", size = 12.5.sp, weight = FontWeight.SemiBold, color = t.soft)
        LightSlider(value) { onChange(value.copy(l = it)); hexText = null }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Palettes.quick.forEach { (name, h) ->
                val on = cur.hexString() == h
                Column(Modifier.width(46.dp).clickable { onChange(toHsl(hex(h))); hexText = null }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(34.dp).then(if (on) Modifier.border(2.dp, t.ink, CircleShape).padding(3.dp) else Modifier).clip(CircleShape).background(hex(h)).border(1.dp, t.hair, CircleShape))
                    Spacer(Modifier.height(4.dp))
                    T(name, size = 10.5.sp, color = t.soft, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LightSlider(value: Hsl, onL: (Float) -> Unit) {
    val density = LocalDensity.current
    var w by remember { mutableStateOf(1f) }
    val knobPx = with(density) { 26.dp.toPx() }
    val set by androidx.compose.runtime.rememberUpdatedState(onL)
    // The knob's center follows your finger exactly, edge to edge.
    fun at(x: Float) = set(0.06f + ((x - knobPx / 2) / (w - knobPx).coerceAtLeast(1f)).coerceIn(0f, 1f) * 0.88f)
    Box(
        Modifier.fillMaxWidth().height(30.dp)
            .onSizeChanged { w = it.width.toFloat() }
            .pointerInput(Unit) { detectTapGestures { at(it.x) } }
            .pointerInput(Unit) { detectDragGestures(onDragStart = { at(it.x) }) { ch, _ -> ch.consume(); at(ch.position.x) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Brush.horizontalGradient(listOf(hsl(value.h, value.s * 100, 6f), hsl(value.h, value.s * 100, 50f), hsl(value.h, value.s * 100, 94f)))))
        val frac = ((value.l - 0.06f) / 0.88f).coerceIn(0f, 1f)
        val knob = with(density) { 26.dp.toPx() }
        Box(Modifier.offset { IntOffset(((w - knob) * frac).roundToInt(), 0) }.size(26.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}

// ---------- style studio ----------

/** One of the two studio cards on Appearance: a small live preview, its name and what's picked. */
@Composable
private fun StudioCard(title: String, summary: String, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTok.current
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.clip(shape).pane(shape).press(0.97f, onClick).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(18.dp)).background(if (t.dark) t.surface else t.bg)) {
            if (title.startsWith("Chat")) ChatStylePreview(compact = true) else HomeStylePreview(compact = true)
        }
        Row(Modifier.padding(start = 6.dp, end = 2.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            T(title, size = 15.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Ico(Icons.chev, t.faint, 14.dp, 2.2f)
        }
        T(summary, size = 11.5.sp, color = t.soft, maxLines = 1, modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 4.dp))
    }
}

/** Chat style or Home style: a live preview at the top, a tab for each part, and its choices below. */
@Composable
private fun StyleStudio(kind: String?, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(kind) }
    if (kind != null) last = kind
    if (kind != null) BackHandler(onBack = onClose)
    val pickWall = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val f = repo.importUri(uri) ?: return@launch
            val dest = repo.keepFile("wall"); java.io.File(f.path).copyTo(dest, overwrite = true)
            repo.prefs.edit { it.copy(defWall = "photo:" + dest.path) }
        }
    }
    AnimatedVisibility(
        kind != null, modifier = Modifier.zIndex(12f),
        enter = slideInHorizontally(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) { it } + fadeIn(tween(160)),
        exit = slideOutHorizontally(tween(220)) { it } + fadeOut(tween(180)),
    ) {
        val k = last ?: return@AnimatedVisibility
        val chat = k == "chat"
        val tabs = if (chat) listOf("bubble" to "Bubbles", "sendStyle" to "Send", "reactStyle" to "Reactions", "linkStyle" to "Links", "gradient" to "Gradient", "statusStyle" to "Status", "textSize" to "Text", "font" to "Font", "defWall" to "Wallpaper")
            else listOf("pinned" to "Pinned chats", "news" to "New messages", "list" to "Chat list", "motion" to "Motion")
        var tab by remember(k) { mutableStateOf(StudioTab.pending?.takeIf { want -> tabs.any { it.first == want } }.also { StudioTab.pending = null } ?: tabs.first().first) }
        Column(Modifier.fillMaxSize().background(t.bg).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                com.jpetrydesign.pyng.ui.kit.CircleButton(Icons.back, "Back", onClose)
                T(if (chat) "Chat" else "Home", size = 21.sp, weight = FontWeight.Bold, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f).padding(start = 4.dp))
                PillButton("Done", onClose, height = 40.dp)
            }
            // Live preview.
            Box(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(if (chat) 270.dp else 280.dp)
                    .edge(RoundedCornerShape(28.dp), elevation = 10.dp).clip(RoundedCornerShape(28.dp)).pane(RoundedCornerShape(28.dp)),
            ) {
                // On the Send tab the preview plays your send animation on a loop.
                if (chat && tab == "sendStyle") SendPreview(LocalRepo.current.prefs.state.opt("sendStyle").ifBlank { "Jelly" })
                else if (chat && tab == "reactStyle") ReactPreview()
                else if (chat && tab == "linkStyle") androidx.compose.animation.Crossfade(LinkStyles.of(LocalRepo.current.prefs.state.opt("linkStyle")), label = "link") { LinkSample(it) }
                else if (!chat && tab == "motion") MotionMini(com.jpetrydesign.pyng.ui.kit.Mo.of(LocalRepo.current.prefs.state.opt("motion")), t, big = true)
                else if (chat) ChatStylePreview(compact = false) else HomeStylePreview(compact = false, focus = tab)
            }
            // Tabs.
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { (key, label) ->
                    val on = tab == key
                    val bg by androidx.compose.animation.animateColorAsState(if (on) t.fill else if (t.dark) t.card else Color.White, tween(200), label = "tab")
                    Box(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(bg).clickable { tab = key }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        T(label, size = 13.5.sp, weight = FontWeight.SemiBold, color = if (on) t.onFill else t.soft)
                    }
                }
            }
            androidx.compose.animation.AnimatedContent(tab, label = "studioTab", modifier = Modifier.weight(1f),
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }) { key ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
                    // Home's sections each gather the choices that change the same part of the screen.
                    val groups = when (key) {
                        "pinned" -> listOf("pinLayout" to "Layout", "pinShape" to "Photo shape", "pinBack" to "Behind them")
                        "news" -> listOf("pinStyle" to "How a new message shows", "pinNames" to "Names")
                        "list" -> listOf("showPhotos" to "Photos", "density" to "Spacing")
                        else -> listOf(key to "")
                    }
                    groups.forEachIndexed { i, (g, label) ->
                        if (label.isNotEmpty()) T(label, size = 13.5.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp, top = if (i == 0) 0.dp else 10.dp, bottom = 8.dp))
                        StyleTiles(g) { pickWall.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    }
                }
            }
        }
    }
}

/** A small chat drawn with your current choices: bubble shape, gradient, photos, status, text size and wallpaper. */
@Composable
fun ChatStylePreview(compact: Boolean) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val (big, small) = when (p.bubble) { "Soft" -> 14.dp to 4.dp; "Pill" -> 22.dp to 22.dp; else -> 20.dp to 6.dp }
    val fs = (when (p.textSize) { "S" -> 13f; "L" -> 16.5f; "XL" -> 18.5f; else -> 14.5f }) * (if (compact) 0.72f else 1f)
    val pad = if (compact) 8.dp else 14.dp
    val gm = p.opt("gradient")
    // Three of yours (one above their reply, two below), so the gradient setting is easy to see.
    fun at(f: Float) = androidx.compose.ui.graphics.lerp(t.outTop, t.outBottom, f)
    val slices = listOf(0f to 0.3f, 0.62f to 0.82f, 0.82f to 1f)
    fun outFill(i: Int): Brush = when (gm) {
        "Off" -> Brush.linearGradient(listOf(t.outFlat, t.outFlat))
        "Each bubble" -> Brush.verticalGradient(listOf(t.outTop, t.outBottom))
        else -> Brush.verticalGradient(listOf(at(slices[i].first), at(slices[i].second)))
    }
    Box(Modifier.fillMaxSize()) {
        if (!compact) Wallpaper(p.defWall, t)
        // With the photos when there's room, without them when there isn't, so the last message and its status always show.
        FitFirst(Modifier.fillMaxSize().padding(pad), (if (compact) listOf(0f) else listOf(1.05f, 0.72f, 0f)).map { photos ->
            @Composable {
                val gap = if (compact) 3.dp else 5.dp
                @Composable fun out(m: Modifier, i: Int, txt: String, prev: Boolean, next: Boolean) =
                    Box(m.clip(bubbleShape(true, prev, next, big * (if (compact) 0.7f else 1f), small)).background(outFill(i))
                        .padding(horizontal = if (compact) 9.dp else 13.dp, vertical = if (compact) 5.dp else 8.dp)) {
                        T(txt, size = fs.sp, color = t.outInk, maxLines = 1)
                    }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.fillMaxWidth().padding(bottom = gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                        out(Modifier.align(Alignment.End), 0, "Back from the trip!!", false, false)
                        if (photos > 0f) { PhotoGroupMini("Stack", t, photos); Spacer(Modifier.height(1.dp)) }
                        Box(Modifier.clip(bubbleShape(false, false, false, big * (if (compact) 0.7f else 1f), small)).background(t.inBg).padding(horizontal = if (compact) 9.dp else 13.dp, vertical = if (compact) 5.dp else 8.dp)) {
                            T("Ok these are so good", size = fs.sp, color = t.inInk, maxLines = 1)
                        }
                    }
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
                        out(Modifier.align(Alignment.End), 1, "Right?? The light was perfect", false, true)
                        out(Modifier.align(Alignment.End), 2, "How was the drive?", true, false)
                        if (p.opt("statusStyle") != "Off") Box(Modifier.align(Alignment.End).padding(end = 4.dp)) { StatusSample(p.opt("statusStyle"), t, compact, real = true) }
                    }
                }
            }
        })
    }
}

/** A small home screen drawn with your current choices: pinned layout, badges, density and photos. */
@Composable
fun HomeStylePreview(compact: Boolean, focus: String = "") {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val look = pinLookOf(p)
    if (compact) {
        // The small thumbnail on the Appearance page.
        val AV = t.p.copy(alpha = 0.35f)
        val LN = if (t.dark) Color.White.copy(alpha = 0.18f) else Color(0x1F15171D)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Box(Modifier.graphicsLayer { scaleX = 0.78f; scaleY = 0.78f }) { PinMini(p.pinLayout, AV, LN) } }
        return
    }
    // A real little Home: the title, your pinned chats drawn exactly as you've set them, then the list.
    val people = listOf("Ava", "Jordan", "Mom", "Marcus", "Nina", "Sam", "Leo", "Kai")
    val tones = listOf(0.55f, 0.42f, 0.34f, 0.5f, 0.38f, 0.46f, 0.3f, 0.4f)
    // The part you're changing gets the light; the rest steps back a little.
    val pinA by androidx.compose.animation.core.animateFloatAsState(if (focus == "list") 0.45f else 1f, label = "pinA")
    val listA by androidx.compose.animation.core.animateFloatAsState(if (focus == "pinned" || focus == "news") 0.45f else 1f, label = "listA")
    Column(Modifier.fillMaxSize().background(t.bg).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("Chats", size = 19.sp, weight = FontWeight.Bold, letterSpacing = (-0.4).sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(28.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.search, t.ink, 14.dp, 2.2f) }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().graphicsLayer { alpha = pinA }) { MiniPinned(p.pinLayout, look, people, tones) }
        Spacer(Modifier.height(10.dp))
        val gap = if (p.density == "Compact") 7.dp else 12.dp
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = listA }, verticalArrangement = Arrangement.spacedBy(gap)) {
            listOf(Triple("Taylor", "See you at 7!", "2:41 PM"), Triple("Chris", "Haha that's perfect", "1:15 PM"), Triple("Work crew", "Dana: Notes are up", "Tue")).forEachIndexed { i, (n, msg, time) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val av = if (p.density == "Compact") 30.dp else 36.dp
                    Box(Modifier.size(av).clip(CircleShape).background(
                        if (p.showPhotos == "Show") Brush.linearGradient(listOf(t.p.copy(alpha = 0.55f), t.p.copy(alpha = 0.25f))) else Brush.linearGradient(listOf(t.tone, t.tone)),
                    ), contentAlignment = Alignment.Center) {
                        if (p.showPhotos != "Show") T(n.take(1), size = 13.sp, weight = FontWeight.SemiBold, color = t.p)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        T(n, size = 13.5.sp, weight = if (i == 0) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                        T(msg, size = 12.sp, color = if (i == 0) t.ink else t.soft, maxLines = 1)
                    }
                    T(time, size = 11.sp, color = t.soft)
                }
            }
        }
    }
}

/** Your pinned chats in the layout you picked, each drawn with your shape, new-message sign, names and backdrop. */
@Composable
private fun MiniPinned(layout: String, look: PinLook, people: List<String>, tones: List<Float>) {
    val t = LocalTok.current
    val accent = t.pal.plus ?: t.p
    val back = when (look.back) {
        "Frosted" -> Modifier.clip(RoundedCornerShape(16.dp)).background(t.glassStrong).padding(8.dp)
        "Tray" -> Modifier.clip(RoundedCornerShape(16.dp)).background(t.tone).padding(8.dp)
        "Band" -> Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.3f), accent.copy(alpha = 0f)))).padding(8.dp)
        else -> Modifier.padding(vertical = 2.dp)
    }
    @Composable fun pin(i: Int, size: Dp, names: Boolean = true) = MiniPin(people[i % people.size], t.p.copy(alpha = tones[i % tones.size]), look, size, hot = i == 0, showName = names)
    Box(Modifier.fillMaxWidth().then(back)) {
        when (layout) {
            "Large" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(3) { pin(it, 46.dp) } }
            "Compact", "Dock" -> Row(
                Modifier.fillMaxWidth().then(if (layout == "Dock") Modifier.clip(RoundedCornerShape(24.dp)).pane(RoundedCornerShape(24.dp)).padding(6.dp) else Modifier),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) { repeat(6) { pin(it, 26.dp, names = false) } }
            "Carousel" -> Row(Modifier.fillMaxWidth().clipToBounds(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(6) { pin(it, 38.dp) } }
            "Pages" -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(4) { pin(it, 36.dp) } }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(3) { i -> Box(Modifier.size(5.dp).clip(CircleShape).background(if (i == 0) t.ink else t.faint)) } }
            }
            "Spotlight" -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                pin(0, 52.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { pin(1, 26.dp, false); pin(2, 26.dp, false) }; Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { pin(3, 26.dp, false); pin(4, 26.dp, false) } }
            }
            "List", "Cards", "Chips" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { i ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        pin(i, 30.dp, names = false); Spacer(Modifier.width(10.dp))
                        T(people[i], size = 13.sp, weight = if (i == 0 && look.names == "Bold") FontWeight.Bold else FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Ico(Icons.pinned, t.p, 12.dp, 1.6f, fill = t.p)
                    }
                }
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Grid and Honeycomb: two rows of four.
                repeat(2) { r -> Row(Modifier.fillMaxWidth().padding(start = if (layout == "Honeycomb" && r == 1) 18.dp else 0.dp), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(if (layout == "Honeycomb" && r == 1) 3 else 4) { pin(r * 4 + it, 34.dp) } } }
            }
        }
    }
}

/** One pinned chat: photo in your shape, its new-message sign if it has news, and its name your way. */
@Composable
private fun MiniPin(name: String, tone: Color, look: PinLook, av: Dp, hot: Boolean, showName: Boolean) {
    val t = LocalTok.current
    val accent = t.pal.plus ?: t.p
    val shape = pinShapeOf(look.shape)
    Column(
        (if (look.back == "Tiles") Modifier.clip(RoundedCornerShape(12.dp)).pane(RoundedCornerShape(12.dp)).padding(5.dp) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(av)) {
            if (hot && look.sign == "Glow") Box(Modifier.size(av).drawBehind {
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.6f), accent.copy(alpha = 0f)), center = center, radius = size.minDimension * 0.85f), radius = size.minDimension * 0.85f)
            })
            var m = Modifier.size(av)
            if (hot && look.sign == "Rings") m = m.drawBehind {
                val g = 3.dp.toPx()
                val o = shape.createOutline(androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g), layoutDirection, this)
                translate(-g, -g) { drawOutline(o, accent, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx())) }
            }
            if (look.shape == "Framed") m = m.shadow(3.dp, CircleShape).border(2.dp, if (t.dark) Color(0xFF2A2F3B) else Color.White, CircleShape)
            Box(m.clip(shape).background(tone), contentAlignment = Alignment.Center) {
                T(name.take(1), size = (av.value * 0.38f).sp, weight = FontWeight.SemiBold, color = Color.White)
                if (look.names == "Over" && showName) T(name, size = 8.sp, weight = FontWeight.SemiBold, color = Color.White, maxLines = 1, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
            }
            if (hot && look.sign == "Badges") Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(15.dp).clip(CircleShape).background(t.badgeBg), contentAlignment = Alignment.Center) {
                T("2", size = 9.sp, weight = FontWeight.Bold, color = t.badgeInk)
            }
            if (hot && look.sign == "Dot") Box(Modifier.align(Alignment.BottomEnd).size(11.dp).border(2.dp, t.bg, CircleShape).padding(1.5.dp).clip(CircleShape).background(accent))
        }
        if (showName && look.names != "Hidden" && look.names != "Over") {
            Spacer(Modifier.height(4.dp))
            when {
                hot && look.sign == "Pill" -> T(name, size = 10.sp, weight = FontWeight.SemiBold, color = com.jpetrydesign.pyng.ui.theme.inkOn(accent), maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(accent).padding(horizontal = 6.dp, vertical = 1.dp))
                look.names == "Chip" -> T(name, size = 10.sp, color = t.soft, maxLines = 1, modifier = Modifier.clip(RoundedCornerShape(7.dp)).pane(RoundedCornerShape(7.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                else -> T(name, size = 10.5.sp, weight = if (hot && look.names == "Bold") FontWeight.Bold else FontWeight.Medium, color = if (hot) t.ink else t.soft, maxLines = 1)
            }
        }
    }
}

/** What the status under your newest message looks like in each style. */
@Composable
fun StatusSample(style: String, t: Tok, compact: Boolean = false, real: Boolean = false) {
    val fs = if (compact) 9.sp else 11.5.sp
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (style) {
            "Off" -> T("Tap a message to see", size = fs, color = t.faint, align = androidx.compose.ui.text.style.TextAlign.Center)
            "Face" -> {
                Box(Modifier.size(if (compact) 10.dp else 15.dp).clip(CircleShape).background(t.p.copy(alpha = 0.45f)))
                Spacer(Modifier.width(4.dp)); T("Read", size = fs, weight = FontWeight.Medium, color = t.soft)
            }
            "Checks" -> {
                // In a chat you see one mark, the latest; the picker shows all three steps.
                if (compact || real) Ico(Icons.read, t.ink.copy(alpha = 0.85f), if (compact) 12.dp else 15.dp, 2.2f)
                else {
                    Ico(Icons.check, t.ink.copy(alpha = 0.32f), 15.dp, 2.2f); Spacer(Modifier.width(6.dp))
                    Ico(Icons.check, t.ink.copy(alpha = 0.85f), 15.dp, 2.2f); Spacer(Modifier.width(6.dp))
                    Ico(Icons.read, t.ink.copy(alpha = 0.85f), 15.dp, 2.2f)
                }
            }
            "Text" -> T(if (compact) "Read" else "Read 3:02 PM", size = fs, weight = FontWeight.SemiBold, color = t.p)
            else -> {
                Ico(Icons.read, t.p, if (compact) 10.dp else 14.dp, 2.1f); Spacer(Modifier.width(3.dp))
                T(if (compact) "Read" else "Read 3:02 PM", size = fs, weight = FontWeight.SemiBold, color = t.p)
            }
        }
    }
}


/**
 * Three sample pinned chats drawn with a [PinLook]: the first has news, so the new-message sign,
 * shape, names and backdrop all show.
 */
@Composable
fun PinSample(look: PinLook, big: Boolean = false) {
    val t = LocalTok.current
    val av = if (big) 40.dp else 30.dp
    val accent = t.pal.plus ?: t.p
    val shape = pinShapeOf(look.shape)
    val tones = listOf(t.p.copy(alpha = 0.45f), t.p.copy(alpha = 0.3f), t.p.copy(alpha = 0.2f))
    val backMod = when (look.back) {
        "Frosted" -> Modifier.clip(RoundedCornerShape(14.dp)).background(t.glassStrong).padding(6.dp)
        "Tray" -> Modifier.clip(RoundedCornerShape(14.dp)).background(t.tone).padding(6.dp)
        "Band" -> Modifier.clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0f)))).padding(6.dp)
        else -> Modifier.padding(6.dp)
    }
    Row(backMod, horizontalArrangement = Arrangement.spacedBy(if (big) 12.dp else 8.dp), verticalAlignment = Alignment.Top) {
        tones.forEachIndexed { i, tone ->
            val hot = i == 0
            Column(
                (if (look.back == "Tiles") Modifier.clip(RoundedCornerShape(10.dp)).pane(RoundedCornerShape(10.dp)).padding(4.dp) else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(av)) {
                    if (hot && look.sign == "Glow") Box(Modifier.size(av).drawBehind {
                        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.6f), accent.copy(alpha = 0f)), center = center, radius = size.minDimension * 0.8f), radius = size.minDimension * 0.8f)
                    })
                    var m = Modifier.size(av)
                    if (hot && look.sign == "Rings") m = m.drawBehind {
                        val g = 3.dp.toPx()
                        val o = shape.createOutline(androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g), layoutDirection, this)
                        translate(-g, -g) { drawOutline(o, accent, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx())) }
                    }
                    if (look.shape == "Framed") m = m.shadow(3.dp, CircleShape).border(2.dp, if (t.dark) Color(0xFF2A2F3B) else Color.White, CircleShape)
                    Box(m.clip(shape).background(tone), contentAlignment = Alignment.BottomCenter) {
                        if (look.names == "Over") Box(Modifier.padding(bottom = av * 0.18f).size(av * 0.5f, 3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White))
                    }
                    if (hot && look.sign == "Badges") Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(if (big) 14.dp else 11.dp).clip(CircleShape).background(t.badgeBg))
                    if (hot && look.sign == "Dot") Box(Modifier.align(Alignment.BottomEnd).size(if (big) 11.dp else 9.dp).border(2.dp, t.bg, CircleShape).padding(1.5.dp).clip(CircleShape).background(accent))
                }
                if (look.names != "Hidden" && look.names != "Over") {
                    Spacer(Modifier.height(5.dp))
                    val w = av * 0.8f
                    when {
                        hot && look.sign == "Pill" -> Box(Modifier.size(w + 6.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(accent))
                        look.names == "Chip" -> Box(Modifier.clip(RoundedCornerShape(5.dp)).pane(RoundedCornerShape(5.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                            Box(Modifier.size(w * 0.8f, 4.dp).clip(RoundedCornerShape(2.dp)).background(t.soft.copy(alpha = 0.5f)))
                        }
                        look.names == "Bold" -> Box(Modifier.size(w, if (hot) 5.dp else 4.dp).clip(RoundedCornerShape(2.dp)).background(if (hot) t.ink else t.faint.copy(alpha = 0.6f)))
                        else -> Box(Modifier.size(w, 4.dp).clip(RoundedCornerShape(2.dp)).background(t.soft.copy(alpha = 0.5f)))
                    }
                }
            }
        }
    }
}


/** A little sketch of a send animation: the message box at the bottom, the bubble it becomes, and the style's signature. */
@Composable
fun SendMini(style: String, t: com.jpetrydesign.pyng.ui.theme.Tok) {
    val out = t.outFlat
    val box = if (t.dark) Color.White.copy(alpha = 0.12f) else Color(0x14000000)
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        val w = size.width; val h = size.height; val dp = density
        val r = 9f * dp
        // the message box
        drawRoundRect(box, androidx.compose.ui.geometry.Offset(0f, h - 18f * dp), androidx.compose.ui.geometry.Size(w * 0.78f, 18f * dp), androidx.compose.ui.geometry.CornerRadius(9f * dp))
        // where the bubble ends up
        val bw = w * 0.5f; val bh = 20f * dp; val bx = w - bw; val by = 4f * dp
        fun bubble(x: Float = bx, y: Float = by, ww: Float = bw, hh: Float = bh, a: Float = 1f) =
            drawRoundRect(out, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(ww, hh), androidx.compose.ui.geometry.CornerRadius(min(r, hh / 2)), alpha = a)
        val faint = out.copy(alpha = 0.35f)
        when (style) {
            "Jelly" -> { bubble(bx - 3f * dp, by + 3f * dp, bw + 6f * dp, bh - 5f * dp); drawRoundRect(faint, androidx.compose.ui.geometry.Offset(bx + bw * 0.2f, by + bh + 8f * dp), androidx.compose.ui.geometry.Size(bw * 0.6f, 12f * dp), androidx.compose.ui.geometry.CornerRadius(6f * dp)) }
            "Pop" -> { bubble(); for (i in 0 until 5) { val a = (-150f + i * 30f) * (Math.PI / 180f).toFloat(); val cx = bx + bw / 2; val cy = by + bh / 2
                drawLine(faint, androidx.compose.ui.geometry.Offset(cx + kotlin.math.cos(a) * bw * 0.62f, cy + kotlin.math.sin(a) * bh * 1.1f), androidx.compose.ui.geometry.Offset(cx + kotlin.math.cos(a) * bw * 0.78f, cy + kotlin.math.sin(a) * bh * 1.5f), 2f * dp) } }
            "Swoosh" -> { rotate(-6f, androidx.compose.ui.geometry.Offset(bx + bw / 2, by + bh / 2)) { bubble() }; for (i in 0 until 3) drawLine(faint, androidx.compose.ui.geometry.Offset(bx - (12f + i * 8f) * dp, by + (5f + i * 6f) * dp), androidx.compose.ui.geometry.Offset(bx - (2f + i * 4f) * dp, by + (5f + i * 6f) * dp), 2f * dp) }
            "Taffy" -> { bubble(); drawRoundRect(faint, androidx.compose.ui.geometry.Offset(bx + bw * 0.15f, by + bh - 4f * dp), androidx.compose.ui.geometry.Size(bw * 0.7f, h - bh - 18f * dp), androidx.compose.ui.geometry.CornerRadius(10f * dp)) }
            "Shimmer" -> { bubble(); clipRect(bx, by, bx + bw, by + bh) { drawLine(Color.White.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(bx + bw * 0.45f, by + bh + 4f), androidx.compose.ui.geometry.Offset(bx + bw * 0.62f, by - 4f), 6f * dp) } }
            "Rise", "Honey" -> { bubble(); val nw = if (style == "Honey") 9f * dp else 5f * dp; val cx = bx + bw * 0.45f
                val path = androidx.compose.ui.graphics.Path().apply { moveTo(cx - nw * 1.6f, by + bh - 2f); cubicTo(cx - nw * 0.5f, by + bh + 10f * dp, cx - nw * 0.5f, h - 26f * dp, cx - nw * 2.2f, h - 16f * dp); lineTo(cx + nw * 2.2f, h - 16f * dp); cubicTo(cx + nw * 0.5f, h - 26f * dp, cx + nw * 0.5f, by + bh + 10f * dp, cx + nw * 1.6f, by + bh - 2f); close() }
                drawPath(path, out) }
            "Droplet" -> { bubble(a = 0.35f); val cx = w * 0.42f; val cy = h * 0.55f; val rr = 8f * dp
                val path = androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy + rr + 9f * dp); cubicTo(cx - rr * 0.3f, cy + rr * 0.9f, cx - rr, cy + rr * 0.5f, cx - rr, cy); cubicTo(cx - rr, cy - rr * 1.35f, cx + rr, cy - rr * 1.35f, cx + rr, cy); cubicTo(cx + rr, cy + rr * 0.5f, cx + rr * 0.3f, cy + rr * 0.9f, cx, cy + rr + 9f * dp); close() }
                drawPath(path, out) }
            "Splash" -> { bubble(); listOf(-0.1f to -0.5f, 0.2f to -0.9f, 0.75f to -0.8f, 1.05f to -0.3f).forEach { (fx, fy) -> drawCircle(out, 2.6f * dp, androidx.compose.ui.geometry.Offset(bx + bw * fx, by + bh * 0.5f + bh * fy)) } }
            "Ink" -> { bubble(); drawRoundRect(out.copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(bx - 5f * dp, by - 5f * dp), androidx.compose.ui.geometry.Size(bw + 10f * dp, bh + 10f * dp), androidx.compose.ui.geometry.CornerRadius(r + 5f * dp), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * dp))
                drawCircle(out, 4f * dp, androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.62f)) }
        }
    }
}

/**
 * A tiny loop of a motion style: the search button grows into a search bar, results arrive,
 * then it all goes back into the button.
 */
@Composable
internal fun MotionMini(style: com.jpetrydesign.pyng.ui.kit.Mo, t: com.jpetrydesign.pyng.ui.theme.Tok, big: Boolean = false) {
    val stage = remember { com.jpetrydesign.pyng.ui.kit.LiquidStage() }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth.value; val h = maxHeight.value
        val btn = if (big) 52f else 26f
        val pad = if (big) 16f else 9f
        val barH = if (big) 46f else 22f
        val src = com.jpetrydesign.pyng.ui.kit.LRect(w - pad - btn, h - pad - btn, btn, btn, btn / 2)
        val dst = com.jpetrydesign.pyng.ui.kit.LRect(pad, pad, w - pad * 2, barH, barH / 2)
        val bar = remember { androidx.compose.animation.core.Animatable(0f) }
        val rows = remember { androidx.compose.animation.core.Animatable(0f) }
        var solid by remember { mutableStateOf(false) }
        val settle = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
        LaunchedEffect(style, w, h) {
            bar.snapTo(0f); rows.snapTo(0f); solid = false
            while (true) {
                kotlinx.coroutines.delay(500)
                if (style.liquid) {
                    val sim = com.jpetrydesign.pyng.ui.kit.budSim(src, dst, false, style)
                    stage.play(sim, t.tone)
                    solid = true; bar.snapTo(1f)
                } else bar.animateTo(1f, androidx.compose.animation.core.tween(if (style == com.jpetrydesign.pyng.ui.kit.Mo.Minimal) 120 else 240, easing = settle))
                rows.animateTo(1f, androidx.compose.animation.core.tween(if (style == com.jpetrydesign.pyng.ui.kit.Mo.Minimal) 120 else 320, easing = settle))
                kotlinx.coroutines.delay(1000)
                rows.animateTo(0f, androidx.compose.animation.core.tween(140))
                if (style.liquid) { solid = false; bar.snapTo(0f); stage.play(com.jpetrydesign.pyng.ui.kit.budSim(src, dst, true, style), t.tone) }
                else bar.animateTo(0f, androidx.compose.animation.core.tween(if (style == com.jpetrydesign.pyng.ui.kit.Mo.Minimal) 90 else 180))
                kotlinx.coroutines.delay(300)
            }
        }
        com.jpetrydesign.pyng.ui.kit.LiquidCanvas(stage, Modifier.fillMaxSize())
        // The bar once formed (or, without liquid, fading and sliding into place).
        Box(
            Modifier.offset(dst.x.dp, dst.y.dp).size(dst.w.dp, dst.h.dp)
                .graphicsLayer {
                    alpha = if (style.liquid) (if (solid) 1f else 0f) else bar.value
                    if (style == com.jpetrydesign.pyng.ui.kit.Mo.Simple) translationY = (1f - bar.value) * 6.dp.toPx()
                }
                .clip(RoundedCornerShape(50)).background(t.tone),
        )
        // Results arriving under the bar.
        Column(Modifier.offset((dst.x + 4f).dp, (dst.y + dst.h + if (big) 14f else 7f).dp), verticalArrangement = Arrangement.spacedBy(if (big) 10.dp else 5.dp)) {
            listOf(0.62f, 0.44f, 0.54f).forEachIndexed { i, f ->
                Box(
                    Modifier.graphicsLayer {
                        val a = ((rows.value * 3f) - i * 0.5f).coerceIn(0f, 1f)
                        alpha = a
                        if (style != com.jpetrydesign.pyng.ui.kit.Mo.Minimal) translationY = (1f - a) * (if (style == com.jpetrydesign.pyng.ui.kit.Mo.Pour) -6f else 5f) * density
                        if (style == com.jpetrydesign.pyng.ui.kit.Mo.Drop) { val z = 0.9f + 0.1f * a; scaleX = z; scaleY = z }
                    }.size(((w - pad * 2) * f).dp, if (big) 10.dp else 6.dp).clip(RoundedCornerShape(4.dp)).background(t.hair),
                )
            }
        }
        // The search button itself.
        Box(Modifier.offset(src.x.dp, src.y.dp).size(src.w.dp).clip(CircleShape).background(t.fill), contentAlignment = Alignment.Center) {
            Ico(Icons.search, t.onFill, (btn * 0.5f).dp, 2.2f)
        }
    }
}

/** A tab for Style studio to open on (used when a link or the demo asks for one). */
object StudioTab { var pending: String? = null }

/** Which half (light or dark) the color page edits, when light and dark are set apart. */
object StripTarget { var dark: Boolean? = null }
