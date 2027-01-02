package com.jpetrydesign.pyng.ui.screens

import com.jpetrydesign.pyng.ui.kit.pane
import com.jpetrydesign.pyng.ui.kit.plate
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings as SysSettings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.spring
import com.jpetrydesign.pyng.ui.kit.Springs
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.BuildConfig
import com.jpetrydesign.pyng.PyngApp
import com.jpetrydesign.pyng.data.LinkService
import com.jpetrydesign.pyng.data.ScheduleWorker
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.Route
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.Card
import com.jpetrydesign.pyng.ui.kit.Chips
import com.jpetrydesign.pyng.ui.kit.CircleButton
import com.jpetrydesign.pyng.ui.kit.EmojiData
import com.jpetrydesign.pyng.ui.kit.Glow
import com.jpetrydesign.pyng.ui.kit.Hairline
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.ListRow
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Page
import com.jpetrydesign.pyng.ui.kit.PillButton
import com.jpetrydesign.pyng.ui.kit.SectionLabel
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.theme.swatchOf
import com.jpetrydesign.pyng.ui.kit.Toggle
import com.jpetrydesign.pyng.ui.kit.enter
import com.jpetrydesign.pyng.ui.kit.initialsOf
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.Geist
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Palettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class Sec(val key: String, val title: String, val icon: String, val sub: String)

@Composable
fun SettingsScreen(nav: Nav) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val conn by repo.hub.connection.collectAsState()
    val pal = Palettes.byKey(p.themeKey, p.c1, p.c2)
    Page("Settings", { nav.back() }) {
        // Search every setting by name: type "typing" and jump straight to it.
        var q by remember { mutableStateOf("") }
        val sShape = RoundedCornerShape(24.dp)
        Row(
            Modifier.enter(0).fillMaxWidth().height(48.dp).clip(sShape).background(t.plate).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Ico(Icons.search, t.soft, 18.dp)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) T("Search settings", size = 15.sp, color = t.soft)
                androidx.compose.foundation.text.BasicTextField(
                    q, { q = it }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = t.ink, fontSize = 15.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(t.p), modifier = Modifier.fillMaxWidth(),
                )
            }
            if (q.isNotEmpty()) Box(Modifier.size(30.dp).clip(CircleShape).clickable { q = "" }, contentAlignment = Alignment.Center) { Ico(Icons.close, t.soft, 15.dp, 2.2f) }
        }
        Spacer(Modifier.height(12.dp))
        val words = q.trim().lowercase().split(" ").filter { it.isNotEmpty() }
        if (words.isNotEmpty()) {
            val hits = SETTINGS_INDEX.filter { h -> val hay = (h.label + " " + h.where).lowercase(); words.all { it in hay } }
                .sortedBy { h -> if (h.label.lowercase().startsWith(words.first())) 0 else 1 }
            if (hits.isEmpty()) T("Nothing called that", size = 14.sp, color = t.soft, modifier = Modifier.fillMaxWidth().padding(top = 24.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
            else Card {
                hits.forEachIndexed { i, h ->
                    if (i > 0) Hairline()
                    ListRow(h.label, h.where, onClick = { nav.go(h.route) })
                }
            }
        } else {
        val shape = RoundedCornerShape(26.dp)
        Row(Modifier.enter(0).fillMaxWidth().clip(shape).pane(shape).clickable { nav.go(Route.Profile) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.profilePhoto.ifEmpty { null }, initialsOf(p.profileName.ifBlank { "Me" }), 58.dp, t.tone, t.p, 20.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T(p.profileName.ifBlank { "Your profile" }, size = 18.sp, weight = FontWeight.SemiBold)
            }
            Ico(Icons.chev, t.faint, 16.dp, 2f)
        }
        Spacer(Modifier.height(12.dp))
        val tiles = listOf(
            Triple(Icons.archive, "Archived", repo.convs.values.count { it.status == "archived" }) to "archived",
            Triple(Icons.star, "Starred", p.starred.size) to "starred",
            Triple(Icons.clock, "Scheduled", p.scheduled.size) to "scheduled",
            Triple(Icons.trash, "Trash", p.trash.size) to "trash",
        )
        // One slim row of four: icon, name, and a count only when there's something in it.
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.plate).padding(vertical = 6.dp)) {
            tiles.forEachIndexed { i, (x, kind) ->
                Column(
                    Modifier.weight(1f).enter(1 + i, pop = true).clip(RoundedCornerShape(18.dp)).press(0.95f) { nav.go(Route.Lists(kind)) }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        Ico(x.first, t.p, 20.dp)
                        if (x.third > 0) Box(
                            Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-8).dp).height(17.dp).widthIn(min = 17.dp)
                                .clip(RoundedCornerShape(9.dp)).background(t.tone).padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) { T(if (x.third > 99) "99+" else "${x.third}", size = 10.5.sp, weight = FontWeight.SemiBold, color = t.p, maxLines = 1) }
                    }
                    Spacer(Modifier.height(7.dp))
                    T(x.second, size = 12.sp, color = t.soft, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Six groups. Each opens one page; less-used switches sit lower down on it.
        val relink = conn == "relink"
        val secs = listOf(
            Sec("chats", "Chats", Icons.message, ""),
            Sec("notifications", "Notifications", Icons.bell, if (p.on("notif")) "On" else "Off"),
            Sec("appearance", "Appearance", Icons.palette, ""),
            Sec("privacy", "Privacy & security", Icons.shield, if (relink) "Link again" else ""),
            Sec("storage", "Storage & backup", Icons.storage, ""),
            Sec("about", "Help & about", Icons.about, BuildConfig.VERSION_NAME),
        )
        Card {
            secs.forEachIndexed { i, s ->
                if (i > 0) Hairline()
                Box(Modifier.enter(4 + i)) {
                    // Just the name, with its current value where there's one worth seeing.
                    ListRow(s.title, null, s.icon, onClick = { if (s.key == "appearance") nav.go(Route.Appearance) else nav.go(Route.Section(s.key)) }, trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (s.key == "appearance") Box(Modifier.size(22.dp).clip(CircleShape).background(swatchOf(pal)).border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape))
                            else if (s.sub.isNotEmpty()) T(s.sub, size = 14.sp, color = if (s.key == "privacy") t.danger else t.soft, maxLines = 1)
                            Spacer(Modifier.width(10.dp))
                            Ico(Icons.chev, t.faint, 16.dp, 2f)
                        }
                    })
                }
            }
        }
        }
    }
}

@Composable
private fun TogRow(label: String, key: String, sub: String? = null, onChange: (Boolean) -> Unit = {}) {
    val repo = LocalRepo.current
    val on = repo.prefs.state.on(key)
    ListRow(label, sub, onClick = { repo.prefs.toggle(key); onChange(!on) }, trailing = { Toggle(on) })
}

/** A time setting, like 10:00 PM, that opens the clock picker. */
@Composable
private fun TimeRow(label: String, key: String) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val v = repo.prefs.state.opt(key)
    val (h, m) = v.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 0) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }
    val shown = java.time.LocalTime.of(h, m).format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))
    ListRow(label, shown, onClick = {
        android.app.TimePickerDialog(ctx, { _, hh, mm -> repo.prefs.setOpt(key, "%02d:%02d".format(hh, mm)) }, h, m, android.text.format.DateFormat.is24HourFormat(ctx)).show()
    })
}

/** Turn categories on, pick the built-in ones, and manage your own. */
@Composable
private fun Categories() {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    var input by remember { mutableStateOf("") }
    fun add() {
        val n = input.trim()
        if (n.isNotEmpty() && p.categories.none { it.name.equals(n, true) }) repo.prefs.edit { it.copy(categories = it.categories + com.jpetrydesign.pyng.data.Category("c" + System.currentTimeMillis(), n)) }
        input = ""
    }
    Group("Categories") {
        TogRow("Categories", "cats", "A bar under Messages to switch between Priority, Primary, Favorites and your own"); Hairline()
        TogRow("Priority", "catPriority", "Unread texts from people you know, codes, questions and plans, plus your Favorites"); Hairline()
        TogRow("Favorites", "catFavs", "Chats you favorite. Hold a chat and tap Favorite.")
    }
    SectionLabel("Your categories")
    if (p.categories.isNotEmpty()) Card {
        p.categories.forEachIndexed { i, k ->
            if (i > 0) Hairline()
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(k.name, size = 15.5.sp, weight = FontWeight.SemiBold, maxLines = 1)
                        T((if (k.chats.isEmpty()) "No chats yet" else "${k.chats.size} chat" + if (k.chats.size > 1) "s" else "") + if (k.alsoPrimary) " · also in Primary" else " · moved out of Primary", size = 12.5.sp, color = t.soft)
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable {
                        repo.confirm("Delete ${k.name}?", "Its chats go back to Primary. Nothing is deleted.") { repo.prefs.edit { pr -> pr.copy(categories = pr.categories.filter { it.id != k.id }) } }
                    }, contentAlignment = Alignment.Center) { Ico(Icons.trash, t.danger, 18.dp) }
                }
                Row(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(17.dp)).clickable {
                    repo.prefs.edit { pr -> pr.copy(categories = pr.categories.map { if (it.id == k.id) it.copy(alsoPrimary = !it.alsoPrimary) else it }) }
                }.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Toggle(k.alsoPrimary)
                    Spacer(Modifier.width(10.dp))
                    T("Also show in Primary", size = 13.5.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).pane(RoundedCornerShape(24.dp)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.text.BasicTextField(
            input, { if (it.length <= 24) input = it }, singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = t.ink, fontSize = 15.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(t.p),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { add() }),
            modifier = Modifier.weight(1f),
            decorationBox = { inner -> Box { if (input.isEmpty()) T("New category, like Work", size = 15.sp, color = t.faint); inner() } },
        )
        Box(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (input.isBlank()) t.neutral else t.fill).clickable(enabled = input.isNotBlank()) { add() }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            T("Add", size = 14.sp, weight = FontWeight.SemiBold, color = if (input.isBlank()) t.soft else t.onFill)
        }
    }
    Note("To put a chat in a category, hold it in your list and tap Move to. A chat can be in one of your categories at a time.")
}

/** Words that send a text to Spam, quietly. */
@Composable
private fun BlockedWords() {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val words = repo.prefs.state.blockedWords
    var input by remember { mutableStateOf("") }
    fun add() {
        val w = input.trim()
        if (w.isNotEmpty() && words.none { it.equals(w, true) }) repo.prefs.edit { it.copy(blockedWords = it.blockedWords + w) }
        input = ""
    }
    T("Texts with any of these words go to Spam & blocked, with no alert. Matching ignores capital letters.", size = 13.sp, color = t.soft, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).pane(RoundedCornerShape(24.dp)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.text.BasicTextField(
            input, { input = it }, singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = t.ink, fontSize = 15.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(t.p),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { add() }),
            modifier = Modifier.weight(1f),
            decorationBox = { inner -> Box { if (input.isEmpty()) T("Add a word or phrase", size = 15.sp, color = t.faint); inner() } },
        )
        Box(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (input.isBlank()) t.neutral else t.fill).clickable(enabled = input.isNotBlank()) { add() }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            T("Add", size = 14.sp, weight = FontWeight.SemiBold, color = if (input.isBlank()) t.soft else t.onFill)
        }
    }
    Spacer(Modifier.height(12.dp))
    if (words.isNotEmpty()) Card {
        words.forEachIndexed { i, w ->
            if (i > 0) Hairline()
            ListRow(w, null, trailing = {
                Box(Modifier.size(34.dp).clip(CircleShape).clickable { repo.prefs.edit { p -> p.copy(blockedWords = p.blockedWords - w) } }, contentAlignment = Alignment.Center) { Ico(Icons.close, t.soft, 16.dp) }
            })
        }
    }
}

@Composable
private fun SegRow(label: String, key: String, options: List<String>, sub: String? = null) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        T(label, size = 15.5.sp, weight = FontWeight.SemiBold)
        if (sub != null) T(sub, size = 12.5.sp, color = t.soft, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(10.dp))
        Chips(options, repo.prefs.state.opt(key), { repo.prefs.setOpt(key, it) })
    }
}

@Composable
private fun Group(title: String?, content: @Composable () -> Unit) {
    if (title != null) SectionLabel(title)
    else Spacer(Modifier.height(12.dp))
    Card { GroupRows(content) }
}

@Composable
private fun GroupRows(content: @Composable () -> Unit) { content() }

@Composable
fun SectionScreen(nav: Nav, key: String) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val conn by repo.hub.connection.collectAsState()
    val app = ctx.applicationContext as PyngApp
    val title = mapOf("chats" to "Chats", "notifications" to "Notifications", "chatfeat" to "Chat features", "privacy" to "Privacy & security", "access" to "Accessibility", "storage" to "Storage & backup", "about" to "Help & about", "versions" to "Version history", "blockedWords" to "Blocked words", "categories" to "Categories")[key] ?: "Settings"
    var stylePick by remember { mutableStateOf<String?>(null) }
    // Six groups on the main page; some show two of the old pages one after the other.
    val parts = when (key) { "chats" -> listOf("chats", "categories"); "privacy" -> listOf("chatfeat", "privacy"); "about" -> listOf("about", "access"); else -> listOf(key) }
    Page(title, { nav.back() }) {
        for (part in parts) when (part) {
            "versions" -> VersionHistory()
            "chats" -> {
                Group("Conversation") {
                    TogRow("Smart replies", "smart"); Hairline()
                    TogRow("Typing indicators", "typing"); Hairline()
                    TogRow("Voice message button", "micBtn"); Hairline()
                    TogRow("Transcribe voice messages", "autoTranscribe", "Done on your phone"); Hairline()
                    TogRow("Hide swear words in transcripts", "maskWords"); Hairline()
                    TogRow("Link previews", "previews"); Hairline()
                    if (repo.prefs.state.on("previews")) {
                        ListRow("Link preview style", onClick = { stylePick = "linkStyle" }, trailing = { T(LinkStyles.of(repo.prefs.state.opt("linkStyle")), size = 14.sp, color = t.soft, maxLines = 1) }); Hairline()
                    }
                    TogRow("Enter key sends", "enterSend"); Hairline()
                    TogRow("Undo send", "undoSend", "A few seconds to take it back")
                }
                // Whether others see that you've read their texts is Google Messages' setting, so this points there.
                Group("Read receipts") {
                    ListRow(
                        "Send read receipts",
                        "Set in Google Messages",
                        onClick = {
                            repo.ask = com.jpetrydesign.pyng.data.Repo.Ask(
                                "Open Google Messages?",
                                "Tap your profile picture, then Messages settings, then RCS chats, and turn Send read receipts on or off. Pyng follows whatever you pick.",
                                "Open", danger = false,
                            ) {
                                runCatching { ctx.startActivity(ctx.packageManager.getLaunchIntentForPackage(com.jpetrydesign.pyng.data.GmListener.GM)!!.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    .onFailure { repo.toast("Couldn't open Google Messages") }
                            }
                        },
                    )
                }
                Group("Reactions & effects") {
                    ValueRow("Quick reactions", p.quickReacts.joinToString(" ")) { nav.go(Route.ReactPick) }; Hairline()
                    TogRow("Message effects", "effects", "Confetti for \"happy birthday\" and more")
                }
                Group("Media & GIFs") {
                    SegRow("Auto-download media", "autoDl", listOf("Always", "Wi-Fi only", "Never")); Hairline()
                    SegRow("Photo quality when sending", "quality", listOf("Original", "Data saver")); Hairline()
                    SegRow("GIF content rating", "gifRating", listOf("G", "PG", "PG-13"))
                }
                Group("Gestures & layout") {
                    SegRow("Swipe a conversation right to", "swipeR", listOf("Read/Unread", "Archive", "Delete", "Pin", "Mute", "Off")); Hairline()
                    SegRow("Swipe a conversation left to", "swipe", listOf("Archive", "Read/Unread", "Delete", "Pin", "Mute", "Off")); Hairline()
                    SegRow("Timestamps", "stamps", listOf("Grouped", "Every message"))
                }
            }
            "notifications" -> {
                Group("Alerts") {
                    TogRow("Notifications", "notif"); Hairline()
                    TogRow("Vibrate", "vibrate"); Hairline()
                    TogRow("Reply from notifications", "quick"); Hairline()
                    TogRow("Chat bubbles", "bubbles", "Chats float over other apps"); Hairline()
                    ListRow("Choose which chats bubble", onClick = {
                        runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                    })
                }
                Group("Quiet hours") {
                    TogRow("Quiet hours", "quiet", "Silent, texts still arrive"); Hairline()
                    TimeRow("From", "quietFrom"); Hairline()
                    TimeRow("To", "quietTo"); Hairline()
                    TogRow("Let pinned chats through", "quietFavs")
                }
                Group("New texts") {
                    // Re-check access each time this screen shows.
                    var tick by remember { mutableStateOf(0) }
                    val life = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    androidx.compose.runtime.DisposableEffect(life) {
                        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
                        life.lifecycle.addObserver(o); onDispose { life.lifecycle.removeObserver(o) }
                    }
                    @Suppress("UNUSED_EXPRESSION") tick
                    val access = com.jpetrydesign.pyng.data.Link.listenerOn(ctx)
                    ListRow(
                        "Wake for new texts",
                        if (access) null else "Needs notification access",
                        onClick = { openListenerSettings(ctx) },
                        trailing = { Toggle(access) },
                    )
                    Hairline()
                    TogRow("Hide Google Messages' alerts", "hideGmAlerts", "So you only see Pyng's")
                    Hairline()
                    TogRow("Offer Pyng for text links", "smsLinks") { on ->
                        runCatching {
                            ctx.packageManager.setComponentEnabledSetting(
                                android.content.ComponentName(ctx, "com.jpetrydesign.pyng.SmsLinks"),
                                if (on) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                                android.content.pm.PackageManager.DONT_KILL_APP,
                            )
                        }
                    }
                    Hairline()
                    ListRow("Silence Google Messages", "Set to Silent, not off", onClick = {
                        runCatching { ctx.startActivity(Intent(SysSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(SysSettings.EXTRA_APP_PACKAGE, com.jpetrydesign.pyng.data.GmListener.GM)) }
                    })
                    Hairline()
                    TogRow("Always connected", "alwaysOn", "Faster, uses more battery") { on ->
                        if (on) LinkService.start(ctx) else LinkService.stop(ctx)
                    }
                    Hairline()
                    ListRow("Sound and lock screen", onClick = {
                        runCatching {
                            ctx.startActivity(Intent(SysSettings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(SysSettings.EXTRA_APP_PACKAGE, ctx.packageName).putExtra(SysSettings.EXTRA_CHANNEL_ID, "messages"))
                        }
                    })
                }
                Note("If Android says notification access is restricted: open App info for Pyng, tap ⋮, choose Allow restricted settings, then try again.")
            }
            "chatfeat" -> {
                Group("Status") {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        val ok = conn == "ready" || conn == "idle"
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (ok) Color(0xFF2EB872) else if (conn == "error") t.danger else Color(0xFFE3A72B)))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            T(when (conn) { "ready", "idle" -> "Connected"; "phone_not_responding" -> "Your phone isn't responding"; "relink" -> "Link Google Messages again"; "error" -> "Connection problem"; else -> "Connecting…" }, size = 15.5.sp, weight = FontWeight.SemiBold)
                        }
                    }
                    repo.sims.forEach { s ->
                        Hairline()
                        ListRow(s.name.ifBlank { "SIM" }, (s.number.ifBlank { "Number hidden" }) + if (s.rcs) " · Chat features" else " · Texts only", icon = Icons.sim, trailing = null)
                    }
                    Hairline()
                    ListRow("Reconnect", onClick = { repo.refresh(); repo.toast("Reconnecting…") })
                }
                Group(null) {
                    ListRow("Unlink Google Messages", "Your messages stay in Google Messages", icon = Icons.logout, danger = true, onClick = {
                        repo.unpair(); LinkService.stop(ctx)
                    }, trailing = null)
                }
            }
            "privacy" -> {
                Group("Permissions") { PermissionRows() }
                Group("Protection") {
                    TogRow("Spam protection", "spam"); Hairline()
                    ListRow("Spam & blocked", onClick = { nav.go(Route.Lists("spam")) }); Hairline()
                    TogRow("Filter unknown senders", "unknownFilter"); Hairline()
                    ValueRow("Blocked words", if (p.blockedWords.isEmpty()) "" else "${p.blockedWords.size}") { nav.go(Route.Section("blockedWords")) }; Hairline()
                    TogRow("Copy buttons for codes", "otpChip"); Hairline()
                    TogRow("Copy codes automatically", "otpAuto"); Hairline()
                    TogRow("Delete codes after 24 hours", "autoDelCodes")
                }
                Group("App lock") {
                    TogRow("Lock with fingerprint", "bioLock"); Hairline()
                    TogRow("Hide in recent apps", "hideSwitcher", "Also blocks screenshots")
                }
            }
            "access" -> {
                Group("Text") {
                    Column(Modifier.padding(16.dp)) {
                        // A live "Aa" that grows and shrinks with the size you pick.
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            T("Text size", size = 15.5.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            val sc by androidx.compose.animation.core.animateFloatAsState(com.jpetrydesign.pyng.ui.kit.textScaleOf(p.textSize), spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS), label = "aa")
                            T("Aa", size = 18.sp, weight = if (p.on("boldText")) FontWeight.Bold else FontWeight.Medium, color = t.p,
                                modifier = Modifier.graphicsLayer { scaleX = sc * sc; scaleY = sc * sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f) })
                        }
                        Spacer(Modifier.height(10.dp))
                        Chips(listOf("S", "M", "L", "XL"), p.textSize, { v -> repo.prefs.edit { it.copy(textSize = v) } })
                    }
                    Hairline()
                    TogRow("Bold text", "boldText"); Hairline()
                    TogRow("High contrast", "highContrast")
                }
                Group("Visual") {
                    TogRow("Reduce transparency", "reduceBlur"); Hairline()
                    TogRow("Reduce motion", "reduceMotion")
                }
                Group("Audio") {
                    TogRow("Read messages aloud", "readAloud", "Hold a message, then Read aloud"); Hairline()
                    TogRow("Raise to listen", "raiseListen", "Voice messages through the earpiece")
                }
                val scale = remember { runCatching { SysSettings.Global.getFloat(ctx.contentResolver, SysSettings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) }
                if (scale == 0f) {
                    Spacer(Modifier.height(12.dp))
                    Card {
                        ListRow("Android animations are off", "Turn them on in accessibility settings", icon = Icons.access, onClick = {
                            runCatching { ctx.startActivity(Intent(SysSettings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        })
                    }
                }
            }
            "blockedWords" -> BlockedWords()
            "categories" -> Categories()
            "storage" -> {
                var size by remember { mutableStateOf(-1L) }
                LaunchedEffect(Unit) { size = withContext(Dispatchers.IO) { repo.cacheBytes() } }
                // Photos and videos you've opened stay saved, so they show instantly next time.
                Group("Saved media") {
                    ListRow("Saved photos and files", icon = Icons.storage, trailing = { T(if (size < 0) "…" else sizeText(size).ifEmpty { "None" }, size = 14.sp, color = t.soft) }); Hairline()
                    SegRow("Keep up to", "keepMedia", listOf("1 GB", "5 GB", "No limit")); Hairline()
                    ListRow("Clear saved media", "They download again when you open them", icon = Icons.refresh, onClick = { repo.clearCache(); size = 0 }, trailing = null)
                }
                val ctxB = LocalContext.current
                val saveTo = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
                    if (uri != null) {
                        val ok = runCatching { ctxB.contentResolver.openOutputStream(uri)?.use { it.write(repo.prefs.exportJson().toByteArray()) } != null }.getOrDefault(false)
                        if (ok) { repo.prefs.setOpt("lastBackup", System.currentTimeMillis().toString()); repo.toast("Backed up") } else repo.toast("Couldn't save the backup")
                    }
                }
                val openFrom = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        val text = runCatching { ctxB.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
                        repo.toast(if (text != null && repo.prefs.importJson(text)) "Restored from your backup" else "That file isn't a Pyng backup")
                    }
                }
                Group("Backup") {
                    val last = p.opt("lastBackup").toLongOrNull()
                    ListRow("Back up now", if (last == null) null else "Last: " + java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault()).format(java.util.Date(last)), icon = Icons.download, onClick = {
                        saveTo.launch("pyng-backup-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json")
                    }); Hairline()
                    ListRow("Restore from backup", icon = Icons.restore, onClick = { openFrom.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
                }
                Group(null) {
                    ListRow("Trash", "Kept 30 days", icon = Icons.trash, onClick = { nav.go(Route.Lists("trash")) }, trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (p.trash.isNotEmpty()) { T("${p.trash.size}", size = 14.sp, color = t.soft); Spacer(Modifier.width(10.dp)) }
                            Ico(Icons.chev, t.faint, 16.dp, 2f)
                        }
                    })
                }
                Note("Your messages are backed up by Google Messages. Pyng keeps its settings and the photos and files you've opened.")
            }
            else -> {
                Group(null) {
                    ValueRow("What's new", BuildConfig.VERSION_NAME) { nav.go(Route.Section("versions")) }; Hairline()
                    ListRow("Debug log", onClick = { nav.go(Route.Log) }); Hairline()
                    ListRow("Replay setup", onClick = { nav.replace(Route.Setup(0)) }); Hairline()
                    ListRow("Open-source licenses", onClick = {
                        runCatching { ctx.startActivity(com.jpetrydesign.pyng.ui.screens.outside(android.net.Uri.parse("https://github.com/mautrix/gmessages"))) }
                    })
                }
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") app
    StylePicker(stylePick) { stylePick = null }
}

/** A row that opens something, with its current value on the right. */
@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    val t = LocalTok.current
    ListRow(label, onClick = onClick, trailing = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (value.isNotEmpty()) { T(value, size = 14.sp, color = t.soft, maxLines = 1); Spacer(Modifier.width(10.dp)) }
            Ico(Icons.chev, t.faint, 16.dp, 2f)
        }
    })
}

@Composable
private fun Note(text: String) {
    T(text, size = 12.5.sp, color = LocalTok.current.soft, lineHeight = 18.sp, modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 12.dp))
}

@Composable
fun ProfileScreen(nav: Nav) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(p.profileName) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) repo.cropThen(uri, "Your photo", "me") { f -> repo.prefs.edit { it.copy(profilePhoto = f) } }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { repo.prefs.edit { it.copy(profileName = name.trim()) } } }
    Page("Your profile", { nav.back() }) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.enter(0, pop = true).press(0.95f) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Avatar(p.profilePhoto.ifEmpty { null }, initialsOf(name.ifBlank { "Me" }), 120.dp, t.tone, t.p, 40.sp)
                Box(Modifier.align(Alignment.BottomEnd).size(38.dp).clip(CircleShape).background(t.fill).border(3.dp, t.bg, CircleShape), contentAlignment = Alignment.Center) { Ico(Icons.camera, t.onFill, 17.dp, 2f) }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).background(t.field).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                T("Name", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft)
                Spacer(Modifier.width(14.dp))
                Box(Modifier.weight(1f)) {
                    if (name.isEmpty()) T("Your name", size = 16.sp, color = t.soft)
                    BasicTextField(name, { name = it }, singleLine = true, cursorBrush = SolidColor(t.p), textStyle = TextStyle(fontFamily = Geist, fontSize = 16.sp, color = t.ink), modifier = Modifier.fillMaxWidth())
                }
            }
            if (p.profilePhoto.isNotEmpty()) T("Remove photo", size = 14.sp, weight = FontWeight.SemiBold, color = t.danger, modifier = Modifier.padding(top = 14.dp).clickable { repo.prefs.edit { it.copy(profilePhoto = "") } }.padding(8.dp))
            Note("Your name and photo show on your Settings card and home screen. What others see when you text them comes from your Google Messages profile.")
        }
    }
}

@Composable
fun ReactPickScreen(nav: Nav) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val p = repo.prefs.state
    var slot by remember { mutableIntStateOf(0) }
    BackHandler { nav.back() }
    Box(Modifier.fillMaxSize()) {
        Glow()
        Column(Modifier.fillMaxSize()) {
            com.jpetrydesign.pyng.ui.kit.PageTop("Quick reactions", { nav.back() }, sub = "Tap a slot, then pick an emoji")
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(28.dp)).background(t.surface).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                p.quickReacts.forEachIndexed { i, e ->
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(if (i == slot) t.tone else Color.Transparent).then(if (i == slot) Modifier.border(2.dp, t.p, CircleShape) else Modifier).clickable { slot = i },
                        contentAlignment = Alignment.Center,
                    ) { T(e, size = 26.sp) }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(GridCells.Fixed(8), Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                items(EmojiData.cats.flatMap { it.items }.map { it.first }) { e ->
                    Box(Modifier.aspectRatio(1f).clip(CircleShape).clickable {
                        repo.prefs.edit { pr -> pr.copy(quickReacts = pr.quickReacts.toMutableList().also { l -> if (slot in l.indices) l[slot] = e }) }
                        slot = (slot + 1) % 6
                    }, contentAlignment = Alignment.Center) { T(e, size = 26.sp) }
                }
            }
        }
    }
}

@Composable
fun ListScreen(nav: Nav, kind: String) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val ctx = LocalContext.current
    val p = repo.prefs.state
    val title = mapOf("archived" to "Archived", "spam" to "Spam & blocked", "starred" to "Starred", "scheduled" to "Scheduled", "trash" to "Trash", "snoozed" to "Snoozed")[kind] ?: ""
    val sub = mapOf(
        "archived" to "Archived chats come back when someone messages you.",
        "spam" to "Suspected spam lands here quietly, with no alerts. Links stay off until you mark a chat as not spam.",
        "starred" to "Messages you starred in any chat",
        "scheduled" to "Messages waiting to send",
        "trash" to "Deleted messages and chats wait here 30 days, then they're deleted from Google Messages too.",
        "snoozed" to "Chats you put away for later. Each one comes back at its time, or sooner if someone texts.",
    )[kind]
    Page(title, { nav.back() }) {
        if (sub != null) T(sub, size = 13.sp, color = t.soft, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
        data class Item(val convId: String, val title: String, val sub: String, val meta: String?, val open: () -> Unit, val acts: List<Pair<String, () -> Unit>>)
        val spamLocal = repo.convs.values.filter { c -> c.status == "active" && c.id !in p.notSpam && !c.fromMe && ((p.on("spam") && spamCheck(c, c.preview) != null) || repo.hasBlockedWord(c.preview)) }
        if (kind == "trash" && p.trash.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.End) {
            Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(t.danger.copy(alpha = 0.13f)).clickable {
                repo.confirm("Empty Trash?", "Everything in Trash is deleted from Google Messages now. This can't be undone.") { repo.purgeTrash(p.trash) }
            }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { T("Empty Trash", size = 13.5.sp, weight = FontWeight.SemiBold, color = t.danger) }
        }
        val items: List<Item> = when (kind) {
            "archived" -> repo.convs.values.filter { it.status == "archived" }.sortedByDescending { it.ts }.map { c ->
                Item(c.id, c.title, c.preview, listTime(c.ts), { nav.openChat(c.id) }, listOf("Unarchive" to { repo.setArchived(c.id, false); repo.toast("Moved back to your inbox") }))
            }
            "spam" -> (repo.convs.values.filter { it.status == "spam" || it.status == "blocked" } + spamLocal).distinctBy { it.id }.sortedByDescending { it.ts }.map { c ->
                Item(c.id, c.title, c.preview, if (c.status == "blocked") "Blocked" else null, { nav.openChat(c.id) }, listOf(
                    "Not spam" to {
                        if (c.status == "blocked" || c.status == "spam") repo.setBlocked(c.id, false)
                        repo.prefs.edit { it.copy(notSpam = it.notSpam + c.id) }; repo.toast("Moved to your inbox")
                    },
                ) + if (c.status != "blocked") listOf("Report & block" to { repo.setBlocked(c.id, true, true); repo.toast("Reported and blocked") }) else emptyList())
            }
            "starred" -> p.starred.sortedByDescending { it.ts }.map { s ->
                val c = repo.convs[s.convId]
                Item(s.convId, c?.title ?: "Chat", s.text, listTime(s.ts), { nav.openChat(s.convId, s.msgId) }, listOf("Unstar" to { repo.prefs.edit { pr -> pr.copy(starred = pr.starred.filter { it.msgId != s.msgId }) } }))
            }
            "snoozed" -> p.snoozed.filterValues { it > System.currentTimeMillis() }.entries.sortedBy { it.value }.mapNotNull { (id, until) ->
                val c = repo.convs[id] ?: return@mapNotNull null
                val whenText = java.text.SimpleDateFormat("EEE h:mm a", java.util.Locale.getDefault()).format(java.util.Date(until))
                Item(id, c.title, c.preview, whenText, { nav.openChat(id) }, listOf("Unsnooze" to { repo.prefs.edit { it.copy(snoozed = it.snoozed - id) }; repo.toast("Back in your list") }))
            }
            "trash" -> p.trash.sortedByDescending { it.at }.map { item ->
                val left = ((com.jpetrydesign.pyng.data.Repo.TRASH_MS - (System.currentTimeMillis() - item.at)) / 86_400_000L).coerceAtLeast(0)
                Item(item.convId, if (item.kind == "conv") item.title + " · whole chat" else item.title, (if (item.fromMe && item.kind == "msg") "You: " else "") + item.text,
                    if (left <= 1) "Today" else "$left days", { if (item.kind == "msg") nav.openChat(item.convId) else repo.toast("Restore it to open it") }, listOf(
                    "Restore" to { repo.restore(listOf(item)); repo.toast(if (item.kind == "conv") "Chat restored" else "Message restored") },
                    "Delete now" to { repo.confirm("Delete for good?", "It's deleted from Google Messages now. This can't be undone.") { repo.purgeTrash(listOf(item)) } },
                ))
            }
            else -> p.scheduled.sortedBy { it.at }.map { s ->
                val c = repo.convs[s.convId]
                Item(s.convId, c?.title ?: "Chat", s.text, "Sends ${s.label}", { nav.openChat(s.convId) }, listOf(
                    "Send now" to {
                        ScheduleWorker.cancel(ctx, s.id); repo.send(s.convId, s.text)
                        repo.prefs.edit { pr -> pr.copy(scheduled = pr.scheduled.filter { it.id != s.id }) }; repo.toast("Sent")
                    },
                    "Cancel" to {
                        ScheduleWorker.cancel(ctx, s.id)
                        repo.prefs.edit { pr -> pr.copy(scheduled = pr.scheduled.filter { it.id != s.id }) }; repo.toast("Scheduled message canceled")
                    },
                ))
            }
        }
        if (items.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) {
                    Ico(mapOf("archived" to Icons.archive, "spam" to Icons.shield, "starred" to Icons.star, "scheduled" to Icons.clock, "trash" to Icons.trash, "snoozed" to Icons.clock)[kind] ?: Icons.inbox, t.p, 30.dp, 1.8f)
                }
                Spacer(Modifier.height(10.dp))
                T(mapOf("archived" to "Nothing archived", "spam" to "No spam right now", "starred" to "No starred messages", "scheduled" to "Nothing scheduled", "trash" to "Trash is empty", "snoozed" to "Nothing snoozed")[kind] ?: "", size = 16.sp, weight = FontWeight.SemiBold)
                T(
                    mapOf(
                        "archived" to "Hold a chat in your list and tap Archive to tuck it away here.",
                        "spam" to "Texts that look like spam land here, out of your way.",
                        "starred" to "Hold any message and tap Star to keep it here.",
                        "scheduled" to "Tap + in a chat, then Schedule, to send a text later.",
                        "trash" to "Delete a message or chat and it waits here 30 days, in case you want it back.",
                        "snoozed" to "Hold a chat and tap Snooze to put it away until later.",
                    )[kind] ?: "",
                    size = 13.5.sp, color = t.soft, align = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 30.dp, end = 30.dp),
                )
            }
        }
        items.forEachIndexed { i, it ->
            val c = repo.convs[it.convId]
            Column(Modifier.enter(i).fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(22.dp)).pane(RoundedCornerShape(22.dp)).clickable(onClick = it.open).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (c != null) { val w = whoOf(c); WhoAvatar(w, 42.dp) } else Avatar(null, "#", 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row { T(it.title, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f)); if (it.meta != null) T(it.meta, size = 12.sp, color = t.soft) }
                        T(it.sub, size = 13.5.sp, color = t.soft, maxLines = 2)
                    }
                }
                if (it.acts.isNotEmpty()) Row(Modifier.padding(top = 10.dp, start = 54.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    it.acts.forEachIndexed { j, (label, go) ->
                        Box(Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(if (j == 0) t.tone else t.neutral).clickable(onClick = go).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            T(label, size = 13.sp, weight = FontWeight.SemiBold, color = if (j == 0) t.p else if (label.contains("block") || label == "Delete now") t.danger else t.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ViewerScreen(nav: Nav, path: String, mime: String) {
    val ctx = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var chrome by remember { mutableStateOf(true) }
    val state = rememberTransformableState { z, pan, _ -> scale = (scale * z).coerceIn(1f, 6f); offset = if (scale > 1f) offset + pan else Offset.Zero }
    BackHandler { nav.back() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            File(path), null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().transformable(state)
                .pointerInput(Unit) { detectTapGestures(onTap = { chrome = !chrome }, onDoubleTap = { scale = if (scale > 1f) 1f else 2.5f; offset = Offset.Zero }) }
                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
        )
        if (chrome) Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.35f)).statusBarsPadding().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.back, "Back", { nav.back() }, tint = Color.White)
            Spacer(Modifier.weight(1f))
            CircleButton(Icons.share, "Share", {
                runCatching {
                    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(path))
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share"))
                }
            }, tint = Color.White, iconSize = 20.dp)
            CircleButton(Icons.download, "Save", { saveToGallery(ctx, path, mime) }, tint = Color.White, iconSize = 20.dp)
        }
    }
}

internal fun saveToGallery(ctx: Context, path: String, mime: String) {
    runCatching {
        val values = ContentValues().apply {
            val video = mime.startsWith("video/")
            put(MediaStore.MediaColumns.DISPLAY_NAME, "Messages-" + System.currentTimeMillis() + "." + (mime.substringAfter('/').substringBefore(';').ifBlank { if (video) "mp4" else "jpg" }))
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, if (video) "Movies/Messages" else "Pictures/Messages")
        }
        val video = mime.startsWith("video/")
        val uri = ctx.contentResolver.insert(if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
        ctx.contentResolver.openOutputStream(uri)!!.use { out -> File(path).inputStream().use { it.copyTo(out) } }
        Toast.makeText(ctx, if (video) "Saved to Movies" else "Saved to Pictures", Toast.LENGTH_SHORT).show()
    }.onFailure { Toast.makeText(ctx, "Couldn't save", Toast.LENGTH_SHORT).show() }
}

@Composable
fun LogScreen(nav: Nav) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val t = LocalTok.current
    var text by remember { mutableStateOf("Loading…") }
    LaunchedEffect(Unit) {
        val scale = runCatching { SysSettings.Global.getFloat(ctx.contentResolver, SysSettings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        val head = "Version ${BuildConfig.VERSION_NAME} · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} · animation scale $scale\n\n"
        // Newest first, so the most recent part is always at the top (and survives if anything cuts the end off).
        val raw = repo.hub.io { it.readLog(400_000) }.getOrDefault("")
        val lines = raw.lines().drop(1).filter { it.isNotBlank() }.asReversed()
        text = head + (if (lines.isEmpty()) "The log is empty." else "Newest first\n\n" + lines.joinToString("\n"))
    }
    BackHandler { nav.back() }
    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            com.jpetrydesign.pyng.ui.kit.PageTop("Debug log", { nav.back() }, trailing = {
                Row {
                    T("Copy", size = 14.sp, weight = FontWeight.SemiBold, color = t.p, modifier = Modifier.clickable {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Log", text)); Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
                    }.padding(10.dp))
                    T("Share", size = 14.sp, weight = FontWeight.SemiBold, color = t.p, modifier = Modifier.clickable {
                        // Shared as a file, so nothing gets cut off along the way.
                        runCatching {
                            val f = java.io.File(ctx.cacheDir, "pyng-debug-log.txt").apply { writeText(text) }
                            val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri)
                                .putExtra(Intent.EXTRA_SUBJECT, "Pyng debug log").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share log"))
                        }.onFailure { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share log")) }
                    }.padding(10.dp))
                }
            })
            androidx.compose.material3.Text(
                text.take(80_000), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, color = t.ink),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
            )
        }
    }
}

@Composable
fun CrashScreen(report: String, onContinue: () -> Unit) {
    val ctx = LocalContext.current
    val t = LocalTok.current
    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(Modifier.padding(20.dp)) {
                T("Messages closed unexpectedly", size = 22.sp, weight = FontWeight.Bold)
                T("Share this report so it can be fixed.", size = 14.sp, color = t.soft, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Share report", { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report), "Share crash report")) }, height = 42.dp)
                    PillButton("Continue", onContinue, primary = false, height = 42.dp)
                }
            }
            androidx.compose.material3.Text(
                report, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, color = t.ink),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
            )
        }
    }
}
