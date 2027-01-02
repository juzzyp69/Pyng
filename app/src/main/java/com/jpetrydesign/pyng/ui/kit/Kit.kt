@file:OptIn(dev.chrisbanes.haze.ExperimentalHazeApi::class)

package com.jpetrydesign.pyng.ui.kit

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.data.Prefs
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.ui.theme.Geist
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Tok
import com.jpetrydesign.pyng.ui.theme.wallBrushes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.launch

val LocalRepo = compositionLocalOf<Repo> { error("no repo") }
val LocalHaze = compositionLocalOf<HazeState?> { null }
val LocalMotion = compositionLocalOf { true }
/** True when the glass style is Liquid Glass: clearer surfaces with a lit edge. */
val LocalGlass = compositionLocalOf { false }
/** Your glass settings as multipliers: (how milky/strong, how blurry). 1 and 1 is the standard look. */
val LocalGlassTune = compositionLocalOf { 1f to 1f }

/** Test-only switches (sample data runs only) for narrowing down a rendering problem. */
object DebugFlags { var off: Set<String> = emptySet() }

/** Glass strength 0–100 (60 standard) and blur 0–40 (20 standard), as multipliers. */
fun glassTune(strength: Int, blur: Int): Pair<Float, Float> = (0.4f + strength.coerceIn(0, 100) / 100f) to (blur.coerceIn(0, 40) / 20f)

val Repo.p get() = prefs.state
val Prefs.s get() = state

// ---------- text ----------

@Composable
fun T(
    text: String,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = LocalTok.current.ink,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    italic: Boolean = false,
) {
    Text(
        text, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align,
        style = TextStyle(fontFamily = Geist, fontSize = size, fontWeight = weight, color = color, lineHeight = lineHeight, letterSpacing = letterSpacing,
            fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else null),
    )
}

// ---------- icons ----------

private val pathCache = HashMap<String, Path>()

private fun parsed(d: String): Path = pathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Draws one of the 24×24 line icons. */
@Composable
fun Ico(d: String, tint: Color = LocalTok.current.ink, size: Dp = 20.dp, stroke: Float = 1.9f, fill: Color? = null, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            val path = parsed(d)
            if (fill != null) drawPath(path, fill, style = Fill)
            drawPath(path, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

// ---------- surfaces ----------

/**
 * The frost for bars pinned to the top. Bright rows sliding under a wide, light blur bloomed into white
 * flashes, and a scaled-down blur shimmered as they moved, so bars use a tighter blur at full resolution
 * and a deeper tint that keeps their color steady whatever passes underneath.
 */
@androidx.compose.runtime.Composable
fun Modifier.barFrost(shape: Shape, tint: Color, blur: Dp = 20.dp): Modifier = this.then(Modifier.run {
    val t = LocalTok.current
    val hz = LocalHaze.current
    val gb = LocalGlassTune.current.second
    if (hz != null && !t.solid && "haze" !in DebugFlags.off) {
        val a = maxOf(tint.alpha * 0.9f, if (t.dark) 0.86f else 0.82f).coerceAtMost(0.95f)
        this.clip(shape).hazeEffect(state = hz, style = HazeStyle(backgroundColor = t.bg, tint = HazeTint(tint.copy(alpha = a)), blurRadius = blur * gb, noiseFactor = 0f)) { inputScale = HazeInputScale.None }
    } else this.clip(shape).background(tint)
})

/** Frost in exactly the color and strength you give it, for a floating button that has to stand out. */
@androidx.compose.runtime.Composable
fun Modifier.tintFrost(shape: Shape, color: Color, strength: Float, blur: Dp = 18.dp): Modifier = this.then(Modifier.run {
    val t = LocalTok.current
    val hz = LocalHaze.current
    if (hz != null && !t.solid && "haze" !in DebugFlags.off)
        this.clip(shape).hazeEffect(state = hz, style = HazeStyle(backgroundColor = t.bg, tint = HazeTint(color.copy(alpha = strength)), blurRadius = blur * LocalGlassTune.current.second, noiseFactor = 0f)) { inputScale = HazeInputScale.Auto }
    else this.clip(shape).background(if (t.solid) color else color.copy(alpha = maxOf(strength, 0.94f)))
})

/** Frosted glass: blurs what's behind (when a haze source exists) and tints it. */
@androidx.compose.runtime.Composable
fun Modifier.frost(shape: Shape, tint: Color, blur: Dp = 26.dp): Modifier = this.then(Modifier.run {
    val t = LocalTok.current
    val hz = LocalHaze.current
    val (gs, gb) = LocalGlassTune.current
    if (hz != null && !t.solid && LocalGlass.current && "haze" !in DebugFlags.off) {
        // Liquid Glass: the screen behind seen through a lens (bent hard at the edges, barely blurred), a light
        // tint, and a soft highlight. The frost underneath only shows on phones that can't bend light.
        val light = tint.copy(alpha = (tint.alpha * 0.4f * gs).coerceAtMost(0.9f))
        this.clip(shape)
            .hazeEffect(state = hz, style = HazeStyle(backgroundColor = t.bg, tint = HazeTint(light), blurRadius = blur * 0.5f * gb, noiseFactor = 0f)) { inputScale = HazeInputScale.Auto }
            .liquidLens(hz, shape, light.copy(alpha = light.alpha * 0.7f), blur * 0.07f * gb)
            .liquidShine(shape)
    } else if (hz != null && !t.solid) {
        // Frost: just blur and a light tint, so what's behind shows through softly. No lit edge and no sheen.
        // A lighter tint than before (it used to be nearly opaque), so the blur behind actually reads as frosted glass.
        this.clip(shape).hazeEffect(state = hz, style = HazeStyle(backgroundColor = t.bg, tint = HazeTint(tint.copy(alpha = (tint.alpha * 0.72f * gs).coerceAtMost(0.8f))), blurRadius = blur * 1.6f * gb, noiseFactor = 0f)) { inputScale = HazeInputScale.Auto }
    } else if (!t.solid && LocalGlass.current) {
        this.clip(shape).background(tint.copy(alpha = tint.alpha * 0.7f)).liquidShine(shape)
    } else {
        this.clip(shape).background(tint)
    }
})

/**
 * A card, panel or tile, drawn in the glass look you picked: Liquid Glass is clear with a lit rim;
 * Frost is soft and blurred with no edge; Solid is plain.
 */
@androidx.compose.runtime.Composable
fun Modifier.pane(shape: Shape): Modifier = this.then(Modifier.run {
    val t = LocalTok.current
    val liquid = LocalGlass.current && !t.solid
    val gs = LocalGlassTune.current.first
    // Frost only means something with things moving behind it, so cards that just sit on the page are
    // plain, quiet plates: no shine, no edge. The glass is kept for bars, sheets and things that float.
    when {
        liquid -> this.background(Color.White.copy(alpha = ((if (t.dark) 0.05f else 0.34f) * gs).coerceAtMost(0.95f))).liquidShine(shape)
        else -> this.background(t.plate)
    }
})

/** A very light floating shadow for a touch of depth. Only Liquid Glass adds a bright edge. */
@androidx.compose.runtime.Composable
fun Modifier.edge(shape: Shape, primary: Boolean = false, elevation: Dp = 12.dp): Modifier = this.then(Modifier.run {
    val t = LocalTok.current
    this
        .shadow(minOf(elevation, 8.dp), shape, clip = false, ambientColor = if (primary) t.shadowP else t.shadow, spotColor = if (primary) t.shadowP else t.shadow)
        .then(if (LocalGlass.current && !t.solid) Modifier.border(1.dp, if (primary) Color.White.copy(alpha = if (t.dark) 0.14f else 0.35f) else t.edgeLine, shape) else Modifier)
})

/** The hairline of light around a floating card, for Liquid Glass only. */
@androidx.compose.runtime.Composable
fun Modifier.litEdge(shape: Shape): Modifier = this.then(Modifier.run {
    if (LocalGlass.current && !LocalTok.current.solid) this.border(1.dp, LocalTok.current.edgeLine, shape) else this
})

@androidx.compose.runtime.Composable
fun Modifier.cardEdge(shape: Shape): Modifier = this.then(Modifier.run { if (LocalGlass.current && !LocalTok.current.solid) this.border(1.dp, LocalTok.current.cardEdge, shape) else this })

/** Gentle shrink while pressed, springing back on release. */
@androidx.compose.runtime.Composable
fun Modifier.press(scaleTo: Float = 0.95f, onClick: (() -> Unit)? = null): Modifier = this.then(Modifier.run {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val motion = LocalMotion.current
    val k by animateFloatAsState(if (pressed && motion) scaleTo else 1f, spring(dampingRatio = Springs.SnapD, stiffness = Springs.SnapS), label = "press")
    var m = this.scale(k)
    if (onClick != null) m = m.clickable(interactionSource = src, indication = null, onClick = onClick)
    m
})

private val enteredOnce = HashSet<String>()

/** Like [enter], but plays only the first time [key] appears after the app opens, not every time you come back to the screen. */
@androidx.compose.runtime.Composable
fun Modifier.enterOnce(key: String, index: Int, pop: Boolean = false): Modifier = this.then(Modifier.run {
    val first = remember { enteredOnce.add(key) }
    if (first) Modifier.enter(index, pop) else Modifier
})

/** Stagger-in for list items: fade and rise, like the prototype's fadeUp/popUp. */
@androidx.compose.runtime.Composable
fun Modifier.enter(index: Int, pop: Boolean = false): Modifier = this.then(Modifier.run {
    val motion = LocalMotion.current
    val a = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!motion) return@LaunchedEffect
        // Short, capped stagger so lists settle quickly and don't keep moving under a page slide.
        kotlinx.coroutines.delay((20 + minOf(index, 8) * 28).toLong())
        a.animateTo(1f, spring(dampingRatio = if (pop) 0.62f else 0.9f, stiffness = 380f))
    }
    val dy = with(LocalDensity.current) { 14.dp.toPx() }
    this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        translationY = (1f - a.value) * dy
        if (pop) { val s = 0.86f + 0.14f * a.value; scaleX = s; scaleY = s }
    }
})

@Composable
fun Glow(t: Tok = LocalTok.current, modifier: Modifier = Modifier.fillMaxSize()) {
    // Every screen sits on the same flat ground as Home, so the whole app reads as one piece.
    // (Liquid Glass still gets a little color behind it to bend.)
    val liquid = LocalGlass.current && !t.solid
    if (!liquid) { Box(modifier.background(t.bg)); return }
    val brushes = remember(t) { wallBrushes("GlowLiquid", t) }
    Box(modifier.background(t.bg).drawBehind { brushes.forEach { drawRect(it) } })
}

/** A chat wallpaper: a named pattern, or "photo:<path>" with a readability veil. */
@Composable
fun Wallpaper(name: String, t: Tok, modifier: Modifier = Modifier.fillMaxSize()) {
    Box(modifier.background(t.bg)) {
        if (name.startsWith("photo:")) {
            AsyncImage(model = File(name.removePrefix("photo:")), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(if (t.dark) Color(0x800A0C10) else Color(0x57FFFFFF)))
        } else if (name == "Paper") {
            val dot = if (t.dark) Color.White.copy(alpha = 0.07f) else Color(0x1215171D)
            Canvas(Modifier.fillMaxSize()) {
                val step = 16.dp.toPx(); val r = 1.2.dp.toPx()
                var y = 0f
                while (y < size.height) { var x = 0f; while (x < size.width) { drawCircle(dot, r, Offset(x, y)); x += step }; y += step }
            }
        } else {
            val brushes = remember(t, name) { wallBrushes(name, t) }
            if (brushes.isNotEmpty()) Box(Modifier.fillMaxSize().drawBehind { brushes.forEach { drawRect(it) } })
        }
    }
}

// ---------- avatars & badges ----------

@Composable
fun Avatar(
    photo: String?,
    initials: String,
    size: Dp,
    bg: Color = LocalTok.current.neutral,
    ink: Color = LocalTok.current.neutralInk,
    fontSize: TextUnit = (size.value / 3.1f).sp,
    halo: Color? = null,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
) {
    var m = modifier.size(size)
    if (halo != null) m = m.drawBehind {
        // The ring follows the photo's shape, a little outside it.
        val g = 3.5.dp.toPx()
        val o = shape.createOutline(androidx.compose.ui.geometry.Size(this.size.width + 2 * g, this.size.height + 2 * g), layoutDirection, this)
        translate(-g, -g) { drawOutline(o, halo, style = Stroke(2.dp.toPx())) }
    }
    Box(m.clip(shape).background(bg), contentAlignment = Alignment.Center) {
        if (!photo.isNullOrEmpty()) {
            AsyncImage(model = if (photo.startsWith("http") || photo.startsWith("content://")) photo else File(photo), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            T(initials, size = fontSize, weight = FontWeight.SemiBold, color = ink)
        }
    }
}

fun initialsOf(name: String): String {
    val w = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (w.isEmpty()) return "#"
    val a = w[0].firstOrNull { it.isLetterOrDigit() }
    if (a == null || !a.isLetter()) return "#"
    val b = w.getOrNull(1)?.firstOrNull { it.isLetter() }
    return (a.toString() + (b?.toString() ?: "")).uppercase()
}

/**
 * Unread count, frosted. Over a photo, pass [backdrop] (the same photo, drawn at [backdropSize]) and
 * [backdropAt] (where that photo's corner sits relative to the badge): the badge then shows that
 * patch of the photo softly blurred behind the number, like real frosted glass. No outline.
 */
/**
 * The unread count. Give it a [haze] (the picture right under it) and it becomes frosted glass:
 * that picture blurred, with a soft tint of the badge color, and no outline.
 */
@Composable
fun CountBadge(n: Int, bg: Color = LocalTok.current.badgeBg, ink: Color = LocalTok.current.badgeInk, h: Dp = 21.dp, modifier: Modifier = Modifier, haze: HazeState? = null) {
    val t = LocalTok.current
    val shape = RoundedCornerShape(h / 2)
    val glass = androidx.compose.ui.graphics.lerp(bg, Color.White, if (t.dark) 0.06f else 0.12f)
    val frosted = haze != null && !t.solid
    // A new message makes the count bud out again: it swells from small with a little give.
    val mo = LocalMo.current
    val pop = remember { Animatable(1f) }
    val seen = remember { intArrayOf(n) }
    LaunchedEffect(n) {
        if (n > seen[0] && mo.liquid) { pop.snapTo(0.35f); pop.animateTo(1f, spring(dampingRatio = if (mo == Mo.Pour) 0.5f else 0.42f, stiffness = 520f)) }
        seen[0] = n
    }
    Box(
        modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.2f, 0.8f) }
            .heightIn(min = h).widthIn(min = h).clip(shape)
            .then(
                if (frosted) Modifier.hazeEffect(state = haze, style = HazeStyle(backgroundColor = t.bg, tint = HazeTint(glass.copy(alpha = if (t.dark) 0.56f else 0.62f)), blurRadius = 9.dp, noiseFactor = 0f))
                else Modifier.background(glass.copy(alpha = if (t.solid) 1f else 0.92f)),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // The count rolls to its new number: up when it grows, down when it shrinks.
        androidx.compose.animation.AnimatedContent(
            n, transitionSpec = {
                val up = targetState > initialState
                (androidx.compose.animation.slideInVertically(tween(220)) { if (up) it else -it } + androidx.compose.animation.fadeIn(tween(180))) togetherWith
                    (androidx.compose.animation.slideOutVertically(tween(220)) { if (up) -it else it } + androidx.compose.animation.fadeOut(tween(140)))
            }, label = "count",
        ) { v -> T(if (v > 99) "99+" else v.toString(), size = (h.value * 0.52f).sp, weight = FontWeight.Bold, color = ink, modifier = Modifier.padding(horizontal = 6.dp)) }
    }
}

@Composable
fun TypingDots(color: Color, dot: Dp = 4.dp, gap: Dp = 3.dp) {
    val motion = LocalMotion.current
    val tr = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val y by tr.animateFloat(
                0f, 1f,
                infiniteRepeatable(tween(1200, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Restart),
                label = "d$i",
            )
            val phase = ((y * 1200f - i * 150f) / 1200f).let { if (it < 0) it + 1 else it }
            val up = if (phase < 0.3f) phase / 0.3f else if (phase < 0.6f) 1f - (phase - 0.3f) / 0.3f else 0f
            Box(
                Modifier.size(dot).graphicsLayer {
                    if (motion) { translationY = -3.dp.toPx() * up; alpha = 0.45f + 0.55f * up }
                }.clip(CircleShape).background(color),
            )
        }
    }
}

// ---------- controls ----------

@Composable
fun Toggle(on: Boolean, modifier: Modifier = Modifier) {
    val t = LocalTok.current
    val mo = LocalMo.current
    val x = remember { Animatable(if (on) 1f else 0f) }
    val view = androidx.compose.ui.platform.LocalView.current
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(on) {
        // A light tick when it flips (not when the screen first shows it).
        if (first[0]) first[0] = false else view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        x.animateTo(if (on) 1f else 0f, if (mo == Mo.Minimal) tween(90) else spring(dampingRatio = if (mo.liquid) 0.62f else 0.9f, stiffness = 500f))
    }
    // The track color fades (it never bounces); the knob stretches as it travels, then settles round.
    val trackA by animateFloatAsState(if (on) 1f else 0f, tween(250), label = "swTrack")
    Box(
        modifier.size(52.dp, 32.dp).clip(RoundedCornerShape(16.dp))
            .background(t.p.copy(alpha = t.p.alpha * trackA))
            .border(2.dp, t.faint.copy(alpha = t.faint.alpha * (1f - trackA)), RoundedCornerShape(16.dp)),
    ) {
        val k = x.value
        val stretch = if (mo.liquid) (abs(x.velocity) / 9f).coerceIn(0f, 1f) else 0f
        val knob = 16.dp + 8.dp * k.coerceIn(0f, 1f)
        val knobW = knob + 10.dp * stretch
        val onKnob = if (t.dark) Color(0xFF101218) else Color.White
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = 4.dp + (52.dp - 8.dp - knobW) * k)
                .size(knobW, knob).clip(RoundedCornerShape(knob / 2)).background(androidx.compose.ui.graphics.lerp(t.faint, onKnob, trackA)),
        )
    }
}

/** Segmented control (tabs in a soft track). */
@Composable
fun Seg(options: List<String>, selected: String, onPick: (String) -> Unit, modifier: Modifier = Modifier, height: Dp = 38.dp) {
    val t = LocalTok.current
    val mo = LocalMo.current
    val liquidSeg = LocalGlass.current && !t.solid
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).then(if (liquidSeg) Modifier.pane(RoundedCornerShape(14.dp)) else Modifier.background(t.neutral)).padding(4.dp)) {
        val n = options.size.coerceAtLeast(1)
        val gap = 4.dp
        val cell = (maxWidth - gap * (n - 1)) / n
        val idx = options.indexOf(selected)
        // The highlight slides to the one you tap: its leading edge gets there first and the back catches up.
        val lead = remember { Animatable(idx.coerceAtLeast(0).toFloat()) }
        val tail = remember { Animatable(idx.coerceAtLeast(0).toFloat()) }
        LaunchedEffect(idx) {
            if (idx < 0) return@LaunchedEffect
            val to = idx.toFloat()
            when {
                mo == Mo.Minimal -> { lead.snapTo(to); tail.snapTo(to) }
                mo.liquid -> {
                    launch { lead.animateTo(to, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) }
                    tail.animateTo(to, spring(dampingRatio = if (mo == Mo.Pour) 0.75f else 0.85f, stiffness = 250f))
                }
                else -> { launch { lead.animateTo(to, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) }; tail.animateTo(to, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) }
            }
        }
        if (idx >= 0) {
            // Read while placing, not while composing, so sliding never rebuilds the row.
            val hl = if (t.dark) Color.White.copy(alpha = 0.14f) else Color.White
            Box(
                Modifier.layout { m, _ ->
                    val l = min(lead.value, tail.value); val r = max(lead.value, tail.value)
                    val step = (cell + gap).toPx()
                    val w = (cell.toPx() + step * (r - l)).roundToInt().coerceAtLeast(0)
                    val h = (height - 8.dp).roundToPx()
                    val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                    layout(w, h) { p.place((step * l).roundToInt(), 0) }
                }.clip(RoundedCornerShape(10.dp)).background(if (liquidSeg) hl.copy(alpha = if (t.dark) 0.16f else 0.75f) else hl)
                    .then(if (liquidSeg) Modifier.liquidShine(RoundedCornerShape(10.dp)) else Modifier),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            options.forEach { o ->
                val on = o == selected
                Box(
                    Modifier.weight(1f).height(height - 8.dp).clip(RoundedCornerShape(10.dp)).clickable { onPick(o) },
                    contentAlignment = Alignment.Center,
                ) { T(o, size = 13.5.sp, weight = FontWeight.SemiBold, color = if (on) t.ink else t.soft, maxLines = 1) }
            }
        }
    }
}

/** Wrapping pill choices, like the prototype's option chips. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun Chips(options: List<String>, selected: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTok.current
    androidx.compose.foundation.layout.FlowRow(
        modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) t.tone else Color.Transparent)
                    .border(1.dp, if (on) Color.Transparent else t.hair, RoundedCornerShape(16.dp))
                    .clickable { onPick(o) }.padding(horizontal = 13.dp),
                contentAlignment = Alignment.Center,
            ) { T(o, size = 12.5.sp, weight = FontWeight.SemiBold, color = if (on) t.p else t.soft) }
        }
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    danger: Boolean = false,
    height: Dp = 48.dp,
    icon: String? = null,
) {
    val t = LocalTok.current
    val bg: Brush = when {
        danger -> Brush.linearGradient(listOf(t.danger, t.danger))
        primary -> t.plusBg
        else -> Brush.linearGradient(listOf(t.tone, t.tone))
    }
    val ink = when { danger -> Color.White; primary -> t.plusInk; else -> t.p }
    Row(
        modifier.height(height).clip(RoundedCornerShape(height / 2)).background(bg).press(0.96f, onClick).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Ico(icon, ink, 18.dp, 2f); Spacer(Modifier.width(8.dp)) }
        T(text, size = 15.sp, weight = FontWeight.SemiBold, color = ink, maxLines = 1)
    }
}

@Composable
fun CircleButton(icon: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp, tint: Color = LocalTok.current.ink, bg: Color = Color.Transparent, iconSize: Dp = 22.dp, stroke: Float = 2f) {
    Box(
        modifier.size(size).clip(CircleShape).background(bg).press(0.9f, onClick)
            .then(Modifier.semanticsLabel(label)),
        contentAlignment = Alignment.Center,
    ) { Ico(icon, tint, iconSize, stroke) }
}

fun Modifier.semanticsLabel(label: String): Modifier = this.semantics { contentDescription = label }

/**
 * A horizontal drag that only claims the gesture when it starts in one direction
 * (sign = +1 for right, -1 for left). Anything else is left for parents and scrolling.
 */
fun Modifier.swipeDir(key: Any?, sign: Int, onDrag: (Float) -> Unit, onEnd: () -> Unit): Modifier = this.pointerInput(key, sign) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var total = Offset.Zero
        var dragging = false
        val slop = viewConfiguration.touchSlop
        while (true) {
            val ev = awaitPointerEvent()
            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
            if (!ch.pressed) break
            if (!dragging && ch.isConsumed) break
            val d = ch.positionChange()
            if (!dragging) {
                total += d
                if (kotlin.math.abs(total.y) > slop && kotlin.math.abs(total.y) > kotlin.math.abs(total.x)) break
                if (kotlin.math.abs(total.x) > slop) {
                    if (sign * total.x > 0 && kotlin.math.abs(total.x) > kotlin.math.abs(total.y) * 1.2f) { dragging = true; ch.consume(); onDrag(total.x - sign * slop) } else break
                }
            } else { ch.consume(); onDrag(d.x) }
        }
        if (dragging) onEnd()
    }
}

// ---------- page chrome ----------

/**
 * The glass for title bars pinned to the top: the chat header's frost with a touch of the theme
 * color, so it reads as a soft tint instead of black or white.
 */
/** The quiet card color every resting surface uses: a step up from the page, solid, in the theme's own tint. */
val Tok.plate: Color get() = if (dark && bg == Color.Black) Color(0xFF16171A) else if (dark) androidx.compose.ui.graphics.lerp(bg, Color.White, 0.085f) else androidx.compose.ui.graphics.lerp(bg, Color.White, 0.78f)

/** Inside a [Card], dividers become small gaps of the page showing through, so rows read as stacked plates. */
val LocalInCard = androidx.compose.runtime.staticCompositionLocalOf { false }

val Tok.barBg: Color get() = if (solid) hdrBg else androidx.compose.ui.graphics.lerp(hdrBg, p.copy(alpha = hdrBg.alpha), if (dark) 0.16f else 0.08f)

/**
 * A slim bar pinned to the top of a screen. It covers the status bar, so whatever scrolls slides
 * under the frost instead of under the clock and icons. Pass the screen's [haze] to blur what's behind.
 */
@Composable
fun TopBar(haze: HazeState?, modifier: Modifier = Modifier, shown: (() -> Float)? = null, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val t = LocalTok.current
    val shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    CompositionLocalProvider(LocalHaze provides haze) {
        Box(modifier.fillMaxWidth()) {
            // [shown] fades the bar itself in as things slide under it; what's on it always stays.
            Box(
                Modifier.matchParentSize().then(if (shown != null) Modifier.graphicsLayer { alpha = shown().coerceIn(0f, 1f) } else Modifier)
                    .shadow(8.dp, shape, clip = false, ambientColor = t.shadow.copy(alpha = 0.10f), spotColor = t.shadow.copy(alpha = 0.14f))
                    .barFrost(shape, if (haze == null && !t.solid) androidx.compose.ui.graphics.lerp(t.bg, t.barBg.copy(alpha = 1f), 0.5f).copy(alpha = 0.94f) else t.barBg),
            )
            Row(Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}

/** Title bar for full pages: back chevron and a bold title, pinned at the top. */
@Composable
fun PageTop(title: String, onBack: () -> Unit, sub: String? = null, trailing: (@Composable () -> Unit)? = null, haze: HazeState? = null, modifier: Modifier = Modifier) {
    TopBar(haze, modifier) {
        Row(Modifier.weight(1f).padding(start = 6.dp, end = 12.dp, top = 2.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.back, "Back", onBack)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                // The same big, tight title as Home, so every page belongs to it.
                T(title, size = if (sub != null) 22.sp else 26.sp, weight = FontWeight.Bold, letterSpacing = (-0.8).sp, lineHeight = 30.sp, maxLines = 1)
                if (sub != null) T(sub, size = 12.5.sp, color = LocalTok.current.soft, maxLines = 1)
            }
            trailing?.invoke()
        }
    }
}

/** How much the Text size setting scales text app-wide. */
fun textScaleOf(size: String): Float = when (size) { "S" -> 0.95f; "L" -> 1.1f; "XL" -> 1.22f; else -> 1f }

/** Keeps scrolled content from showing through under the status bar: a light tinted glass, not a dark fade. */
@Composable
fun StatusScrim(modifier: Modifier = Modifier) {
    val t = LocalTok.current
    val c = if (t.solid) t.hdrBg else androidx.compose.ui.graphics.lerp(t.bg, t.barBg.copy(alpha = 1f), 0.5f)
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(c.copy(alpha = 0.9f)))
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.verticalGradient(listOf(c.copy(alpha = 0.9f), c.copy(alpha = 0f)))))
    }
}

/** A scrolling page with the glow background and a title bar that stays put while the page slides under it. */
@Composable
fun Page(title: String, onBack: () -> Unit, sub: String? = null, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    val haze = remember { HazeState() }
    var barH by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val density = LocalDensity.current
    val guess = with(density) { WindowInsets.statusBars.getTop(this).toDp() } + 56.dp
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassSource(haze)) {
            Glow()
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(if (barH > 0) with(density) { barH.toDp() } else guess))
                Spacer(Modifier.height(10.dp))
                Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 32.dp), content = content)
            }
        }
        PageTop(title, onBack, sub, trailing, haze = haze, modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { barH = it.height })
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, radius: Dp = 26.dp, bg: Color = LocalTok.current.card, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius)
    val t = LocalTok.current
    // Solid plate, no outline. Rows inside are split by thin gaps of the page, not drawn lines.
    CompositionLocalProvider(LocalInCard provides (bg == t.card)) {
        Column(modifier.fillMaxWidth().clip(shape).then(if (bg == t.card) Modifier.pane(shape) else Modifier.background(bg)), content = content)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    T(text, size = 13.sp, weight = FontWeight.SemiBold, color = LocalTok.current.soft, modifier = modifier.padding(start = 6.dp, top = 24.dp, bottom = 10.dp))
}

@Composable
fun Hairline(start: Dp = 0.dp) {
    val t = LocalTok.current
    if (LocalInCard.current && !(LocalGlass.current && !t.solid)) Box(Modifier.fillMaxWidth().height(2.dp).background(t.bg))
    else Box(Modifier.fillMaxWidth().padding(start = start).height(1.dp).background(t.hair))
}

/** A settings-style row: optional icon bubble, label, subtitle and a trailing slot. */
@Composable
fun ListRow(
    label: String,
    sub: String? = null,
    icon: String? = null,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null,
    subColor: Color? = null,
    trailing: (@Composable () -> Unit)? = { Ico(Icons.chev, LocalTok.current.faint, 16.dp, 2f) },
) {
    val t = LocalTok.current
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            // A plain line icon, no bubble: the label carries the row.
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { Ico(icon, if (danger) t.danger else t.ink.copy(alpha = 0.78f), 21.dp, 1.8f) }
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            T(label, size = 16.sp, weight = FontWeight.Medium, color = if (danger) t.danger else t.ink)
            if (!sub.isNullOrEmpty()) T(sub, size = 12.5.sp, color = subColor ?: t.soft, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
        }
        if (trailing != null) { Spacer(Modifier.width(10.dp)); trailing() }
    }
}

// ---------- sheets ----------

/** A bottom sheet that springs up with a little bounce and drags down to close. */
@Composable
fun Sheet(visible: Boolean, onDismiss: () -> Unit, maxHeightFraction: Float = 0.9f, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTok.current
    val motion = LocalMotion.current
    val mo = LocalMo.current
    if (visible) BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().zIndex(20f)) {
        AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(180))) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (t.dark) 0.5f else 0.28f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss))
        }
        AnimatedVisibility(
            visible, modifier = Modifier.align(Alignment.BottomCenter),
            // Each motion style settles the sheet its own way; Minimal just fades.
            enter = when (mo) {
                Mo.Minimal -> fadeIn(tween(120))
                Mo.Simple -> slideInVertically(tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it } + fadeIn(tween(120))
                Mo.Pour -> slideInVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) { it } + fadeIn(tween(120))
                Mo.Drop -> slideInVertically(spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) { it } + fadeIn(tween(120))
                else -> slideInVertically(spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) { it } + fadeIn(tween(120))
            },
            exit = if (!motion) fadeOut(tween(90)) else slideOutVertically(tween(220)) { it } + fadeOut(tween(200)),
        ) {
            // Drag it down from anywhere: the handle, the sheet itself, or a list inside it that's already
            // scrolled to the top. Let go past a third of the way, or flick, and it closes; otherwise it eases back.
            val drag = remember { androidx.compose.animation.core.Animatable(0f) }
            val scope = rememberCoroutineScope()
            var sheetH by remember { mutableFloatStateOf(1f) }
            val settle = { v: Float ->
                if (drag.value > sheetH / 3f || v > 1400f) onDismiss()
                else scope.launch { drag.animateTo(0f, spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), v) }
            }
            val nested = remember {
                object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                    override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                        // Pushing back up while the sheet is pulled down lifts the sheet before scrolling the list.
                        if (available.y < 0 && drag.value > 0f) {
                            val use = maxOf(available.y, -drag.value)
                            scope.launch { drag.snapTo(drag.value + use) }
                            return androidx.compose.ui.geometry.Offset(0f, use)
                        }
                        return androidx.compose.ui.geometry.Offset.Zero
                    }
                    override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                        // The list is at its top and you keep pulling down: the sheet comes with you.
                        if (available.y > 0 && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                            scope.launch { drag.snapTo(drag.value + available.y) }
                            return androidx.compose.ui.geometry.Offset(0f, available.y)
                        }
                        return androidx.compose.ui.geometry.Offset.Zero
                    }
                    override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                        if (drag.value > 0f) { settle(available.y); return available }
                        return androidx.compose.ui.unit.Velocity.Zero
                    }
                }
            }
            val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
            BoxWithMax(maxHeightFraction) { maxH ->
                Column(
                    Modifier.fillMaxWidth().widthIn(max = 640.dp).heightIn(max = maxH)
                        .onSizeChanged { sheetH = it.height.toFloat().coerceAtLeast(1f) }
                        .offset { androidx.compose.ui.unit.IntOffset(0, drag.value.roundToInt()) }
                        .nestedScroll(nested)
                        .draggable(
                            rememberDraggableState { dy -> scope.launch { drag.snapTo((drag.value + dy).coerceAtLeast(0f)) } },
                            androidx.compose.foundation.gestures.Orientation.Vertical,
                            onDragStopped = { v -> settle(v) },
                        )
                        .clip(shape).background(t.sheet.copy(alpha = 1f)) // solid: see-through without a blur lets the page's words ghost through
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .navigationBarsPadding().padding(bottom = 12.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(t.faint))
                    }
                    content()
                }
            }
        }
    }
}

@Composable
private fun BoxWithMax(fraction: Float, content: @Composable (Dp) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        content(maxHeight * fraction)
    }
}

/** The rounded group of actions used inside sheets. */
@Composable
fun SheetGroup(content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTok.current
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(shape).background(t.surface), content = content)
}

@Composable
fun SheetAction(label: String, icon: String, onClick: () -> Unit, danger: Boolean = false, first: Boolean = false, index: Int = 0) {
    val t = LocalTok.current
    Column(Modifier.enter(index)) {
        if (!first) Hairline()
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Ico(icon, if (danger) t.danger else t.ink, 20.dp)
            Spacer(Modifier.width(16.dp))
            T(label, size = 15.5.sp, weight = FontWeight.Medium, color = if (danger) t.danger else t.ink)
        }
    }
}

// ---------- toast ----------

@Composable
fun ToastHost(toast: com.jpetrydesign.pyng.data.Toast?, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTok.current
    AnimatedVisibility(
        toast != null, modifier = modifier,
        enter = slideInVertically(spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) { it } + fadeIn(),
        exit = slideOutVertically(tween(200)) { it } + fadeOut(),
    ) {
        var last by remember { mutableStateOf(toast) }
        if (toast != null) last = toast
        val cur = last ?: return@AnimatedVisibility
        Row(
            Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 104.dp)
                .clip(RoundedCornerShape(22.dp)).background(if (t.dark) Color(0xF22A2D36) else Color(0xF215171D))
                .padding(start = 18.dp, end = if (cur.undo != null) 6.dp else 18.dp, top = 6.dp, bottom = 6.dp)
                .heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T(cur.text, size = 13.5.sp, weight = FontWeight.Medium, color = Color.White, modifier = Modifier.padding(vertical = 6.dp))
            if (cur.undo != null) {
                Spacer(Modifier.width(10.dp))
                Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onUndo).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    // The theme's light color when it reads on the dark bar, else white.
                    val undoBar = if (t.dark) Color(0xFF2A2D36) else Color(0xFF15171D)
                    val undoInk = t.pal.pd.takeIf { (maxOf(it.luminance(), undoBar.luminance()) + 0.05f) / (minOf(it.luminance(), undoBar.luminance()) + 0.05f) >= 3.5f } ?: Color.White
                    T("Undo", size = 13.5.sp, weight = FontWeight.Bold, color = undoInk)
                }
            }
        }
    }
}

@Composable
fun Provide(tok: Tok, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTok provides tok, content = content)
}


/** A centered yes/no card over a dimmed screen, used before anything destructive. */
@Composable
fun AskDialog(ask: com.jpetrydesign.pyng.data.Repo.Ask?, onClose: () -> Unit) {
    val t = LocalTok.current
    var last by remember { mutableStateOf(ask) }
    if (ask != null) last = ask
    if (ask != null) BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().zIndex(40f)) {
        AnimatedVisibility(ask != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (t.dark) 0.55f else 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose))
        }
        AnimatedVisibility(
            ask != null, modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(160)) + scaleIn(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), initialScale = 0.92f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.96f),
        ) {
            val a = last ?: return@AnimatedVisibility
            Column(
                Modifier.padding(horizontal = 28.dp).widthIn(max = 380.dp).fillMaxWidth().edge(RoundedCornerShape(30.dp), elevation = 24.dp)
                    .clip(RoundedCornerShape(30.dp)).background(t.sheet)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp),
            ) {
                T(a.title, size = 19.sp, weight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                Spacer(Modifier.height(8.dp))
                T(a.body, size = 14.sp, color = t.soft, lineHeight = 20.sp)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Cancel", onClick = { onClose(); a.onCancel?.invoke() }, modifier = Modifier.weight(1f), primary = false, height = 46.dp)
                    PillButton(a.action, onClick = { onClose(); a.go() }, modifier = Modifier.weight(1f), danger = a.danger, height = 46.dp)
                }
            }
        }
    }
}
