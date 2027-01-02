package com.jpetrydesign.pyng.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.jpetrydesign.pyng.R

/** Pyng's own typeface. */
val PyngFont = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

/** Google Sans Flex, the open-source version of the font Google Messages uses (OFL). */
val GoogleSans = FontFamily(
    Font(R.font.google_sans_flex_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_medium, FontWeight.Medium),
    Font(R.font.google_sans_flex_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_flex_bold, FontWeight.Bold),
)

/** Which typeface the app uses: "Google" (default, like Google Messages), "Phone" or "Pyng". Set from Appearance. */
object AppFont {
    var pick by androidx.compose.runtime.mutableStateOf("Google")
}

fun fontFor(pick: String): FontFamily = when (pick) { "Phone" -> FontFamily.Default; "Pyng" -> PyngFont; else -> GoogleSans }

/** The font everything is drawn with, as picked in Appearance. */
val Geist: FontFamily get() = fontFor(AppFont.pick)

/** Every color the UI uses, derived from a palette the same way the prototype does. */
@Immutable
data class Tok(
    val pal: Pal,
    val dark: Boolean,
    val solid: Boolean,
    val p: Color,
    val s: Color,
    val bg: Color,
    val fill: Color,
    val onFill: Color,
    val danger: Color,
    val ink: Color,
    val soft: Color,
    val faint: Color,
    val hair: Color,
    val neutral: Color,
    val neutralInk: Color,
    val tone: Color,
    val glass: Color,
    val glassStrong: Color,
    val sheet: Color,
    val field: Color,
    val card: Color,
    val cardEdge: Color,
    val surface: Color,
    val inBg: Color,
    val inInk: Color,
    val outBg: Brush,
    val outFlat: Color,
    val outInk: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val plusBg: Brush,
    val plusFlat: Color,
    val plusInk: Color,
    val fab: Color,
    val fabP: Color,
    val edgeLine: Color,
    val shadow: Color,
    val shadowP: Color,
    val hdrBg: Color,
    val accent2: Color,
    /** Solid avatar colors for people without a photo: (background, letters), nudged toward the theme. */
    val tones: List<Pair<Color, Color>> = emptyList(),
    /** The two ends of the sent-bubble gradient: the theme's own pair, or gentle shades of its color. */
    val outTop: Color = Color.Unspecified,
    val outBottom: Color = Color.Unspecified,
) {
    /** The same person always gets the same tone. */
    fun toneFor(key: String): Pair<Color, Color> =
        if (tones.isEmpty()) neutral to neutralInk else tones[Math.floorMod(key.hashCode(), tones.size)]
    val dot get() = Brush.linearGradient(listOf(p, pal.plus ?: pal.s))
    fun swatch(): Brush = swatchOf(pal)
}

fun swatchOf(x: Pal): Brush {
    // Gradients show the whole run, deep to light; duotones their two colors side by side.
    if (x.grad != null && x.gradD != null) return Brush.linearGradient(listOf(x.grad.first, x.grad.second, x.gradD.second))
    if (x.inB != null && x.grad == null) return Brush.linearGradient(0f to x.p, 0.5f to x.p, 0.5f to x.pd, 1f to x.pd)
    // A plain solid (on pure white) is just its color.
    if (x.bg == Color.White && x.plus == null) return Brush.linearGradient(listOf(x.p, x.p))
    x.grad?.let { return Brush.linearGradient(listOf(it.first, it.second)) }
    val second = x.plus ?: x.bg ?: x.s
    return Brush.linearGradient(0f to x.p, 0.5f to x.p, 0.5f to second, 1f to second)
}

fun tok(P: Pal, dark: Boolean, solid: Boolean = false, highContrast: Boolean = false, black: Boolean = false): Tok {
    val p = if (dark) P.pd else (P.pt ?: P.p)
    // Dark mode: one scale tinted with the theme's own hue, so the screen, header and sheets sit a few
    // small steps apart instead of a lifted header over a near-black list.
    val bg0 = if (dark) (P.bgd ?: androidx.compose.ui.graphics.lerp(hex("#0B0D12"), (P.grad?.first ?: P.p), 0.08f)) else (P.bg ?: Color.White)
    // A dark background never drifts up into mid-grey: past a point it's taken back down, keeping its tint.
    // Dark mode is a dark grey unless you turn on Pure black.
    val bg = if (!dark) bg0 else if (black) Color.Black else darkEnough(greyEnough(bg0))
    val step1 = Color.White.copy(alpha = 0.055f).compositeOver(bg)
    val step2 = Color.White.copy(alpha = 0.085f).compositeOver(bg)
    val fill = if (dark) P.pd else P.p
    // A theme can run its gradient and accent differently in dark mode.
    val g = if (dark) (P.gradD ?: P.grad) else P.grad
    // Text on your bubbles: picked for contrast, so a deep color in dark mode gets white text, not dark.
    val mid = g?.let { androidx.compose.ui.graphics.lerp(it.first, it.second, 0.5f) } ?: fill
    val onFill = if (dark) inkOn(mid) else (P.onP ?: if (contrast(Color.White, mid) < 2f) hex("#101218") else Color.White)
    val plus = (if (dark) P.plusD else null) ?: P.plus ?: fill
    val plusInkP = (if (dark) P.plusInkD else null) ?: P.plusInk
    val inkD = hex("#F1F2F6"); val inkL = hex("#15171D")
    val outBrush: Brush = g?.let { Brush.linearGradient(listOf(it.first, it.second)) } ?: Brush.linearGradient(listOf(fill, fill))
    val made = Tok(
        pal = P, dark = dark, solid = solid,
        p = p, s = P.s, bg = bg, fill = fill, onFill = onFill,
        danger = if (dark) hex("#FF7A70") else hex("#C8372D"),
        ink = if (dark) inkD else inkL,
        soft = if (dark) inkD.copy(alpha = if (highContrast) 0.84f else 0.66f) else inkL.copy(alpha = if (highContrast) 0.8f else 0.63f),
        faint = if (dark) inkD.copy(alpha = if (highContrast) 0.58f else 0.42f) else inkL.copy(alpha = if (highContrast) 0.55f else 0.4f),
        hair = if (dark) Color.White.copy(alpha = if (highContrast) 0.18f else 0.07f) else inkL.copy(alpha = if (highContrast) 0.18f else 0.07f),
        // Solid, never see-through: a shadow behind an avatar must not show through it.
        neutral = (if (dark) Color.White.copy(alpha = 0.08f) else inkL.copy(alpha = 0.05f)).compositeOver(bg),
        neutralInk = if (dark) inkD.copy(alpha = 0.82f) else inkL.copy(alpha = 0.72f),
        tone = p.a(if (dark) 0x2E else 0x1F).compositeOver(bg),
        glass = if (solid) (if (dark) hex("#22252D") else if (P.bg != null) Color.White else hex("#EEF1F7")) else (if (dark) Color.White.copy(alpha = 0.08f) else p.a(0x14)),
        glassStrong = if (solid) (if (dark) step2 else Color.White) else (if (dark) step2.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.7f)),
        sheet = if (solid) (if (dark) step1 else Color.White) else (if (dark) step1.copy(alpha = 0.97f) else Color.White.copy(alpha = 0.98f)),
        field = if (dark) Color.White.copy(alpha = if (highContrast) 0.16f else 0.09f) else p.a(if (highContrast) 0x26 else 0x14),
        card = if (dark) Color.White.copy(alpha = 0.05f) else p.a(0x0D),
        cardEdge = if (dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.7f),
        surface = if (dark) Color.White.copy(alpha = 0.05f) else inkL.copy(alpha = 0.035f),
        // Received bubbles: the theme's own wash when it has one, soft grey on plain white, a shade of a tinted background.
        inBg = when {
            dark -> P.inBd ?: Color.White.copy(alpha = 0.10f)
            P.inB != null -> P.inB
            P.bg == Color.White -> hex("#EDEEF0")
            P.bg != null -> androidx.compose.ui.graphics.lerp(P.bg, Color.Black, 0.065f)
            else -> androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.lerp(Color.White, p, 0.07f), Color.Black, 0.025f)
        },
        inInk = if (dark) inkD else (P.inInk ?: inkL),
        // Text on your bubbles is picked against the bubble itself (the middle of its gradient), so it stays readable whatever the theme.
        outBg = outBrush, outFlat = fill, outInk = bubbleInk(g?.first ?: androidx.compose.ui.graphics.lerp(fill, Color.White, if (dark) 0.10f else 0.08f), g?.second ?: androidx.compose.ui.graphics.lerp(fill, Color.Black, if (dark) 0.10f else 0.18f)),
        badgeBg = fill.a(0xD9), badgeInk = onFill,
        plusBg = g?.let { Brush.linearGradient(listOf(it.first, it.second)) } ?: Brush.linearGradient(listOf(plus, plus)),
        plusFlat = plus,
        plusInk = plusInkP ?: (if (P.plus != null) Color.White else onFill),
        fab = if (solid) (if (dark) hex("#23262E") else Color.White) else (if (dark) hex("#2E313C").copy(alpha = 0.62f) else Color.White.copy(alpha = 0.74f)),
        fabP = if (solid) plus else plus.a(0xCC),
        edgeLine = if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.8f),
        shadow = if (dark) Color.Black.copy(alpha = 0.22f) else hex("#141E3C").copy(alpha = 0.10f),
        shadowP = if (dark) Color.Black.copy(alpha = 0.22f) else plus.a(0x44),
        hdrBg = if (solid) (if (dark) step1 else Color.White) else (if (dark) step1.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.6f)),
        accent2 = P.plus ?: P.s,
        outTop = g?.first ?: androidx.compose.ui.graphics.lerp(fill, Color.White, if (dark) 0.10f else 0.08f),
        outBottom = g?.second ?: androidx.compose.ui.graphics.lerp(fill, Color.Black, if (dark) 0.10f else 0.18f),
        tones = (if (dark) darkTones else lightTones).map { (b, i) -> androidx.compose.ui.graphics.lerp(b, fill, if (dark) 0.10f else 0.12f) to i },
    )
    return made.readable()
}

/**
 * Makes sure the theme's color can be seen on its own background. In dark mode a deep color (navy on near-black)
 * disappears, so icons, times, dots, badges and buttons switch to whichever of the theme's colors stands out;
 * if none does, the color is brightened (or, in light mode, deepened) just enough, keeping its hue.
 */
fun Tok.readable(): Tok {
    val P = pal
    val want = 3.6f
    val pool = listOfNotNull(p, P.pd, P.p, P.pt, P.plus, P.plusD, P.grad?.first, P.grad?.second, P.gradD?.first, P.gradD?.second, P.s, fill)
    val accent = when {
        contrast(p, bg) >= want -> p
        else -> pool.filter { contrast(it, bg) >= want && saturation(it) >= 0.12f }.maxByOrNull { saturation(it) }
            ?: pool.firstOrNull { contrast(it, bg) >= want }
            ?: shiftUntil(p, bg, want, lighter = dark)
    }
    var t = this
    if (accent != p) t = t.copy(p = accent, tone = accent.a(if (dark) 0x2E else 0x1F).compositeOver(bg))
    // Received bubbles: their text flips to light or dark, whichever reads; if neither quite does, the bubble moves away from it.
    var inSolid = t.inBg.compositeOver(bg)
    if (contrast(t.inInk, inSolid) < 4.5f) {
        val lightInk = hex("#F1F2F6"); val darkInk = hex("#15171D")
        val ink = if (contrast(lightInk, inSolid) >= contrast(darkInk, inSolid)) lightInk else darkInk
        if (contrast(ink, inSolid) < 4.5f) { inSolid = shiftUntil(inSolid, ink, 4.5f, lighter = ink == darkInk); t = t.copy(inBg = inSolid) }
        t = t.copy(inInk = ink)
    }
    // Your bubbles: one text color has to read on both ends of the gradient, so ends that are too far apart are drawn together.
    var top = t.outTop.takeIf { it != Color.Unspecified } ?: fill
    var bottom = t.outBottom.takeIf { it != Color.Unspecified } ?: fill
    // A text color you picked yourself is kept as long as it reads.
    val keep = minOf(contrast(t.outInk, top), contrast(t.outInk, bottom)) >= 3f
    val outInk = if (keep) t.outInk else bubbleInk(top, bottom)
    var n = 0
    while (!keep && n < 12 && minOf(contrast(outInk, top), contrast(outInk, bottom)) < 3f) {
        if (contrast(outInk, top) < contrast(outInk, bottom)) top = androidx.compose.ui.graphics.lerp(top, bottom, 0.15f)
        else bottom = androidx.compose.ui.graphics.lerp(bottom, top, 0.15f)
        if (n >= 6) {
            if (contrast(outInk, top) < 3f) top = shiftUntil(top, outInk, 3f, lighter = outInk != Color.White)
            if (contrast(outInk, bottom) < 3f) bottom = shiftUntil(bottom, outInk, 3f, lighter = outInk != Color.White)
        }
        n++
    }
    if (top != t.outTop || bottom != t.outBottom || outInk != t.outInk) {
        val wasGrad = (if (dark) (P.gradD ?: P.grad) else P.grad) != null
        t = t.copy(outTop = top, outBottom = bottom, outInk = outInk, outBg = Brush.linearGradient(listOf(top, bottom)))
        // The main buttons wear the same gradient, so they get the same fix.
        if (wasGrad) t = t.copy(plusBg = Brush.linearGradient(listOf(top, bottom)), plusInk = outInk)
    }
    // Text on the theme color itself.
    if (contrast(t.onFill, t.fill) < 3f) t = t.copy(onFill = bestInk(t.fill))
    // Badges and the round buttons (new chat, send) need to stand off the background too, with ink that reads on them.
    if (contrast(t.fill, bg) < 1.9f) t = t.copy(badgeBg = accent)
    val badge = t.badgeBg.compositeOver(bg)
    if (contrast(t.badgeInk, badge) < 3f) t = t.copy(badgeInk = bestInk(badge))
    if (contrast(t.plusFlat, bg) < 1.9f) {
        t = t.copy(plusFlat = accent, plusBg = Brush.linearGradient(listOf(accent, accent)), plusInk = bestInk(accent), fabP = if (solid) accent else accent.a(0xCC))
    }
    if (contrast(t.plusInk, t.plusFlat) < 3f && (if (dark) (P.gradD ?: P.grad) else P.grad) == null) t = t.copy(plusInk = bestInk(t.plusFlat))
    return t
}

/** White when it reads, else near-black, else pure black: whichever text color reads on [c]. */
private fun bestInk(c: Color): Color {
    val w = contrast(Color.White, c)
    if (w >= 3.2f || w >= contrast(Color.Black, c)) return Color.White
    val near = hex("#101218")
    return if (contrast(near, c) >= 4.5f) near else Color.Black
}

/** Lowers a dark-mode background, same hue, until it's properly dark (about the darkness of #1C1D22 at most). */
private fun darkEnough(c: Color): Color {
    if (c.luminance() <= 0.012f) return c
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), hsl)
    var out = c
    for (i in 1..30) {
        hsl[2] = (hsl[2] - 0.01f).coerceAtLeast(0f)
        out = Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
        if (out.luminance() <= 0.012f) break
    }
    return out
}

/** Lifts a near-black background to a dark grey (about #18191C), keeping whatever tint it has. */
private fun greyEnough(c: Color): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), hsl)
    if (hsl[2] >= 0.1f) return c
    if (hsl[1] < 0.03f || hsl[2] < 0.01f) return hex("#18191C")
    hsl[2] = 0.1f
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

private fun saturation(c: Color): Float {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), hsl)
    return hsl[1] * (1f - kotlin.math.abs(2f * hsl[2] - 1f)) // how colorful it looks, not just its HSL number
}

/** The same hue, lightened (or darkened) in small steps until it reads on [bg]. */
private fun shiftUntil(c: Color, bg: Color, want: Float, lighter: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), hsl)
    var out = c
    for (i in 1..20) {
        hsl[2] = (hsl[2] + if (lighter) 0.04f else -0.04f).coerceIn(0f, 1f)
        out = Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
        if (contrast(out, bg) >= want) break
    }
    return out
}

// Sage, moss, eucalyptus, honey, sea, clay, heather, stone.
private val lightTones = listOf(
    "#D9E5D6" to "#33502F", "#E4E8CF" to "#4F5A1F", "#CFE3DD" to "#24564B", "#EFE3C8" to "#6A5016",
    "#D6E0E8" to "#2F4C63", "#EEDDD2" to "#7A4430", "#E5DBE6" to "#5A3D5B", "#E1E3DE" to "#41463F",
).map { (b, i) -> hex(b) to hex(i) }
private val darkTones = listOf(
    "#2B3A2A" to "#BCD2B7", "#363A22" to "#D3DBA6", "#1F3833" to "#A9D6CB", "#3D3220" to "#E8CF9A",
    "#22313D" to "#AFC8DC", "#3F2A22" to "#E7BCA6", "#362838" to "#D9BEDB", "#2C2F2B" to "#C9CDC5",
).map { (b, i) -> hex(b) to hex(i) }

/** Wallpaper and glow backgrounds, as layered brushes over the base color. */
fun wallBrushes(name: String, t: Tok): List<Brush> {
    val d = t.dark
    return when (name) {
        "Mist" -> listOf(
            RadialSpec(t.s.a(if (d) 0x4D else 0x4D), 1f, 0f, 0.9f),
            RadialSpec(t.p.a(if (d) 0x3A else 0x1F), 0f, 1f, 0.8f),
        ).map { it.brush() }
        "Dusk" -> listOf(Brush.linearGradient(listOf(t.p.a(if (d) 0x4A else 0x29), t.s.a(if (d) 0x2E else 0x3D))))
        "Aurora" -> listOf(
            RadialSpec(t.s.a(if (d) 0x58 else 0x59), 0.15f, 0.2f, 0.7f),
            RadialSpec(t.p.a(if (d) 0x55 else 0x33), 0.9f, 0.75f, 0.6f),
        ).map { it.brush() }
        "GlowLiquid" -> listOf(
            RadialSpec(t.s.a(if (d) 0x2E else 0x55), 1f, 0f, 0.9f),
            RadialSpec(t.p.a(if (d) 0x33 else 0x2E), 0f, 1f, 0.85f),
            RadialSpec(t.p.a(if (d) 0x1A else 0x1F), 0.15f, 0.25f, 0.55f),
        ).map { it.brush() }
        "Glow" -> listOf(
            RadialSpec(t.s.a(if (d) 0x1A else 0x33), 1f, 0f, 0.8f),
            RadialSpec(t.p.a(if (d) 0x1F else 0x17), 0f, 1f, 0.7f),
        ).map { it.brush() }
        else -> emptyList()
    }
}

/** A radial glow positioned in fractions of the screen; resolved to pixels at draw time. */
data class RadialSpec(val color: Color, val fx: Float, val fy: Float, val fr: Float) {
    fun brush(): Brush = FractionalRadial(color, fx, fy, fr)
}

class FractionalRadial(private val color: Color, private val fx: Float, private val fy: Float, private val fr: Float) : androidx.compose.ui.graphics.ShaderBrush() {
    override fun createShader(size: androidx.compose.ui.geometry.Size): androidx.compose.ui.graphics.Shader {
        val r = maxOf(size.width, size.height) * fr
        return androidx.compose.ui.graphics.RadialGradientShader(
            center = Offset(size.width * fx, size.height * fy), radius = if (r > 0f) r else 1f,
            colors = listOf(color, Color.Transparent),
        )
    }

    override fun equals(other: Any?) = other is FractionalRadial && other.color == color && other.fx == fx && other.fy == fy && other.fr == fr
    override fun hashCode() = color.hashCode() * 31 + fx.hashCode() * 17 + fy.hashCode() * 7 + fr.hashCode()
}

val LocalTok = staticCompositionLocalOf { tok(Palettes.tinted[0], false) }


private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f; val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/** White or near-black, whichever reads better on [c]. Leans white on strong mid-tone colors. */
/** Readable text for a bubble that runs from [top] to [bottom]: judged on both ends, not just the middle. */
fun bubbleInk(top: Color, bottom: Color): Color {
    val dark = hex("#101218")
    val white = minOf(contrast(Color.White, top), contrast(Color.White, bottom))
    val ink = minOf(contrast(dark, top), contrast(dark, bottom))
    return if (white >= 3.2f || white >= ink) Color.White else dark
}

fun inkOn(c: Color): Color {
    val dark = hex("#101218")
    val w = contrast(Color.White, c)
    return if (w >= 3.2f || w >= contrast(dark, c)) Color.White else dark
}

/** Applies the colors picked one by one in "Customize more". */
fun Tok.withCustom(m: Map<String, com.jpetrydesign.pyng.data.Hsl>): Tok {
    if (m.isEmpty()) return this
    var t = this
    m["bg"]?.color()?.let { t = t.copy(bg = it) }
    m["inBg"]?.color()?.let { t = t.copy(inBg = it) }
    m["inInk"]?.color()?.let { t = t.copy(inInk = it) }
    m["outBg"]?.color()?.let {
        // The bubble is drawn from outTop/outBottom, so a picked color has to set those too.
        val top = androidx.compose.ui.graphics.lerp(it, Color.White, if (t.dark) 0.10f else 0.08f)
        val bottom = androidx.compose.ui.graphics.lerp(it, Color.Black, if (t.dark) 0.10f else 0.18f)
        t = t.copy(outBg = Brush.linearGradient(listOf(it, it)), outFlat = it, outTop = top, outBottom = bottom, outInk = bubbleInk(top, bottom))
    }
    m["inBg"]?.color()?.let { if (m["inInk"] == null) t = t.copy(inInk = inkOn(it)) }
    // A picked text color is kept only if it can actually be read on the bubble.
    m["outInk"]?.color()?.let { if (minOf(contrast(it, t.outTop), contrast(it, t.outBottom)) >= 2.5f) t = t.copy(outInk = it) }
    m["accent"]?.color()?.let { t = t.copy(p = it, fill = it, badgeBg = it, plusFlat = it, plusBg = Brush.linearGradient(listOf(it, it))) }
    return t.readable()
}
