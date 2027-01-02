package com.jpetrydesign.pyng.ui.screens

import kotlinx.coroutines.selects.select
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import com.jpetrydesign.pyng.ui.kit.litEdge
import com.jpetrydesign.pyng.ui.kit.Springs

import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.composed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import com.jpetrydesign.pyng.ui.kit.edge
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.withLink
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.data.MediaRef
import com.jpetrydesign.pyng.data.Msg
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.layout.findRootCoordinates
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.shimmerOnce
import com.jpetrydesign.pyng.ui.kit.swipeDir
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Tok
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything a single message row needs from the thread. */
data class RowCtx(
    val t: Tok,
    val group: Boolean,
    val prevSame: Boolean,
    val nextSame: Boolean,
    val fontSize: Float,
    val shape: Pair<Dp, Dp>,
    val info: String?,
    val infoIcon: String,
    val infoInk: Color,
    val selecting: Boolean,
    val selected: Boolean,
    val highlighted: Boolean,
    val quote: Pair<String, String>?,
    val senderName: String?,
    val senderWho: Who?,
    val starred: Boolean,
    val chips: List<Triple<String, String, () -> Unit>>,
    val showPreview: Boolean,
    val tsShift: Float,
    val enterDelay: Int,
    val timeLabel: String,
    val isNew: Boolean,
    val burst: String?,
    val myId: String,
    /** This person's name color in a group chat, picked from the chat's theme. */
    val nameColor: Color? = null,
    /** Photos and videos sent together, drawn as one swipeable strip in this row. */
    val bundle: List<Pair<Msg, MediaRef>>? = null,
    /** The status always shown under your newest message (text, icon, read), and their face for the Face style. */
    val autoStatus: Triple<String, String, Boolean>? = null,
    val statusFace: Who? = null,
    /** Icon and text, Face, Checks (ticks only) or Text (words only). */
    val statusMode: String = "Icon and text",
    /** Why it didn't send, when there's a clearer reason than "Not sent". */
    val failLabel: String? = null,
    /** "Sent as SMS" and the like, for texts that went out (or came in) without RCS in an RCS chat. */
    val kindTag: String? = null,
)

class RowActs(
    val onSide: () -> Unit,
    val onTap: () -> Unit,
    val onDouble: () -> Unit,
    val onLong: () -> Unit,
    val onReply: () -> Unit,
    val onOpenMedia: (MediaRef) -> Unit,
    val onRetry: () -> Unit,
    val onPlaced: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit = {},
    /** For a strip: open, hold or double-tap one photo in it. */
    val onOpenItem: ((Msg, MediaRef) -> Unit)? = null,
    val onLongItem: ((Msg) -> Unit)? = null,
    val onDoubleItem: ((Msg) -> Unit)? = null,
    val onPlacedKey: ((String, androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null,
    /** Tap the reactions under a message to see who reacted. */
    val onReactions: (() -> Unit)? = null,
    /** The little save button beside photos and videos someone sent you. */
    val onSave: (() -> Unit)? = null,
)

fun bubbleShape(me: Boolean, prev: Boolean, next: Boolean, big: Dp, small: Dp): RoundedCornerShape =
    if (me) RoundedCornerShape(topStart = big, topEnd = if (prev) small else big, bottomEnd = if (next) small else big, bottomStart = big)
    else RoundedCornerShape(topStart = if (prev) small else big, topEnd = big, bottomEnd = big, bottomStart = if (next) small else big)

@Composable
fun MessageRow(m: Msg, x: RowCtx, a: RowActs) {
    val t = x.t
    val motion = LocalMotion.current
    val density = LocalDensity.current
    val me = m.fromMe
    val swipe = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val trigger = with(density) { 56.dp.toPx() }
    val maxPx = with(density) { 84.dp.toPx() }
    val animate = motion && (x.isNew || x.enterDelay >= 0)
    val enterA = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enterA.value < 1f) {
            if (!x.isNew && x.enterDelay > 0) delay(x.enterDelay.toLong())
            enterA.animateTo(1f, spring(dampingRatio = Springs.GlideD, stiffness = 600f))
        }
    }
    val shape = bubbleShape(me, x.prevSame, x.nextSame, x.shape.first, x.shape.second)
    val jumbo = if (m.media.isEmpty() && x.quote == null) jumboCount(m.text) else 0
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // Pressing a bubble shrinks it a touch; holding hands it to the menu with a buzz.
    val press = remember { Animatable(1f) }

    // The name, the bubble and its reactions arrive together as one piece.
    Column(Modifier.fillMaxWidth().graphicsLayer {
        val k = enterA.value
        alpha = k.coerceIn(0f, 1f)
        if (k < 1f) {
            translationX = (if (me) 80f else -80f) * (1f - k) * density.density / 2.6f
            val s = 0.94f + 0.06f * k; scaleX = s; scaleY = s
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (me) 1f else 0f, 1f)
        }
    }) {
        if (x.senderName != null) {
            T(x.senderName, size = 12.sp, weight = FontWeight.SemiBold, color = x.nameColor ?: t.soft, modifier = Modifier.padding(start = if (x.group) 46.dp else 14.dp, top = 14.dp))
        }
        Box(
            // Tight within a run from one person, more room when the sender changes.
            Modifier.fillMaxWidth().padding(top = if (x.senderName != null) 4.dp else if (x.prevSame) 3.dp else 12.dp)
                .graphicsLayer { alpha = if (m.status == "OUTGOING_SCHEDULED") 0.7f else 1f }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = a.onSide),
        ) {
            // Reply arrow that appears while swiping a bubble.
            if (swipe.value != 0f) {
                val k = (abs(swipe.value) / trigger).coerceIn(0f, 1f)
                Box(
                    Modifier.align(Alignment.CenterStart).padding(horizontal = 6.dp).size(32.dp)
                        .graphicsLayer { alpha = k; scaleX = k; scaleY = k }.clip(CircleShape).background(t.tone),
                    contentAlignment = Alignment.Center,
                ) { Ico(Icons.reply, t.p, 16.dp, 2.2f) }
            }
            // Like iMessage: dragging the list left slides your own bubbles over; replies stay put.
            Row(Modifier.fillMaxWidth().graphicsLayer { translationX = if (me) x.tsShift else 0f }, verticalAlignment = Alignment.CenterVertically) {
                if (x.selecting) {
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).then(if (x.selected) Modifier.background(t.fill) else Modifier.border(2.dp, t.faint, CircleShape)),
                        contentAlignment = Alignment.Center,
                    ) { if (x.selected) Ico(Icons.check, t.onFill, 13.dp, 3f) }
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = if (me) Alignment.End else Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = if (me) Arrangement.End else Arrangement.Start,
                        modifier = if (x.bundle != null) Modifier.fillMaxWidth() else Modifier.fillMaxWidth(if (x.group && !me) 0.8f else 0.72f).widthIn(max = 420.dp),
                    ) {
                        if (x.group && !me) {
                            val w = x.senderWho
                            val repoB = LocalRepo.current
                            val navB = com.jpetrydesign.pyng.ui.LocalNav.current
                            // Tap their photo to go to your own chat with them.
                            Box(
                                Modifier.size(30.dp).graphicsLayer { alpha = if (x.nextSame) 0f else 1f }
                                    .then(if (!x.nextSame && !x.selecting) Modifier.clip(CircleShape).clickable {
                                        repoB.convs[m.convId]?.people?.firstOrNull { it.id == m.participantId }?.let { openDirect(repoB, navB, scope, it) }
                                    } else Modifier),
                            ) {
                                if (w != null) WhoAvatar(w, 30.dp, 11.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Box(Modifier.weight(1f, fill = false)) {
                            Box(
                                Modifier
                                    .onGloballyPositioned { a.onPlaced(it) }
                                    .offset { IntOffset(swipe.value.roundToInt(), 0) }
                                    .padding(bottom = if (m.reactions.isNotEmpty()) 16.dp else 0.dp)
                                    .then(if (x.highlighted) Modifier.border(3.dp, t.p, shape) else Modifier)
                                    .graphicsLayer { scaleX = press.value; scaleY = press.value }
                                    .pointerInput(m.key, x.selecting) {
                                        detectTapGestures(
                                            onPress = {
                                                val held = scope.launch { delay(90); press.animateTo(0.96f, tween(260)) }
                                                tryAwaitRelease()
                                                held.cancel()
                                                scope.launch { press.animateTo(1f, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) }
                                            },
                                            onTap = { a.onTap() },
                                            onDoubleTap = if (x.selecting) null else ({ a.onDouble() }),
                                            onLongPress = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); a.onLong() },
                                        )
                                    }
                                    .swipeDir(m.key, +1,
                                        onDrag = { d -> scope.launch { swipe.snapTo((swipe.value + d * 0.8f).coerceIn(0f, maxPx)) } },
                                        onEnd = {
                                            if (swipe.value > trigger) a.onReply()
                                            scope.launch { swipe.animateTo(0f, spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) }
                                        },
                                    ),
                            ) {
                                BubbleBody(m, x, shape, jumbo, a)
                            }
                            if (x.burst != null) BurstEmoji(x.burst, Modifier.align(Alignment.Center))
                            if (m.reactions.isNotEmpty()) {
                                val all = m.reactions.sumOf { it.count }
                                val txt = m.reactions.joinToString("") { it.emoji } + if (all > 1) " $all" else ""
                                ReactionPill(txt, t, Modifier.align(if (me) Alignment.BottomStart else Alignment.BottomEnd).padding(horizontal = 8.dp).offset(y = 2.dp), a.onReactions)
                            }
                        }
                        if (!me && a.onSave != null && !x.selecting && !Saves.isGone(androidx.compose.ui.platform.LocalContext.current, m.key) && m.media.any { (it.isImage || it.isVideo) && !Stickers.isSticker(it) }) {
                            Spacer(Modifier.width(8.dp))
                            // Centered beside the photo (nudged up past the reactions when there are some).
                            SaveDot(t, m.key, a.onSave, Modifier.align(Alignment.CenterVertically).padding(bottom = if (m.reactions.isNotEmpty()) 16.dp else 0.dp))
                        }
                    }
                    if (m.failed) {
                        Row(Modifier.padding(top = 5.dp, end = 4.dp).clickable(onClick = a.onRetry), verticalAlignment = Alignment.CenterVertically) {
                            Ico(Icons.warn, t.danger, 14.dp, 2f)
                            Spacer(Modifier.width(5.dp))
                            T(x.failLabel ?: "Not sent · Tap to retry", size = 11.5.sp, weight = FontWeight.SemiBold, color = t.danger)
                        }
                    } else if (x.info == null) {
                        StatusLine(x.autoStatus, x.statusFace, t, x.statusMode)
                    }
                    if (me && m.pending) SlowSend(m, t)
                    if (x.kindTag != null) {
                        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Ico(Icons.message, t.soft, 12.dp, 2f); Spacer(Modifier.width(4.dp))
                            T(x.kindTag, size = 11.sp, weight = FontWeight.Medium, color = t.soft)
                        }
                    }
                    if (!m.failed && x.info != null) {
                        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 5.dp).fadeUp(), verticalAlignment = Alignment.CenterVertically) {
                            Ico(x.infoIcon, x.infoInk, 14.dp, 2.1f)
                            Spacer(Modifier.width(5.dp))
                            T(x.info, size = 11.5.sp, weight = FontWeight.Medium, color = t.soft)
                        }
                    }
                    if (!me && m.text.isNotEmpty() && m.media.isEmpty()) TranslateBlock(m.key, m.text, t, m.convId)
                    if (x.chips.isNotEmpty()) {
                        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            x.chips.forEach { (label, icon, go) ->
                                Row(
                                    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(t.glassStrong)
                                        // A found date gets a quick glint the first time you see it.
                                        .then(if (icon == Icons.cal) Modifier.shimmerOnce(m.key + ":date", t.p) else Modifier)
                                        .clickable(onClick = go).padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Ico(icon, t.p, 14.dp, 2f); Spacer(Modifier.width(6.dp))
                                    T(label, size = 12.5.sp, weight = FontWeight.SemiBold, color = t.p)
                                }
                            }
                        }
                    }
                    if (x.starred) {
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Ico(Icons.star, t.p, 12.dp, 1.5f, fill = t.p); Spacer(Modifier.width(5.dp))
                            T("Starred", size = 11.sp, weight = FontWeight.SemiBold, color = t.p)
                        }
                    }
                }
            }
            // Timestamp slides in from the right edge as the list is dragged left.
            if (x.tsShift < -1f) {
                // Wider when it also says which number the message came from ("3:52 PM · 0142").
                val wide = " · " in x.timeLabel
                val full = with(density) { (if (wide) 116.dp else 76.dp).toPx() }
                T(
                    x.timeLabel, size = 11.sp, weight = FontWeight.SemiBold, color = t.soft,
                    align = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1,
                    modifier = Modifier.align(Alignment.CenterEnd).width(if (wide) 104.dp else 64.dp)
                        .graphicsLayer { translationX = full + x.tsShift; alpha = (-x.tsShift / full).coerceIn(0f, 1f) },
                )
            }
        }
    }
}


@Composable
private fun Modifier.fadeUp(): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(200)) }
    return this.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 10f }
}

@Composable
private fun ReactionPill(text: String, t: Tok, modifier: Modifier, onClick: (() -> Unit)? = null) {
    val k = remember { Animatable(0f) }
    LaunchedEffect(text) { k.snapTo(0f); k.animateTo(1f, spring(dampingRatio = Springs.JellyD, stiffness = Springs.JellyS)) }
    Box(
        modifier.graphicsLayer { scaleX = k.value; scaleY = k.value }
            .shadow(4.dp, RoundedCornerShape(13.dp), clip = false, ambientColor = t.shadow, spotColor = t.shadow)
            .height(26.dp).widthIn(min = 26.dp).clip(RoundedCornerShape(13.dp)).background(if (t.dark) Color(0xFF2A2D36) else Color.White)
            .litEdge(RoundedCornerShape(13.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { T(text, size = 12.5.sp, color = t.ink, maxLines = 1) }
}

@Composable
private fun BurstEmoji(e: String, modifier: Modifier) {
    val k = remember { Animatable(0f) }
    LaunchedEffect(e) { k.animateTo(1f, tween(450, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
    val v = k.value
    Box(modifier.graphicsLayer {
        val s = if (v < 0.3f) 0.2f + v / 0.3f * 1.1f else 1.3f - (v - 0.3f) / 0.7f * 0.3f
        scaleX = s; scaleY = s; alpha = if (v < 0.3f) v / 0.3f else 1f - (v - 0.3f) / 0.7f
        translationY = -v * 60f
    }) { T(e, size = 46.sp) }
}

/** The message as the long-press screen shows it: same bubble, no extras. */
@Composable
fun MenuBubble(m: Msg, x: RowCtx) {
    val shape = bubbleShape(m.fromMe, false, false, x.shape.first, x.shape.second)
    val jumbo = if (m.media.isEmpty() && x.quote == null) jumboCount(m.text) else 0
    BubbleBody(
        m, x.copy(info = null, chips = emptyList(), highlighted = false, selecting = false, burst = null, tsShift = 0f, enterDelay = -1, starred = false),
        shape, jumbo, RowActs({}, {}, {}, {}, {}, { _ -> }, {}),
    )
}

@Composable
private fun BubbleBody(m: Msg, x: RowCtx, shape: RoundedCornerShape, jumbo: Int, a: RowActs) {
    if (x.bundle != null) { MediaStrip(x.bundle, m.fromMe, x, a); return }
    val t = x.t
    val me = m.fromMe
    val gradMode = LocalRepo.current.prefs.state.opt("gradient")
    val bg: Brush = when {
        !me -> Brush.linearGradient(listOf(t.inBg, t.inBg))
        gradMode == "Off" -> Brush.linearGradient(listOf(t.outFlat, t.outFlat))
        else -> Brush.verticalGradient(listOf(t.outTop, t.outBottom))
    }
    // Across the screen: every sent bubble shows its slice of one screen-tall gradient (like iMessage).
    val acrossScreen = me && gradMode == "Across the screen"
    val fg = if (me) t.outInk else t.inInk
    val sub = if (me) fg.copy(alpha = if (fg == Color.White) 0.75f else 0.62f) else t.soft
    val quoteBg = if (me) Color.White.copy(alpha = 0.18f) else t.neutral
    val bold = LocalRepo.current.prefs.state.on("boldText")
    Column(Modifier.graphicsLayer { alpha = if (m.pending && m.media.isNotEmpty()) 0.7f else 1f }, horizontalAlignment = if (me) Alignment.End else Alignment.Start) {
        val gmCtx = androidx.compose.ui.platform.LocalContext.current
        val gmRepo = LocalRepo.current
        val openGm = {
            runCatching {
                gmCtx.startActivity(gmCtx.packageManager.getLaunchIntentForPackage("com.google.android.apps.messaging")!!.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { gmRepo.toast("Google Messages isn't installed on this phone") }
            Unit
        }
        // A picture message the phone is still fetching (or something Pyng can't read yet).
        if (m.media.isEmpty() && (m.fetching || m.unsupported)) when {
            // Google doesn't let a linked app start these downloads, so a tap takes you straight there.
            m.unsupported -> MediaWaiting("Can't show this message yet", "Tap to see it in Google Messages", shape, spinning = false, onTap = openGm)
            m.needsManual -> MediaWaiting("Picture message", "Tap to download it in Google Messages", shape, spinning = false, onTap = openGm)
            m.fetchFailed -> MediaWaiting("Couldn't download", "Tap to try again in Google Messages", shape, spinning = false, onTap = openGm)
            else -> MediaWaiting("Photo on its way", null, shape, spinning = true)
        }
        m.media.forEachIndexed { i, ref ->
            if (i > 0) Spacer(Modifier.height(4.dp))
            if (ref.waiting) MediaWaiting(ref.kindLabel + " on its way", null, shape, spinning = true)
            else MediaView(m, ref, shape, me, fg, sub, bg, a)
        }
        val url = if (x.showPreview && jumbo == 0) detect(m.text).url else null
        // A message that's only a link shows just the card.
        val text = if (url != null && x.quote == null && m.text.trim() == url) "" else m.text
        if (jumbo > 0) {
            T(text, size = listOf(58f, 58f, 48f, 40f)[jumbo].sp, lineHeight = (listOf(58f, 58f, 48f, 40f)[jumbo] * 1.15f).sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
        } else if (text.isNotEmpty() || x.quote != null) {
            if (m.media.isNotEmpty()) Spacer(Modifier.height(4.dp))
            val fx = LocalSendFx.current
            Column(
                Modifier
                    .then(if (fx != null && fx.isTarget(m)) Modifier.onGloballyPositioned { fx.bubble = it } else Modifier)
                    .then(if (fx != null) Modifier.graphicsLayer { alpha = fx.alphaFor(m); scaleX = fx.scaleXFor(m); scaleY = fx.scaleYFor(m); translationX = fx.txFor(m); translationY = fx.tyFor(m); rotationZ = fx.rotFor(m) } else Modifier)
                    .clip(shape)
                    .then(if (acrossScreen) Modifier.screenGradient(t.outTop, t.outBottom) else Modifier.background(bg))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
            ) {
                if (x.quote != null) {
                    Column(Modifier.padding(top = 1.dp, bottom = 7.dp).clip(RoundedCornerShape(12.dp)).background(quoteBg).padding(horizontal = 10.dp, vertical = 6.dp)) {
                        T(x.quote.first, size = 12.5.sp, weight = FontWeight.Bold, color = fg)
                        T(x.quote.second, size = 12.5.sp, color = fg.copy(alpha = 0.8f), maxLines = 1, modifier = Modifier.widthIn(max = 220.dp))
                    }
                }
                if (text.isNotEmpty()) LinkText(text, x.fontSize, fg, if (bold) FontWeight.Medium else FontWeight.Normal)
            }
        }
        if (url != null) {
            Spacer(Modifier.height(4.dp))
            LinkCard(url, me, onLong = a.onLong)
        }
    }
}

// ---------- media ----------

/** Stands in for an attachment that hasn't arrived yet, so the message is never invisible. */
@Composable
private fun MediaWaiting(label: String, note: String?, shape: RoundedCornerShape, spinning: Boolean, onTap: (() -> Unit)? = null) {
    val t = LocalTok.current
    Box(Modifier.size(232.dp, 150.dp).clip(shape).background(t.tone).then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 18.dp)) {
            if (spinning) CircularProgressIndicator(Modifier.size(24.dp), color = t.p, strokeWidth = 2.dp)
            else Ico(Icons.download, t.soft, 24.dp, 2f)
            Spacer(Modifier.height(10.dp))
            T(label, size = 14.sp, weight = FontWeight.Medium, color = t.ink, align = TextAlign.Center)
            if (note != null) T(note, size = 12.sp, color = t.soft, align = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun MediaView(m: Msg, ref: MediaRef, shape: RoundedCornerShape, me: Boolean, fg: Color, sub: Color, bg: Brush, a: RowActs) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val full = ref.localPath.ifEmpty { repo.media[ref.id].orEmpty() }
    val thumb = repo.media[ref.thumbId].orEmpty().ifEmpty { ref.previewPath }
    val auto = remember { repo.autoDownloadAllowed() }
    LaunchedEffect(ref.id, ref.thumbId, repo.connEpoch.intValue) {
        if (ref.localPath.isEmpty()) {
            // The small preview first (it's quick), then the full file.
            if ((ref.isVideo || ref.isImage) && ref.thumbId.isNotEmpty()) repo.ensureMedia(ref, thumb = true)
            // Short videos come down too, so the bubble shows a sharp first frame instead of the blurry preview.
            if ((ref.isImage || ref.isAudio || (ref.isVideo && ref.size in 1..30_000_000L)) && auto) repo.ensureMedia(ref)
        }
    }
    // Only spin while something is actually downloading.
    val busy = repo.mediaBusy[ref.id] == true || (ref.id.isEmpty() && repo.mediaBusy[ref.thumbId] == true)
    val failed = repo.mediaFailed[ref.id] == true && !busy
    val sticker = Stickers.isSticker(ref)
    // Stickers are small: always fetch the real file (the preview Google sends has a black box behind it).
    LaunchedEffect(ref.id, sticker, repo.connEpoch.intValue) { if (sticker && ref.localPath.isEmpty() && full.isEmpty()) repo.ensureMedia(ref) }
    LaunchedEffect(ref.id, full) { if (full.isNotEmpty()) Stickers.check(ref, full) }
    when {
        sticker -> {
            // Whole, see-through, no box and no rounded corners cutting into it.
            val ratio = if (ref.w > 0 && ref.h > 0) ref.h.toFloat() / ref.w else 1f
            val w = (if (ratio > 1f) 176f / ratio else 176f).dp
            val h = (if (ratio > 1f) 176f else 176f * ratio).dp
            Box(Modifier.size(w, h).holdable(a.onLong) { if (full.isEmpty()) repo.ensureMedia(ref, manual = true) else a.onOpenMedia(ref) }, contentAlignment = Alignment.Center) {
                if (full.isNotEmpty()) AsyncImage(model = File(full), contentDescription = "Sticker", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                else Box(Modifier.size(56.dp).clip(CircleShape).background(t.tone).clickable(enabled = !busy) { repo.ensureMedia(ref, manual = true) }, contentAlignment = Alignment.Center) {
                    if (busy || !failed) CircularProgressIndicator(Modifier.size(22.dp), color = t.p, strokeWidth = 2.dp) else Ico(Icons.refresh, t.soft, 20.dp, 2f)
                }
            }
        }
        ref.isImage || ref.isVideo -> {
            val ratio = if (ref.w > 0 && ref.h > 0) ref.h.toFloat() / ref.w else 1f
            val w = 232.dp
            val h = (232f * ratio).coerceIn(140f, 320f).dp
            // A downloaded video shows its own first frame; until then, the preview.
            val show = if (full.isNotEmpty()) full else thumb
            // PNGs, GIFs and stickers can be see-through: no box behind them, shown whole.
            val clear = ref.isImage && (ref.mime.contains("png") || ref.mime.contains("gif") || ref.mime.contains("webp"))
            Box(
                Modifier.size(w, h).clip(shape).then(if (show.isEmpty() || !clear) Modifier.background(if (show.isEmpty()) t.tone else Color.Transparent) else Modifier)
                    .holdable(a.onLong) { if (ref.isImage && full.isEmpty() && show.isEmpty()) repo.ensureMedia(ref, manual = true) else a.onOpenMedia(ref) },
                contentAlignment = Alignment.Center,
            ) {
                if (show.isNotEmpty()) AsyncImage(model = File(show), contentDescription = if (ref.isVideo) "Video" else "Photo", contentScale = if (clear) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else if (ref.isVideo && full.isNotEmpty()) AsyncImage(model = File(full), contentDescription = "Video", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (ref.isVideo) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                        if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp) else Ico(Icons.play, Color.White, 24.dp, 1f, fill = Color.White)
                    }
                    // How long it is once it's here; before that, how big it is and what a tap does.
                    val len = if (full.isNotEmpty()) VideoLen.of(full) else 0L
                    val label = when {
                        full.isNotEmpty() -> if (len > 0) VideoLen.text(len) else ""
                        busy -> "Downloading" + sizeText(ref.size).let { if (it.isEmpty()) "…" else " · $it" }
                        failed -> "Couldn't download · Tap to try again"
                        else -> sizeText(ref.size).let { if (it.isEmpty()) "Tap to play" else "$it · Tap to play" }
                    }
                    if (label.isNotEmpty()) T(
                        label, size = 11.5.sp, weight = FontWeight.SemiBold, color = Color.White, maxLines = 1,
                        modifier = Modifier.align(if (full.isNotEmpty()) Alignment.BottomStart else Alignment.BottomCenter).padding(8.dp)
                            .clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                } else if (full.isEmpty()) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)).clickable(enabled = !busy) { repo.ensureMedia(ref, manual = true) }, contentAlignment = Alignment.Center) {
                        if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                        else Ico(if (failed) Icons.refresh else Icons.download, Color.White, 22.dp, 2f)
                    }
                    if (failed) T(
                        if (show.isNotEmpty()) "Preview · tap to load full photo" else "Tap to try again", size = 11.5.sp, weight = FontWeight.SemiBold, color = Color.White,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
        ref.isAudio -> VoicePlayer(m, ref, full, busy, shape, bg, fg, sub, me)
        ref.isContact -> ContactCard(ref, full, busy, me, a.onLong)
        else -> {
            Row(
                Modifier.clip(shape).background(bg).holdable(a.onLong) { a.onOpenMedia(ref) }.padding(10.dp).widthIn(min = 180.dp, max = 260.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (me) Color.White.copy(alpha = 0.2f) else t.tone), contentAlignment = Alignment.Center) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = if (me) fg else t.p, strokeWidth = 2.dp)
                    else Ico(if (ref.isContact) Icons.contact else Icons.file, if (me) fg else t.ink, 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f, fill = false)) {
                    T(ref.name.ifBlank { if (ref.isContact) "Contact card" else "Attachment" }, size = 14.5.sp, weight = FontWeight.SemiBold, color = fg, maxLines = 1)
                    T(sizeText(ref.size) + (if (full.isEmpty() && ref.localPath.isEmpty()) " · Tap to download" else ""), size = 12.sp, color = sub)
                }
            }
        }
    }
}

/** A video file's length, read once in the background and remembered. */
object VideoLen {
    private val known = androidx.compose.runtime.mutableStateMapOf<String, Long>()
    private val asked = java.util.Collections.synchronizedSet(HashSet<String>())
    fun of(path: String): Long {
        known[path]?.let { return it }
        if (asked.add(path)) Thread {
            val ms = runCatching {
                android.media.MediaMetadataRetriever().run {
                    try { setDataSource(path); extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L } finally { release() }
                }
            }.getOrDefault(0L)
            android.os.Handler(android.os.Looper.getMainLooper()).post { known[path] = ms }
        }.start()
        return 0L
    }
    fun text(ms: Long): String { val s = (ms + 500) / 1000; return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60) }
}

fun sizeText(b: Long): String = when {
    b <= 0 -> ""
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "${(b / 1024f).roundToInt()} KB"
    else -> "%.1f MB".format(b / 1048576f)
}

// ---------- link previews ----------

data class LinkMeta(val title: String, val host: String, val image: String?, val desc: String = "", val icon: String? = null, val ratio: Float = 0f, val tint: Int = 0)

object Links {
    /** What's known about each link. Null means every try has failed so far. */
    val cache = mutableStateMapOf<String, LinkMeta?>()
    private val busy = mutableSetOf<String>()
    private val thin = mutableSetOf<String>()
    /** Whether another try could still make this card better. */
    fun wants(url: String) = cache[url] == null || url in thin
    // Several store links in a row take turns, two at a time, so none of them runs out of time waiting.
    private val turns = kotlinx.coroutines.sync.Semaphore(2)
    private val failed = HashMap<String, Long>()
    // Loading belongs to the app, not to the screen: leaving a chat halfway must never strand a preview.
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)
    private var app: android.content.Context? = null
    const val UA = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0 Mobile Safari/537.36"
    // Social sites hide their preview details from browsers that aren't signed in, but share them
    // with the link-preview crawlers chat apps use. Asking the way those crawlers do gets the card.
    private const val CRAWLER = "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"
    private val social = Regex("(^|\\.)(instagram\\.com|instagr\\.am|threads\\.net|threads\\.com|facebook\\.com|fb\\.watch|fb\\.com|x\\.com|twitter\\.com|tiktok\\.com|pinterest\\.com|pin\\.it|snapchat\\.com|linkedin\\.com|reddit\\.com|redd\\.it)$", RegexOption.IGNORE_CASE)
    private var dir: File? = null

    fun init(ctx: android.content.Context) { if (dir == null) { 
        app = ctx.applicationContext; dir = File(ctx.filesDir, "links2").apply { mkdirs() }
        // The first version also kept pages that weren't previews at all, so those start over.
        scope.launch(Dispatchers.IO) { runCatching { File(ctx.filesDir, "links").deleteRecursively() } }
    } }

    private fun diskFile(url: String) = dir?.let { File(it, Integer.toHexString(url.hashCode()) + "-" + url.length + ".json") }

    private fun readDisk(url: String): LinkMeta? = runCatching {
        val f = diskFile(url) ?: return null
        if (!f.exists() || System.currentTimeMillis() - f.lastModified() > 180L * 24 * 3600_000) return null
        val o = org.json.JSONObject(f.readText())
        if (o.optString("url") != url) return null
        LinkMeta(o.optString("title"), o.optString("host"), o.optString("image").ifBlank { null }, o.optString("desc"), o.optString("icon").ifBlank { null }, o.optDouble("ratio", 0.0).toFloat(), o.optInt("tint"))
    }.getOrNull()

    private fun writeDisk(url: String, m: LinkMeta) {
        runCatching {
            val o = org.json.JSONObject().put("url", url).put("title", m.title).put("host", m.host).put("image", m.image ?: "").put("desc", m.desc).put("icon", m.icon ?: "").put("ratio", m.ratio.toDouble()).put("tint", m.tint)
            diskFile(url)?.writeText(o.toString())
        }
    }

    /** Gets a link's preview ready. Safe to call as often as you like: a failed one is tried again after a little while. */
    fun load(url: String) {
        if ((cache[url] != null && url !in thin) || url in busy) return
        if (System.currentTimeMillis() - (failed[url] ?: 0L) < 20_000L) return
        busy += url
        scope.launch {
            val meta = withContext(Dispatchers.IO) { readDisk(url) } ?: find(url)
            busy -= url
            // A store that gave its name but no picture is worth asking again.
            val half = meta != null && meta.image == null && stores.containsMatchIn(runCatching { URL(url).host }.getOrDefault(""))
            if (half) thin += url else thin -= url
            if (meta == null || half) failed[url] = System.currentTimeMillis() else failed -= url
            if (meta != null || cache[url] == null) cache[url] = meta
        }
    }

    /** The same for the links in a text that just arrived, picture included, so it's ready before you open the chat. */
    fun warm(text: String) {
        if (!text.contains("://") && !text.contains("www.")) return
        scope.launch {
            WebLinks.find(text).take(2).forEach { (_, url) ->
                load(url)
                val meta = kotlinx.coroutines.withTimeoutOrNull(12_000) { androidx.compose.runtime.snapshotFlow { cache[url] }.first { it != null } }
                val ctx = app
                if (meta?.image != null && ctx != null) coil.Coil.imageLoader(ctx).enqueue(picture(ctx, meta.image))
            }
        }
    }

    /** The picture for a preview, asked for the same way everywhere so it's only ever downloaded once. */
    fun picture(ctx: android.content.Context, url: String): coil.request.ImageRequest =
        coil.request.ImageRequest.Builder(ctx).data(url).addHeader("User-Agent", UA).crossfade(true).build()

    /** A saved picture's address stopped working (some sites change them): look the link up fresh. */
    fun refresh(url: String) {
        if (url in busy || (failed["img:$url"] ?: 0L) > 0L) return
        failed["img:$url"] = 1L
        busy += url
        scope.launch { val m = find(url); busy -= url; if (m?.image != null) cache[url] = m }
    }

    /** Gets the picture itself before the card shows: its shape, its main color, and whether it's a picture at all. */
    private suspend fun finish(m: LinkMeta): LinkMeta {
        // YouTube's usual picture has black bars built in. The large one doesn't, but old videos don't have it, so there's a smaller one too.
        if (m.image != null && m.image.contains("ytimg.com") && m.image.endsWith("/hqdefault.jpg")) {
            for (size in listOf("maxresdefault", "mqdefault")) look(m.copy(image = m.image.replace("hqdefault", size))).let { if (it.image != null) return it }
        }
        return look(m)
    }

    private suspend fun look(m: LinkMeta): LinkMeta {
        val ctx = app ?: return m
        if (m.image == null) return m
        val got = kotlinx.coroutines.withTimeoutOrNull(7_000) {
            coil.Coil.imageLoader(ctx).execute(picture(ctx, m.image).newBuilder().size(480).scale(coil.size.Scale.FIT).allowHardware(false).build())
        } ?: return m
        if (got is coil.request.ErrorResult) return m.copy(image = null)
        val d = got.drawable ?: return m.copy(image = null)
        val w = d.intrinsicWidth; val h = d.intrinsicHeight
        // A dot or a tiny logo stands in for "no picture" on some sites.
        if (w < 80 || h < 60 || (m.image.contains("ytimg.com") && w <= 120)) return m.copy(image = null)
        val bmp = (d as? android.graphics.drawable.BitmapDrawable)?.bitmap
        if (bmp != null && blank(bmp)) return m.copy(image = null)
        // YouTube's picture has black bars above and below; this crops them off.
        val ratio = if (Regex("youtu").containsMatchIn(m.host)) 16f / 9f else w.toFloat() / h
        return m.copy(ratio = ratio, tint = if (bmp == null) 0 else withContext(Dispatchers.Default) { mainColor(bmp) })
    }

    /** One flat color, or see-through: a stand-in some pages use while the real picture is on its way. */
    private fun blank(src: android.graphics.Bitmap): Boolean = runCatching {
        val n = 16
        val px = IntArray(n * n); android.graphics.Bitmap.createScaledBitmap(src, n, n, true).getPixels(px, 0, n, 0, 0, n, n)
        if (px.count { android.graphics.Color.alpha(it) < 20 } > n * n * 9 / 10) return@runCatching true
        fun spread(of: (Int) -> Int) = px.maxOf(of) - px.minOf(of)
        spread { android.graphics.Color.red(it) } < 6 && spread { android.graphics.Color.green(it) } < 6 && spread { android.graphics.Color.blue(it) } < 6
    }.getOrDefault(false)

    /** The color a picture feels like: the strongest hue in it, leaning toward its bottom half, where the card's words begin. */
    private fun mainColor(src: android.graphics.Bitmap): Int = runCatching {
        val n = 24
        val b = android.graphics.Bitmap.createScaledBitmap(src, n, n, true)
        val px = IntArray(n * n); b.getPixels(px, 0, n, 0, 0, n, n)
        val w = FloatArray(12); val r = FloatArray(12); val g = FloatArray(12); val bl = FloatArray(12)
        val hsv = FloatArray(3)
        px.forEachIndexed { i, c ->
            android.graphics.Color.colorToHSV(c, hsv)
            val k = (hsv[0] / 30f).toInt().coerceIn(0, 11)
            val v = (hsv[1] * hsv[2] + 0.01f) * (if (i / n >= n / 2) 1.6f else 1f)
            w[k] += v; r[k] += v * android.graphics.Color.red(c); g[k] += v * android.graphics.Color.green(c); bl[k] += v * android.graphics.Color.blue(c)
        }
        val k = w.indices.maxBy { w[it] }
        android.graphics.Color.rgb((r[k] / w[k]).toInt(), (g[k] / w[k]).toInt(), (bl[k] / w[k]).toInt())
    }.getOrDefault(0)

    private val stores = Regex("(^|\\.)(amazon\\.[a-z.]+|a\\.co|amzn\\.to|amzn\\.com|walmart\\.com|bestbuy\\.com|target\\.com|etsy\\.com|ebay\\.com|homedepot\\.com)$", RegexOption.IGNORE_CASE)

    /**
     * Stores often send apps an empty page and only show the product in a real browser. So this opens the link in
     * one, out of sight with pictures off, and reads the product's name and picture the way you'd see them.
     */
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private suspend fun browse(url: String): LinkMeta? = withContext(Dispatchers.Main) {
        val ctx = app ?: return@withContext null
        val web = runCatching { android.webkit.WebView(ctx) }.getOrNull() ?: return@withContext null
        try {
            web.settings.apply {
                javaScriptEnabled = true; domStorageEnabled = true; blockNetworkImage = true
                allowFileAccess = false; allowContentAccess = false; setGeolocationEnabled(false)
            }
            web.webViewClient = object : android.webkit.WebViewClient() {
                // Stay on the web: a page can't bounce out to an app from here.
                override fun shouldOverrideUrlLoading(v: android.webkit.WebView, r: android.webkit.WebResourceRequest) = r.url.scheme != "https" && r.url.scheme != "http"
            }
            web.layout(0, 0, 1080, 2000)
            web.loadUrl(url)
            kotlinx.coroutines.withTimeoutOrNull(18_000) {
                var found: LinkMeta? = null
                while (found == null) { delay(400); found = product(web) }
                found
            }
        } finally { runCatching { web.stopLoading(); web.destroy() } }
    }

    private suspend fun product(web: android.webkit.WebView): LinkMeta? {
        val raw = kotlinx.coroutines.suspendCancellableCoroutine<String?> { c -> web.evaluateJavascript(READ) { v -> if (c.isActive) c.resumeWith(Result.success(v)) } } ?: return null
        return runCatching {
            val o = org.json.JSONObject(org.json.JSONTokener(raw).nextValue() as String)
            val title = o.optString("t").trim(); val image = o.optString("i").trim(); val host = o.optString("h").removePrefix("www.")
            if (title.length < 4 || !image.startsWith("http") || standIn.containsMatchIn(image)) null else LinkMeta(title, host, image, "", "https://${o.optString("h")}/favicon.ico")
        }.getOrNull()
    }

    /** Amazon keeps its page decorations and placeholders apart from product photos. */
    private val standIn = Regex("pixel|placeholder|spacer|blank|/images/G/|no-img", RegexOption.IGNORE_CASE)

    private const val READ = "(function(){function m(n){var e=document.querySelector('meta[property=\"'+n+'\"],meta[name=\"'+n+'\"]');return e?e.content:''}" +
        "var i=document.querySelector('#landingImage,#imgBlkFront,#ebooksImgBlkFront,#main-image,[data-a-dynamic-image]'),s='';" +
        "if(i){s=i.getAttribute('data-old-hires')||'';if(!s){try{s=Object.keys(JSON.parse(i.getAttribute('data-a-dynamic-image')||'{}'))[0]||''}catch(e){}}if(!s)s=i.src||'';if(s.indexOf('data:')==0)s=''}" +
        "var t=document.querySelector('#productTitle,span#title,h1#title');return JSON.stringify({t:(t?t.innerText:'')||m('og:title'),i:s||m('og:image'),h:location.hostname})})()"

    /** When a store won't show its page at all: the product's name is often in the address, and Amazon's pictures go by product number. */
    private fun fromAddress(u: URL): LinkMeta {
        val name = Regex("/([^/]{8,})/(?:dp|gp/product|ip|p|itm|site)/").find(u.path)?.groupValues?.get(1)?.let { java.net.URLDecoder.decode(it, "UTF-8").replace('-', ' ').trim() }.orEmpty()
        val asin = Regex("/(?:dp|gp/product|gp/aw/d)/([A-Z0-9]{10})").find(u.path)?.groupValues?.get(1)?.takeIf { u.host.contains("amazon") }
        return LinkMeta(name, u.host.removePrefix("www."), asin?.let { "https://m.media-amazon.com/images/P/$it.01._SL500_.jpg" }, "", "https://${u.host}/favicon.ico")
    }

    /**
     * Asks as a link-preview crawler and as a browser. The likelier one goes first; the other joins in a moment
     * later (or right away if the first comes back empty), and whichever finds a full preview first wins.
     */
    private suspend fun find(url: String): LinkMeta? {
        val host = runCatching { URL(url).host }.getOrDefault("")
        val crawl = social.containsMatchIn(host)
        val store = stores.containsMatchIn(host)
        val service = Regex("(^|\\.)(youtube\\.com|youtu\\.be|tiktok\\.com|spotify\\.com)$").containsMatchIn(host)
        fun full(m: LinkMeta?) = m != null && m.image != null && m.title.isNotBlank()
        val first = scope.async(Dispatchers.IO) { (if (service) embed(url, host) else null) ?: fetch(url, if (crawl) CRAWLER else UA) }
        val second = scope.async(Dispatchers.IO) {
            val a = kotlinx.coroutines.withTimeoutOrNull(if (store) 2_500 else 1_200) { first.await() }
            if (full(a)) null else if (store) { turns.acquire(); try { browse(url) } finally { turns.release() } } else (if (service) null else embed(url, host)) ?: fetch(url, if (crawl) UA else CRAWLER)
        }
        var got = kotlinx.coroutines.withTimeoutOrNull(if (store) 60_000 else 11_000) {
            val early = select<LinkMeta?> { first.onAwait { it }; second.onAwait { it } }
            if (full(early)) early else {
                val a = first.await(); val b = second.await()
                when { full(a) -> a; full(b) -> b; a == null -> b; b == null -> a; a.image == null && b.image != null -> b; a.title.isBlank() -> b; else -> a }
            }
        }
        if (store && !full(got)) {
            val end = withContext(Dispatchers.IO) { runCatching { lastStop(url) }.getOrNull() }
            if (end != null) got = fromAddress(end).let { g -> g.copy(title = got?.title.orEmpty().ifBlank { g.title }, image = got?.image ?: g.image) }
        }
        var done = got?.let { finish(it) } ?: return null
        if (store && done.image == null) {
            val spare = withContext(Dispatchers.IO) { runCatching { fromAddress(lastStop(url)) }.getOrNull() }
            if (spare?.image != null) done = finish(done.copy(image = spare.image))
        }
        // Only a name or a picture makes it a preview. Otherwise it's tried again later.
        if (done.title.isBlank() && done.image == null) return null
        if (!store || full(done)) withContext(Dispatchers.IO) { writeDisk(url, done) }
        return done
    }

    /** Where a short link (a.co, amzn.to) really goes. */
    private fun lastStop(url: String): URL {
        var u = URL(url)
        repeat(6) {
            val c = (u.openConnection() as HttpURLConnection).apply { connectTimeout = 4000; readTimeout = 5000; instanceFollowRedirects = false; setRequestProperty("User-Agent", UA) }
            val next = if (c.responseCode in 300..399) c.getHeaderField("Location") else null
            c.disconnect()
            u = URL(u, next ?: return u)
        }
        return u
    }

    /** Sites with an official, open preview service. It answers faster than their pages do. */
    private fun embed(url: String, host: String): LinkMeta? = runCatching {
        val api = when {
            Regex("(^|\\.)(youtube\\.com|youtu\\.be)$").containsMatchIn(host) -> "https://www.youtube.com/oembed?format=json&url="
            Regex("(^|\\.)tiktok\\.com$").containsMatchIn(host) -> "https://www.tiktok.com/oembed?url="
            Regex("(^|\\.)reddit\\.com$").containsMatchIn(host) -> "https://www.reddit.com/oembed?url="
            Regex("(^|\\.)spotify\\.com$").containsMatchIn(host) -> "https://open.spotify.com/oembed?url="
            else -> return null
        }
        val c = (URL(api + java.net.URLEncoder.encode(url, "UTF-8")).openConnection() as HttpURLConnection).apply { connectTimeout = 4000; readTimeout = 5000; setRequestProperty("User-Agent", UA) }
        if (c.responseCode != 200) { c.disconnect(); return null }
        val o = org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        val title = o.optString("title").trim()
        if (title.isEmpty()) return null
        LinkMeta(title, host.removePrefix("www."), o.optString("thumbnail_url").ifBlank { null }, o.optString("author_name"), "https://$host/favicon.ico")
    }.getOrNull()

    private fun fetch(url: String, ua: String): LinkMeta? = runCatching {
        fun open(u: URL) = (u.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000; readTimeout = 6000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", ua)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        }
        // Short links (bit.ly, advmd.co…) hop between hosts; follow those hops by hand.
        var conn = open(URL(url))
        var hops = 0
        while (conn.responseCode in 300..399 && hops < 6) {
            val next = conn.getHeaderField("Location") ?: break
            val u = URL(conn.url, next)
            conn.disconnect()
            conn = open(u)
            hops++
        }
        if (conn.responseCode >= 400) { conn.disconnect(); return null }
        val base = conn.url
        val html = conn.inputStream.bufferedReader().use { r -> val buf = CharArray(400_000); var n = 0; while (n < buf.size) { val k = r.read(buf, n, buf.size - n); if (k <= 0) break; n += k; if (String(buf, 0, n).contains("</head>", true)) break }; String(buf, 0, n) }
        fun clean(v: String) = android.text.Html.fromHtml(v, 0).toString().trim()
        fun og(vararg names: String): String? {
            for (p in names) {
                val e = Regex.escape(p)
                val v = Regex("<meta[^>]+(?:property|name|itemprop)\\s*=\\s*[\"']$e[\"'][^>]*content\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
                    ?: Regex("<meta[^>]+content\\s*=\\s*[\"']([^\"']+)[\"'][^>]*(?:property|name|itemprop)\\s*=\\s*[\"']$e[\"']", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
                if (!v.isNullOrBlank()) return clean(v)
            }
            return null
        }
        fun abs(v: String?): String? = v?.let { runCatching { URL(base, if (it.startsWith("//")) base.protocol + ":" + it else it).toString() }.getOrNull() }
        val title = og("og:title", "twitter:title") ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.let(::clean) ?: ""
        val desc = og("og:description", "twitter:description", "description").orEmpty()
        val img = abs(og("og:image:secure_url", "og:image", "og:image:url", "twitter:image", "twitter:image:src", "image")
            ?: Regex("<link[^>]+rel=[\"']image_src[\"'][^>]*href=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.let(::clean))
        val icon = abs(Regex("<link[^>]+rel=[\"'](?:apple-touch-icon|icon|shortcut icon)[\"'][^>]*href=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.let(::clean))
            ?: "https://${base.host}/favicon.ico"
        conn.disconnect()
        // A page named only after its own site ("Amazon.com") isn't a preview of anything.
        if (img == null && URL(url).path.trim('/').isNotEmpty() && (title.isBlank() || title.trim().removePrefix("www.").equals(base.host.removePrefix("www."), true) || title.trim().equals(siteOf("https://" + base.host), true))) return null
        // A login wall isn't a preview.
        if (img == null && (title.equals("Instagram", true) || Regex("(?i)\\b(log ?in|sign ?in|sign ?up)\\b").containsMatchIn(title)) || Regex("/(accounts/)?login").containsMatchIn(base.path)) return null
        // Nor is a site's own front page, which is what a deleted or private post turns into.
        if (Regex("(?i)^(tiktok - make your day|reddit - .*|facebook|x|threads)$").matches(title.trim()) && URL(url).path.trim('/').isNotEmpty()) return null
        LinkMeta(title, base.host.removePrefix("www."), img, desc, icon)
    }.getOrNull()
}

@Composable
private fun LinkText(text: String, size: Float, color: Color, weight: FontWeight) {
    // Everything tappable: email addresses (your email app), phone numbers (the phone app), web links
    // (your browser) and street addresses (your maps app). Earlier kinds win where two overlap.
    val links = remember(text) { TapTargets.find(text) }
    val annotated = remember(text, color) {
        androidx.compose.ui.text.buildAnnotatedString {
            var i = 0
            links.forEach { (range, target) ->
                append(text.substring(i, range.first))
                withLink(androidx.compose.ui.text.LinkAnnotation.Url(target, androidx.compose.ui.text.TextLinkStyles(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)))) {
                    append(text.substring(range))
                }
                i = range.last + 1
            }
            append(text.substring(i))
        }
    }
    val style = androidx.compose.ui.text.TextStyle(fontFamily = com.jpetrydesign.pyng.ui.theme.Geist, fontSize = size.sp, lineHeight = (size * 1.4f).sp, color = color, fontWeight = weight)
    val laid = remember { arrayOfNulls<androidx.compose.ui.text.TextLayoutResult>(1) }
    // The bubble hugs its text: a wrapped message is as wide as its longest line (no empty gap on the right),
    // and a very short one ("k", "?") gets even padding on both sides so its pill never ends up taller than it is wide.
    androidx.compose.ui.layout.Layout(content = { androidx.compose.material3.Text(annotated, style = style, onTextLayout = { laid[0] = it }) }) { kids, c ->
        val p = kids.first().measure(c.copy(minWidth = 0))
        val r = laid[0]
        var left = 0f
        var right = p.width.toFloat()
        if (r != null && r.lineCount > 1) {
            left = (0 until r.lineCount).minOf { r.getLineLeft(it) }
            right = (0 until r.lineCount).maxOf { r.getLineRight(it) }
        }
        val textW = kotlin.math.ceil(right - left).toInt().coerceIn(0, p.width)
        val w = maxOf(textW, (size * 1.4f).sp.roundToPx()).coerceIn(c.minWidth, c.maxWidth)
        layout(w, p.height) { p.place((w - textW) / 2 - left.toInt(), 0) }
    }
}

@Suppress("unused")
private fun Modifier.minH(h: Dp) = this.heightIn(min = h)


/**
 * Paints one gradient that spans the whole screen, showing the part where this element sits.
 * It follows the element as it scrolls by redrawing only, never recomposing.
 */
fun Modifier.screenGradient(top: Color, bottom: Color): Modifier = this then ScreenGradElement(top, bottom)

private data class ScreenGradElement(val top: Color, val bottom: Color) : androidx.compose.ui.node.ModifierNodeElement<ScreenGradNode>() {
    override fun create() = ScreenGradNode(top, bottom)
    override fun update(node: ScreenGradNode) { node.top = top; node.bottom = bottom; node.invalidateDrawSafe() }
}

private class ScreenGradNode(var top: Color, var bottom: Color) :
    Modifier.Node(), androidx.compose.ui.node.DrawModifierNode, androidx.compose.ui.node.GlobalPositionAwareModifierNode {
    private var y = 0f
    private var h = 1f

    fun invalidateDrawSafe() { if (isAttached) invalidateDraw() }

    override fun onGloballyPositioned(coordinates: androidx.compose.ui.layout.LayoutCoordinates) {
        val ny = coordinates.localToRoot(androidx.compose.ui.geometry.Offset.Zero).y
        val nh = coordinates.findRootCoordinates().size.height.toFloat().coerceAtLeast(1f)
        if (ny != y || nh != h) { y = ny; h = nh; invalidateDrawSafe() }
    }

    override fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.draw() {
        drawRect(Brush.verticalGradient(listOf(top, bottom), startY = -y, endY = h - y))
        drawContent()
    }
}

/**
 * The status under your newest message. Each change rolls in from below (Sending… to Delivered to Read),
 * the check turns into two and takes the chat's color when it's read, and it springs in under each new message.
 */
@Composable
private fun StatusLine(st: Triple<String, String, Boolean>?, face: Who?, t: Tok, mode: String = "Icon and text") {
    var last by remember { mutableStateOf(st) }
    if (st != null) last = st
    androidx.compose.animation.AnimatedVisibility(
        st != null,
        enter = androidx.compose.animation.fadeIn(tween(200)) + androidx.compose.animation.expandVertically(spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) +
            androidx.compose.animation.scaleIn(spring(dampingRatio = Springs.JellyD, stiffness = Springs.JellyS), initialScale = 0.8f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)),
        exit = androidx.compose.animation.fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(220)),
    ) {
        val s = last ?: return@AnimatedVisibility
        val ink by androidx.compose.animation.animateColorAsState(if (s.third) t.p else t.soft, tween(220), label = "statusInk")
        androidx.compose.animation.AnimatedContent(
            targetState = s,
            transitionSpec = {
                (androidx.compose.animation.slideInVertically(spring(dampingRatio = Springs.SettleD, stiffness = Springs.SettleS)) { it } + androidx.compose.animation.fadeIn(tween(180))) togetherWith
                    (androidx.compose.animation.slideOutVertically(tween(180)) { -it } + androidx.compose.animation.fadeOut(tween(140)))
            },
            label = "status",
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 5.dp),
        ) { v ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (mode) {
                    // Ticks only: one light check sent, one dark check delivered, two dark checks read.
                    "Checks" -> {
                        val sending = v.first.startsWith("Sending")
                        val delivered = v.third || v.first.startsWith("Delivered")
                        val tick by androidx.compose.animation.animateColorAsState(if (delivered) t.ink.copy(alpha = 0.85f) else t.ink.copy(alpha = 0.32f), tween(350), label = "tick")
                        Ico(if (sending) Icons.clock else if (v.third) Icons.read else Icons.check, if (sending) t.soft else tick, 16.dp, 2.2f, modifier = Modifier.drawOn(v.third))
                    }
                    "Text" -> T(v.first, size = 10.5.sp, weight = if (v.third) FontWeight.SemiBold else FontWeight.Medium, color = ink)
                    else -> {
                        if (face != null && v.third) { WhoAvatar(face, 15.dp, 6.sp); Spacer(Modifier.width(5.dp)) }
                        else {
                            val icon = when { v.third -> Icons.read; v.first.startsWith("Sending") -> Icons.clock; else -> Icons.check }
                            Ico(icon, ink, 14.dp, 2.1f, modifier = Modifier.drawOn(v.third)); Spacer(Modifier.width(4.dp))
                        }
                        T(v.first, size = 10.5.sp, weight = if (v.third) FontWeight.SemiBold else FontWeight.Medium, color = ink)
                    }
                }
            }
        }
    }
}


/**
 * An RCS message still going out after 25 seconds (usually the other person's phone isn't reachable over
 * RCS right now): a small offer to send it as a text instead.
 */
@Composable
private fun SlowSend(m: Msg, t: Tok) {
    val repo = LocalRepo.current
    val c = repo.convs[m.convId]
    if (c == null || !c.rcs || c.smsOnly) return
    var slow by remember(m.key) { mutableStateOf(false) }
    LaunchedEffect(m.key) {
        val wait = 25_000L - (System.currentTimeMillis() - m.ts)
        if (wait > 0) kotlinx.coroutines.delay(wait)
        slow = true
    }
    androidx.compose.animation.AnimatedVisibility(slow, enter = androidx.compose.animation.fadeIn(tween(220)) + androidx.compose.animation.expandVertically()) {
        T(
            "Send as SMS/MMS instead", size = 11.5.sp, weight = FontWeight.SemiBold, color = t.p,
            modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable { repo.sendAsText(m) }.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** Tap to open, hold for the message menu (with the usual buzz), so links, photos and files never swallow a hold. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
fun Modifier.holdable(onLong: (() -> Unit)?, onClick: () -> Unit): Modifier = this.then(Modifier.run {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    this.combinedClickable(
        onClick = onClick,
        onLongClick = onLong?.let { l -> { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); l() } },
    )
})

/**
 * Save, beside a photo or video someone sent (or a whole photo group). Blank until you tap it; then it
 * fills from the bottom like liquid rising, following how much has really been saved, and turns into
 * a check when it's done.
 */
@Composable
private fun SaveDot(t: Tok, key: String, onSave: () -> Unit, modifier: Modifier = Modifier) {
    val target = Saves.progress[key] ?: 0f
    val done = Saves.done[key] == true
    val fill by androidx.compose.animation.core.animateFloatAsState(
        if (done) 1f else target, androidx.compose.animation.core.spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), label = "saveFill",
    )
    val working = Saves.progress.containsKey(key) && !done
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Once it's saved: the check holds a beat, then the dot pops and bursts into little drops, and it's gone
    // for good. No dot beside a photo means it's already on your phone.
    val pop = remember(key) { Animatable(0f) }
    val burst = remember(key) { Animatable(0f) }
    LaunchedEffect(done) {
        if (!done) return@LaunchedEffect
        delay(700)
        pop.animateTo(1f, androidx.compose.animation.core.tween(140, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        kotlinx.coroutines.coroutineScope {
            launch { burst.animateTo(1f, androidx.compose.animation.core.tween(420, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
            launch { pop.animateTo(2f, androidx.compose.animation.core.tween(200, easing = androidx.compose.animation.core.FastOutLinearInEasing)) }
        }
        Saves.markGone(ctx, key)
    }
    Box(
        modifier.size(36.dp)
            .drawBehind {
                val b = burst.value
                if (b <= 0f || b >= 1f) return@drawBehind
                val c = center
                for (i in 0 until 8) {
                    val a = i * (Math.PI * 2 / 8) + 0.3
                    val r = size.minDimension * (0.45f + 0.75f * b)
                    drawCircle(t.p.copy(alpha = (1f - b) * 0.9f), radius = size.minDimension * 0.075f * (1.2f - b * 0.6f),
                        center = androidx.compose.ui.geometry.Offset(c.x + (kotlin.math.cos(a) * r).toFloat(), c.y + (kotlin.math.sin(a) * r).toFloat()))
                }
            }
            .graphicsLayer {
                // Swells a little, then shrinks to nothing.
                val v = pop.value
                val sc = if (v <= 1f) 1f + 0.22f * v else 1.22f * (2f - v)
                scaleX = sc; scaleY = sc; alpha = if (v <= 1f) 1f else (2f - v)
            }
            .clip(CircleShape).background(t.surface)
            .drawBehind {
                // Nothing at all until there's something to show.
                if (fill <= 0.001f) return@drawBehind
                val h = size.height * fill
                // A gently curved surface on the rising color, flattening as it fills.
                val bulge = size.height * 0.12f * kotlin.math.min(fill * 4f, 1f) * (1f - fill)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, size.height); lineTo(0f, size.height - h)
                    quadraticTo(size.width / 2f, size.height - h - bulge, size.width, size.height - h)
                    lineTo(size.width, size.height); close()
                }
                drawPath(path, t.p)
            }
            .clickable(enabled = !done && !working) { onSave() }
            .semantics { contentDescription = if (done) "Saved" else "Save" },
        contentAlignment = Alignment.Center,
    ) {
        Ico(if (done) Icons.check else Icons.download, if (fill > 0.55f) t.onFill else t.soft, 17.dp, 2.2f)
    }
}

/** When a message turns to Read while you watch, its check traces in from left to right instead of just appearing. */
@Composable
private fun Modifier.drawOn(read: Boolean): Modifier {
    val p = remember { Animatable(1f) }
    val was = remember { booleanArrayOf(read) }
    val motion = com.jpetrydesign.pyng.ui.kit.LocalMotion.current
    LaunchedEffect(read) {
        if (read && !was[0] && motion) { p.snapTo(0f); p.animateTo(1f, tween(360, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
        was[0] = read
    }
    return this.drawWithContent { if (p.value >= 1f) drawContent() else clipRect(right = size.width * p.value) { this@drawWithContent.drawContent() } }
}
