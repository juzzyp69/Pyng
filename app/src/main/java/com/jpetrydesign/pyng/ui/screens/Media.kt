package com.jpetrydesign.pyng.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.ContactsContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jpetrydesign.pyng.data.MediaRef
import com.jpetrydesign.pyng.data.Msg
import com.jpetrydesign.pyng.ui.LocalNav
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.Hairline
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.PillButton
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.initialsOf
import com.jpetrydesign.pyng.ui.theme.LocalTok
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sqrt

// ---------- voice messages ----------

/** The one voice message playing right now. Starting another stops this one. */
object Voice {
    var key by mutableStateOf<String?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var pos by mutableIntStateOf(0)
    var dur by mutableIntStateOf(0)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    private var mp: MediaPlayer? = null
    private var curPath: String? = null
    /** True while the phone is at your ear and the message plays through the earpiece. */
    var onEar by mutableStateOf(false)
        private set
    private var audio: android.media.AudioManager? = null

    private fun player(path: String, ear: Boolean): MediaPlayer = MediaPlayer().apply {
        setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setUsage(if (ear) android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION else android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build(),
        )
        setDataSource(path); prepare()
        setOnCompletionListener { playing = false; pos = 0; runCatching { it.seekTo(0) }; if (onEar) toEar(null, false) }
    }

    /**
     * Raise to listen: with the phone at your ear the message moves to the earpiece, quietly, and back
     * to the speaker when you lower it. Picks up from the same spot.
     */
    fun toEar(ctx: Context?, ear: Boolean) {
        if (ear == onEar) return
        ctx?.let { audio = it.applicationContext.getSystemService(android.media.AudioManager::class.java) }
        onEar = ear
        runCatching {
            audio?.mode = if (ear) android.media.AudioManager.MODE_IN_COMMUNICATION else android.media.AudioManager.MODE_NORMAL
            audio?.isSpeakerphoneOn = !ear
        }
        val cur = mp ?: return
        val path = curPath ?: return
        val at = runCatching { cur.currentPosition }.getOrDefault(pos)
        val was = playing
        runCatching { cur.release() }
        mp = null
        runCatching {
            val p = player(path, ear)
            p.seekTo(at); mp = p
            if (was) { p.start(); applySpeed() }
        }.onFailure { playing = false }
    }

    /** Waveforms and transcripts, worked out once per message. */
    val waves = mutableStateMapOf<String, FloatArray>()
    val texts = mutableStateMapOf<String, String>()
    val working = mutableStateMapOf<String, Boolean>()
    /** Words heard so far while a transcript is still being worked out, so they appear as they come. */
    val live = mutableStateMapOf<String, String>()

    fun toggle(k: String, path: String, startAt: Float = -1f) {
        val cur = mp
        if (key == k && cur != null) {
            if (startAt >= 0f) seekTo(startAt)
            if (playing && startAt < 0f) { cur.pause(); playing = false } else { cur.start(); applySpeed(); playing = true }
            return
        }
        stop()
        runCatching {
            val p = player(path, onEar)
            mp = p; key = k; dur = p.duration; curPath = path
            if (startAt > 0f) p.seekTo((startAt * p.duration).toInt())
            p.start(); applySpeed(); playing = true
        }
    }

    fun seekTo(frac: Float) { mp?.let { val to = (frac.coerceIn(0f, 1f) * it.duration).toInt(); it.seekTo(to); pos = to } }

    fun cycleSpeed() {
        speed = when (speed) { 1f -> 1.5f; 1.5f -> 2f; else -> 1f }
        if (playing) applySpeed()
    }

    // Changing speed while paused would start playback, so it's only applied while playing.
    private fun applySpeed() { runCatching { mp?.let { it.playbackParams = it.playbackParams.setSpeed(speed) } } }

    fun tick() { val p = mp ?: return; if (playing) pos = runCatching { p.currentPosition }.getOrDefault(pos) }

    fun stop() {
        runCatching { mp?.release() }
        mp = null; key = null; playing = false; pos = 0; dur = 0; curPath = null
        if (onEar) toEar(null, false)
    }
}

/** A voice message: play/pause, a waveform you can tap or drag to jump, speed, and a transcript. */
@Composable
fun VoicePlayer(m: Msg, ref: MediaRef, path: String, busy: Boolean, shape: RoundedCornerShape, bg: Brush, fg: Color, sub: Color, me: Boolean) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val k = ref.id.ifEmpty { m.key }
    val active = Voice.key == k
    val playing = active && Voice.playing
    var fileDur by remember(path) { mutableIntStateOf(0) }
    LaunchedEffect(path) {
        if (path.isEmpty()) return@LaunchedEffect
        fileDur = withContext(Dispatchers.IO) {
            runCatching { android.media.MediaMetadataRetriever().run { setDataSource(path); val d = extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toInt() ?: 0; release(); d } }.getOrDefault(0)
        }
        if (Voice.waves[k] == null) Voice.waves[k] = waveOf(path)
        Transcripts.mask = repo.prefs.state.on("maskWords")
        Voice.texts[k] ?: Transcripts.load(ctx, k)?.let { Voice.texts[k] = it }
        if (repo.prefs.state.on("autoTranscribe") && Voice.texts[k] == null && canTranscribe(ctx)) Transcripts.run(ctx, k, path) { repo.toast(it) }
    }
    LaunchedEffect(playing) { while (playing) { Voice.tick(); delay(50) } }
    val dur = if (active && Voice.dur > 0) Voice.dur else fileDur
    val progress = if (active && dur > 0) Voice.pos.toFloat() / dur else 0f
    val placeholder = remember(k) { FloatArray(32) { i -> (0.3f + ((k.hashCode() shr (i % 16)) and 7) / 10f).coerceIn(0.25f, 1f) } }
    val bars = Voice.waves[k] ?: placeholder
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok && path.isNotEmpty()) scope.launch { Transcripts.run(ctx, k, path) { repo.toast(it) } } else if (!ok) repo.toast("Allow the microphone to transcribe voice messages")
    }
    val chip = if (me) Color.White.copy(alpha = 0.2f) else t.tone
    // Sized to fit its words every time (an animated size here could get stuck short and cut off the buttons).
    Column(Modifier.widthIn(max = 280.dp).clip(shape).background(bg).padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(chip).clickable {
                    if (path.isEmpty()) repo.ensureMedia(ref, manual = true) else Voice.toggle(k, path)
                },
                contentAlignment = Alignment.Center,
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
                else if (path.isEmpty()) Ico(Icons.download, fg, 17.dp, 2f)
                else Ico(if (playing) Icons.pause else Icons.play, fg, 16.dp, 1f, fill = fg)
            }
            Spacer(Modifier.width(10.dp))
            // The waveform: what's played is solid, the rest faded. Tap or drag anywhere on it to jump.
            var waveW by remember { mutableIntStateOf(1) }
            Row(
                Modifier.weight(1f).height(32.dp).onSizeChanged { waveW = it.width.coerceAtLeast(1) }
                    .pointerInput(k, path) {
                        detectTapGestures { o -> if (path.isNotEmpty()) Voice.toggle(k, path, (o.x / waveW).coerceIn(0f, 1f)) }
                    }
                    .pointerInput(k, path) {
                        detectHorizontalDragGestures(
                            onDragStart = { o -> if (path.isNotEmpty() && Voice.key != k) Voice.toggle(k, path, (o.x / waveW).coerceIn(0f, 1f)) },
                        ) { ch, _ -> if (Voice.key == k) Voice.seekTo(ch.position.x / waveW) }
                    },
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                bars.forEachIndexed { i, h ->
                    val on = (i + 0.5f) / bars.size <= progress
                    Box(Modifier.width(3.dp).height((4f + 26f * h).dp).clip(RoundedCornerShape(2.dp)).background(if (on) fg else fg.copy(alpha = 0.38f)))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                val shown = if (active && Voice.pos > 0) Voice.pos else dur
                val secs = shown / 1000
                T(if (shown > 0) "%d:%02d".format(secs / 60, secs % 60) else "Voice", size = 12.5.sp, weight = FontWeight.SemiBold, color = fg)
                Spacer(Modifier.height(3.dp))
                val sp = if (active) Voice.speed else 1f
                Box(
                    Modifier.clip(RoundedCornerShape(9.dp)).background(chip).clickable { if (!active && path.isNotEmpty()) Voice.toggle(k, path); Voice.cycleSpeed() }
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) { T(if (sp == 1f) "1×" else if (sp == 1.5f) "1.5×" else "2×", size = 11.sp, weight = FontWeight.Bold, color = fg) }
            }
        }
        val text = Voice.texts[k]
        val working = Voice.working[k] == true
        if (text != null || working) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(1.dp).background(fg.copy(alpha = 0.16f)))
            Spacer(Modifier.height(7.dp))
            if (working) {
                // Words appear as they're heard, with a soft pulsing dot while it keeps listening.
                val sofar = Voice.live[k].orEmpty()
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.Bottom) {
                    T(sofar.ifEmpty { "Listening…" }, size = 14.sp, color = if (sofar.isEmpty()) sub else fg, lineHeight = 19.sp, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp))
                    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "stt")
                    val a by pulse.animateFloat(0.25f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(600), androidx.compose.animation.core.RepeatMode.Reverse), label = "sttDot")
                    Box(Modifier.padding(bottom = 6.dp).size(6.dp).graphicsLayer { alpha = a }.clip(CircleShape).background(fg))
                }
            } else if (text.isNullOrBlank()) {
                T("No words heard in this one", size = 14.sp, color = sub, lineHeight = 19.sp, modifier = Modifier.padding(horizontal = 8.dp))
            } else {
                // Three lines to start. Long ones get a toggle to read the whole thing, like Google Messages.
                var open by remember(k) { mutableStateOf(false) }
                var cut by remember(k, text) { mutableStateOf(false) }
                val clip = androidx.compose.ui.platform.LocalClipboardManager.current
                androidx.compose.material3.Text(
                    text, maxLines = if (open) Int.MAX_VALUE else 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    onTextLayout = { if (!open) cut = it.hasVisualOverflow },
                    style = androidx.compose.ui.text.TextStyle(fontFamily = com.jpetrydesign.pyng.ui.theme.Geist, fontSize = 14.sp, lineHeight = 19.sp, color = fg),
                    // Hold the words to copy them.
                    modifier = Modifier.padding(horizontal = 8.dp).pointerInput(text) {
                        detectTapGestures(onLongPress = { clip.setText(androidx.compose.ui.text.AnnotatedString(text)); repo.toast("Transcript copied") })
                    },
                )
                Row(Modifier.padding(start = 2.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (cut || open) Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(chip).clickable { open = !open }.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6", fg, 13.dp, 2.4f)
                        Spacer(Modifier.width(5.dp))
                        T(if (open) "Hide transcript" else "Full transcript", size = 12.5.sp, weight = FontWeight.SemiBold, color = fg)
                    }
                    // Not quite right? Hear it again.
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                            if (path.isEmpty()) return@clickable
                            Transcripts.forget(ctx, k)
                            if (canTranscribe(ctx)) scope.launch { Transcripts.run(ctx, k, path) { repo.toast(it) } } else askMic.launch(Manifest.permission.RECORD_AUDIO)
                        }.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico(Icons.refresh, sub, 12.dp, 2.2f)
                        Spacer(Modifier.width(4.dp))
                        T("Redo", size = 12.sp, weight = FontWeight.SemiBold, color = sub)
                    }
                }
            }
        } else if (path.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.padding(start = 48.dp).clip(RoundedCornerShape(12.dp)).background(chip).clickable {
                    if (canTranscribe(ctx)) scope.launch { Transcripts.run(ctx, k, path) { repo.toast(it) } } else askMic.launch(Manifest.permission.RECORD_AUDIO)
                }.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(Icons.textSize, fg, 14.dp, 2f)
                Spacer(Modifier.width(5.dp))
                T("Transcribe", size = 12.5.sp, weight = FontWeight.SemiBold, color = fg)
            }
        }
    }
}

private fun hasMic(ctx: Context) = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** Whisper runs without the microphone; only the fallback engine needs it. */
private fun canTranscribe(ctx: Context) = !Transcripts.needsMic() || hasMic(ctx)

/** Reads the recording and boils it down to [n] bar heights, 0 to 1. */
private suspend fun waveOf(path: String, n: Int = 32): FloatArray = withContext(Dispatchers.IO) {
    runCatching {
        val levels = FloatArray(n)
        decodePcm(path) { samples, count, frac, _, _ ->
            var sum = 0.0
            var i = 0
            while (i < count) { val v = samples[i].toDouble(); sum += v * v; i += 2 }
            val rms = sqrt(sum / maxOf(1, count / 2)).toFloat() / 32768f
            val b = (frac * n).toInt().coerceIn(0, n - 1)
            if (rms > levels[b]) levels[b] = rms
        }
        // Fill any gaps, then scale so the loudest bar is full height.
        for (i in 1 until n) if (levels[i] == 0f) levels[i] = levels[i - 1] * 0.8f
        val top = levels.maxOrNull()?.takeIf { it > 0.0001f } ?: return@runCatching null
        FloatArray(n) { (sqrt(levels[it] / top)).coerceIn(0.12f, 1f) }
    }.getOrNull() ?: FloatArray(n) { 0.3f + ((path.hashCode() shr (it % 16)) and 7) / 12f }
}

/**
 * Decodes an audio file to 16-bit samples, handing each chunk to [chunk] with how far through
 * the recording it is (0 to 1) and the sample rate and channel count. Returns the final rate and channels.
 */
private fun decodePcm(path: String, chunk: (ShortArray, Int, Float, Int, Int) -> Unit): Pair<Int, Int> {
    val ex = MediaExtractor()
    ex.setDataSource(path)
    val track = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
    ex.selectTrack(track)
    val fmt = ex.getTrackFormat(track)
    val durUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 0L
    var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
    var channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
    val codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
    codec.configure(fmt, null, null, 0)
    codec.start()
    val info = MediaCodec.BufferInfo()
    var inDone = false
    var outDone = false
    var guard = 0
    var buf = ShortArray(8192)
    try {
        while (!outDone && guard++ < 400_000) {
            if (!inDone) {
                val i = codec.dequeueInputBuffer(5_000)
                if (i >= 0) {
                    val ib = codec.getInputBuffer(i)!!
                    val size = ex.readSampleData(ib, 0)
                    if (size < 0) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                    else { codec.queueInputBuffer(i, 0, size, ex.sampleTime, 0); ex.advance() }
                }
            }
            val o = codec.dequeueOutputBuffer(info, 5_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val f = codec.outputFormat
                rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else if (o >= 0) {
                val ob = codec.getOutputBuffer(o)
                if (ob != null && info.size > 0) {
                    ob.position(info.offset); ob.limit(info.offset + info.size)
                    val sb = ob.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    val count = sb.remaining()
                    if (buf.size < count) buf = ShortArray(count)
                    sb.get(buf, 0, count)
                    chunk(buf, count, if (durUs > 0) (info.presentationTimeUs.toDouble() / durUs).toFloat().coerceIn(0f, 1f) else 0f, rate, channels)
                }
                codec.releaseOutputBuffer(o, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
            }
        }
    } finally {
        runCatching { codec.stop() }; runCatching { codec.release() }; runCatching { ex.release() }
    }
    return rate to channels
}

/** Turns voice messages into text with the phone's own speech recognition. Nothing leaves the phone. */
object Transcripts {
    /** Bleep out swear words (off unless turned on in Settings, Chats). */
    @Volatile var mask = false
    // Kept apart by setting, so changing it gives a fresh transcript instead of an old bleeped one.
    private fun file(ctx: Context, key: String) = File(File(ctx.filesDir, "transcripts").apply { mkdirs() }, key.replace(Regex("[^A-Za-z0-9_-]"), "_") + (if (mask) ".v4m.txt" else ".v4.txt"))

    fun load(ctx: Context, key: String): String? = runCatching { file(ctx, key).takeIf { it.exists() }?.readText() }.getOrNull()

    /** Drops a transcript so it can be worked out again. */
    fun forget(ctx: Context, key: String) { Voice.texts.remove(key); runCatching { file(ctx, key).delete() } }

    /**
     * Tidies what the recognizer hands back: capitals at the start of sentences, a proper "I",
     * no doubled spaces, and a full stop at the end if it trails off without one.
     */
    fun tidy(raw: String): String {
        var t = raw.replace(Regex("\\s+"), " ").trim()
        if (t.isEmpty()) return t
        t = t.replace(Regex("(?<=^|\\s)i(?=(\\s|'|’|$|[.,!?]))"), "I")
        t = Regex("(^|[.!?]\\s+)([a-z])").replace(t) { it.groupValues[1] + it.groupValues[2].uppercase() }
        if (t.last().isLetterOrDigit()) t += "."
        return t
    }

    /** Whisper needs nothing from you; the phone's own speech engine (the fallback) needs the microphone permission. */
    fun needsMic(): Boolean = !com.jpetrydesign.pyng.data.Whisper.available

    suspend fun run(ctx: Context, key: String, path: String, say: (String) -> Unit) {
        if (Voice.working[key] == true) return
        Voice.working[key] = true
        try {
            val audio = withContext(Dispatchers.IO) { runCatching { toFloat16k(path) }.onFailure { android.util.Log.w("PyngVoice", "couldn't read $path", it) }.getOrNull() }
            if (audio == null) { say("Couldn't read this voice message"); return }
            Voice.live.remove(key)
            val live: (String) -> Unit = { Voice.live[key] = tidyLive(clean(it)) }
            // Whisper first: it hears the whole message in one go, pauses and all.
            var raw = withTimeoutOrNull(300_000) { com.jpetrydesign.pyng.data.Whisper.transcribe(ctx, audio, live) }
            if (raw == null) {
                if (Build.VERSION.SDK_INT < 33) { say("Couldn't transcribe this one"); return }
                val pcm = withContext(Dispatchers.IO) { runCatching { toPcmFile(ctx, audio) }.getOrNull() }
                if (pcm == null) { say("Couldn't read this voice message"); return }
                raw = withTimeoutOrNull(240_000) { recognizeAll(ctx, pcm) { Voice.live[key] = it } }
                pcm.delete()
            }
            if (raw == null) { say("Couldn't transcribe this one"); return }
            val text = tidy(clean(raw))
            Voice.texts[key] = text
            runCatching { file(ctx, key).writeText(text) }
        } finally {
            Voice.working.remove(key)
            Voice.live.remove(key)
        }
    }

    /** Drops anything Whisper puts in brackets ("[BLANK_AUDIO]", "(music)") and hides swear words if that's turned on. */
    private fun clean(raw: String): String {
        var t = raw.replace(Regex("\\[[^\\]]*]|\\([^)]*\\)|♪"), " ")
        if (mask) t = SWEARS.replace(t) { m -> m.value.first() + "*".repeat(m.value.length - 1) }
        return t.replace(Regex("\\s+"), " ").trim()
    }

    private val SWEARS = Regex(
        "\\b(fuck\\w*|motherfuck\\w*|shit\\w*|bullshit|bitch\\w*|asshole\\w*|bastard\\w*|cunt\\w*|dick|dickhead|pussy|cock|whore|slut|damn|goddamn|piss\\w*)\\b",
        RegexOption.IGNORE_CASE,
    )

    /** The whole recording as 16 kHz mono, which is what both engines want. */
    private fun toFloat16k(path: String): FloatArray {
        var mono = FloatArray(1 shl 16)
        var n = 0
        var srcRate = 16_000
        decodePcm(path) { s, count, _, rate, channels ->
            val chs = channels.coerceAtLeast(1)
            srcRate = rate.coerceAtLeast(8_000)
            var i = 0
            while (i + chs - 1 < count) {
                var v = 0
                for (c in 0 until chs) v += s[i + c]
                if (n == mono.size) mono = mono.copyOf(mono.size * 2)
                mono[n++] = v / chs / 32768f
                i += chs
            }
        }
        if (n == 0) return FloatArray(0)
        if (srcRate == 16_000) return mono.copyOf(n)
        // Straight-line resampling between neighbouring samples, up or down.
        val ratio = srcRate / 16_000.0
        val outN = (n / ratio).toInt().coerceAtLeast(1)
        return FloatArray(outN) { j ->
            val x = j * ratio
            val a = x.toInt().coerceAtMost(n - 1)
            val b = (a + 1).coerceAtMost(n - 1)
            val f = (x - a).toFloat()
            mono[a] * (1f - f) + mono[b] * f
        }
    }

    private fun toPcmFile(ctx: Context, audio: FloatArray): File {
        val out = File(ctx.cacheDir, "stt-" + System.nanoTime() + ".pcm")
        java.io.BufferedOutputStream(out.outputStream()).use { bos ->
            for (v in audio) {
                val s = (v * 32767f).toInt().coerceIn(-32768, 32767)
                bos.write(s and 0xFF); bos.write((s shr 8) and 0xFF)
            }
        }
        return out
    }

    /**
     * The recognizer is built for live speech, and on a long recording it can drop whole stretches.
     * So the audio is cut into short pieces at natural pauses, each piece is heard on its own with a
     * little silence around it, and the pieces are joined back up.
     */
    private suspend fun recognizeAll(ctx: Context, pcm: File, onLive: (String) -> Unit = {}): String? {
        val bytes = withContext(Dispatchers.IO) { pcm.readBytes() }
        val n = bytes.size / 2
        if (n == 0) return ""
        fun sample(i: Int) = ((bytes[2 * i + 1].toInt() shl 8) or (bytes[2 * i].toInt() and 0xFF)).toShort().toInt()
        // Loudness in 50 ms steps, used to find the quietest spot to cut at.
        val step = 800
        val frames = FloatArray((n + step - 1) / step) { f ->
            var sum = 0.0; val from = f * step; val to = minOf(n, from + step)
            for (i in from until to) { val v = sample(i).toDouble(); sum += v * v }
            kotlin.math.sqrt(sum / maxOf(1, to - from)).toFloat()
        }
        val cuts = ArrayList<Int>()
        var start = 0
        val minLen = 16_000 * 7; val maxLen = 16_000 * 12
        while (n - start > maxLen) {
            val lo = (start + minLen) / step; val hi = minOf(frames.size - 1, (start + maxLen) / step)
            var best = lo
            for (f in lo..hi) if (frames[f] < frames[best]) best = f
            start = best * step + step / 2
            cuts += start
        }
        val bounds = listOf(0) + cuts + listOf(n)
        val out = ArrayList<String>()
        for (i in 0 until bounds.size - 1) {
            val from = bounds[i]; val to = bounds[i + 1]
            val piece = File(ctx.cacheDir, "stt-part-" + System.nanoTime() + ".pcm")
            withContext(Dispatchers.IO) {
                piece.outputStream().use { o ->
                    o.write(ByteArray(16_000 / 3 * 2))            // a third of a second of quiet before
                    o.write(bytes, from * 2, (to - from) * 2)
                    o.write(ByteArray(16_000 * 2 / 10 * 8))        // and some after, so the last words finish
                }
            }
            val before = out.joinToString(" ")
            val live: (String) -> Unit = { p -> onLive(tidyLive((before + " " + p).trim())) }
            val heard = withTimeoutOrNull(60_000) { recognize(ctx, piece, formatted = true, onLive = live) }
                ?: withTimeoutOrNull(60_000) { recognize(ctx, piece, formatted = false, onLive = live) }
            piece.delete()
            if (heard == null && out.isEmpty() && i == bounds.size - 2) return null
            heard?.trim()?.takeIf { it.isNotEmpty() }?.let { out += it }
            onLive(tidyLive(out.joinToString(" ")))
        }
        return out.joinToString(" ")
    }

    private fun tidyLive(s: String) = s.replace(Regex("\\s+"), " ").trim().replaceFirstChar { it.uppercase() }

    @android.annotation.SuppressLint("NewApi")
    private suspend fun recognize(ctx: Context, pcm: File, formatted: Boolean, onLive: (String) -> Unit = {}): String? = withContext(Dispatchers.Main) {
        val onDevice = runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx) }.getOrDefault(false)
        if (!onDevice && !SpeechRecognizer.isRecognitionAvailable(ctx)) return@withContext null
        val sr = if (onDevice) SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx) else SpeechRecognizer.createSpeechRecognizer(ctx)
        val pfd = ParcelFileDescriptor.open(pcm, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            suspendCancellableCoroutine { cont ->
                val parts = ArrayList<String>()
                var pending = ""   // words heard but not yet confirmed; kept if the session ends first
                fun all() = (parts + listOfNotNull(pending.takeIf { it.isNotEmpty() })).joinToString(" ")
                fun done(v: String?) { if (cont.isActive) cont.resume(v) }
                fun best(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(partialResults: Bundle?) { best(partialResults).takeIf { it.isNotEmpty() }?.let { pending = it; onLive(all()) } }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                    override fun onSegmentResults(segmentResults: Bundle) { best(segmentResults).takeIf { it.isNotEmpty() }?.let { parts += it }; pending = ""; onLive(all()) }
                    override fun onEndOfSegmentedSession() { done(all()) }
                    override fun onResults(results: Bundle?) { best(results).takeIf { it.isNotEmpty() }?.let { parts += it; pending = "" }; done(all()) }
                    override fun onError(error: Int) {
                        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) done(all())
                        else done(all().takeIf { it.isNotEmpty() })
                    }
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    // Words come through as said unless you've asked for them to be hidden.
                    .putExtra(RecognizerIntent.EXTRA_MASK_OFFENSIVE_WORDS, mask)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pfd)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, android.media.AudioFormat.ENCODING_PCM_16BIT)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16_000)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
                // Punctuation and capitals, where the phone's speech engine can do it.
                if (formatted) intent.putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY)
                // Hears which language it is, for voice messages that aren't in the phone's language.
                if (Build.VERSION.SDK_INT >= 34) intent.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                sr.startListening(intent)
                cont.invokeOnCancellation { runCatching { sr.cancel() } }
            }
        } finally {
            runCatching { sr.destroy() }
            runCatching { pfd.close() }
        }
    }
}

// ---------- shared contacts ----------

data class VCard(val name: String, val phones: List<String>, val emails: List<String>, val org: String, val photo: String?)

/** Reads a .vcf contact card: name, numbers, emails, company and its photo. */
fun parseVCard(ctx: Context, path: String): VCard? = runCatching {
    val raw = File(path).readText()
    // Long lines are folded onto the next line with a leading space; put them back together.
    val lines = raw.replace("\r\n", "\n").replace(Regex("\n[ \t]"), "").split("\n")
    var fn = ""; var n = ""; var org = ""; var photo: String? = null
    val phones = ArrayList<String>(); val emails = ArrayList<String>()
    for (l in lines) {
        val colon = l.indexOf(':'); if (colon < 0) continue
        val head = l.substring(0, colon).uppercase(); val v = l.substring(colon + 1).trim()
        val prop = head.substringBefore(';').substringAfter('.')
        when (prop) {
            "FN" -> fn = v
            "N" -> n = v.split(';').let { p -> listOfNotNull(p.getOrNull(1), p.getOrNull(2), p.getOrNull(0)).filter { it.isNotBlank() }.joinToString(" ") }
            "TEL" -> v.removePrefix("tel:").takeIf { it.isNotBlank() }?.let { phones += it }
            "EMAIL" -> v.takeIf { it.isNotBlank() }?.let { emails += it }
            "ORG" -> org = v.replace(';', ' ').trim()
            "PHOTO" -> {
                val data = v.substringAfter("base64,", v)
                if (head.contains("ENCODING=B") || head.contains("BASE64") || v.startsWith("data:")) runCatching {
                    val bytes = android.util.Base64.decode(data, android.util.Base64.DEFAULT)
                    val f = File(File(ctx.cacheDir, "vcard").apply { mkdirs() }, File(path).nameWithoutExtension + ".jpg")
                    f.writeBytes(bytes); photo = f.path
                }
            }
        }
    }
    val name = fn.ifBlank { n }.ifBlank { phones.firstOrNull() ?: "Contact" }
    VCard(name.replace("\\,", ","), phones.distinct(), emails.distinct(), org, photo)
}.getOrNull()

/** Which shared contact is open in the details sheet, if any. */
object ContactPeek { var card by mutableStateOf<VCard?>(null) }

/** A shared contact, shown like a contact card: photo, name, and View contact. */
@Composable
fun ContactCard(ref: MediaRef, path: String, busy: Boolean, me: Boolean, onLong: (() -> Unit)? = null) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    var card by remember(path) { mutableStateOf<VCard?>(null) }
    LaunchedEffect(path) { if (path.isNotEmpty()) card = withContext(Dispatchers.IO) { parseVCard(ctx, path) } }
    LaunchedEffect(ref.id) { if (path.isEmpty()) repo.ensureMedia(ref) }
    val shape = RoundedCornerShape(22.dp)
    val c = card
    val name = c?.name ?: ref.name.removeSuffix(".vcf").ifBlank { "Contact" }
    Column(
        Modifier.width(240.dp).clip(shape).background(if (t.dark) t.neutral else t.card).holdable(onLong) {
            if (c != null) ContactPeek.card = c else repo.ensureMedia(ref, manual = true)
        },
    ) {
        Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c?.photo, initialsOf(name), 44.dp, t.tone, t.p)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(name, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1)
                T(c?.phones?.firstOrNull() ?: if (busy) "Loading…" else "Contact", size = 12.5.sp, color = t.soft, maxLines = 1)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.hair))
        Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
            if (busy && c == null) CircularProgressIndicator(Modifier.size(18.dp), color = t.p, strokeWidth = 2.dp)
            else T("View contact", size = 14.sp, weight = FontWeight.SemiBold, color = t.p)
        }
    }
    @Suppress("UNUSED_VARIABLE") val unused = me
}

/** The details of a shared contact, with Add to contacts and Message. Lives at the chat screen's root. */
@Composable
fun ContactSheet() {
    val t = LocalTok.current
    val ctx = LocalContext.current
    val repo = LocalRepo.current
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val shown = ContactPeek.card
    var last by remember { mutableStateOf<VCard?>(null) }
    if (shown != null) last = shown
    Sheet(shown != null, onDismiss = { ContactPeek.card = null }) {
        val c = last ?: return@Sheet
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(6.dp))
            Avatar(c.photo, initialsOf(c.name), 84.dp, t.tone, t.p)
            Spacer(Modifier.height(12.dp))
            T(c.name, size = 22.sp, weight = FontWeight.Bold, align = TextAlign.Center)
            if (c.org.isNotBlank()) T(c.org, size = 13.5.sp, color = t.soft, align = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            val rows = c.phones.map { Icons.phone to it } + c.emails.map { Icons.message to it }
            if (rows.isNotEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.surface)) {
                rows.forEachIndexed { i, (ic, v) ->
                    if (i > 0) Hairline(start = 52.dp)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Ico(ic, t.soft, 19.dp)
                        Spacer(Modifier.width(15.dp))
                        T(v, size = 15.sp, weight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Add to contacts", {
                    runCatching {
                        val i = Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE)
                            .putExtra(ContactsContract.Intents.Insert.NAME, c.name)
                        c.phones.getOrNull(0)?.let { i.putExtra(ContactsContract.Intents.Insert.PHONE, it) }
                        c.phones.getOrNull(1)?.let { i.putExtra(ContactsContract.Intents.Insert.SECONDARY_PHONE, it) }
                        c.emails.getOrNull(0)?.let { i.putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
                        if (c.org.isNotBlank()) i.putExtra(ContactsContract.Intents.Insert.COMPANY, c.org)
                        ctx.startActivity(i)
                    }
                    ContactPeek.card = null
                }, Modifier.weight(1f), primary = false, height = 50.dp)
                val number = c.phones.firstOrNull()
                if (number != null) PillButton("Message", {
                    ContactPeek.card = null
                    scope.launch {
                        repo.startChat(listOf(number)).onSuccess { conv -> nav?.openChat(conv.id) }.onFailure { repo.toast("Couldn't start a chat with $number") }
                    }
                }, Modifier.weight(1f), height = 50.dp)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * While a voice message plays, the proximity sensor watches for the phone coming up to your ear:
 * the sound moves to the earpiece and the screen goes dark so your cheek can't tap anything.
 */
@Composable
fun RaiseToListen() {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val on = repo.prefs.state.on("raiseListen") && Voice.playing
    androidx.compose.runtime.DisposableEffect(on) {
        if (!on) return@DisposableEffect onDispose { }
        val sm = ctx.getSystemService(android.hardware.SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(android.hardware.Sensor.TYPE_PROXIMITY) ?: return@DisposableEffect onDispose { }
        val pm = ctx.getSystemService(android.os.PowerManager::class.java)
        val lock = runCatching { pm?.newWakeLock(android.os.PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "pyng:ear") }.getOrNull()
        val listener = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(e: android.hardware.SensorEvent) {
                val near = e.values.firstOrNull()?.let { it < minOf(5f, sensor.maximumRange) } == true
                Voice.toEar(ctx, near)
                runCatching { if (near) { if (lock?.isHeld == false) lock.acquire(10 * 60 * 1000L) } else if (lock?.isHeld == true) lock.release() }
            }
            override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
        }
        sm.registerListener(listener, sensor, android.hardware.SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {
            sm.unregisterListener(listener)
            runCatching { if (lock?.isHeld == true) lock.release() }
            Voice.toEar(ctx, false)
        }
    }
}
