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

private val TODAY_MODES = listOf("Your color", "Duotone", "Shifting", "Time of day", "Photo")
private val TODAY_COLORS = listOf("#2E9C8A", "#2F5FF5", "#7A4CF0", "#D0457E", "#E46A3C", "#D9A21B", "#3F8F4E", "#4A5568")

/** Settings → Appearance → Today: where Pyng opens, and the look of Today's background. */
@Composable
fun TodaySheet(open: Boolean, onDone: () -> Unit) {
    val repo = LocalRepo.current
    val t = LocalTok.current
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val f = repo.importUri(uri, full = true) ?: return@launch
            val dest = repo.keepFile("today"); java.io.File(f.path).copyTo(dest, overwrite = true)
            repo.prefs.setOpt("todayPhoto", dest.path)
            repo.prefs.setOpt("todayBg", "Photo")
        }
    }
    fun choosePhoto() = pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    Sheet(open, onDone, 0.9f) {
        val p = repo.prefs.state
        val start = p.opt("startOn").ifEmpty { "Chats" }
        val mode = p.opt("todayBg").ifBlank { "Your color" }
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
                T("Background", size = 14.sp, weight = FontWeight.SemiBold, color = t.soft, modifier = Modifier.padding(start = 4.dp))
                // Five choices, each drawn as itself.
                TODAY_MODES.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { m ->
                            val on = m == mode
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable {
                                if (m == "Photo" && p.opt("todayPhoto").isEmpty()) choosePhoto() else repo.prefs.setOpt("todayBg", m)
                            }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(18.dp))
                                        .border(if (on) 3.dp else 1.dp, if (on) t.p else t.ink.copy(alpha = 0.1f), RoundedCornerShape(18.dp)),
                                ) {
                                    if (m == "Photo") {
                                        val path = p.opt("todayPhoto")
                                        if (path.isNotEmpty()) AsyncImage(java.io.File(path), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Box(Modifier.fillMaxSize().background(t.tone), contentAlignment = Alignment.Center) { Ico(Icons.gallery, t.p, 26.dp) }
                                    } else FlowBackground(m, p, t, move = false)
                                    // Two little cards, so each tile reads as a screen.
                                    Column(Modifier.padding(8.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Spacer(Modifier.height(14.dp))
                                        val card = if (t.dark) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.6f)
                                        Box(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(7.dp)).background(card))
                                        Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(7.dp)).background(card))
                                    }
                                }
                                T(m, size = 13.5.sp, weight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) t.ink else t.soft, maxLines = 1, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.card)) {
                    @Composable fun sw(label: String, key: String, sub: String? = null) = Row(
                        Modifier.fillMaxWidth().clickable { repo.prefs.toggle(key) }.padding(horizontal = 18.dp, vertical = 14.dp),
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
                            sw("Soften photo", "todaySoften", "A little blur and grain")
                        }
                        "Time of day" -> sw("Gently move", "todayMove")
                        else -> {
                            sw("Match app color", "todayMatch")
                            if (!p.on("todayMatch")) Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TODAY_COLORS.forEach { h ->
                                    val on = p.opt("todayColor").equals(h, ignoreCase = true)
                                    Box(Modifier.size(36.dp).clip(CircleShape).background(hex(h)).then(if (on) Modifier.border(3.dp, t.ink.copy(alpha = 0.8f), CircleShape) else Modifier)
                                        .clickable { repo.prefs.setOpt("todayColor", h) })
                                }
                            }
                            sw("Gently move", "todayMove")
                        }
                    }
                }
            }
        }
    }
}
