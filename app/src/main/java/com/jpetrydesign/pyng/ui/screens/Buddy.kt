package com.jpetrydesign.pyng.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.hex
import kotlinx.coroutines.delay

/** The plump bubble from the app icon, on the icon's own 108-unit grid. */
private val BODY: Path by lazy {
    PathParser().parsePathString(
        "M48.00,33.50 L60.00,33.50 A18,18 0 0 1 78.00,51.50 L78.00,53.50 A18,18 0 0 1 60.00,71.50 L48.36,71.50 C45.84,71.50 43.68,71.32 41.88,70.78 " +
            "C39.00,73.60 35.76,75.42 32.88,75.98 C30.72,76.26 29.64,75.00 30.90,73.88 C32.88,72.06 33.60,68.98 33.42,64.66 " +
            "C31.26,61.06 30.00,57.46 30.00,53.50 L30.00,51.50 A18,18 0 0 1 48.00,33.50 Z",
    ).toPath()
}

/**
 * The little character from the app icon, in your app color. Awake it bobs and blinks; asleep it breathes
 * and dreams. Tap it and it laughs.
 */
@Composable
fun Buddy(width: Dp, asleep: Boolean = false, modifier: Modifier = Modifier) {
    if ("buddy" in com.jpetrydesign.pyng.ui.kit.DebugFlags.off) { androidx.compose.foundation.layout.Box(modifier.width(width).aspectRatio(60f / 56f)); return }
    val t = LocalTok.current
    val motion = LocalMotion.current
    val top = lerp(Color.White, t.p, 0.10f); val low = lerp(Color.White, t.p, if (t.dark) 0.58f else 0.42f)
    val ink = lerp(hex("#141B30"), t.p, 0.10f)
    var taps by remember { mutableIntStateOf(0) }
    var laugh by remember { mutableStateOf(false) }
    val hop = remember { Animatable(0f) }
    LaunchedEffect(taps) {
        if (taps == 0) return@LaunchedEffect
        laugh = true
        if (motion) { hop.animateTo(1f, tween(130)); hop.animateTo(0f, spring(0.38f, 380f)) }
        delay(1100); laugh = false
    }
    val tr = rememberInfiniteTransition(label = "buddy")
    val bob = if (motion) tr.animateFloat(0f, 1f, infiniteRepeatable(tween(if (asleep) 3200 else 2400), RepeatMode.Reverse), label = "bob") else null
    val beat = if (motion) tr.animateFloat(0f, 1f, infiniteRepeatable(tween(4600, easing = LinearEasing)), label = "blink") else null
    Canvas(
        modifier.width(width).aspectRatio(60f / 56f)
            .graphicsLayer { translationY = (bob?.value ?: 0f) * -0.05f * size.height - hop.value * 0.14f * size.height; scaleY = 1f + hop.value * 0.06f; scaleX = 1f - hop.value * 0.04f }
            .pointerInput(Unit) { detectTapGestures { taps++ } },
    ) {
        val k = size.width / 60f
        withTransform({ scale(k, k, Offset.Zero); translate(-24f, -28f) }) {
            // A breath of shade under it, then the body, lit from above.
            withTransform({ translate(54f, 74f); scale(24f, 6f, Offset.Zero) }) { drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent), Offset.Zero, 1f), 1f, Offset.Zero) }
            drawPath(BODY, Brush.verticalGradient(listOf(top, low), 33f, 76f))
            clipPath(BODY) { drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f), Color.Transparent), 33.5f, 45f), Offset(28f, 33f), Size(52f, 13f)) }
            // Awake, a quick blink every few seconds.
            val b = beat?.value ?: 0f
            val open = if (b > 0.94f) kotlin.math.abs((b - 0.97f) / 0.03f).coerceIn(0.08f, 1f) else 1f
            face(ink, if (laugh) 2 else if (asleep) 1 else 0, open)
        }
    }
}

/** [mood] 0 awake, 1 asleep, 2 laughing. */
private fun DrawScope.face(ink: Color, mood: Int, open: Float) {
    val line = Stroke(2.05f, cap = StrokeCap.Round)
    listOf(-1, 1).forEach { side ->
        val x = 54f + side * 10.8f
        drawOval(hex("#FF9DB5").copy(alpha = 0.6f), Offset(54f + side * 16.9f - 3.5f, 56.4f), Size(7f, 4.5f))
        if (mood == 0) {
            val h = 3.9f * open
            drawOval(ink, Offset(x - 2.7f, 53.5f - h), Size(5.4f, h * 2f))
            if (open > 0.6f) drawCircle(Color.White.copy(alpha = 0.95f), 0.95f, Offset(x + 1f, 52f))
        } else {
            val d = if (mood == 1) 3.3f else -3.3f
            drawPath(Path().apply { moveTo(x - 3.4f, 53.5f - d * 0.2f); quadraticTo(x, 53.5f - d * 0.2f + d * 1.5f, x + 3.4f, 53.5f - d * 0.2f) }, ink, style = line)
        }
    }
    val y = 57.5f
    if (mood == 2) drawPath(Path().apply { moveTo(50.2f, y); lineTo(57.8f, y); cubicTo(57.8f, y + 6f, 50.2f, y + 6f, 50.2f, y); close() }, ink)
    else drawPath(Path().apply { moveTo(50.4f, y); quadraticTo(54f, y + 4.4f, 57.6f, y) }, ink, style = line)
}
