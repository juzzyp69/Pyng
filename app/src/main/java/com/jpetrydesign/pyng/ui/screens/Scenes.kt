package com.jpetrydesign.pyng.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import com.jpetrydesign.pyng.R
import com.jpetrydesign.pyng.data.AppPrefs
import com.jpetrydesign.pyng.ui.theme.Tok
import com.jpetrydesign.pyng.ui.theme.hex
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Today's scenes: Ocean, Mountain and City, built from circles and soft shapes. Each has four pictures,
 * one for each part of the day. Mountain and City hold still. Ocean moves a little: slow swells roll in,
 * the light on the water shimmers, foam slides up the beach at midday, and faint light falls from above.
 */
val SCENES = listOf("Ocean", "Mountain", "City")
val DAY_PARTS = listOf("Morning", "Midday", "Evening", "Night")

/** Set by the screenshot build to show a given hour. */
object SceneClock { var hour: Int? = null }

/** Morning 5–10, midday 10–17, evening 17–21, night after. */
fun dayPart(now: Long = System.currentTimeMillis()): String {
    val h = SceneClock.hour ?: Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    return when { h >= 21 || h < 5 -> "Night"; h >= 17 -> "Evening"; h >= 10 -> "Midday"; else -> "Morning" }
}

/** The part of the day on show: the clock's, or the one you picked when Follow the time of day is off. */
@Composable
fun rememberPart(p: AppPrefs): String {
    val live by produceState(dayPart()) { while (true) { value = dayPart(); delay(30_000) } }
    return if (p.on("todayClock")) live else p.opt("todayPart").takeIf { it in DAY_PARTS } ?: "Evening"
}

/** The color a scene is washed with, or null to leave it natural. */
fun sceneTint(p: AppPrefs, t: Tok): Color? = when (val v = p.opt("todayTint")) {
    "" -> null
    "app" -> t.p
    else -> runCatching { hex(v) }.getOrNull()
}

/** The base color behind each picture, for the moments and corners where nothing else is drawn. */
fun sceneGround(part: String): Color = when (part) { "Morning" -> hex("#46568C"); "Midday" -> hex("#1C5F9E"); "Evening" -> hex("#35265C"); else -> hex("#080D28") }

/** The pictures, decoded once and kept while Pyng runs. They're small and soft, so they scale up cleanly. */
private object SceneArt {
    private val cache = HashMap<Int, ImageBitmap>()
    fun get(ctx: Context, id: Int): ImageBitmap = cache.getOrPut(id) {
        BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()
    }
}

private fun still(scene: String, part: String): Int = when (scene) {
    "Mountain" -> when (part) { "Morning" -> R.drawable.scene_mountain_morning; "Midday" -> R.drawable.scene_mountain_midday; "Evening" -> R.drawable.scene_mountain_evening; else -> R.drawable.scene_mountain_night }
    "City" -> when (part) { "Morning" -> R.drawable.scene_city_morning; "Midday" -> R.drawable.scene_city_midday; "Evening" -> R.drawable.scene_city_evening; else -> R.drawable.scene_city_night }
    else -> when (part) { "Morning" -> R.drawable.scene_ocean_morning; "Midday" -> R.drawable.scene_ocean_midday; "Evening" -> R.drawable.scene_ocean_evening; else -> R.drawable.scene_ocean_night }
}

private fun frosted(scene: String, part: String): Int = when (scene) {
    "Mountain" -> when (part) { "Morning" -> R.drawable.scene_mountain_morning_frost; "Midday" -> R.drawable.scene_mountain_midday_frost; "Evening" -> R.drawable.scene_mountain_evening_frost; else -> R.drawable.scene_mountain_night_frost }
    "City" -> when (part) { "Morning" -> R.drawable.scene_city_morning_frost; "Midday" -> R.drawable.scene_city_midday_frost; "Evening" -> R.drawable.scene_city_evening_frost; else -> R.drawable.scene_city_night_frost }
    else -> when (part) { "Morning" -> R.drawable.scene_ocean_morning_frost; "Midday" -> R.drawable.scene_ocean_midday_frost; "Evening" -> R.drawable.scene_ocean_evening_frost; else -> R.drawable.scene_ocean_night_frost }
}

/** Every picture is drawn on a 412 × 915 page that fills the screen's width and rests on its bottom edge. */
private const val PW = 412f
private const val PH = 915f

private inline fun DrawScope.page(crossinline draw: DrawScope.() -> Unit) {
    val k = max(size.width / PW, size.height / PH)
    withTransform({ translate((size.width - PW * k) / 2f, size.height - PH * k); scale(k, k, Offset.Zero) }) { draw() }
}

private fun DrawScope.pic(img: ImageBitmap, w: Int = 412, h: Int = 915, alpha: Float = 1f, tint: Color? = null, blend: BlendMode = BlendMode.SrcOver) =
    drawImage(img, dstSize = IntSize(w, h), alpha = alpha.coerceIn(0f, 1f), colorFilter = tint?.let { ColorFilter.tint(it) }, blendMode = blend)

// ---------- the ocean ----------

/** A patch of light on the water: where, how wide and tall, its color and strength. */
private class Glint(val x: Float, val y: Float, val rx: Float, val ry: Float, val c: Color, val a: Float)
private class Sea(val horizon: Float, val lit: Color, val dark: Color, val beam: Color, val beamA: Float, val sun: Float, val glints: List<Glint>)

private val SEAS = mapOf(
    "Morning" to Sea(752f, hex("#FFE6C8"), hex("#3C4A80"), hex("#FFE9CE"), 0.22f, 120f, listOf(
        Glint(120f, 786f, 58f, 13f, hex("#FFE6C4"), 0.8f), Glint(114f, 818f, 40f, 9f, hex("#FFDDB8"), 0.65f))),
    "Evening" to Sea(762f, hex("#FFB88E"), hex("#2C1F4C"), hex("#FFD2A6"), 0.22f, 176f, listOf(
        Glint(176f, 788f, 78f, 11f, hex("#FFD09A"), 0.9f), Glint(168f, 818f, 56f, 8f, hex("#FFB784"), 0.75f), Glint(182f, 846f, 38f, 7f, hex("#FF9C74"), 0.6f))),
    "Night" to Sea(768f, hex("#9FB2F0"), hex("#070C28"), hex("#B9C8FF"), 0.13f, 132f, listOf(
        Glint(132f, 794f, 42f, 8f, hex("#DCE4FF"), 0.8f), Glint(126f, 822f, 30f, 6f, hex("#BFCBF8"), 0.65f), Glint(136f, 848f, 20f, 5f, hex("#A2B2EC"), 0.5f))),
)

/** One soft line of swell across the water, [h] tall, slid sideways by [dx]. The strip repeats, so it never ends. */
private fun DrawScope.swell(strip: ImageBitmap, y: Float, h: Float, dx: Float, a: Float, c: Color) {
    if ("swell" in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) return
    val x = ((dx % PW) + PW) % PW - PW
    withTransform({ translate(x, y - h / 2f); scale(1f, h / 48f, Offset.Zero) }) { pic(strip, 824, 48, a, c) }
}

private fun DrawScope.softSpot(x: Float, y: Float, rx: Float, ry: Float, c: Color, a: Float) {
    if (a < 0.01f || "glints" in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) return
    withTransform({ translate(x, y); scale(rx, ry, Offset.Zero) }) {
        drawRect(Brush.radialGradient(0f to c.copy(alpha = a), 0.45f to c.copy(alpha = a * 0.72f), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f), Offset(-1f, -1f), Size(2f, 2f))
    }
}

/** Light from above: a loose fan of soft rays that sways a degree or two and slowly brightens and fades. */
private fun DrawScope.lightFrom(rays: ImageBitmap, s: Float, c: Color, a: Float) =
    if ("rays" in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) Unit else withTransform({ rotate(sin(s * 0.11f) * 1.7f, Offset(60f, -260f)); translate(-10f, 0f) }) {
        pic(rays, 432, 960, a * (0.72f + 0.28f * sin(s * 0.37f)), c, BlendMode.Screen)
    }

private class OceanArt(ctx: Context, part: String) {
    val base = SceneArt.get(ctx, still("Ocean", part))
    val strip = SceneArt.get(ctx, R.drawable.scene_swell)
    val rays = SceneArt.get(ctx, R.drawable.scene_light)
    val water = when (part) { "Morning" -> R.drawable.scene_ocean_morning_water; "Evening" -> R.drawable.scene_ocean_evening_water; "Night" -> R.drawable.scene_ocean_night_water; else -> null }?.let { SceneArt.get(ctx, it) }
    val beach = if (part == "Midday") listOf(R.drawable.scene_ocean_midday_shallow, R.drawable.scene_ocean_midday_foam, R.drawable.scene_ocean_midday_sand).map { SceneArt.get(ctx, it) } else emptyList()
}

private fun DrawScope.ocean(part: String, art: OceanArt, s: Float) = page {
    pic(art.base)
    val sea = SEAS[part]
    if (sea == null) {
        // Midday, from above: faint swells cross toward the beach, and the foam slides up the sand and back.
        withTransform({ rotate(-35.5f, Offset(206f, 457f)) }) {
            for (i in 0 until 8) {
                val u = (s / 46f + i / 8f) % 1f
                withTransform({ translate(-206f, 0f); scale(2f, 1f, Offset.Zero) }) { swell(art.strip, -260f + u * 900f, 40f, s * 3f * (if (i % 2 == 1) 1 else -1) + i * 90f, sin(PI.toFloat() * u) * 0.20f, hex("#BFE9F2")) }
            }
        }
        val w = sin(s * 0.52f); val w2 = sin(s * 0.52f - 0.9f)
        translate(-30f - w2 * 5f, -30f - w2 * 6f) { pic(art.beach[0], 472, 975) }
        translate(-30f - w * 9f, -30f - w * 10f) { pic(art.beach[1], 472, 975) }
        translate(-30f + w * 2f, -30f + w * 2f) { pic(art.beach[2], 472, 975) }
        lightFrom(art.rays, s, Color.White, 0.20f)
        return@page
    }
    art.water?.let { pic(it) }
    // Swells start thin at the horizon and grow as they come closer: a lit crest with a little shade below it.
    for (i in 0 until 7) {
        val u = (s / 38f + i / 7f) % 1f
        val y = sea.horizon + 5f + (935f - sea.horizon) * u.pow(1.45f)
        val h = 16f + 58f * u
        val a = sin(PI.toFloat() * minOf(1f, u * 1.05f))
        val d = s * (3f + 7f * (i / 7f)) * (if (i % 2 == 1) 1 else -1) + i * 131f
        swell(art.strip, y + h * 0.2f, h, d + 16f, a * 0.34f, sea.dark)
        swell(art.strip, y, h, d, a * 0.30f, sea.lit)
    }
    sea.glints.forEachIndexed { i, g ->
        val q = sin(s * 0.8f + i * 1.7f)
        softSpot(g.x + sin(s * 0.45f + i * 2.1f) * 5f, g.y, g.rx * 1.35f * (1f + 0.10f * q), g.ry * 1.9f, g.c, g.a * (0.82f + 0.18f * q))
    }
    // Tiny sparkles that wink on the water under the sun or moon.
    for (i in 0 until 9) {
        val tw = max(0f, sin(s * (0.7f + i * 0.09f) + i * 2.4f)).pow(3)
        softSpot(sea.sun + (i * 37) % 110 - 55f, sea.horizon + 14f + (i * 53) % 92, 5f + (i % 3) * 2f, 1.8f, hex("#FFFAF0"), 0.55f * tw)
    }
    lightFrom(art.rays, s, sea.beam, sea.beamA)
}

// ---------- grain ----------

private var sceneGrain: ImageBitmap? = null

/** Fine noise as light and dark specks over clear, so it lays straight on top without the phone reading the screen back. */
private fun sceneGrainTile(): ImageBitmap = sceneGrain ?: run {
    val n = 256; val r = java.util.Random(11)
    val px = IntArray(n * n) {
        val g = r.nextGaussian()
        if (g > 0) android.graphics.Color.argb((g * 20).toInt().coerceAtMost(70), 255, 255, 255) else android.graphics.Color.argb((-g * 32).toInt().coerceAtMost(100), 0, 0, 0)
    }
    android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap().also { sceneGrain = it }
}

/** Film grain sized to the screen, so it looks the same on every phone instead of vanishing on sharp ones. */
@Composable
private fun rememberGrain(density: Float): Brush = remember(density) {
    ShaderBrush(ImageShader(sceneGrainTile(), TileMode.Repeated, TileMode.Repeated).apply { setLocalMatrix(Matrix().apply { setScale(density * 0.72f, density * 0.72f) }) })
}

// ---------- the background ----------

/** A running clock in seconds, 24 updates a second: plenty for something this slow, and easy on the battery. */
@Composable
private fun slowClock(run: Boolean): State<Float> {
    val sec = remember { mutableFloatStateOf(6f) }
    LaunchedEffect(run) {
        if (!run) return@LaunchedEffect
        val from = withFrameMillis { it } - (sec.floatValue * 1000f).toLong()
        var last = 0L
        while (true) withFrameMillis { now -> if (now - last >= 41L) { last = now; sec.floatValue = (now - from) / 1000f } }
    }
    return sec
}

/** A filter that washes a picture with one color: each spot keeps how light it was and takes the color's hue. */
private fun washFilter(c: Color): ColorFilter {
    val lum = 0.3f * c.red + 0.59f * c.green + 0.11f * c.blue
    val k = 0.86f; val o = 1f - k
    fun row(self: Int, v: Float) = floatArrayOf(0.3f * k + (if (self == 0) o else 0f), 0.59f * k + (if (self == 1) o else 0f), 0.11f * k + (if (self == 2) o else 0f), 0f, (v - lum) * k * 255f)
    return ColorFilter.colorMatrix(ColorMatrix(row(0, c.red) + row(1, c.green) + row(2, c.blue) + floatArrayOf(0f, 0f, 0f, 1f, 0f)))
}

private fun Modifier.washed(c: Color?): Modifier {
    if (c == null) return this
    val paint = Paint().apply { colorFilter = washFilter(c) }
    return drawWithContent {
        drawIntoCanvas { it.saveLayer(Rect(Offset.Zero, size), paint) }
        drawContent()
        drawIntoCanvas { it.restore() }
    }
}

/** The light veil over a scene that keeps words readable: a little shade in dark mode, a milky wash in light mode. */
private fun veil(dark: Boolean, top: Float, height: Float): Brush {
    val c = if (dark) Color(0xFF0A0A1C) else Color.White
    val a = if (dark) listOf(0.26f, 0.12f, 0.10f) else listOf(0.58f, 0.42f, 0.34f)
    return Brush.verticalGradient(0f to c.copy(alpha = a[0]), 0.45f to c.copy(alpha = a[1]), 1f to c.copy(alpha = a[2]), startY = top, endY = top + height)
}

/**
 * The frosted glass of Today's cards. The scenes are soft to begin with, so instead of blurring the live
 * screen behind every card many times a second, each card shows its own spot of an already-blurred copy.
 * It looks the same and costs next to nothing.
 */
class SceneFrost(val img: ImageBitmap, val tint: ColorFilter?, val dark: Boolean, val screen: Size)

val LocalSceneFrost = androidx.compose.runtime.staticCompositionLocalOf<SceneFrost?> { null }

@Composable
fun rememberSceneFrost(scene: String, part: String, t: Tok, tint: Color?, screen: Size): SceneFrost {
    val ctx = LocalContext.current
    return remember(scene, part, t.dark, tint, screen) { SceneFrost(SceneArt.get(ctx, frosted(scene, part)), tint?.let { washFilter(it) }, t.dark, screen) }
}

/** Fills with the blurred scene exactly as it lies behind this spot on the screen, then [color] over it. */
fun Modifier.sceneFrost(f: SceneFrost, color: Color): Modifier = composed {
    var at by remember { mutableStateOf(Offset.Zero) }
    onGloballyPositioned { at = it.positionInRoot() }.drawBehind {
        val k = max(f.screen.width / PW, f.screen.height / PH)
        if ("frost" !in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) withTransform({ translate((f.screen.width - PW * k) / 2f - at.x, f.screen.height - PH * k - at.y); scale(k * PW / f.img.width, k * PH / f.img.height, Offset.Zero) }) {
            drawImage(f.img, colorFilter = f.tint)
        }
        drawRect(veil(f.dark, -at.y, f.screen.height))
        drawRect(color)
    }
}

/** A scene filling its space. [move] lets the ocean roll; [grain] is off for the small pictures in settings. */
@Composable
fun SceneBackground(scene: String, part: String, t: Tok, tint: Color?, move: Boolean, modifier: Modifier = Modifier, grain: Boolean = true) {
    val ctx = LocalContext.current
    if ("scene" in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) { Box(modifier.fillMaxSize().drawBehind { drawRect(sceneGround(part)) }); return }
    Box(modifier.fillMaxSize().clipToBounds()) {
        // When the part of the day changes, one picture melts into the next.
        Crossfade(scene to part, Modifier.washed(tint), animationSpec = tween(1400), label = "scene") { (sc, pt) ->
            if (sc == "Ocean") {
                val art = remember(pt) { OceanArt(ctx, pt) }
                val s = slowClock(move)
                Canvas(Modifier.fillMaxSize()) { drawRect(sceneGround(pt)); ocean(pt, art, s.value) }
            } else {
                val img = remember(sc, pt) { SceneArt.get(ctx, still(sc, pt)) }
                Canvas(Modifier.fillMaxSize()) { drawRect(sceneGround(pt)); page { pic(img) } }
            }
        }
        val g = rememberGrain(androidx.compose.ui.platform.LocalDensity.current.density)
        Canvas(Modifier.fillMaxSize()) {
            if (grain) {
                drawRect(veil(t.dark, 0f, size.height))
                if ("grain" !in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) drawRect(g)
            }
        }
    }
}
