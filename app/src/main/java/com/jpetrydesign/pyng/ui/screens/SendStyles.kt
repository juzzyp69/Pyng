package com.jpetrydesign.pyng.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import com.jpetrydesign.pyng.ui.theme.Tok
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Every send style runs on the same base:
 *  - Motion is worked out in fixed 1/240 s steps, so it looks the same at 60, 90, 120 or 144 Hz,
 *    and a slow frame never speeds it up or slows it down.
 *  - The flying shape lands exactly on the real bubble's spot and corners, then the real bubble takes
 *    over in the same frame and does the landing bounce itself, so there's only ever one bubble.
 *  - Shapes are plain paths (no blur tricks), so they're crisp and work on every Android version.
 * Only the shape and motion differ between styles.
 */

object SendStyles {
    // Five classic, five liquid.
    val classic = listOf("Jelly", "Pop", "Swoosh", "Taffy", "Shimmer")
    val liquid = listOf("Rise", "Honey", "Droplet", "Splash", "Ink")
    fun of(s: String): String = if (s in classic || s in liquid) s else "Jelly"
    val about = mapOf(
        "Jelly" to "Glides up and wobbles", "Pop" to "Pops into place", "Swoosh" to "Sweeps in from the side",
        "Taffy" to "Stretches, then snaps up", "Shimmer" to "Quiet glide, soft light",
        "Rise" to "Lifts out on a gooey neck", "Honey" to "Thick, slow and stretchy", "Droplet" to "A drop that spreads out",
        "Splash" to "Soft edges, little drops", "Ink" to "Floods in from the send button",
    )
}

/** A spring described by how long it takes to respond and how much it bounces. */
internal class FxSpring(start: Float, response: Float, damping: Float) {
    var v = start
    var to = start
    var vel = 0f
    private var k = 0f
    private var c = 0f
    init { tune(response, damping) }
    fun tune(response: Float, damping: Float) { val w = (2.0 * PI / response).toFloat(); k = w * w; c = 2f * damping * w }
    fun step(dt: Float) { val a = -k * (v - to) - c * vel; vel += a * dt; v += vel * dt }
    fun still(eps: Float) = abs(v - to) < eps && abs(vel) < eps * 20f
}

internal fun easeOut(x: Float): Float { val u = 1f - x.coerceIn(0f, 1f); return 1f - u * u * u }
internal fun smooth(x: Float): Float { val y = x.coerceIn(0f, 1f); return y * y * (3f - 2f * y) }
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

internal class Look(val t: Tok, val dry: TextLayoutResult, val wet: () -> TextLayoutResult?, val padL: Float, val padT: Float) {
    val fieldSolid: Color = t.field.compositeOver(t.bg)
}

/** One send's animation. The layer steps it, draws it, and copies its real-bubble values onto the bubble. */
internal abstract class Flight(val run: MeltRun, val d: Float, val corner: Float) {
    val F = run.field
    var time = 0f
    /** The real bubble is showing (and the flying shape is gone). */
    var showReal = false
    var done = false
    var realSX = 1f; var realSY = 1f; var realTX = 0f; var realTY = 0f; var realRot = 0f
    /** Set by the layer: how wide the screen is. */
    var screenW = 0f
    open val needsBubble = true
    /** Blur for the whole flying layer (Splash), in px. Only used where Android supports it. */
    open val blur = 0f
    open val maxTime = 1.8f
    var lastB: Rect? = null
    abstract fun step(dt: Float, t: Float, B: Rect)
    abstract fun draw(s: DrawScope, k: Look)

    protected fun bubblePath(x: Float, y: Float, w: Float, h: Float, r: Float): Path {
        val rr = min(r, min(w, h) / 2f)
        return Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(rr))) }
    }
    protected fun DrawScope.dryText(k: Look, alpha: Float, at: Offset = run.textBox.topLeft) {
        if (alpha > 0.01f) drawText(k.dry, color = k.t.ink, topLeft = at, alpha = alpha)
    }
    /** Before the first frame of motion: your words stay right where you typed them, so nothing blinks. */
    fun drawWaiting(s: DrawScope, k: Look) = with(s) { dryText(k, 1f) }
    protected fun DrawScope.wetText(k: Look, path: Path, at: Offset, alpha: Float) {
        val wet = k.wet() ?: return
        if (alpha > 0.01f) clipPath(path) { drawText(wet, color = k.t.outInk, topLeft = at, alpha = alpha) }
    }
}

internal fun flightFor(style: String, run: MeltRun, d: Float, corner: Float): Flight = when (style) {
    "Pop" -> PopFlight(run, d, corner)
    "Swoosh" -> SwooshFlight(run, d, corner)
    "Taffy" -> TaffyFlight(run, d, corner)
    "Shimmer" -> GlideFlight(run, d, corner, GlideFlight.Kind.Shimmer)
    "Splash" -> GlideFlight(run, d, corner, GlideFlight.Kind.Splash)
    "Rise" -> RiseFlight(run, d, corner, honey = false)
    "Honey" -> RiseFlight(run, d, corner, honey = true)
    "Droplet" -> DropletFlight(run, d, corner)
    "Ink" -> InkFlight(run, d, corner)
    else -> GlideFlight(run, d, corner, GlideFlight.Kind.Jelly)
}

// ---------- Jelly, Splash, Shimmer: the box glides up into the bubble ----------

internal class GlideFlight(run: MeltRun, d: Float, corner: Float, val kind: Kind) : Flight(run, d, corner) {
    enum class Kind { Jelly, Splash, Shimmer }
    private val L = FxSpring(F.left, 0.24f, 0.95f)
    private val R = FxSpring(F.right, 0.34f, 0.92f)
    private val T = FxSpring(F.top, 0.34f, 0.9f)
    private val H = FxSpring(F.height, 0.28f, 0.95f)
    private val SX = FxSpring(1f, 0.3f, 0.42f)
    private val SY = FxSpring(1f, 0.3f, 0.42f)
    private var sx = 1f; private var sy = 1f
    private var landT = 0f
    private class Drop(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float)
    private val drops = ArrayList<Drop>()
    private val goo = Goo()
    // The tail's end, trailing behind the body while Splash flies.
    private val TY = FxSpring(F.center.y, 0.16f, 1f)
    // Jelly keeps wobbling a few times after it lands; the others settle quicker.
    init { if (kind == Kind.Jelly) { SX.tune(0.36f, 0.24f); SY.tune(0.36f, 0.24f) } else if (kind == Kind.Splash) { SX.tune(0.32f, 0.34f); SY.tune(0.32f, 0.34f) } }

    override fun step(dt: Float, t: Float, B: Rect) {
        time = t; lastB = B
        L.to = B.left; R.to = B.right; T.to = B.top; H.to = B.height
        if (!showReal) {
            L.step(dt); R.step(dt); T.step(dt); H.step(dt)
            TY.to = T.v + H.v / 2f; TY.step(dt)
            // Stretched tall while it's moving fast, like something soft being pulled up.
            if (kind != Kind.Shimmer) { val v = min(if (kind == Kind.Jelly) 0.16f else 0.1f, abs(T.vel) / (6000f * d)); sy = 1f + v; sx = 1f - v * 0.55f }
            val near = 2.5f * d
            if (t > 0.12f && abs(T.v - T.to) < near && abs(L.v - L.to) < near && abs(R.v - R.to) < near && abs(H.v - H.to) < near) {
                showReal = true; landT = t
                // It lands carrying its stretch: tall and thin snaps to wide and short, then wobbles out.
                when (kind) {
                    Kind.Shimmer -> { SX.vel = 0.45f; SY.vel = 0.45f }
                    Kind.Jelly -> { SX.v = sx; SY.v = sy; SX.vel = 2.6f; SY.vel = -2.6f }
                    Kind.Splash -> { SX.v = sx; SY.v = sy; SX.vel = 1.8f; SY.vel = -1.8f }
                }
                if (kind == Kind.Splash) for (i in 0 until 8) {
                    val ang = -PI.toFloat() * (0.08f + 0.84f * i / 7f) + (if (i % 2 == 1) 0.1f else -0.08f)
                    val sp = (210f + (i * 41 % 110)) * d
                    drops += Drop(B.left + B.width * (0.1f + 0.8f * i / 7f), B.top + (if (i % 2 == 1) 3f * d else B.height * 0.25f), cos(ang) * sp * 0.7f, sin(ang) * sp, (2.6f + (i % 3) * 0.9f) * d)
                }
            }
        } else {
            SX.step(dt); SY.step(dt)
            drops.forEach { it.vy += 900f * d * dt; it.x += it.vx * dt; it.y += it.vy * dt }
            realSX = SX.v; realSY = SY.v
            val extra = when (kind) { Kind.Splash -> 0.45f; Kind.Shimmer -> 0.55f; else -> 0f }
            done = SX.still(0.002f) && SY.still(0.002f) && t - landT > extra
        }
    }

    override fun draw(s: DrawScope, k: Look): Unit = with(s) {
        if (!showReal) {
            val top = T.v; val w = max(1f, R.v - L.v); val h = max(1f, H.v)
            val prog = ((F.top - top) / max(1f, F.top - (lastB?.top ?: F.top - 1f))).coerceIn(0f, 1f)
            val r = mix(24f * d, corner * d, smooth(prog))
            val tint = easeOut(time / 0.13f)
            val path = bubblePath(L.v, top, w, h, r)
            withTransform({ scale(sx, sy, Offset(L.v + w / 2f, top + h / 2f)) }) {
                val col = lerpColor(k.fieldSolid, k.t.outFlat, tint)
                if (kind == Kind.Splash) {
                    // Splash flies as liquid: a tail drawn out behind it, pulled back in as it slows.
                    goo.clear(); goo.box(Rect(L.v, top, L.v + w, top + h), r)
                    val cx = L.v + w / 2f
                    if (TY.v - (top + h / 2f) > 2f * d) goo.cap(Offset(cx, top + h / 2f), Offset(cx, TY.v), h * 0.3f, 1.5f * d)
                    goo.draw(this, col, 10f * d)
                } else drawPath(path, col)
                val tx = L.v + mix(run.textBox.left - F.left, k.padL, smooth(prog))
                val ty = top + mix(run.textBox.top - F.top, k.padT, smooth(prog))
                dryText(k, 1f - easeOut(time / 0.1f), Offset(tx, ty))
                wetText(k, path, Offset(tx, ty), easeOut((time - 0.02f) / 0.12f))
            }
        } else {
            val B = lastB ?: return@with
            // Drops thrown off as it lands: each one a teardrop, its tail pointing back the way it came.
            val age = (time - landT) / 0.5f
            if (drops.isNotEmpty() && age < 1f) {
                goo.clear()
                drops.forEach { dr ->
                    val r = dr.r * (1f - age * 0.5f)
                    goo.cap(Offset(dr.x, dr.y), Offset(dr.x - dr.vx * 0.028f, dr.y - dr.vy * 0.028f), r, r * 0.25f)
                }
                goo.draw(this, k.t.outFlat.copy(alpha = k.t.outFlat.alpha * (1f - age * age)), 3f * d)
            }
            if (kind == Kind.Shimmer) {
                val sw = (time - landT) / 0.5f
                if (sw in 0f..1f) clipPath(bubblePath(B.left, B.top, B.width, B.height, corner * d)) {
                    val x = mix(B.left - 60f * d, B.right + 60f * d, easeOut(sw))
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), Color.Transparent), x - 40f * d, x + 40f * d), Offset(B.left, B.top), Size(B.width, B.height))
                }
            }
        }
    }
}

// ---------- Pop and Swoosh: the real bubble does all the moving ----------

internal class PopFlight(run: MeltRun, d: Float, corner: Float) : Flight(run, d, corner) {
    private val S = FxSpring(0.2f, 0.3f, 0.48f).apply { to = 1f }
    override val needsBubble = false
    init { showReal = true; realSX = 0.2f; realSY = 0.2f }
    override fun step(dt: Float, t: Float, B: Rect) {
        time = t; S.step(dt); realSX = max(0f, S.v); realSY = max(0f, S.v)
        done = t > 0.15f && S.still(0.002f)
    }
    override fun draw(s: DrawScope, k: Look): Unit = with(s) { dryText(k, 1f - easeOut(time / 0.1f)) }
}

internal class SwooshFlight(run: MeltRun, d: Float, corner: Float) : Flight(run, d, corner) {
    private var X: FxSpring? = null
    private val Y = FxSpring(40f * d, 0.42f, 0.72f).apply { to = 0f }
    private val Rr = FxSpring(7f, 0.42f, 0.55f).apply { to = 0f }
    private val SX = FxSpring(1f, 0.3f, 0.45f)
    private var landed = false
    init { realTX = 10000f }
    override fun step(dt: Float, t: Float, B: Rect) {
        time = t
        val x = X ?: FxSpring(max(screenW, B.right) - B.left + 20f * d, 0.38f, 0.8f).apply { to = 0f }.also { X = it }
        showReal = true
        x.step(dt); Y.step(dt); Rr.step(dt)
        if (!landed && x.v < 1.5f * d) { landed = true; SX.vel = -0.5f }
        if (landed) SX.step(dt)
        realTX = x.v; realTY = Y.v; realRot = Rr.v; realSX = SX.v
        done = landed && x.still(0.3f * d) && Y.still(0.3f * d) && Rr.still(0.05f) && SX.still(0.002f)
    }
    override fun draw(s: DrawScope, k: Look): Unit = with(s) { dryText(k, 1f - easeOut(time / 0.1f)) }
}

// ---------- Taffy: the top leads, the bottom lags, then it snaps up ----------

internal class TaffyFlight(run: MeltRun, d: Float, corner: Float) : Flight(run, d, corner) {
    private val L = FxSpring(F.left, 0.24f, 0.95f)
    private val R = FxSpring(F.right, 0.34f, 0.92f)
    private val T = FxSpring(F.top, 0.34f, 0.9f)
    private val H = FxSpring(F.height, 0.28f, 0.95f)
    private val Bot = FxSpring(F.bottom, 0.5f, 0.62f)
    private val SX = FxSpring(1f, 0.3f, 0.42f)
    private val SY = FxSpring(1f, 0.3f, 0.42f)
    override fun step(dt: Float, t: Float, B: Rect) {
        time = t; lastB = B
        L.to = B.left; R.to = B.right; T.to = B.top; H.to = B.height; Bot.to = B.bottom
        if (!showReal) {
            L.step(dt); R.step(dt); T.step(dt); H.step(dt); Bot.step(dt)
            val near = 2.5f * d
            if (t > 0.12f && abs(T.v - T.to) < near && abs(L.v - L.to) < near && abs(R.v - R.to) < near && abs(H.v - H.to) < near && abs(Bot.v - Bot.to) < near) {
                showReal = true; SX.vel = -0.7f; SY.vel = 1.4f
            }
        } else { SX.step(dt); SY.step(dt); realSX = SX.v; realSY = SY.v; done = SX.still(0.002f) && SY.still(0.002f) }
    }
    override fun draw(s: DrawScope, k: Look): Unit = with(s) {
        if (showReal) return@with
        val top = T.v; val w = max(1f, R.v - L.v); val h = max(1f, H.v)
        val bot = max(top + h, Bot.v); val hh = bot - top
        val waist = min(w * 0.1f, max(0f, hh - h) * 0.22f)
        val prog = ((F.top - top) / max(1f, F.top - (lastB?.top ?: F.top - 1f))).coerceIn(0f, 1f)
        val r = min(h / 2f, mix(24f * d, corner * d, smooth(prog)))
        val x = L.v
        val path = Path().apply {
            moveTo(x + r, top); lineTo(x + w - r, top); quadraticTo(x + w, top, x + w, top + r)
            cubicTo(x + w - waist, top + hh * 0.3f, x + w - waist, top + hh * 0.7f, x + w, bot - r)
            quadraticTo(x + w, bot, x + w - r, bot); lineTo(x + r, bot); quadraticTo(x, bot, x, bot - r)
            cubicTo(x + waist, top + hh * 0.7f, x + waist, top + hh * 0.3f, x, top + r); quadraticTo(x, top, x + r, top); close()
        }
        drawPath(path, lerpColor(k.fieldSolid, k.t.outFlat, easeOut(time / 0.13f)))
        val tx = x + mix(run.textBox.left - F.left, k.padL, smooth(prog))
        val ty = top + mix(run.textBox.top - F.top, k.padT, smooth(prog))
        dryText(k, 1f - easeOut(time / 0.1f), Offset(tx, ty))
        wetText(k, path, Offset(tx, ty), easeOut((time - 0.02f) / 0.12f))
    }
}

// ---------- Rise and Honey: the bubble lifts out of where you typed, on a neck of liquid that thins and lets go ----------

/*
 * All one piece of liquid (see [Goo]): a puddle where your words were, the bubble, and a neck between
 * them that curves up out of the puddle and over into the bubble. The neck keeps its volume, so it's thick
 * while short and thins as it stretches, and the liquid holds the bubble back while they're joined. Once
 * it's thin enough it pinches: the middle goes first, each end draws back into its own side, and the
 * bubble, let go, springs up into place. Honey is thicker and slower, and holds on longer.
 */
internal class RiseFlight(run: MeltRun, d: Float, corner: Float, val honey: Boolean) : Flight(run, d, corner) {
    override val maxTime = if (honey) 2.6f else 2.0f
    private var ready = false
    private lateinit var L: FxSpring; private lateinit var R: FxSpring; private lateinit var T: FxSpring; private lateinit var H: FxSpring
    private val SX = if (honey) FxSpring(1f, 0.46f, 0.3f) else FxSpring(1f, 0.34f, 0.3f)
    private val SY = if (honey) FxSpring(1f, 0.46f, 0.3f) else FxSpring(1f, 0.34f, 0.3f)
    private val hold = if (honey) 1.35f else 1.0f      // how slowly it lifts while the liquid holds on
    private val free = if (honey) 0.5f else 0.42f      // how quickly it springs into place once let go
    private val pinch = (if (honey) 2.6f else 1.9f) * d // the neck lets go once it's this thin
    private val at = if (honey) 0.62f else 0.5f         // ...which happens about this far up
    private val snapFor = if (honey) 0.3f else 0.2f
    private val reach = (if (honey) 14f else 10f) * d
    private val maxR = (if (honey) 11f else 8f) * d
    // Where the liquid leaves the box, and the puddle's size when it starts.
    private var px0 = 0f; private var pw0 = 0f; private var ph0 = 0f
    private var travel = 1f
    private var volume = 0f
    private var snapT = -1f
    private var leftAtSnap = 1f
    private val goo = Goo()
    private val pts = Array(9) { Offset.Zero }

    private fun start(B: Rect) {
        val bw0 = min(B.width, max(64f * d, min(run.textBox.width + 24f * d, F.width * 0.5f)))
        ph0 = min(B.height, F.height * 0.62f)
        pw0 = bw0
        px0 = min(F.right - bw0 / 2f - 12f * d, run.textBox.left - 10f * d + bw0 / 2f)
        val top0 = F.center.y - ph0 / 2f
        L = FxSpring(px0 - bw0 / 2f, hold * 1.15f, 0.95f)
        R = FxSpring(px0 + bw0 / 2f, hold * 1.1f, 0.95f)
        T = FxSpring(top0, hold, 0.95f)
        H = FxSpring(ph0, hold * 0.7f, 0.9f)
        travel = max(1f, F.top - B.bottom)
        volume = PI.toFloat() * pinch * pinch * at * travel
        ready = true
    }

    /** Lays out the neck along a curve: up out of the puddle, then over into the bubble. Returns its radius. */
    private fun neck(x: Float, w: Float, top: Float, h: Float, rr: Float): Float {
        val inset = min(rr, w / 2f)
        val ax = mix(px0, x + w / 2f, 0.5f).coerceIn(x + inset, x + w - inset)
        val ay = top + h - min(h / 2f, 5f * d)
        val y0 = F.center.y; val y1 = mix(y0, ay, 0.55f)
        var len = 0f
        for (i in 0..8) {
            val q = i / 8f; val a = (1 - q) * (1 - q); val b = 2 * (1 - q) * q; val c = q * q
            pts[i] = Offset(a * px0 + b * px0 + c * ax, a * y0 + b * y1 + c * ay)
            if (i > 0) len += (pts[i] - pts[i - 1]).getDistance()
        }
        // The same liquid spread over a longer neck makes a thinner one.
        return min(maxR, sqrt(volume / (PI.toFloat() * max(len, 1f))))
    }

    private fun cornerAt(top: Float, h: Float, B: Rect): Float {
        val prog = smooth((F.center.y - ph0 / 2f - top) / max(1f, F.center.y - ph0 / 2f - B.top))
        return mix(h / 2f, corner * d, prog)
    }

    override fun step(dt: Float, t: Float, B: Rect) {
        time = t; lastB = B
        if (!ready) start(B)
        if (!showReal) {
            L.to = B.left; R.to = B.right; T.to = B.top; H.to = B.height
            L.step(dt); R.step(dt); T.step(dt); H.step(dt)
            val w = max(1f, R.v - L.v); val h = max(1f, H.v)
            val r = neck(L.v, w, T.v, h, cornerAt(T.v, h, B))
            val gap = F.top - (T.v + h)
            if (snapT < 0f && r <= pinch && gap > 4f * d) letGo(t, gap)
            val near = 2.5f * d
            if (t > 0.15f && abs(T.v - T.to) < near && abs(L.v - L.to) < near && abs(R.v - R.to) < near && abs(H.v - H.to) < near) {
                if (snapT < 0f) letGo(t, gap)
                showReal = true; SX.vel = if (honey) 1.1f else 1.5f; SY.vel = if (honey) -1.4f else -1.8f
            }
        } else {
            SX.step(dt); SY.step(dt)
            realSX = SX.v; realSY = SY.v
            done = SX.still(0.002f) && SY.still(0.002f) && t - snapT > snapFor
        }
    }

    private fun letGo(t: Float, gap: Float) {
        snapT = t
        leftAtSnap = 1f - (gap / (travel * at)).coerceIn(0f, 1f)
        // Let go: it springs up into place.
        L.tune(free * 1.1f, 0.78f); R.tune(free * 1.05f, 0.78f); T.tune(free, 0.78f); H.tune(free * 0.8f, 0.78f)
    }

    override fun draw(s: DrawScope, k: Look): Unit = with(s) {
        val B = lastB ?: return@with
        if (!ready) { dryText(k, 1f); return@with }
        dryText(k, 1f - easeOut(time / 0.1f))
        val x = if (showReal) B.left else L.v
        val w = if (showReal) B.width else max(1f, R.v - L.v)
        val top = if (showReal) B.top else T.v
        val h = if (showReal) B.height else max(1f, H.v)
        val rr = if (showReal) corner * d else cornerAt(top, h, B)
        val sp = if (snapT < 0f) 0f else ((time - snapT) / snapFor).coerceIn(0f, 1f)
        if (showReal && sp >= 1f) return@with
        val r = neck(x, w, top, h, rr)
        goo.clear()
        if (!showReal) goo.box(Rect(x, top, x + w, top + h), rr)
        // The puddle drains as the neck climbs, and is gone once it lets go.
        val gap = F.top - (top + h)
        val left = if (snapT < 0f) 1f - (gap / (travel * at)).coerceIn(0f, 1f) else leftAtSnap * (1f - sp)
        val pw = pw0 * (0.3f + 0.7f * left); val ph = ph0 * left
        if (ph > 0.5f) goo.box(Rect(px0 - pw / 2f, F.center.y - ph / 2f, px0 + pw / 2f, F.center.y + ph / 2f), ph / 2f)
        // The neck pinches from the middle out: the middle goes first, the ends draw back last.
        val cut = (r + reach) / 0.3f * sp * sp
        fun rad(q: Float) = r * (1f + 0.35f * (1f - q)) - cut * (1f - 0.7f * abs(2f * q - 1f))
        for (i in 0 until 8) {
            val ra = rad(i / 8f); val rb = rad((i + 1) / 8f)
            if (ra > -reach || rb > -reach) goo.cap(pts[i], pts[i + 1], ra, rb)
        }
        goo.draw(this, lerpColor(k.fieldSolid, k.t.outFlat, easeOut(time / 0.1f)), reach)
        if (showReal) return@with
        // Your words ride along, sliding into place as it forms.
        val prog = smooth((F.center.y - ph0 / 2f - top) / max(1f, F.center.y - ph0 / 2f - B.top))
        val tx = mix(max(4f * d, run.textBox.left - x), k.padL, prog)
        val ty = mix((h - 20f * d) / 2f, k.padT, prog)
        wetText(k, bubblePath(x, top, w, h, rr), Offset(x + tx, top + ty), easeOut((time - 0.04f) / 0.14f))
    }
}

// ---------- Droplet: shrinks to a drop, flies up with a tail of liquid, then spreads into the bubble ----------

internal class DropletFlight(run: MeltRun, d: Float, corner: Float) : Flight(run, d, corner) {
    private val D = 36f * d
    private var ready = false
    private lateinit var CX: FxSpring; private lateinit var CY: FxSpring; private lateinit var W: FxSpring; private lateinit var H: FxSpring
    // The tail's end trails behind the drop, catching up as it slows.
    private lateinit var TX: FxSpring; private lateinit var TY: FxSpring
    private val SX = FxSpring(1f, 0.34f, 0.28f)
    private val SY = FxSpring(1f, 0.34f, 0.28f)
    private var spread = false
    private val goo = Goo()

    override fun step(dt: Float, t: Float, B: Rect) {
        time = t; lastB = B
        if (!ready) {
            val tw0 = min(F.width - 32f * d, run.textBox.width)
            val seed = min(tw0, 80f * d)
            CX = FxSpring(run.textBox.left + seed / 2f, 0.34f, 0.84f); CY = FxSpring(F.center.y, 0.36f, 0.8f)
            W = FxSpring(max(44f * d, seed + 20f * d), 0.16f, 0.92f); H = FxSpring(F.height * 0.72f, 0.16f, 0.92f)
            W.to = D; H.to = D
            TX = FxSpring(CX.v, 0.2f, 1f); TY = FxSpring(CY.v, 0.2f, 1f)
            ready = true
        }
        if (!showReal) {
            CX.to = B.center.x; CY.to = B.center.y
            if (!spread && abs(CY.v - B.center.y) < (F.center.y - B.center.y) * 0.3f) { spread = true; W.to = B.width; H.to = B.height }
            CX.step(dt); CY.step(dt); W.step(dt); H.step(dt)
            TX.to = CX.v; TY.to = CY.v; TX.step(dt); TY.step(dt)
            val e = 2.5f * d
            if (spread && t > 0.15f && abs(W.v - B.width) < e && abs(H.v - B.height) < e && abs(CX.v - B.center.x) < e && abs(CY.v - B.center.y) < e) {
                showReal = true; SX.vel = 1.8f; SY.vel = -1.8f
            }
        } else { SX.step(dt); SY.step(dt); realSX = SX.v; realSY = SY.v; done = SX.still(0.002f) && SY.still(0.002f) }
    }

    override fun draw(s: DrawScope, k: Look): Unit = with(s) {
        if (!ready) { dryText(k, 1f); return@with }
        dryText(k, 1f - easeOut(time / 0.1f))
        if (showReal) return@with
        val B = lastB ?: return@with
        val w = max(1f, W.v); val h = max(1f, H.v); val x = CX.v - w / 2f; val y = CY.v - h / 2f
        val kk = if (spread) smooth((w - D) / max(1f, B.width - D)) else 0f
        val rr = mix(min(w, h) / 2f, corner * d, kk)
        goo.clear()
        goo.box(Rect(x, y, x + w, y + h), rr)
        // The tail: thick where it leaves the drop, thinning to a point behind it, drawn back in as it lands.
        val tail = hypot(TX.v - CX.v, TY.v - CY.v)
        if (tail > 1f * d) goo.cap(Offset(CX.v, CY.v), Offset(TX.v, TY.v), min(w, h) * 0.34f * min(1f, tail / (10f * d)), 0.8f * d)
        goo.draw(this, lerpColor(k.fieldSolid, k.t.outFlat, easeOut(time / 0.1f)), 9f * d)
        wetText(k, bubblePath(x, y, w, h, rr), Offset(x + k.padL - (B.width - w) / 2f, y + k.padT - (B.height - h) / 2f), kk)
    }
}

// ---------- Ink: a drop shoots from the send button and floods the bubble ----------

internal class InkFlight(run: MeltRun, d: Float, corner: Float) : Flight(run, d, corner) {
    private var X: FxSpring? = null
    private var Y: FxSpring? = null
    private val Rd = FxSpring(7f * d, 0.34f, 0.82f)
    private val SX = FxSpring(1f, 0.3f, 0.45f)
    private val SY = FxSpring(1f, 0.3f, 0.45f)
    private var phase = 0 // 0 flying, 1 filling, 2 landed
    private var landT = 0f
    private val trail = ArrayDeque<Offset>()
    private val goo = Goo()
    override fun step(dt: Float, t: Float, B: Rect) {
        time = t; lastB = B
        val cx = B.center.x; val cy = B.center.y
        val x = X ?: FxSpring(run.button.center.x, 0.2f, 0.85f).also { X = it }
        val y = Y ?: FxSpring(run.button.center.y, 0.2f, 0.85f).also { Y = it; it.vel = -300f * d }
        x.to = cx; y.to = cy
        val diag = hypot(B.width, B.height)
        // From the middle, half the diagonal reaches every corner.
        when (phase) {
            0 -> {
                x.step(dt); y.step(dt)
                trail.addFirst(Offset(x.v, y.v)); while (trail.size > 36) trail.removeLast()
                if (hypot(x.v - cx, y.v - cy) < 4f * d) { phase = 1; Rd.to = diag * 0.6f }
            }
            1 -> { Rd.step(dt); if (Rd.v > diag * 0.55f) { phase = 2; landT = t; showReal = true; SX.vel = 0.35f; SY.vel = 0.35f } }
            else -> { SX.step(dt); SY.step(dt); realSX = SX.v; realSY = SY.v; done = SX.still(0.002f) && SY.still(0.002f) && t - landT > 0.5f }
        }
    }
    override fun draw(s: DrawScope, k: Look): Unit = with(s) {
        val B = lastB ?: return@with
        dryText(k, 1f - easeOut(time / 0.1f))
        val out = k.t.outFlat
        when (phase) {
            0 -> {
                val x = X ?: return@with; val y = Y ?: return@with
                // One stream of ink, thick at the drop and thinning out behind it.
                goo.clear()
                goo.drop(Offset(x.v, y.v), 7.5f * d)
                var prev = Offset(x.v, y.v); var pr = 6.5f * d
                for (i in 3 until trail.size step 3) {
                    val f = 1f - i / trail.size.toFloat()
                    val p = trail.elementAt(i); val r = 6.5f * d * f * f
                    goo.cap(prev, p, pr, r); prev = p; pr = r
                }
                goo.draw(this, out, 6f * d)
            }
            1 -> {
                val body = bubblePath(B.left, B.top, B.width, B.height, corner * d)
                clipPath(body) {
                    val cx = B.center.x; val cy = B.center.y; val r = Rd.v
                    val wave = Path()
                    for (i in 0..48) {
                        val a = i / 48f * 2f * PI.toFloat(); val ww = 1f + 0.05f * sin(a * 6f + time * 18f)
                        val px = cx + cos(a) * r * ww; val py = cy + sin(a) * r * ww
                        if (i == 0) wave.moveTo(px, py) else wave.lineTo(px, py)
                    }
                    wave.close()
                    drawPath(wave, out)
                }
                wetText(k, body, Offset(B.left + k.padL, B.top + k.padT), easeOut((Rd.v / (hypot(B.width, B.height) * 0.55f) - 0.5f) / 0.5f))
            }
            else -> {
                val p = (time - landT) / 0.5f
                if (p < 1f) {
                    val g = (6f + p * 22f) * d
                    drawPath(bubblePath(B.left - g, B.top - g, B.width + g * 2, B.height + g * 2, corner * d + g), out, alpha = (1f - p) * 0.5f, style = Stroke(2f * d))
                }
            }
        }
    }
}

