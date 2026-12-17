package com.jpetrydesign.pyng.ui.screens

import com.jpetrydesign.pyng.ui.kit.Springs

import com.jpetrydesign.pyng.ui.kit.glassSource
import com.jpetrydesign.pyng.ui.kit.pane
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.onSizeChanged
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.jpetrydesign.pyng.ui.theme.hexString
import com.jpetrydesign.pyng.ui.theme.color
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.data.ChatAlerts
import com.jpetrydesign.pyng.data.ChatLook
import com.jpetrydesign.pyng.data.lookFor
import com.jpetrydesign.pyng.ui.Nav
import com.jpetrydesign.pyng.ui.Route
import com.jpetrydesign.pyng.ui.kit.Avatar
import com.jpetrydesign.pyng.ui.kit.Card
import com.jpetrydesign.pyng.ui.kit.Chips
import com.jpetrydesign.pyng.ui.kit.CircleButton
import com.jpetrydesign.pyng.ui.kit.Glow
import com.jpetrydesign.pyng.ui.kit.Hairline
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.ListRow
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.PillButton
import com.jpetrydesign.pyng.ui.kit.Provide
import com.jpetrydesign.pyng.ui.kit.Seg
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.Toggle
import com.jpetrydesign.pyng.ui.kit.Wallpaper
import com.jpetrydesign.pyng.ui.kit.edge
import com.jpetrydesign.pyng.ui.kit.enter
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Palettes
import com.jpetrydesign.pyng.ui.theme.swatchOf
import com.jpetrydesign.pyng.ui.theme.tok
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ContactScreen(nav: Nav, convId: String) {
    val repo = LocalRepo.current
    val ctx = LocalContext.current
    val c = repo.convs[convId]
    val t = chatTok(convId)
    val p = repo.prefs.state
    var tab by remember { mutableStateOf("Media") }
    BackHandler { nav.back() }
    if (c == null) { LaunchedEffect0 { nav.back() }; return }
    val w = whoOf(c)
    val alerts = p.alerts[convId] ?: ChatAlerts()
    val look = p.looks[convId]
    // Everyone's numbers count as one chat here too: media, links and files from all of them.
    val joinIds = repo.joins.groupOf(convId)
    val msgs = if (joinIds.size > 1) joinIds.flatMap { id -> val cut = repo.joins.cutOf(id); repo.msgs[id].orEmpty().filter { cut == 0L || it.ts <= cut } }.sortedBy { it.ts } else repo.msgs[convId].orEmpty()
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { if (c.group) repo.setGroupPhoto(convId, uri) else repo.setContactPhoto(c.avatarId, uri) }
    }
    val enc = encryptionOf(c, msgs)
    // Every photo and video in the chat, newest first. Tap one to swipe through them all.
    val allMedia = remember(msgs) { mediaOf(msgs) }
    var viewing by remember { mutableStateOf<Pair<String, String>?>(null) }
    var forward by remember { mutableStateOf<com.jpetrydesign.pyng.data.Msg?>(null) }
    var smsInfo by remember { mutableStateOf(false) }
    fun senderOf(m: com.jpetrydesign.pyng.data.Msg): String = if (m.fromMe) "You" else c.people.firstOrNull { it.id == m.participantId }?.short ?: m.senderFirst.ifBlank { m.sender.substringBefore(' ') }.ifBlank { c.shortTitle }
    Provide(t) {
        Box(Modifier.fillMaxSize()) {
            Glow(t)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 30.dp)) {
                Row(Modifier.padding(start = 6.dp, top = 12.dp)) { CircleButton(Icons.back, "Back", { nav.back() }) }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.enter(0, pop = true)) {
                        Box(Modifier.edge(CircleShape, elevation = 16.dp).clip(CircleShape).clickable { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            WhoAvatar(w, 116.dp, 38.sp)
                        }
                        // Tap the photo to change it (in Pyng only), with a crop step.
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(36.dp).edge(CircleShape, elevation = 4.dp).clip(CircleShape).background(t.fill)
                                .clickable { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentAlignment = Alignment.Center,
                        ) { Ico(Icons.camera2, t.onFill, 18.dp, 1.9f) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.enter(1).clip(RoundedCornerShape(14.dp)).then(if (c.group) Modifier.clickable {
                            // Group names are shared, and only Google Messages on the phone can change them.
                            repo.ask = com.jpetrydesign.pyng.data.Repo.Ask(
                                title = "Rename in Google Messages",
                                body = "A group's name is the same for everyone in it, so it's changed in Google Messages. Open the group there, tap its name at the top and rename it. The new name shows for everyone, then updates here in Pyng on its own.",
                                action = "Open",
                                danger = false,
                            ) {
                                val gm = ctx.packageManager.getLaunchIntentForPackage("com.google.android.apps.messaging")
                                if (gm != null) runCatching { ctx.startActivity(gm.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                else repo.toast("Google Messages isn't installed")
                            }
                        } else Modifier).padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        T(c.title, size = 26.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp, align = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
                        if (c.group) { Spacer(Modifier.width(8.dp)); Ico(Icons.pencil, t.soft, 17.dp, 2f) }
                    }
                    if (c.group) T(c.others.joinToString { it.short } + " and you", size = 14.sp, color = t.soft, align = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                    else if (c.number.isNotEmpty() && c.number != c.title) T(c.number, size = 15.sp, color = t.soft, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    // Tap for what it means.
                    Row(
                        Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(if (enc == Enc.SMS) t.neutral else t.tone)
                            .clickable { repo.toast(encExplain(enc)) }.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (enc == Enc.E2EE) Ico(Icons.lock, t.p, 13.dp, 2.1f) else Box(Modifier.size(6.dp).clip(CircleShape).background(if (enc == Enc.SMS) t.soft else t.p))
                        Spacer(Modifier.width(6.dp))
                        T(encLabel(enc), size = 12.sp, weight = FontWeight.SemiBold, color = if (enc == Enc.SMS) t.soft else t.p)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val acts = buildList<Triple<String, String, () -> Unit>> {
                            if (!c.group && !c.business) add(Triple("Call", Icons.phone) { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + c.number.filter { it.isDigit() || it == '+' }))) } })
                            add(Triple("Search", Icons.search) { nav.back(); nav.go(Route.Thread(convId, search = true)) })
                            add(Triple(if (p.isMuted(convId)) "Unmute" else "Mute", if (p.isMuted(convId)) Icons.bell else Icons.bellOff) { if (p.isMuted(convId)) repo.setMuted(convId, false) else com.jpetrydesign.pyng.ui.screens.MuteFor.ids = listOf(convId) })
                            add(Triple(if (p.isPinned(convId)) "Unpin" else "Pin", Icons.pinned) { repo.togglePin(convId) })
                        }
                        acts.forEachIndexed { i, (label, icon, go) ->
                            Column(
                                Modifier.weight(1f).enter(2 + i, pop = true).clip(RoundedCornerShape(20.dp)).pane(RoundedCornerShape(20.dp)).press(0.94f, go).padding(vertical = 11.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Ico(icon, t.p, 19.dp, 1.9f)
                                Spacer(Modifier.height(5.dp))
                                T(label, size = 12.5.sp, weight = FontWeight.SemiBold, color = t.p)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Card {
                        ListRow(
                            "Chat theme", icon = Icons.palette,
                            onClick = { nav.go(Route.ChatTheme(convId)) },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(22.dp).clip(CircleShape).background(swatchOf(t.pal)).border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape))
                                    Spacer(Modifier.width(10.dp)); Ico(Icons.chev, t.faint, 16.dp, 2f)
                                }
                            },
                        )
                        Hairline()
                        Row(Modifier.fillMaxWidth().clickable { repo.prefs.edit { it.copy(alerts = it.alerts + (convId to alerts.copy(on = !alerts.on))) } }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.bell, t.p, 19.dp) }
                            Spacer(Modifier.width(14.dp))
                            T("Notifications", size = 15.5.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Toggle(alerts.on)
                        }
                        if (alerts.on) {
                            Hairline()
                            Column(Modifier.padding(16.dp)) {
                                T("Vibration", size = 14.5.sp, weight = FontWeight.SemiBold)
                                Spacer(Modifier.height(10.dp))
                                Chips(listOf("Default", "Off"), alerts.vibrate, { v -> repo.prefs.edit { it.copy(alerts = it.alerts + (convId to alerts.copy(vibrate = v))) } })
                            }
                            Hairline()
                            ListRow("Sound", icon = Icons.volume, onClick = {
                                com.jpetrydesign.pyng.data.Notifier.openChatSound(ctx, convId, c.title)
                            })
                        }
                    }
                    if (c.group) {
                        Spacer(Modifier.height(14.dp))
                        Card {
                            T("${c.others.size + 1} people", size = 13.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp))
                            c.others.forEach { person ->
                                val pw = whoOf(person)
                                // Tap someone to go to your one-on-one chat with them (started if there isn't one).
                                Row(
                                    Modifier.fillMaxWidth().clickable { openDirect(repo, nav, scope, person) }.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    WhoAvatar(pw, 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        T(person.display, size = 15.sp, weight = FontWeight.Medium)
                                        if (person.name.isNotBlank() && person.formatted.isNotBlank()) T(person.formatted, size = 12.5.sp, color = t.soft)
                                    }
                                    // Not in your contacts yet: add them from here.
                                    if (person.contactId.isBlank() && person.name.isBlank()) {
                                        Box(Modifier.size(36.dp).clip(CircleShape).clickable {
                                            runCatching { ctx.startActivity(Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE).putExtra(ContactsContract.Intents.Insert.PHONE, person.number)) }
                                        }, contentAlignment = Alignment.Center) { Ico(Icons.contact, t.p, 18.dp) }
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Ico(Icons.message, t.p, 18.dp)
                                }
                            }
                            Hairline()
                            // Google Messages doesn't let a linked app add or remove people in a group, so this
                            // starts a new one with the same people, ready for changes.
                            ListRow("New group with these people", "Add or take anyone off, then start it", icon = Icons.plus, onClick = {
                                nav.go(Route.NewChat(true, c.others))
                            }, trailing = null)
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Seg(listOf("Media", "Links", "Files"), tab, { tab = it })
                            Spacer(Modifier.height(12.dp))
                            when (tab) {
                                "Media" -> {
                                    // The newest six, sharp; everything else is one tap away.
                                    val media = allMedia
                                    if (media.isEmpty()) T("No photos or videos yet", size = 13.5.sp, color = t.soft, modifier = Modifier.padding(4.dp))
                                    media.take(6).chunked(3).forEach { row ->
                                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            row.forEach { (m, ref) -> MediaTile(m, ref, c, Modifier.weight(1f).height(108.dp), radius = 14) { viewing = m.key to ref.id } }
                                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                                "Links" -> {
                                    val links = remember(msgs) { linksOf(msgs) }
                                    if (links.isEmpty()) T("No links yet", size = 13.5.sp, color = t.soft, modifier = Modifier.padding(4.dp))
                                    links.take(3).forEach { (m, url) -> LinkRow(c, m, url) }
                                }
                                else -> {
                                    val files = remember(msgs) { filesOf(msgs) }
                                    if (files.isEmpty()) T("No files yet", size = 13.5.sp, color = t.soft, modifier = Modifier.padding(4.dp))
                                    files.take(3).forEach { (m, ref) -> FileRow(c, m, ref) { openMedia(ctx, repo, nav, ref) } }
                                }
                            }
                            // Everything, reaching back to the start of the chat.
                            Row(
                                Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { nav.go(Route.Media(convId, tab)) }.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                T(when (tab) { "Media" -> "See all photos & videos"; "Links" -> "See all links"; else -> "See all files" }, size = 14.sp, weight = FontWeight.SemiBold, color = t.p, modifier = Modifier.weight(1f))
                                Ico(Icons.chev, t.p, 15.dp, 2.2f)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    // Their numbers, when there's more than one: when each was last used, and a way to split them up.
                    if (joinIds.size > 1) {
                        Card {
                            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp)) {
                                T("Numbers", size = 15.5.sp, weight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                joinIds.forEach { id ->
                                    val c2 = repo.convs[id]
                                    val old = repo.joins.cutOf(id) > 0L
                                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            T(repo.joins.numberOf(id), size = 14.5.sp, weight = FontWeight.Medium, color = if (old) t.soft else t.ink)
                                            T((if (old) "Old number · " else "") + "Last message " + whenText(c2?.ts ?: 0L).replaceFirstChar { it.lowercase() }, size = 12.sp, color = t.soft)
                                        }
                                    }
                                }
                            }
                            Hairline()
                            ListRow("Not the same person? Separate chats", icon = Icons.group, onClick = {
                                repo.confirm("Separate these chats?", "Each number gets its own chat again. Nothing is deleted.", action = "Separate", danger = false) {
                                    repo.joins.separate(convId); repo.toast("Chats separated"); nav.back()
                                }
                            }, trailing = null)
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    // Whether this chat only sends texts (encryption is the badge under the name).
                    if (!c.group) {
                        Card {
                            ListRow(
                                "Only send SMS & MMS", icon = Icons.message, onClick = { smsInfo = true }, trailing = { com.jpetrydesign.pyng.ui.kit.Toggle(c.smsOnly) },
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Card {
                        if (!c.known && !c.group) {
                            ListRow("Add to contacts", icon = Icons.contact, onClick = {
                                runCatching { ctx.startActivity(Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE).putExtra(ContactsContract.Intents.Insert.PHONE, c.number)) }
                            }, trailing = null)
                            Hairline()
                        }
                        ListRow(if (c.status == "archived") "Unarchive" else "Archive", icon = Icons.archive, onClick = {
                            val on = c.status != "archived"; repo.setArchived(convId, on); repo.toast(if (on) "Chat archived" else "Moved back to your inbox")
                        }, trailing = null)
                        Hairline()
                        if (!c.group) {
                            ListRow(if (c.status == "blocked") "Unblock" else "Block & report spam", icon = Icons.block, danger = c.status != "blocked", onClick = {
                                if (c.status == "blocked") { repo.setBlocked(convId, false); repo.toast("Unblocked") } else { repo.setBlocked(convId, true, true); repo.toast("Blocked and reported"); nav.home() }
                            }, trailing = null)
                            Hairline()
                        }
                        ListRow("Delete conversation", icon = Icons.trash, danger = true, onClick = {
                            repo.confirm("Delete this conversation?", if (joinIds.size > 1) "Messages with all of their numbers will be deleted from Google Messages on your phone too." else "All of its messages will be deleted from Google Messages on your phone too.") {
                                joinIds.forEach { repo.deleteConversation(it) }; repo.toast("Conversation deleted"); nav.home()
                            }
                        }, trailing = null)
                    }
                }
            }
            com.jpetrydesign.pyng.ui.kit.StatusScrim(Modifier.align(Alignment.TopCenter))
            SmsOnlySheet(smsInfo, c.smsOnly, c.others.firstOrNull()?.number.orEmpty()) { smsInfo = false }
            ForwardSheet(forward) { target, m ->
                forward = null
                if (target != null) {
                    val f = m.media.firstOrNull()?.let { ref -> ref.localPath.ifEmpty { repo.media[ref.id].orEmpty() } to ref }
                    if (f != null && f.first.isNotEmpty()) { repo.send(target, m.text, attachments = listOf(com.jpetrydesign.pyng.data.Pending(f.first, f.second.mime, f.second.name))); repo.toast("Forwarded") }
                    else repo.toast("Open the photo once to download it, then forward")
                }
            }
            PhotoViewer(viewing, allMedia, c, c.me?.id.orEmpty(),
                onClose = { viewing = null },
                onReply = { m -> viewing = null; nav.go(Route.Thread(convId, highlight = m.id)) },
                onReact = { m, e -> repo.react(m, e) },
                onDelete = { m -> repo.confirm("Delete message?", "It'll be deleted from Google Messages on your phone too. The other person still has their copy.") { viewing = null; repo.deleteMessages(listOf(m)); repo.toast("Message deleted") } },
                onForward = { viewing = null; forward = it },
                showInChat = { m -> viewing = null; nav.go(Route.Thread(convId, highlight = m.id)) })
        }
    }
}

@Composable
private fun LaunchedEffect0(block: () -> Unit) { androidx.compose.runtime.LaunchedEffect(Unit) { block() } }

@Composable
fun ChatThemeScreen(nav: Nav, convId: String) {
    val repo = LocalRepo.current
    val p = repo.prefs.state
    val c = repo.convs[convId]
    val look = p.looks[convId] ?: ChatLook()
    val t = chatTok(convId)
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf("c1") }
    var customizing by remember { mutableStateOf(look.custom.isNotEmpty() || repo.demoOpen == "custom") }
    var part by remember { mutableStateOf("inBg") }
    val scroll = rememberScrollState()
    BackHandler { nav.back() }
    fun set(f: (ChatLook) -> ChatLook) = repo.prefs.edit { it.copy(looks = it.looks + (convId to f(it.looks[convId] ?: ChatLook()))) }
    val pickWall = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val f = repo.importUri(uri) ?: return@launch
            val dest = repo.keepFile("wall")
            File(f.path).copyTo(dest, overwrite = true)
            set { it.copy(wall = "photo:" + dest.path) }
        }
    }
    val wall = look.wall.ifEmpty { p.defWall }
    val lib = remember { ThemeLibrary() }
    // The color being picked (and where it goes), for the hex code dialog.
    var hexOpen by remember { mutableStateOf(false) }
    val pick = remember { PickHold() }
    fun currentAsTheme(): com.jpetrydesign.pyng.data.SavedTheme {
        val own = look.key == "chat-custom"
        val mode = if (own) look.mode else "Mono"
        val c1 = if (own) look.c1 else com.jpetrydesign.pyng.ui.theme.toHsl(t.p)
        return com.jpetrydesign.pyng.data.SavedTheme(java.util.UUID.randomUUID().toString(), suggestName(mode, c1, p.savedThemes.map { it.name }), mode, c1, look.c2, look.custom)
    }
    val savedOn: (com.jpetrydesign.pyng.data.SavedTheme) -> Boolean = { st ->
        look.key == "chat-custom" && look.mode == st.mode && look.c1 == st.c1 && (st.mode == "Mono" || look.c2 == st.c2) && look.custom == st.custom
    }
    val usePicked: (com.jpetrydesign.pyng.data.SavedTheme) -> Unit = { st -> set { it.copy(key = "chat-custom", mode = st.mode, c1 = st.c1, c2 = st.c2, custom = st.custom) } }
    Provide(t) {
        val themeHaze = remember { dev.chrisbanes.haze.HazeState() }
        var barH by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        val dens = androidx.compose.ui.platform.LocalDensity.current
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().glassSource(themeHaze)) {
            Glow(t)
            Column(Modifier.fillMaxSize().verticalScroll(scroll).navigationBarsPadding().padding(bottom = 30.dp)) {
                Spacer(Modifier.height(with(dens) { if (barH > 0) barH.toDp() else androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(this).toDp() + 62.dp } + 10.dp))
                Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(230.dp).clip(RoundedCornerShape(28.dp))) {
                    Wallpaper(wall, t)
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Bubble1("Dinner Friday still on?", false, t); Bubble1("I can book for 7", false, t)
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.align(Alignment.End)) { Bubble1("Yes! 7 is perfect", true, t) }
                        Box(Modifier.align(Alignment.End)) { Bubble1("See you there", true, t) }
                    }
                }
                // Two modes, never both at once: Theme (pick a theme or one overall color) and
                // Custom (set each part's color on its own). Switching crossfades.
                androidx.compose.animation.Crossfade(customizing, label = "themeMode") { custom ->
                    if (custom) Column(Modifier.padding(horizontal = 16.dp).padding(top = 6.dp)) {
                        com.jpetrydesign.pyng.ui.kit.SectionLabel("Custom colors")
                        val parts = listOf("bg" to "Background", "inBg" to "Received bubble", "inInk" to "Received text", "outBg" to "Sent bubble", "outInk" to "Sent text", "accent" to "Accent")
                        fun shown(k: String): Color = when (k) { "bg" -> t.bg; "inBg" -> t.inBg; "inInk" -> t.inInk; "outBg" -> t.outFlat; "outInk" -> t.outInk; else -> t.p }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            parts.forEach { (k, label) ->
                                val on = part == k
                                Row(
                                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (on) t.fill else t.tone).clickable { part = k }.padding(start = 6.dp, end = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(28.dp).clip(CircleShape).background(shown(k)).border(1.5.dp, if (on) Color.White.copy(alpha = 0.7f) else t.hair, CircleShape))
                                    Spacer(Modifier.width(8.dp))
                                    T(label, size = 13.5.sp, weight = FontWeight.SemiBold, color = if (on) t.onFill else t.ink)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        // Starts from what the chat looks like now, so you're tweaking, not starting over.
                        val cur = (look.custom[part]?.color() ?: shown(part)).hsv()
                        pick.target = { h -> set { it.copy(custom = it.custom + (part to com.jpetrydesign.pyng.ui.theme.toHsl(h.color()))) } }
                        pick.color = cur.color()
                        PickerCard(cur, panelTile(t), pick.target) { hexOpen = true }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                            if (look.custom.containsKey(part)) T("Use automatic", size = 13.5.sp, weight = FontWeight.SemiBold, color = t.p,
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { set { it.copy(custom = it.custom - part) } }.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    } else Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Same as the app, or this chat's own colors, picked the same way as App appearance.
                        val matchApp = look.key.isEmpty()
                        val appLook = p.lookFor(t.dark)
                        val d = remember(look, appLook) { chatDraft(look, appLook, p.mode) }
                        var slot by remember { mutableStateOf("a") }
                        val two = d.style != "solid"
                        if (!two && slot == "b") slot = "a"
                        fun put(nd: Draft) = set { it.copy(key = nd.preset ?: "chat-custom", mode = when (nd.style) { "duo" -> "Duotone"; "grad" -> "Gradient"; else -> "Mono" },
                            c1 = com.jpetrydesign.pyng.ui.theme.toHsl(nd.a.color()), c2 = com.jpetrydesign.pyng.ui.theme.toHsl(nd.b.color())) }
                        val panel = if (t.dark) androidx.compose.ui.graphics.lerp(t.bg, Color.White, 0.075f) else Color.White
                        val sel = if (t.dark) t.plusFlat else if (t.plusFlat.luminance() > 0.45f) t.fill else t.plusFlat
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(panel)
                                .clickable { if (matchApp) put(d) else set { it.copy(key = "") } }.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            T("Same as the app", size = 15.5.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            com.jpetrydesign.pyng.ui.kit.Toggle(matchApp)
                        }
                        androidx.compose.animation.AnimatedVisibility(!matchApp, enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.spring(dampingRatio = Springs.GlideD, stiffness = Springs.GlideS)) + androidx.compose.animation.fadeIn(),
                            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()) {
                            Column(
                                Modifier.fillMaxWidth().background(panel, RoundedCornerShape(30.dp)).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                ColorChips(d, slot, two, panelTile(t), panel, sel, t.ink, t.soft,
                                    onTint = null,
                                    onSlot = { slot = it },
                                    onAdd = {
                                        val b = if (d.b.color().hexString() == d.a.color().hexString()) Hsv((d.a.h + 150f) % 360f, 0.55f, 0.95f) else d.b
                                        put(d.copy(style = "duo", preset = null, b = b)); slot = "b"
                                    },
                                    onDrop = { put(d.copy(style = "solid", preset = null)); slot = "a" },
                                    onBlend = { put(d.copy(style = if (d.style == "grad") "duo" else "grad", preset = null)) },
                                )
                                val cur = if (slot == "b") d.b else d.a
                                pick.target = { h -> put(if (slot == "b") d.copy(b = h, preset = null) else d.copy(a = h, preset = null)) }
                                pick.color = cur.color()
                                PickerCard(cur, panelTile(t), pick.target) { hexOpen = true }
                                Presets(
                                    d, t.soft, t.ink, p.savedThemes.filter { styleOfSaved(it.mode) == d.style },
                                    isOn = savedOn, onSaved = { st -> usePicked(st) }, onHold = { st -> lib.managing = st },
                                    onSave = if (d.preset == null) ({ lib.saving = currentAsTheme() }) else null,
                                ) { x -> put(presetDraft(d, x)); slot = "a" }
                            }
                        }
                        // Custom part colors are kept when you switch back; say so, with a way to clear them.
                        if (look.custom.isNotEmpty()) Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.tone).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            T("Colors set by part are on", size = 13.5.sp, weight = FontWeight.Medium, color = t.ink, modifier = Modifier.weight(1f))
                            T("Clear", size = 13.5.sp, weight = FontWeight.SemiBold, color = t.p,
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { set { it.copy(custom = emptyMap()) } }.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                com.jpetrydesign.pyng.ui.kit.SectionLabel("Wallpaper", Modifier.padding(start = 16.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallTile("Custom", null, look.wall.startsWith("photo:"), t, add = true) { pickWall.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    Palettes.walls.forEach { name -> WallTile(name, name, (look.wall.ifEmpty { p.defWall }) == name && !look.wall.startsWith("photo:"), t) { set { it.copy(wall = name) } } }
                }
                Spacer(Modifier.height(14.dp))
                if (p.looks[convId] != null) T("Reset to app theme", size = 13.5.sp, weight = FontWeight.SemiBold, color = t.soft, align = TextAlign.Center,
                    modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(14.dp))
                        .clickable { customizing = false; repo.prefs.edit { it.copy(looks = it.looks - convId) } }.padding(horizontal = 14.dp, vertical = 8.dp))
                Spacer(Modifier.height(8.dp))
                // Custom switches to setting each color yourself; Theme switches back. Nothing is lost either way.
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(if (customizing) "Back to themes" else "Color by part", {
                        customizing = !customizing
                        scope.launch { scroll.animateScrollTo(0) }
                    }, Modifier.weight(1f), primary = false, height = 50.dp)
                    PillButton("Done", { nav.back() }, Modifier.weight(1f), height = 50.dp)
                }
            }
            }
            com.jpetrydesign.pyng.ui.kit.PageTop("Chat theme", { nav.back() }, sub = c?.title, haze = themeHaze,
                modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { barH = it.height })
            ThemeLibrarySheets(lib)
            if (hexOpen) {
                val panel = if (t.dark) androidx.compose.ui.graphics.lerp(t.bg, Color.White, 0.075f) else Color.White
                HexDialog(pick.color, panel, panelTile(t), t.plusFlat, t.plusInk, t.ink, onCancel = { hexOpen = false }) { c -> pick.target(c.hsv()); hexOpen = false }
            }
        }
    }
}

/** Where a picked color goes (not state: it's just kept for the hex code dialog). */
private class PickHold { var color: Color = Color.Unspecified; var target: (Hsv) -> Unit = {} }

private fun panelTile(t: com.jpetrydesign.pyng.ui.theme.Tok) = if (t.dark) androidx.compose.ui.graphics.lerp(t.bg, Color.White, 0.1f) else com.jpetrydesign.pyng.ui.theme.hex("#F3F4F6")

/** A chat's colors as a draft for the picker: its own, a preset, or (when it matches the app) the app's. */
private fun chatDraft(look: ChatLook, app: com.jpetrydesign.pyng.data.AppLook, mode: String): Draft = when {
    look.key == "chat-custom" -> Draft(mode, styleOfSaved(look.mode), null, true, look.c1.color().hsv(), look.c2.color().hsv())
    look.key.isEmpty() -> draftOf(mode, app)
    else -> draftOf(mode, com.jpetrydesign.pyng.data.AppLook(look.key, look.c1, look.c2))
}

@Composable
private fun Bubble1(text: String, me: Boolean, t: com.jpetrydesign.pyng.ui.theme.Tok) {
    Box(Modifier.clip(RoundedCornerShape(18.dp)).background(if (me) t.outBg else androidx.compose.ui.graphics.Brush.linearGradient(listOf(t.inBg, t.inBg))).padding(horizontal = 14.dp, vertical = 8.dp)) {
        T(text, size = 14.5.sp, color = if (me) t.outInk else t.inInk)
    }
}

@Composable
fun Swatch(name: String, brush: androidx.compose.ui.graphics.Brush, on: Boolean, size: androidx.compose.ui.unit.Dp = 50.dp, onClick: () -> Unit) {
    val t = LocalTok.current
    Column(Modifier.width(size + 16.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size + 8.dp).then(if (on) Modifier.border(2.dp, t.ink, CircleShape) else Modifier).padding(4.dp).clip(CircleShape).background(brush).border(1.dp, t.hair, CircleShape))
        Spacer(Modifier.height(4.dp))
        T(name, size = 11.sp, weight = FontWeight.Medium, color = t.soft, maxLines = 1, align = TextAlign.Center)
    }
}

@Composable
fun WallTile(name: String, wall: String?, on: Boolean, t: com.jpetrydesign.pyng.ui.theme.Tok, add: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(64.dp, 96.dp).clip(RoundedCornerShape(16.dp)).then(if (on) Modifier.border(2.dp, t.ink, RoundedCornerShape(16.dp)) else Modifier.border(1.dp, t.hair, RoundedCornerShape(16.dp)))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (wall != null) Wallpaper(wall, t)
            else Box(Modifier.fillMaxSize().background(t.surface))
            // Two tiny bubbles on every wallpaper, so each tile reads as a chat and they tell apart at a glance.
            if (wall != null && !add) Column(Modifier.fillMaxSize().padding(horizontal = 9.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
                Box(Modifier.size(30.dp, 9.dp).clip(RoundedCornerShape(5.dp)).background(t.inBg))
                Box(Modifier.align(Alignment.End).size(26.dp, 9.dp).clip(RoundedCornerShape(5.dp)).background(t.outBg))
            }
            if (add) Box(Modifier.size(36.dp).clip(CircleShape).background(if (t.dark) Color(0xFF2A2D36) else Color.White), contentAlignment = Alignment.Center) { Ico(Icons.gallery, t.p, 17.dp) }
        }
        Spacer(Modifier.height(5.dp))
        T(name, size = 11.5.sp, weight = FontWeight.Medium, color = t.soft)
    }
}

/**
 * Google Messages keeps "Only send SMS & MMS messages" on the phone and doesn't let linked apps change
 * it, so Pyng shows it, explains why, and opens this chat in Google Messages to change it there.
 */
@Composable
private fun SmsOnlySheet(visible: Boolean, on: Boolean, number: String, onDismiss: () -> Unit) {
    val t = LocalTok.current
    val ctx = LocalContext.current
    val gmPkg = "com.google.android.apps.messaging"
    val gm = remember { ctx.packageManager.getLaunchIntentForPackage(gmPkg) }
    com.jpetrydesign.pyng.ui.kit.Sheet(visible, onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.message, t.p, 20.dp) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    T("Change this in Google Messages", size = 18.sp, weight = FontWeight.Bold)
                    T(if (on) "On for this chat" else "Off for this chat", size = 13.sp, weight = FontWeight.SemiBold, color = t.p)
                }
            }
            T(
                "Pyng is linked to Google Messages, and Google only lets you change this setting in Google Messages itself. Pyng shows the setting here and picks up any change right away.",
                size = 13.5.sp, color = t.soft, lineHeight = 19.sp, modifier = Modifier.padding(top = 12.dp),
            )
            // The three steps, in a small card.
            Column(
                Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(t.tone).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Open the chat in Google Messages", "Tap the name at the top", "Switch Only send SMS & MMS messages").forEachIndexed { i, step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(t.sheet), contentAlignment = Alignment.Center) { T("${i + 1}", size = 11.5.sp, weight = FontWeight.Bold, color = t.p) }
                        Spacer(Modifier.width(10.dp))
                        T(step, size = 13.5.sp, weight = FontWeight.Medium, color = t.ink)
                    }
                }
            }
            if (gm == null) T("Google Messages isn't on this phone, so do this on the phone it runs on.", size = 12.5.sp, color = t.soft, lineHeight = 17.sp, modifier = Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Got it", onClick = onDismiss, modifier = Modifier.weight(1f), primary = gm == null)
                if (gm != null) PillButton("Open Google Messages", onClick = {
                    onDismiss()
                    // Straight to this chat when there's a number to open; otherwise just the app.
                    val chat = number.takeIf { it.isNotBlank() }?.let {
                        android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:" + android.net.Uri.encode(it))).setPackage(gmPkg)
                    }
                    runCatching { ctx.startActivity(chat ?: gm) }.onFailure { runCatching { ctx.startActivity(gm) } }
                }, modifier = Modifier.weight(1.4f))
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
