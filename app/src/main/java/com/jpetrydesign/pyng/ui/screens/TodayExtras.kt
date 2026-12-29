package com.jpetrydesign.pyng.ui.screens

import android.provider.CalendarContract
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpetrydesign.pyng.data.AppPrefs
import com.jpetrydesign.pyng.data.Msg
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.theme.Geist
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalMotion
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.SheetAction
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.LocalTok
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------- small stored lists (one item per line) ----------

fun AppPrefs.lines(key: String): List<String> = opt(key).split('\n').filter { it.isNotBlank() }
fun Repo.setLines(key: String, list: List<String>) = prefs.setOpt(key, list.joinToString("\n"))

private fun todayKey(now: Long = System.currentTimeMillis()) = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now))

// ---------- cards: order, on/off, hidden for today ----------

val CARD_IDS = listOf("missed", "waiting", "shared", "code", "companies", "coming")
fun cardName(id: String) = when (id) {
    "missed" -> "Who reached out"; "waiting" -> "Waiting on you"; "shared" -> "Photos"; "code" -> "Codes"
    "companies" -> "From companies"; else -> "Coming up"
}

/** Your card order, with any card added later slotted in after the ones that come before it. */
fun cardOrder(p: AppPrefs): List<String> {
    val out = p.opt("todayCards").split(',').filter { it in CARD_IDS }.toMutableList()
    if (out.isEmpty()) return CARD_IDS
    CARD_IDS.forEachIndexed { i, id -> if (id !in out) out.add(out.indexOf(CARD_IDS.take(i).lastOrNull { it in out }) + 1, id) }
    return out
}

fun cardShown(p: AppPrefs, id: String): Boolean =
    id !in p.lines("todayCardsOff") && p.lines("todayHideDay").none { it == todayKey() + "|" + id }

fun hideForToday(repo: Repo, id: String) =
    repo.setLines("todayHideDay", repo.prefs.state.lines("todayHideDay").filter { it.startsWith(todayKey()) } + (todayKey() + "|" + id))

fun setCardOn(repo: Repo, id: String, on: Boolean) {
    val off = repo.prefs.state.lines("todayCardsOff").filter { it != id }
    repo.setLines("todayCardsOff", if (on) off else off + id)
}

fun moveCard(repo: Repo, id: String, by: Int) {
    val o = cardOrder(repo.prefs.state).toMutableList()
    val i = o.indexOf(id); val j = (i + by).coerceIn(0, o.lastIndex)
    if (i < 0 || i == j) return
    o.removeAt(i); o.add(j, id)
    repo.prefs.setOpt("todayCards", o.joinToString(","))
}

/** Holding a card: hide it for today, stop showing it, or change the order. */
@Composable
fun CardMenu(id: String?, onRearrange: () -> Unit, onClose: () -> Unit) {
    val repo = LocalRepo.current
    Sheet(id != null, onClose) {
        val c = id ?: return@Sheet
        T(cardName(c), size = 19.sp, weight = FontWeight.Bold, modifier = Modifier.padding(start = 24.dp, bottom = 8.dp))
        SheetAction("Hide for today", Icons.clock, { hideForToday(repo, c); onClose() }, first = true)
        SheetAction("Don’t show this card", Icons.close, { setCardOn(repo, c, false); repo.toast("${cardName(c)} is off. Turn it back on in Appearance, then Today"); onClose() }, index = 1)
        SheetAction("Rearrange cards", Icons.sort, { onClose(); onRearrange() }, index = 2)
    }
}

/** The rest of what you can do with someone in Who reached out. */
@Composable
internal fun MissedMoreSheet(c: com.jpetrydesign.pyng.data.Conv?, nav: Nav, onSnooze: (com.jpetrydesign.pyng.data.Conv) -> Unit, onClose: () -> Unit) {
    Sheet(c != null, onClose) {
        val cur = c ?: return@Sheet
        T(cur.title, size = 19.sp, weight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
        SheetAction("Open chat", Icons.message, { onClose(); nav.openChat(cur.id) }, first = true)
        SheetAction("Snooze", Icons.clock, { onClose(); onSnooze(cur) }, index = 1)
    }
}

// ---------- snoozing a missed chat ----------

/** Snoozed out of Missed, until the time picked or until they text again, whichever comes first. */
fun isSnoozed(p: AppPrefs, c: com.jpetrydesign.pyng.data.Conv, now: Long = System.currentTimeMillis()): Boolean {
    val f = p.lines("missedSnooze").firstOrNull { it.startsWith("${c.id}|") }?.split('|') ?: return false
    val until = f.getOrNull(1)?.toLongOrNull() ?: return false
    val at = f.getOrNull(2)?.toLongOrNull() ?: 0L
    return until > now && c.ts <= at
}

fun snoozeMissed(repo: Repo, convId: String, until: Long) {
    val now = System.currentTimeMillis()
    val keep = repo.prefs.state.lines("missedSnooze").filter { l -> !l.startsWith("$convId|") && (l.split('|').getOrNull(1)?.toLongOrNull() ?: 0L) > now }
    repo.setLines("missedSnooze", keep + "$convId|$until|$now")
}

fun tonight(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
    timeInMillis = now; set(Calendar.HOUR_OF_DAY, 19); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
    if (timeInMillis <= now + 30 * 60_000L) add(Calendar.DAY_OF_YEAR, 1)
}.timeInMillis

/**
 * Swiping a missed chat left: pick how long to put it aside. The same times as snoozing a chat, plus an
 * hour, plus any date and time. It still comes back early if they text again.
 */
@Composable
fun MissedSnoozeSheet(c: com.jpetrydesign.pyng.data.Conv?, onClose: () -> Unit) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    var shown by remember { mutableStateOf(c) }
    if (c != null) shown = c
    val cur = shown
    fun done(until: Long) {
        val id = cur?.id ?: return
        snoozeMissed(repo, id, until)
        repo.toast("Snoozed until " + SimpleDateFormat(if (until - System.currentTimeMillis() < 20 * 3600_000L) "h:mm a" else "EEE h:mm a", Locale.getDefault()).format(Date(until))) {
            repo.setLines("missedSnooze", repo.prefs.state.lines("missedSnooze").filter { !it.startsWith("$id|") })
        }
        onClose()
    }
    Sheet(c != null, onClose) {
        if (cur == null) return@Sheet
        T("Snooze ${cur.name.substringBefore(' ').ifBlank { cur.name }}", size = 19.sp, weight = FontWeight.Bold, modifier = Modifier.padding(start = 24.dp, bottom = 8.dp))
        val now = System.currentTimeMillis()
        (listOf("In 1 hour" to now + 3600_000L) + snoozeTimes()).forEachIndexed { i, (label, until) ->
            SheetAction(label, Icons.clock, { done(until) }, first = i == 0, index = i)
        }
        SheetAction("Pick a date and time", Icons.cal, {
            val cal = Calendar.getInstance()
            runCatching {
                android.app.DatePickerDialog(ctx, { _, y, mo, d ->
                    android.app.TimePickerDialog(ctx, { _, h, mi ->
                        done(Calendar.getInstance().apply { set(y, mo, d, h, mi, 0) }.timeInMillis)
                    }, 9, 0, android.text.format.DateFormat.is24HourFormat(ctx)).show()
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            }
        }, index = 5)
    }
}

// ---------- dates you asked to remember, and items you swiped away ----------

/** Saved from a held message: when, which chat, and the words. */
class Remembered(val at: Long, val convId: String, val title: String)

fun remembered(p: AppPrefs): List<Remembered> = p.lines("remembered").mapNotNull { l ->
    val f = l.split('\t'); if (f.size < 3) null else f[0].toLongOrNull()?.let { Remembered(it, f[1], f[2]) }
}

fun rememberDate(repo: Repo, at: Long, convId: String, text: String) {
    val title = text.trim().replace(Regex("\\s+"), " ").let { if (it.length > 44) it.take(42).trimEnd() + "…" else it }.ifEmpty { "Saved date" }
    val now = System.currentTimeMillis()
    val keep = remembered(repo.prefs.state).filter { it.at > now - 86_400_000L }.map { "${it.at}\t${it.convId}\t${it.title}" }
    repo.setLines("remembered", keep + "$at\t$convId\t$title")
    repo.toast("Saved to Coming up")
}

/** Holding a message → Remember this date: the platform date picker, starting on any date the message mentions. */
fun pickDateFor(ctx: android.content.Context, repo: Repo, m: Msg) {
    val guess = detect(m.text).date?.let { w -> resolveWhen(w, m.ts) }
    val cal = Calendar.getInstance().apply { if (guess != null) timeInMillis = guess }
    runCatching {
        android.app.DatePickerDialog(ctx, { _, y, mo, d ->
            val at = Calendar.getInstance().apply { timeInMillis = guess ?: System.currentTimeMillis(); set(y, mo, d); if (guess == null) { set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0) } }.timeInMillis
            rememberDate(repo, at, m.convId, m.text)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }
}

fun dismissUpcoming(repo: Repo, id: String) =
    repo.setLines("todayDismissed", (repo.prefs.state.lines("todayDismissed").takeLast(199) + id).distinct())

/** Events in your phone's calendar for the next [days] days, when you've turned that on and allowed it. */
fun calendarEvents(ctx: android.content.Context, from: Long, days: Int): List<Triple<Long, String, Boolean>> {
    if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) return emptyList()
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
        android.content.ContentUris.appendId(it, from); android.content.ContentUris.appendId(it, from + days * 86_400_000L)
    }.build()
    return runCatching {
        ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.TITLE, CalendarContract.Instances.ALL_DAY), null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
            buildList { while (c.moveToNext() && size < 40) add(Triple(c.getLong(0), c.getString(1).orEmpty().ifBlank { "Event" }, c.getInt(2) == 1)) }
        } ?: emptyList()
    }.getOrDefault(emptyList())
}

// ---------- the greeting ----------

fun greeting(name: String, now: Long = System.currentTimeMillis()): String {
    val h = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val who = name.trim().substringBefore(' ')
    return when {
        h in 4..11 -> if (who.isNotEmpty()) "Good morning, $who" else "Good morning"
        who.isNotEmpty() -> "Hey, $who"
        else -> "Hey there"
    }
}

// ---------- swiping a row sideways ----------

/** A row that slides with your finger; past a third of its width it acts, otherwise it springs back. */
@Composable
fun SwipeRow(label: String, icon: String, onSwiped: () -> Unit, modifier: Modifier = Modifier, left: Triple<String, String, () -> Unit>? = null, content: @Composable () -> Unit) {
    val t = LocalTok.current
    val scope = rememberCoroutineScope()
    val dx = remember { Animatable(0f) }
    var w by remember { mutableIntStateOf(1) }
    Box(modifier.fillMaxWidth()) {
        // Swiping left does the [left] action when there is one; otherwise either way does the same.
        val toLeft = dx.value < 0 && left != null
        if (abs(dx.value) > 4f) Row(
            Modifier.matchParentSize().clip(RoundedCornerShape(22.dp)).background(t.p.copy(alpha = 0.18f)).padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (dx.value > 0) Arrangement.Start else Arrangement.End,
        ) { Ico(if (toLeft) left!!.second else icon, t.p, 20.dp); Spacer(Modifier.width(8.dp)); T(if (toLeft) left!!.first else label, size = 14.sp, weight = FontWeight.SemiBold, color = t.p) }
        Box(
            Modifier.fillMaxWidth().offset { IntOffset(dx.value.roundToInt(), 0) }
                .onSizeChanged { w = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (abs(dx.value) > w / 3f) {
                                    val l = dx.value < 0
                                    dx.animateTo(if (l) -w.toFloat() else w.toFloat(), tween(160))
                                    if (l && left != null) left.third() else onSwiped()
                                    dx.snapTo(0f)
                                }
                                else dx.animateTo(0f, androidx.compose.animation.core.spring(0.6f, 600f))
                            }
                        },
                        onDragCancel = { scope.launch { dx.animateTo(0f, androidx.compose.animation.core.spring(0.6f, 600f)) } },
                    ) { ch, d -> ch.consume(); scope.launch { dx.snapTo(dx.value + d) } }
                },
        ) { content() }
    }
}


// ---------- the peek: tap a missed chat to read the last few messages and reply ----------

@Composable
fun MissedPeek(convId: String, nav: Nav, onSent: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val list = (repo.msgs[convId] ?: emptyList()).filter { it.visible && !it.isSys }.takeLast(4)
    var text by remember { mutableStateOf("") }
    var reactOn by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        list.forEach { m ->
            Column(Modifier.align(if (m.fromMe) Alignment.End else Alignment.Start)) {
                T(msgPreview(m), size = 15.sp, color = if (m.fromMe) t.outInk else t.inInk, maxLines = 6,
                    modifier = Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(20.dp))
                        .background(if (m.fromMe) Brush.verticalGradient(listOf(t.outTop, t.outBottom)) else SolidColor(t.inBg))
                        .pointerInput(m.key) { detectTapGestures(onLongPress = { reactOn = if (reactOn == m.key) null else m.key }) }
                        .padding(horizontal = 14.dp, vertical = 9.dp))
                // Hold a message for a quick reaction.
                AnimatedVisibility(reactOn == m.key, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Row(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(20.dp)).background(t.ink.copy(alpha = 0.07f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        listOf("❤️", "😂", "👍", "😮", "😢", "🙏").forEach { e ->
                            T(e, size = 20.sp, modifier = Modifier.clip(CircleShape).clickable { repo.react(m, e); reactOn = null }.padding(6.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(t.ink.copy(alpha = if (t.dark) 0.08f else 0.05f)).padding(horizontal = 16.dp, vertical = 11.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) T("Reply", size = 15.sp, color = t.soft)
                BasicTextField(text, { text = it }, textStyle = TextStyle(fontFamily = Geist, fontSize = 15.sp, color = t.ink), cursorBrush = SolidColor(t.p), maxLines = 4, modifier = Modifier.fillMaxWidth())
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (text.isBlank()) t.ink.copy(alpha = 0.08f) else t.plusFlat)
                    .press(0.9f) { if (text.isNotBlank()) { repo.send(convId, text.trim()); repo.markRead(convId); text = ""; onSent() } },
                contentAlignment = Alignment.Center,
            ) { Ico(Icons.send, if (text.isBlank()) t.faint else t.plusInk, 19.dp, 2f) }
        }
        T("Open chat", size = 14.sp, weight = FontWeight.SemiBold, color = t.p,
            modifier = Modifier.align(Alignment.End).clip(RoundedCornerShape(12.dp)).clickable { nav.openChat(convId) }.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

// ---------- the glow when Pyng opens with new messages ----------

/** Set each time Pyng comes to the front; the glow plays only in the first moment after. */
object LaunchGlow {
    var at by mutableLongStateOf(0L)
    /** How many pins come before the list, so the list's glow follows them. */
    var pins = 0
}

/**
 * A soft light that passes behind an unread chat when Pyng opens: pins first, left to right, then the
 * list, top to bottom, 60 ms apart. Once per open, and not at all with motion reduced.
 */
@Composable
fun Modifier.launchGlow(order: Int, on: Boolean, round: Boolean = false): Modifier {
    val motion = LocalMotion.current && !LocalRepo.current.prefs.state.on("reduceMotion")
    if (!on || !motion || order > 14) return this
    val t = LocalTok.current
    val a = remember { Animatable(0f) }
    val at = LaunchGlow.at
    LaunchedEffect(at) {
        if (at == 0L || android.os.SystemClock.elapsedRealtime() - at > 1800L) return@LaunchedEffect
        delay(order * 60L + 120L)
        a.animateTo(1f, tween(170)); a.animateTo(0f, tween(480))
    }
    return this.drawBehind {
        val v = a.value
        if (v <= 0.01f) return@drawBehind
        val c = t.p.copy(alpha = (if (t.dark) 0.30f else 0.22f) * v)
        if (round) drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), center, size.minDimension * 0.75f), size.minDimension * 0.75f, center)
        else drawRoundRect(Brush.horizontalGradient(listOf(c, c.copy(alpha = c.alpha * 0.35f), Color.Transparent)), cornerRadius = CornerRadius(24.dp.toPx()))
    }
}
