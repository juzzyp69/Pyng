package com.jpetrydesign.pyng.ui.screens

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.jpetrydesign.pyng.data.AppPrefs
import com.jpetrydesign.pyng.ui.theme.Tok
import com.jpetrydesign.pyng.ui.theme.hex

/**
 * Today's moving background. The motion is a soft grey light map (black ground, a few slow drifting
 * glows); a gradient map then colors it: black is the ground, mid greys the main color, the brightest
 * spots the highlight. Changing the app color only swaps the three colors, and the color modes just
 * animate them. Android 13 and newer draw it live on the graphics chip; Android 12 gets a still version.
 */
class Ramp(val g: Color, val m: Color, val h: Color) {
    fun mixWith(o: Ramp, f: Float) = Ramp(lerp(g, o.g, f), lerp(m, o.m, f), lerp(h, o.h, f))
}

private const val FLOW_SRC = """
uniform float2 size;
uniform float time;
uniform half4 c0;
uniform half4 c1;
uniform half4 c2;
uniform half4 c3;
uniform float grain;

float blob(float2 p, float2 c, float2 r) {
    float2 d = (p - c) / r;
    return exp(-dot(d, d) * 1.5);
}

half4 main(float2 fc) {
    float2 uv = fc / size.y;
    float ar = size.x / size.y;
    float t = time;
    float v = 0.90 * blob(uv, float2(0.05 * ar + 0.10 * sin(t * 0.33), 0.06 + 0.06 * cos(t * 0.27)), float2(0.50, 0.30));
    v += 0.62 * blob(uv, float2(0.98 * ar + 0.10 * cos(t * 0.29), 0.47 + 0.07 * sin(t * 0.23)), float2(0.42, 0.28));
    v += 0.78 * blob(uv, float2(0.05 * ar + 0.12 * sin(t * 0.21 + 1.0), 0.80 + 0.06 * cos(t * 0.31)), float2(0.46, 0.24));
    v += 0.50 * blob(uv, float2(0.75 * ar + 0.10 * sin(t * 0.37 + 2.0), 1.02 + 0.05 * cos(t * 0.19)), float2(0.38, 0.20));
    v += 0.70 * blob(uv, float2(0.42 * ar + 0.18 * sin(t * 0.41 + 0.5), 0.40 + 0.10 * cos(t * 0.35 + 1.2)), float2(0.36, 0.22));
    v = clamp(v * 0.92, 0.0, 1.0);
    v = v * v * (3.0 - 2.0 * v);
    float x = v * 3.0;
    half4 col = x < 1.0 ? mix(c0, c1, x) : (x < 2.0 ? mix(c1, c2, x - 1.0) : mix(c2, c3, x - 2.0));
    float n = fract(sin(dot(fc, float2(12.9898, 78.233))) * 43758.5453);
    col.rgb += half3((n - 0.5) * grain);
    return half4(col.rgb, 1.0);
}
"""

private fun hsv(c: Color): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) }
private fun fromHsv(h: Float, s: Float, v: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))))
private fun hueShift(c: Color, deg: Float): Color { val x = hsv(c); return fromHsv(x[0] + deg, x[1], x[2]) }

val SeaGlass = hex("#8ED7C6")

/**
 * Shades of one color, starting from [ground] so Today sits on the same background as the rest of the app
 * (your navy stays navy). Your own color for Today gets a ground tinted from that color instead.
 */
fun rampOf(c: Color, dark: Boolean, ground: Color? = null): Ramp {
    val g = ground ?: if (dark) lerp(Color.Black, c, 0.10f) else lerp(Color.White, c, 0.08f)
    return if (dark) Ramp(g, lerp(g, c, 0.62f), lerp(c, Color.White, 0.22f))
    else Ramp(g, lerp(g, c, 0.42f), lerp(c, Color.White, 0.12f))
}

/** Today's background mode, with the older names folded in. */
fun todayMode(p: AppPrefs): String = when (val m = p.opt("todayBg")) { "Shifting", "Time of day", "Photo" -> m; else -> "Color" }

/** The one or two colors Today is built from: your app's, or the ones you picked for Today. */
fun todayColors(p: AppPrefs, t: Tok): Pair<Color, Color?> {
    if (p.on("todayMatch")) {
        val a = hsv(t.p); val b = hsv(t.s)
        val d = kotlin.math.abs(((a[0] - b[0] + 540f) % 360f) - 180f)
        return t.p to (if (d > 25f && b[1] > 0.2f) t.s else null)
    }
    val a = runCatching { hex(p.opt("todayColor")) }.getOrDefault(t.p)
    val b = p.opt("todayColor2").takeIf { it.isNotEmpty() }?.let { runCatching { hex(it) }.getOrNull() }
    return a to b
}

private val TIME_L = listOf(
    Ramp(hex("#FBF1EC"), hex("#F7B9A0"), hex("#E88AA5")), // morning
    Ramp(hex("#EDF3FB"), hex("#9CC8F2"), hex("#4F86F0")), // midday
    Ramp(hex("#F4EEF8"), hex("#C9A2E8"), hex("#F08A6E")), // evening
    Ramp(hex("#E9ECF6"), hex("#8E9BD8"), hex("#3B4FB8")), // night
)
private val TIME_D = listOf(
    Ramp(hex("#0B0508"), hex("#8A3A4A"), hex("#F4A07E")),
    Ramp(hex("#03060D"), hex("#1E5FD8"), hex("#7FC4F0")),
    Ramp(hex("#08040C"), hex("#5A2A9A"), hex("#F07C5C")),
    Ramp(hex("#020309"), hex("#151F66"), hex("#5468D8")),
)

/** Morning 5–10, midday 10–17, evening 17–21, night after; each eases into the next over its last hour. */
private fun timeRamp(dark: Boolean, nowMs: Long): Ramp {
    val list = if (dark) TIME_D else TIME_L
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val h = cal.get(java.util.Calendar.HOUR_OF_DAY) + cal.get(java.util.Calendar.MINUTE) / 60f
    val starts = floatArrayOf(5f, 10f, 17f, 21f)
    val i = when { h >= 21f || h < 5f -> 3; h >= 17f -> 2; h >= 10f -> 1; else -> 0 }
    val next = starts[(i + 1) % 4]
    val left = ((next - h) + 24f) % 24f
    return if (left < 1f) list[i].mixWith(list[(i + 1) % 4], 1f - left) else list[i]
}

/** The three colors for this moment. [sec] is the running clock, so two colors and Shifting drift slowly. */
fun todayRamp(mode: String, p: AppPrefs, t: Tok, sec: Float): Ramp {
    val (a, b) = todayColors(p, t)
    val dark = t.dark
    val ground = if (p.on("todayMatch")) t.bg else null
    fun wave(period: Float) = (0.5f - 0.5f * kotlin.math.cos(sec / period * 2f * Math.PI.toFloat()))
    return when (mode) {
        "Shifting" -> {
            // Your color, then its neighbors: a little warmer, then further round, then the cool side, and back.
            val stops = floatArrayOf(0f, 40f, 105f, -60f)
            val k = (sec / 7.5f) % 4f
            val i = k.toInt(); val f = k - i
            val ease = f * f * (3f - 2f * f)
            rampOf(hueShift(a, stops[i]), dark, ground).mixWith(rampOf(hueShift(a, stops[(i + 1) % 4]), dark, ground), ease)
        }
        "Time of day" -> timeRamp(dark, System.currentTimeMillis())
        else -> if (b == null) rampOf(a, dark, ground) else {
            // Two colors take turns: one fills the soft middle while the other lights the brightest spots.
            val ra = rampOf(a, dark, ground); val rb = rampOf(b, dark, ground)
            Ramp(ra.g, rb.m, ra.h).mixWith(Ramp(ra.g, ra.m, rb.h), wave(14f))
        }
    }
}

/** The live shader (Android 13 and newer only). */
@androidx.annotation.RequiresApi(33)
private class FlowShader {
    val shader = RuntimeShader(FLOW_SRC)
    val brush = ShaderBrush(shader)
    fun set(w: Float, h: Float, time: Float, r: Ramp, c1: Color, grain: Float) {
        shader.setFloatUniform("size", w, h)
        shader.setFloatUniform("time", time)
        fun c(n: String, x: Color) = shader.setFloatUniform(n, x.red, x.green, x.blue, 1f)
        c("c0", r.g); c("c1", c1); c("c2", r.m); c("c3", r.h)
        shader.setFloatUniform("grain", grain)
    }
}

/** A tile of fine noise, drawn over everything at low strength so the color reads as print, not plastic. */
private var grainTile: ImageBitmap? = null
fun grainBitmap(): ImageBitmap = grainTile ?: run {
    val n = 160
    val r = java.util.Random(7)
    val px = IntArray(n * n) { val v = 96 + r.nextInt(64); android.graphics.Color.argb(255, v, v, v) }
    android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap().also { grainTile = it }
}

fun DrawScope.grain(alpha: Float) {
    drawRect(ShaderBrush(ImageShader(grainBitmap(), TileMode.Repeated, TileMode.Repeated)), alpha = alpha, blendMode = BlendMode.Softlight)
}

/**
 * The live background. [move] lets it drift; with motion off it holds one calm frame. Duotone and Shifting
 * still change color over time when the shapes are still, slowly enough that it reads as a mood, not motion.
 */
@Composable
fun FlowBackground(mode: String, p: AppPrefs, t: Tok, move: Boolean, modifier: Modifier = Modifier, still: Float = 3f) {
    var sec by remember { mutableFloatStateOf(still) }
    LaunchedEffect(move, mode) {
        if (!move) return@LaunchedEffect
        // The drift is slow, so 30 updates a second looks the same as 120 and is far easier on the battery.
        val start = withFrameMillis { it } - (sec * 1000f).toLong()
        var last = 0L
        while (true) withFrameMillis { now -> if (now - last >= 33L) { last = now; sec = (now - start) / 1000f } }
    }
    val fs: Any? = remember { if (Build.VERSION.SDK_INT >= 33) FlowShader() else null }
    Canvas(modifier.fillMaxSize()) {
        val r = todayRamp(mode, p, t, sec)
        val c1 = lerp(r.g, r.m, if (t.dark) 0.10f else 0.30f)
        if (Build.VERSION.SDK_INT >= 33 && fs is FlowShader) {
            fs.set(size.width, size.height, if (move) sec else still, r, c1, if (t.dark) 0.05f else 0.04f)
            drawRect(fs.brush)
        } else {
            // Android 12: the same picture as a few soft glows, held still.
            drawRect(r.g)
            val w = size.width; val h = size.height
            fun glow(x: Float, y: Float, rad: Float, c: Color, a: Float) =
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), c.copy(alpha = 0f)), Offset(x, y), rad), rad, Offset(x, y))
            glow(0.05f * w, 0.06f * h, 0.55f * h, r.m, 0.95f)
            glow(w, 0.47f * h, 0.42f * h, r.m, 0.7f)
            glow(0.42f * w, 0.40f * h, 0.30f * h, r.h, 0.8f)
            glow(0.05f * w, 0.80f * h, 0.45f * h, r.m, 0.85f)
            glow(0.75f * w, 1.02f * h, 0.36f * h, r.h, 0.6f)
            grain(if (t.dark) 0.35f else 0.28f)
        }
    }
}
