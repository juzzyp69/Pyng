package com.jpetrydesign.pyng.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Whisper, built into the app: turns a voice message into text on the phone.
 * It hears the whole recording at once, so it doesn't stop at pauses the way live dictation does.
 * The model ships inside the app; nothing is downloaded and no audio leaves the phone.
 */
object Whisper {
    private const val MODEL = "whisper/base.bin"

    /** Whether the engine loaded on this phone; if not, transcripts fall back to the phone's own speech engine. */
    val available: Boolean by lazy {
        fastChip() && runCatching { System.loadLibrary("pyngvoice"); true }.getOrDefault(false)
    }

    /** Whisper is built for chips with fast int8/half-float math; this checks the phone has it before loading. */
    private fun fastChip(): Boolean = runCatching {
        val info = java.io.File("/proc/cpuinfo").readText()
        val words = Regex("^(Features|flags)\\s*:(.*)$", RegexOption.MULTILINE).findAll(info).flatMap { it.groupValues[2].trim().split(Regex("\\s+")) }.toSet()
        when (android.os.Build.SUPPORTED_ABIS.firstOrNull()) {
            "arm64-v8a" -> "asimddp" in words && "asimdhp" in words
            "x86_64" -> listOf("avx2", "fma", "f16c").all { it in words }
            else -> false
        }
    }.getOrDefault(false)

    private val lock = Mutex()
    private var handle = 0L
    private var idle: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    /** Called by the engine as words come in. */
    class Sink(private val f: (String) -> Unit) {
        @androidx.annotation.Keep
        fun onText(b: ByteArray) = f(String(b, Charsets.UTF_8))
    }

    private fun threads(): Int = Runtime.getRuntime().availableProcessors().let { (it - 2).coerceIn(2, 6) }

    /**
     * 16 kHz mono samples in, text out. Null if it couldn't run. One at a time; the model stays loaded
     * for a minute after the last one so a few messages in a row don't each wait for it.
     */
    suspend fun transcribe(ctx: Context, audio: FloatArray, onLive: (String) -> Unit = {}): String? {
        if (!available || audio.isEmpty()) return null
        return lock.withLock {
            idle?.cancel()
            try {
                withContext(Dispatchers.Default) {
                    if (handle == 0L) handle = nativeLoad(ctx.applicationContext.assets, MODEL)
                    if (handle == 0L) return@withContext null
                    val h = handle
                    suspendCancellableCoroutine { cont ->
                        cont.invokeOnCancellation { nativeStop() }
                        val bytes = nativeRun(h, audio, threads(), Sink(onLive))
                        cont.resume(bytes?.let { String(it, Charsets.UTF_8) })
                    }
                }
            } finally {
                idle = scope.launch {
                    delay(60_000)
                    lock.withLock { if (handle != 0L) { nativeFree(handle); handle = 0L } }
                }
            }
        }
    }

    private external fun nativeLoad(assets: android.content.res.AssetManager, name: String): Long
    private external fun nativeFree(handle: Long)
    /** What the engine was built with, for the build check's log. */
    fun info(): String = if (available) runCatching { nativeInfo() }.getOrDefault("") else "not loaded"

    private external fun nativeInfo(): String
    private external fun nativeStop()
    private external fun nativeRun(handle: Long, audio: FloatArray, threads: Int, sink: Sink): ByteArray?
}
