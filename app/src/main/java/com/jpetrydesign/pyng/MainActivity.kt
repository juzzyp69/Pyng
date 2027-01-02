package com.jpetrydesign.pyng

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.jpetrydesign.pyng.data.LinkService
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.PyngRoot
import com.jpetrydesign.pyng.ui.Route
import com.jpetrydesign.pyng.ui.kit.Glow
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.PillButton
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.rememberTok
import com.jpetrydesign.pyng.ui.screens.CrashScreen
import com.jpetrydesign.pyng.ui.theme.LocalTok
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

class MainActivity : FragmentActivity() {

    private val app get() = application as PyngApp
    private lateinit var nav: Nav
    private var locked by mutableStateOf(false)
    private var lastStop = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = app.repo
        val demo = intent?.getBooleanExtra("demo", false) == true
        if (demo) setupDemo(intent)
        val p = repo.prefs.state
        val start: Route = when {
            demo -> demoRoute(intent.getStringExtra("route"))
            !repo.paired -> Route.Setup(if (p.setupDone) 2 else 0)
            !p.setupDone -> Route.Setup(3)
            else -> Route.Home
        }
        nav = Nav(start)
        locked = p.on("bioLock") && !demo
        handle(intent)
        setContent {
            var crash by remember { mutableStateOf(app.lastCrash()) }
            val t = rememberTok(repo)
            LaunchedEffect(repo.prefs.state.on("hideSwitcher")) {
                if (repo.prefs.state.on("hideSwitcher")) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            CompositionLocalProvider(LocalTok provides t, LocalRepo provides repo) {
                val report = crash
                when {
                    report != null -> CrashScreen(report) { app.clearCrash(); crash = null }
                    locked -> LockScreen { unlock() }
                    else -> PyngRoot(repo, nav)
                }
            }
        }
    }

    /** Sample data and settings for automated screenshots (adb only). */
    private fun setupDemo(i: Intent) {
        val repo = app.repo
        if (i.getBooleanExtra("promo", false)) {
            val inner = java.io.File(filesDir, "promo")
            repo.loadPromo(if (inner.isDirectory) inner else java.io.File(getExternalFilesDir(null), "promo"))
            // Clean frames for promo shots: no navigation bar or taskbar.
            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).hide(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
        } else repo.loadDemo()
        repo.demoOpen = i.getStringExtra("open")
        com.jpetrydesign.pyng.ui.screens.SceneClock.hour = i.getStringExtra("hour")?.toIntOrNull()
        // Build check: transcribe a sample recording and write the result to the log.
        if (com.jpetrydesign.pyng.ui.screens.Voice.working["voiceTest"] != true) i.getStringExtra("voiceTest")?.let { url ->
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                val clip = java.io.File(cacheDir, "voice-test.wav")
                val got = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { java.net.URL(url).openStream().use { inp -> clip.outputStream().use { inp.copyTo(it) } }; clip.length() }.getOrDefault(0L)
                }
                android.util.Log.i("PyngVoice", "voiceTest clip $got bytes")
                runCatching { java.io.File("/proc/cpuinfo").readLines().firstOrNull { it.startsWith("flags") || it.startsWith("Features") } }.getOrNull()?.let { android.util.Log.i("PyngVoice", "voiceTest cpu $it") }
                android.util.Log.i("PyngVoice", "voiceTest engine ${com.jpetrydesign.pyng.data.Whisper.info()}")
                val t0 = android.os.SystemClock.elapsedRealtime()
                com.jpetrydesign.pyng.ui.screens.Transcripts.run(this@MainActivity, "voiceTest", clip.path) { android.util.Log.i("PyngVoice", "voiceTest note: $it") }
                val text = com.jpetrydesign.pyng.ui.screens.Voice.texts["voiceTest"]
                android.util.Log.i("PyngVoice", "voiceTest whisper=${com.jpetrydesign.pyng.data.Whisper.available} ms=${android.os.SystemClock.elapsedRealtime() - t0} text=$text")
            }
        }
        repo.prefs.edit { pr ->
            // Screenshots skip the What's New card unless they ask for it.
            var x = pr.copy(toggles = pr.toggles + ("bioLock" to false) + ("todayMove" to i.getBooleanExtra("move", false)) + ("pureBlack" to i.getBooleanExtra("black", false)) + ("cats" to i.getBooleanExtra("cats", false)) + ("unknownFilter" to true),
                seenVersion = if (i.getBooleanExtra("whatsnew", false)) "" else BuildConfig.VERSION_NAME)
            i.getStringExtra("glass")?.let { x = x.copy(opts = x.opts + ("glass" to it)) }
            com.jpetrydesign.pyng.ui.kit.DebugFlags.off = i.getStringExtra("dbg")?.split(',')?.map { it.trim() }?.toSet() ?: emptySet()
            if (i.getBooleanExtra("freshlinks", false)) java.io.File(filesDir, "links2").deleteRecursively()
            x = x.copy(opts = x.opts + ("linkStyle" to (i.getStringExtra("linkstyle") ?: "Melt")))
            i.getStringExtra("mode")?.let { x = x.copy(mode = it) }
            i.getStringExtra("layout")?.let { x = x.copy(pinLayout = it) }
            i.getStringExtra("text")?.let { x = x.copy(textSize = it) }
            i.getStringExtra("theme")?.let { x = x.copy(themeKey = it) }
            i.getStringExtra("bubble")?.let { x = x.copy(bubble = it) }
            i.getStringExtra("wall")?.let { x = x.copy(defWall = it) }
            i.getStringExtra("pinstyle")?.let { x = x.copy(pinStyle = it) }
            // Each screenshot starts fresh: on Chats with the standard background unless it asks otherwise.
            x = x.copy(opts = x.opts + ("startOn" to (i.getStringExtra("start") ?: "")) + ("todayBack" to (i.getStringExtra("todaybg") ?: "Ocean")) + ("todayTint" to (i.getStringExtra("todaytint") ?: "")))
            x
        }
    }

    private fun demoRoute(r: String?): Route {
        val (k, arg) = (r ?: "home").split(":", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        return when (k) {
            "thread" -> Route.Thread(arg.ifEmpty { "c1" })
            "search" -> Route.Search
            "new" -> Route.NewChat()
            "newgroup" -> Route.NewChat(true)
            "share" -> { app.repo.pendingShare = com.jpetrydesign.pyng.data.Repo.Shared("Look at this place https://maps.app.goo.gl/pyng", emptyList()); Route.Share }
            "contact" -> Route.Contact(arg.ifEmpty { "c1" })
            "media" -> Route.Media(arg.ifEmpty { "c1" })
            "theme" -> Route.ChatTheme(arg.ifEmpty { "c1" })
            "settings" -> Route.Settings
            "section" -> Route.Section(arg)
            "appearance" -> Route.Appearance
            "profile" -> Route.Profile
            "react" -> Route.ReactPick
            "lists" -> Route.Lists(arg)
            "setup" -> Route.Setup(arg.toIntOrNull() ?: 0)
            "log" -> Route.Log
            else -> Route.Home
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        if (i?.action == "new" && app.repo.paired) { nav.go(Route.NewChat()); return }
        // Shared from another app: copy what was shared, then let you pick who it goes to.
        if (i?.action == Intent.ACTION_SEND || i?.action == Intent.ACTION_SEND_MULTIPLE) {
            val repo = app.repo
            if (!repo.paired) { repo.toast("Sign in to Pyng first, then share again"); return }
            val text = listOfNotNull(i.getStringExtra(Intent.EXTRA_SUBJECT)?.takeIf { s -> i.getStringExtra(Intent.EXTRA_TEXT)?.contains(s) != true }, i.getStringExtra(Intent.EXTRA_TEXT))
                .joinToString("\n").trim()
            @Suppress("DEPRECATION")
            val uris: List<android.net.Uri> = if (i.action == Intent.ACTION_SEND_MULTIPLE) i.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM).orEmpty()
                else listOfNotNull(i.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM))
            lifecycleScope.launch {
                val files = uris.take(10).mapNotNull { u -> repo.importUri(u) }
                if (text.isBlank() && files.isEmpty()) { repo.toast("Nothing to share"); return@launch }
                repo.pendingShare = com.jpetrydesign.pyng.data.Repo.Shared(text, files)
                // Picked a chat right in the share sheet: open it with this in the box, ready to send.
                val direct = i.getStringExtra(androidx.core.content.pm.ShortcutManagerCompat.EXTRA_SHORTCUT_ID)?.takeIf { repo.convs.containsKey(it) }
                if (direct != null) { nav.home(); nav.openChat(direct) } else { nav.home(); nav.go(Route.Share) }
            }
            return
        }
        // A text link from another app (sms:, smsto:): open that person's chat with any message filled in.
        val scheme = i?.data?.scheme?.lowercase()
        if ((i?.action == Intent.ACTION_SENDTO || i?.action == Intent.ACTION_VIEW) && scheme in setOf("sms", "smsto", "mms", "mmsto")) {
            val repo = app.repo
            if (!repo.paired) { repo.toast("Sign in to Pyng first"); return }
            val raw = i?.data?.schemeSpecificPart.orEmpty()
            val numbers = raw.substringBefore('?').split(',', ';').map { android.net.Uri.decode(it).trim() }.filter { n -> n.any(Char::isDigit) }
            val body = i?.getStringExtra("sms_body") ?: i?.getStringExtra(Intent.EXTRA_TEXT)
                ?: raw.substringAfter('?', "").split('&').firstOrNull { it.startsWith("body=") }?.substringAfter('=')?.let(android.net.Uri::decode).orEmpty()
            if (numbers.isEmpty()) { nav.home(); nav.go(Route.NewChat()); return }
            lifecycleScope.launch {
                fun key(n: String) = n.filter(Char::isDigit).takeLast(10)
                val want = numbers.map(::key).toSet()
                val have = repo.convs.values.firstOrNull { c -> c.others.map { key(it.number) }.toSet() == want }
                val conv = have ?: repo.startChat(numbers).getOrElse { repo.toast(it.message ?: "Couldn't open that chat"); return@launch }
                if (body.isNotBlank()) repo.pendingShare = com.jpetrydesign.pyng.data.Repo.Shared(body, emptyList())
                nav.home(); nav.openChat(conv.id)
            }
            return
        }
        val chat = i?.getStringExtra("chat") ?: return
        if (app.repo.paired && app.repo.prefs.state.setupDone) nav.openChat(chat, i?.getStringExtra("msg")?.takeIf { it.isNotEmpty() })
    }

    override fun onStart() {
        super.onStart()
        val repo = app.repo
        repo.foreground = true
        if (repo.prefs.state.on("bioLock") && System.currentTimeMillis() - lastStop > 60_000 && lastStop > 0) locked = true
        if (locked) unlock()
        if (!repo.demo) com.jpetrydesign.pyng.data.Link.foreground(app)
        // Opening Pyng clears every text alert and the app icon's count. Chats stay unread until you open them.
        if (!repo.demo) runCatching { com.jpetrydesign.pyng.data.Notifier.clearAll(this) }
    }

    override fun onStop() {
        super.onStop()
        app.repo.foreground = false
        lastStop = System.currentTimeMillis()
        if (!app.repo.demo) com.jpetrydesign.pyng.data.Link.background(app)
    }

    private fun unlock() {
        val bm = BiometricManager.from(this)
        val kinds = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (bm.canAuthenticate(kinds) != BiometricManager.BIOMETRIC_SUCCESS) { locked = false; return }
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { locked = false }
        })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Unlock Messages").setAllowedAuthenticators(kinds).build())
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    val t = LocalTok.current
    Box(Modifier.fillMaxSize()) {
        Glow()
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(84.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.shield, t.p, 36.dp, 1.8f) }
            Spacer(Modifier.height(16.dp))
            T("Messages is locked", size = 20.sp, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(20.dp))
            PillButton("Unlock", onUnlock)
        }
    }
}
