package com.jpetrydesign.pyng.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.Sheet
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.kit.press
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Tok

/** Saves where Pyng opens and shows that view now. */
fun pickStart(repo: com.jpetrydesign.pyng.data.Repo, choice: String) {
    repo.prefs.setOpt("startOn", choice)
    HomeView.today = choice == "Today"
}

/** Two small phones, Today and Chats, to pick where Pyng opens. [onPick] gets "Today", "Chats" or "Off". */
@Composable
fun OpenChoice(onPick: (String) -> Unit) {
    val t = LocalTok.current
    var sel by remember { mutableStateOf("Today") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            T("How should Pyng open?", size = 24.sp, weight = FontWeight.Bold, letterSpacing = (-0.6).sp)
            Spacer(Modifier.height(4.dp))
            T("Pick where Pyng starts. You can switch anytime.", size = 15.sp, color = t.soft, lineHeight = 21.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Today", "Chats").forEach { name ->
                val on = sel == name
                Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).clickable { sel = name }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(26.dp))
                            .border(if (on) 3.dp else 1.dp, if (on) t.p else t.ink.copy(alpha = 0.1f), RoundedCornerShape(26.dp)),
                    ) { if (name == "Today") MiniToday(t) else MiniChats(t) }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).then(if (on) Modifier.background(t.p) else Modifier.border(2.dp, t.faint, CircleShape)),
                            contentAlignment = Alignment.Center,
                        ) { if (on) Ico(Icons.check, Color.White, 14.dp, 3f) }
                        Spacer(Modifier.width(8.dp))
                        T(name, size = 16.sp, weight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).background(t.fill).press(0.97f) { onPick(sel) }, contentAlignment = Alignment.Center) {
            T("Continue", size = 16.sp, weight = FontWeight.SemiBold, color = t.onFill)
        }
        T("Don’t use Today", size = 14.5.sp, weight = FontWeight.Medium, color = t.soft,
            modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(12.dp)).clickable { onPick("Off") }.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
private fun Bar(w: Dp, h: Dp, c: Color) = Box(Modifier.size(w, h).clip(RoundedCornerShape(h / 2)).background(c))

@Composable
private fun MiniToday(t: Tok) {
    val r = rampOf(t.p, t.dark, t.bg)
    val card = if (t.dark) lerp(r.g, Color.Black, 0.35f).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.7f)
    val p = com.jpetrydesign.pyng.ui.kit.LocalRepo.current.prefs.state
    Box(Modifier.fillMaxSize()) { TodayThumb(todayMode(p), p, t) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Bar(58.dp, 10.dp, Color.White.copy(alpha = 0.92f))
        Bar(40.dp, 4.dp, Color.White.copy(alpha = 0.6f))
        Row(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(card).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Bar(34.dp, 5.dp, t.soft.copy(alpha = 0.6f)); Bar(60.dp, 7.dp, t.ink.copy(alpha = 0.8f)) }
            Box(Modifier.size(16.dp).clip(CircleShape).background(t.tone))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(card).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Bar(30.dp, 5.dp, t.soft.copy(alpha = 0.6f))
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(18.dp).clip(CircleShape).background(t.tone)); Spacer(Modifier.width(6.dp)); Bar(56.dp, 6.dp, t.ink.copy(alpha = 0.7f)) }
            Bar(54.dp, 12.dp, t.p)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(card).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(6.dp)).background(lerp(r.m, r.h, it * 0.4f))) }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp, 18.dp).clip(RoundedCornerShape(9.dp)).background(card))
            Spacer(Modifier.width(4.dp))
            Box(Modifier.size(18.dp).clip(CircleShape).background(t.plusFlat))
        }
    }
}

@Composable
private fun MiniChats(t: Tok) {
    val card = lerp(t.bg, if (t.dark) Color.White else Color.Black, 0.04f)
    Column(Modifier.fillMaxSize().background(t.bg).padding(horizontal = 10.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Bar(64.dp, 10.dp, t.ink.copy(alpha = 0.85f))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(card).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(4) { Box(Modifier.size(20.dp).clip(CircleShape).background(t.tone)) }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(card).padding(vertical = 4.dp)) {
            listOf(34, 28, 38, 30, 26).forEach { w ->
                Row(Modifier.padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(t.tone))
                    Spacer(Modifier.width(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { Bar(w.dp, 5.dp, t.ink.copy(alpha = 0.75f)); Bar((w + 22).dp, 4.dp, t.soft.copy(alpha = 0.45f)) }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp, 18.dp).clip(RoundedCornerShape(9.dp)).background(card))
            Spacer(Modifier.width(4.dp))
            Box(Modifier.size(18.dp).clip(CircleShape).background(t.plusFlat))
        }
    }
}

/** Asks once, for people who set Pyng up before this choice existed. Closing it keeps Chats. */
@Composable
fun CatchUpSheet(visible: Boolean) {
    val repo = LocalRepo.current
    Sheet(visible, { pickStart(repo, "Chats") }, 0.92f) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 10.dp)) {
            OpenChoice { pickStart(repo, it) }
        }
    }
}

/** The same choice as the last setup step. */
@Composable
fun OpenStep(onDone: () -> Unit) {
    val repo = LocalRepo.current
    Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp)) {
            OpenChoice { pickStart(repo, it); onDone() }
        }
    }
}
