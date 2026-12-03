package com.jpetrydesign.pyng.ui.screens

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Liquid, drawn as one surface. Every shape (the bubble, the neck, a drop, the trail behind it) is a
 * distance field, and they're joined with a smooth union: wherever two shapes come within reach of each
 * other they swell toward each other and merge, and as they pull apart the bridge between them thins,
 * pinches and lets go on its own, each side drawing back into itself. Nothing is stitched together, so
 * nothing can come apart for a frame. It's the same idea Liquid Glass uses to morph one element into
 * another. Drawn on the GPU, one pixel at a time, only over the area the liquid covers.
 * Android 13 and up; older phones draw the same shapes plainly.
 */
internal class Goo {
    private class Box(val r: Rect, val radius: Float)
    private class Cap(val a: Offset, val b: Offset, val ra: Float, val rb: Float)

    private val boxes = ArrayList<Box>(MAX_BOX)
    private val caps = ArrayList<Cap>(MAX_CAP)

    fun clear() { boxes.clear(); caps.clear() }

    /** A rounded box. */
    fun box(r: Rect, radius: Float) { if (boxes.size < MAX_BOX && r.width > 0.5f && r.height > 0.5f) boxes += Box(r, radius) }

    /**
     * A tapered stroke from [a] (radius [ra]) to [b] (radius [rb]): a neck, a drop's tail, a trail. Strokes
     * join each other as one tube, and the tube joins the boxes like liquid. A radius can go below zero:
     * the stroke is gone but still tugs a little at the shapes near it, which is how a neck fades out of
     * the liquid smoothly instead of vanishing.
     */
    fun cap(a: Offset, b: Offset, ra: Float, rb: Float) { if (caps.size < MAX_CAP) caps += Cap(a, b, ra, rb) }

    /** A round drop. */
    fun drop(c: Offset, r: Float) = cap(c, c, r, r)

    private val shader: Any? = if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(SRC) }.getOrNull() else null
    private val brush: ShaderBrush? = (shader as? android.graphics.Shader)?.let { ShaderBrush(it) }
    private val boxF = FloatArray(MAX_BOX * 4)
    private val radF = FloatArray(MAX_BOX)
    private val capF = FloatArray(MAX_CAP * 4)
    private val caprF = FloatArray(MAX_CAP * 2)

    /** Draws everything added since [clear] as one piece of liquid. [reach] is how far shapes reach for each other. */
    fun draw(s: DrawScope, color: Color, reach: Float) = with(s) {
        if (boxes.isEmpty() && caps.isEmpty()) return@with
        // Only the area the liquid can cover.
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        boxes.forEach { l = min(l, it.r.left); t = min(t, it.r.top); r = max(r, it.r.right); b = max(b, it.r.bottom) }
        caps.forEach { c ->
            val m = max(0f, max(c.ra, c.rb))
            l = min(l, min(c.a.x, c.b.x) - m); t = min(t, min(c.a.y, c.b.y) - m); r = max(r, max(c.a.x, c.b.x) + m); b = max(b, max(c.a.y, c.b.y) + m)
        }
        val pad = reach + 2f
        l -= pad; t -= pad; r += pad; b += pad
        val sh = shader
        if (sh != null && brush != null && Build.VERSION.SDK_INT >= 33) {
            sh as RuntimeShader
            boxF.fill(0f); radF.fill(0f); capF.fill(0f); caprF.fill(0f)
            boxes.forEachIndexed { i, x -> boxF[i * 4] = x.r.left; boxF[i * 4 + 1] = x.r.top; boxF[i * 4 + 2] = x.r.right; boxF[i * 4 + 3] = x.r.bottom; radF[i] = x.radius }
            caps.forEachIndexed { i, c -> capF[i * 4] = c.a.x; capF[i * 4 + 1] = c.a.y; capF[i * 4 + 2] = c.b.x; capF[i * 4 + 3] = c.b.y; caprF[i * 2] = c.ra; caprF[i * 2 + 1] = c.rb }
            sh.setFloatUniform("box", boxF)
            sh.setFloatUniform("rad", radF)
            sh.setFloatUniform("cap", capF)
            sh.setFloatUniform("capr", caprF)
            sh.setFloatUniform("nbox", boxes.size.toFloat())
            sh.setFloatUniform("ncap", caps.size.toFloat())
            sh.setFloatUniform("k", max(0.5f, reach))
            sh.setFloatUniform("aa", 1.2f)
            sh.setFloatUniform("col", color.red, color.green, color.blue, color.alpha)
            drawRect(brush, Offset(l, t), Size(r - l, b - t))
        } else {
            // Older phones: the same shapes, each drawn plainly.
            boxes.forEach { x -> drawPath(Path().apply { addRoundRect(RoundRect(x.r, CornerRadius(min(x.radius, min(x.r.width, x.r.height) / 2f)))) }, color) }
            caps.forEach { c -> if (c.ra > 0.25f || c.rb > 0.25f) drawPath(taper(c.a, c.b, max(0f, c.ra), max(0f, c.rb)), color) }
        }
    }

    private fun taper(a: Offset, b: Offset, ra: Float, rb: Float): Path {
        val len = hypot(b.x - a.x, b.y - a.y)
        val p = Path()
        if (len < 0.5f) { p.addOval(Rect(a, max(ra, rb))); return p }
        val ang = atan2(b.y - a.y, b.x - a.x)
        val nx = -sin(ang); val ny = cos(ang)
        p.moveTo(a.x + nx * ra, a.y + ny * ra)
        p.lineTo(b.x + nx * rb, b.y + ny * rb)
        p.lineTo(b.x - nx * rb, b.y - ny * rb)
        p.lineTo(a.x - nx * ra, a.y - ny * ra)
        p.close()
        p.addOval(Rect(a, ra)); p.addOval(Rect(b, rb))
        return p
    }

    companion object {
        const val MAX_BOX = 3
        const val MAX_CAP = 14
        private const val SRC = """
uniform float4 box[3];
uniform float rad[3];
uniform float nbox;
uniform float4 cap[14];
uniform float2 capr[14];
uniform float ncap;
uniform float k;
uniform float aa;
uniform float4 col;

float sdBox(float2 p, float4 b, float r) {
    float2 c = (b.xy + b.zw) * 0.5;
    float2 h = (b.zw - b.xy) * 0.5;
    r = min(r, min(h.x, h.y));
    float2 q = abs(p - c) - h + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

// A stroke from a to b whose radius runs from ra to rb.
float sdCap(float2 p, float2 a, float2 b, float ra, float rb) {
    float2 pa = p - a;
    float2 ba = b - a;
    float l2 = dot(ba, ba);
    float h = l2 < 0.0001 ? 0.0 : clamp(dot(pa, ba) / l2, 0.0, 1.0);
    return length(pa - ba * h) - mix(ra, rb, h);
}

// Joins two shapes like liquid: within reach k of each other they swell together.
float smin(float a, float b, float k) {
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}

half4 main(float2 p) {
    float d = 100000.0;
    for (int i = 0; i < 3; i++) { if (float(i) < nbox) d = smin(d, sdBox(p, box[i], rad[i]), k); }
    // Strokes make one tube between themselves (no beads where they meet), and the tube joins the boxes like liquid.
    float n = 100000.0;
    for (int i = 0; i < 14; i++) { if (float(i) < ncap) n = min(n, sdCap(p, cap[i].xy, cap[i].zw, capr[i].x, capr[i].y)); }
    d = smin(d, n, k);
    float a = clamp(0.5 - d / aa, 0.0, 1.0) * col.a;
    return half4(half3(col.rgb) * half(a), half(a));
}
"""
    }
}
