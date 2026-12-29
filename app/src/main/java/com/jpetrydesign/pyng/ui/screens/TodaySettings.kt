package com.jpetrydesign.pyng.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.jpetrydesign.pyng.ui.theme.hexString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.PillButton
import com.jpetrydesign.pyng.ui.kit.Seg
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.Toggle
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.hex
import kotlinx.coroutines.launch

/** A small still picture of a background, for the choices in settings. */
@Composable
fun TodayThumb(mode: String, p: com.jpetrydesign.pyng.data.AppPrefs, t: com.jpetrydesign.pyng.ui.theme.Tok) {
    val path = p.opt("todayPhoto")
    when {
        mode in SCENES -> SceneBackground(mode, rememberPart(p), t, sceneTint(p, t), move = false, grain = false)
        mode == "Photo" && path.isNotEmpty() -> AsyncImage(java.io.File(path), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else -> FlowBackground(if (mode == "Photo") "Color" else mode, p, t, move = false, still = if (mode == "Shifting") 11f else 3f)
    }
}

/** Settings → Appearance → Today: where Pyng opens, and the look of Today's background. */
@Composable
fun TodaySheet(open: Boolean, cardsFirst: Boolean = false, onDone: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val f = repo.importUri(uri, full = true) ?: return@launch
            val dest = repo.keepFile("today"); java.io.File(f.path).copyTo(dest, overwrite = true)
            repo.prefs.setOpt("todayPhoto", dest.path)
            repo.prefs.setOpt("todayBack", "Photo")
        }
    }
    fun choosePhoto() = pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val askCal = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok && !repo.prefs.state.on("todayCalendar")) repo.prefs.toggle("todayCalendar") }
    Sheet(open, onDone, 0.9f) {
        val p = repo.prefs.state
        val start = p.opt("startOn").ifEmpty { "Chats" }
        val mode = todayMode(p)
        // Picking Today's own colors uses the same canvas, hue bar and + as App appearance.
        var slot by remember { mutableStateOf("a") }
        var hexOpen by remember { mutableStateOf(false) }
        val two = p.opt("todayColor2").isNotEmpty()
        val cA = runCatching { hex(p.opt("todayColor")) }.getOrDefault(t.p)
        val cB = if (two) runCatching { hex(p.opt("todayColor2")) }.getOrDefault(t.s) else Hsv((cA.hsv().h + 150f) % 360f, 0.55f, 0.95f).color()
        val cur = if (slot == "b" && two) cB.hsv() else cA.hsv()
        fun edit(h: Hsv) = repo.prefs.setOpt(if (slot == "b" && two) "todayColor2" else "todayColor", h.color().hexString())
        val tile = if (t.dark) lerp(t.bg, Color.White, 0.1f) else hex("#F3F4F6")
        val panelBg = if (t.dark) lerp(t.bg, Color.White, 0.075f) else Color.White
        val sel = if (t.dark) t.plusFlat else if (t.plusFlat.luminance() > 0.45f) t.fill else t.plusFlat
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Today", size = 19.sp, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
            PillButton("Done", onDone, height = 42.dp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("Start on", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                Seg(listOf("Today", "Chats", "Off"), start, { pickStart(repo, it); if (it != "Today") HomeView.today = false })
            }
            if (start != "Off") {
                // Which cards show, and in what order. Opened from holding a card, this comes first.
                T("Cards", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.card)) {
                    val order = cardOrder(p)
                    order.forEachIndexed { i, id ->
                        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(cardName(id), size = 16.sp, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            @Composable fun arrow(path: String, by: Int, enabled: Boolean) = Box(
                                Modifier.size(40.dp).clip(CircleShape).clickable(enabled = enabled) { moveCard(repo, id, by) }, contentAlignment = Alignment.Center,
                            ) { Ico(path, if (enabled) t.soft else t.faint.copy(alpha = 0.4f), 18.dp, 2.2f) }
                            arrow("M6 15l6-6 6 6", -1, i > 0)
                            arrow("M6 9l6 6 6-6", 1, i < order.lastIndex)
                            Spacer(Modifier.width(6.dp))
                            val on = id !in p.lines("todayCardsOff")
                            Box(Modifier.clickable { setCardOn(repo, id, !on) }) { Toggle(on) }
                        }
                    }
                    // Your phone's calendar in Coming up, after you allow it.
                    Row(Modifier.fillMaxWidth().clickable {
                        val has = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (p.on("todayCalendar") || has) repo.prefs.toggle("todayCalendar") else askCal.launch(android.Manifest.permission.READ_CALENDAR)
                    }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T("Calendar events", size = 16.sp, weight = FontWeight.Medium)
                            T("Show your calendar in Coming up", size = 13.sp, color = t.soft)
                        }
                        Toggle(p.on("todayCalendar"))
                    }
                }
                T("Background", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                // Each choice is drawn as itself: the scenes as they look right now.
                TODAY_MODES.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { m ->
                            val on = m == mode
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).clickable {
                                if (m == "Photo" && p.opt("todayPhoto").isEmpty()) choosePhoto() else repo.prefs.setOpt("todayBack", m)
                            }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().aspectRatio(0.92f).then(if (on) Modifier.border(2.5.dp, sel, RoundedCornerShape(22.dp)).padding(5.dp) else Modifier).clip(RoundedCornerShape(if (on) 17.dp else 22.dp))) {
                                    if (m == "Photo" && p.opt("todayPhoto").isEmpty()) Box(Modifier.fillMaxSize().background(tile), contentAlignment = Alignment.Center) { Ico(Icons.gallery, t.soft, 24.dp) }
                                    else TodayThumb(m, p, t)
                                }
                                T(m, size = 13.5.sp, weight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) t.ink else t.soft, maxLines = 1, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
                            }
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.card)) {
                    @Composable fun sw(label: String, key: String, sub: String? = null, top: Boolean = false) = Row(
                        Modifier.fillMaxWidth().then(if (top) Modifier.drawBehind { drawLine(t.ink.copy(alpha = 0.08f), androidx.compose.ui.geometry.Offset(18.dp.toPx(), 0f), androidx.compose.ui.geometry.Offset(size.width - 18.dp.toPx(), 0f), 1.dp.toPx()) } else Modifier)
                            .clickable { repo.prefs.toggle(key) }.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            T(label, size = 16.sp, weight = FontWeight.Medium)
                            if (sub != null) T(sub, size = 13.sp, color = t.soft)
                        }
                        Toggle(p.on(key))
                    }
                    when (mode) {
                        "Photo" -> {
                            Row(Modifier.fillMaxWidth().clickable { choosePhoto() }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                T("Your photo", size = 16.sp, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                val path = p.opt("todayPhoto")
                                if (path.isNotEmpty()) AsyncImage(java.io.File(path), null, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                                Spacer(Modifier.width(8.dp))
                                Ico(Icons.chev, t.faint, 16.dp, 2f)
                            }
                            sw("Soften photo", "todaySoften", "A little blur and grain", top = true)
                        }
                        in SCENES -> {
                            sw("Follow the time of day", "todayClock")
                            if (!p.on("todayClock")) Box(Modifier.padding(horizontal = 14.dp).padding(bottom = 12.dp)) { Seg(DAY_PARTS, p.opt("todayPart").ifEmpty { "Evening" }, { repo.prefs.setOpt("todayPart", it) }) }
                            if (mode == "Ocean") sw("Gently move", "todayMove", top = true)
                        }
                        else -> {
                            sw("Match app color", "todayMatch")
                            sw("Gently move", "todayMove", top = true)
                        }
                    }
                }
                // Wash the whole scene in one color, or leave it natural. The last dot takes any color you like.
                if (mode in SCENES) {
                    T("Tint", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                    val cur0 = p.opt("todayTint")
                    val presets = listOf("#5B7FD0", "#6B9B7E", "#C0607E")
                    val own = cur0.takeIf { it.isNotEmpty() && it != "app" && it !in presets }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        @Composable fun dot(on: Boolean, fill: androidx.compose.ui.graphics.Brush, icon: String? = null, go: () -> Unit) = Box(
                            Modifier.size(46.dp).clip(CircleShape).then(if (on) Modifier.border(2.5.dp, sel, CircleShape) else Modifier).clickable(onClick = go).padding(if (on) 5.dp else 3.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center,
                        ) { if (icon != null) Ico(icon, t.ink, 17.dp, 2.2f) }
                        fun one(c: Color) = androidx.compose.ui.graphics.SolidColor(c)
                        dot(cur0.isEmpty(), androidx.compose.ui.graphics.Brush.verticalGradient(listOf(hex("#5A3A78"), hex("#D9667A"), hex("#FFB273")))) { repo.prefs.setOpt("todayTint", "") }
                        dot(cur0 == "app", one(t.p)) { repo.prefs.setOpt("todayTint", "app") }
                        presets.forEach { h -> dot(cur0 == h, one(hex(h))) { repo.prefs.setOpt("todayTint", h) } }
                        dot(own != null, one(own?.let { runCatching { hex(it) }.getOrNull() } ?: tile), if (own == null) Icons.plus else null) { hexOpen = true }
                    }
                }
                // Your own colors: one, or + a second that takes turns with it.
                if ((mode == "Color" || mode == "Shifting") && !p.on("todayMatch")) {
                    ColorChips(
                        Draft("", if (two && mode == "Color") "duo" else "solid", null, false, cA.hsv(), cB.hsv()), if (two) slot else "a", two && mode == "Color",
                        tile, panelBg, sel, t.ink, t.soft,
                        onTint = null, onSlot = { slot = it },
                        onAdd = { repo.prefs.setOpt("todayColor2", cB.hexString()); slot = "b" },
                        onDrop = { repo.prefs.setOpt("todayColor2", ""); slot = "a" },
                        onBlend = {}, blend = false,
                    )
                    PickerCard(cur, tile, ::edit) { hexOpen = true }
                }
            }
        }
        if (hexOpen) HexDialog(cur.color(), panelBg, tile, t.plusFlat, t.plusInk, t.ink, onCancel = { hexOpen = false }) { c -> if (mode in SCENES) repo.prefs.setOpt("todayTint", c.hexString()) else edit(c.hsv()); hexOpen = false }
    }
}
