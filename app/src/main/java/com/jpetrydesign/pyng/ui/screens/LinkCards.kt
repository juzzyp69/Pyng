package com.jpetrydesign.pyng.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.T
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.theme.Tok
import java.net.URL

/** The looks a link preview can have, with a few words about each. */
object LinkStyles {
    const val Default = "Melt"
    val all = listOf("Melt" to "Fades into its own color", "Full photo" to "The picture fills it", "Post" to "Name on top", "Compact" to "Small and tidy")
    fun of(saved: String) = saved.takeIf { s -> all.any { it.first == s } } ?: Default
}

/** What a card says, once the site's own wording is tidied up. */
internal class LinkSays(val text: String, val by: String, val extra: String = "")

private val OnSite = Regex("^(.{1,80}?) on (Instagram|X|Threads|TikTok|Facebook)(?:\\s*:\\s*[\"“]?(.*?)[\"”]?\\s*)?$", setOf(RegexOption.DOT_MATCHES_ALL))
private val Tags = Regex("(?:^|\\s)#[\\p{L}\\p{N}_]+")
private val Likes = Regex("^([\\d.,]+[KMB]?) likes", RegexOption.IGNORE_CASE)

/** "Mark on Instagram: "Best friend #fun"" becomes the caption, and who it's by. */
internal fun linkSays(meta: LinkMeta?, url: String): LinkSays {
    val host = meta?.host?.ifBlank { null } ?: runCatching { URL(url).host.removePrefix("www.") }.getOrDefault(url)
    val site = siteOf(url) ?: siteOf("https://$host")
    val title = meta?.title.orEmpty().trim()
    if (title.isEmpty()) return LinkSays(if (site != null) "$site link" else "Open link", host)
    fun plain(s: String) = s.replace(Tags, "").replace(Regex("\\s+"), " ").trim()
    OnSite.find(title)?.let { m ->
        val said = plain(m.groupValues[3])
        return LinkSays(said.ifBlank { "${m.groupValues[2]} post" }, m.groupValues[1].trim(), Likes.find(meta?.desc.orEmpty())?.let { it.groupValues[1] + " likes" }.orEmpty())
    }
    if (title.startsWith("Amazon.com", true)) {
        // "Amazon.com: The product : Its department"
        val t = title.replace(Regex("^Amazon\\.com\\s*[:|-]?\\s*", RegexOption.IGNORE_CASE), "").replace(Regex("\\s+:\\s+[A-Z][^:]{2,40}$"), "")
        return LinkSays(t.ifBlank { "Amazon link" }, site ?: host)
    }
    // Video sites give the channel's name where others put a description.
    val maker = meta?.desc.orEmpty().trim().takeIf { it.length in 2..40 && Regex("youtu|tiktok").containsMatchIn(host) }
    return LinkSays(plain(title).ifBlank { title }, maker ?: site ?: host)
}

/** A link's card in a chat, in the look picked under Chat style. */
@Composable
fun LinkCard(url: String, me: Boolean, modifier: Modifier = Modifier, onLong: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val style = LinkStyles.of(LocalRepo.current.prefs.state.opt("linkStyle"))
    // The empty shape only holds the place for a moment. If a site is slow, the card settles on its name and fills in when it answers.
    var waited by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        Links.init(ctx); Links.load(url)
        kotlinx.coroutines.delay(8_000); waited = true
        repeat(3) { if (Links.cache[url] == null) { kotlinx.coroutines.delay(21_000); Links.load(url) } }
    }
    val meta = Links.cache[url]
    var imgFailed by remember(meta?.image) { mutableStateOf(false) }
    val says = remember(meta, url) { linkSays(meta, url) }
    val open = modifier.clip(RoundedCornerShape(24.dp)).holdable(onLong) { runCatching { ctx.startActivity(outside(android.net.Uri.parse(url))) } }
    if (meta == null && !waited && !Links.cache.containsKey(url)) { LinkWaiting(style, open); return }
    val image = meta?.image?.takeIf { !imgFailed }
    LinkFace(
        style, says, meta?.icon, open, ratio = meta?.ratio?.takeIf { it > 0f } ?: 1.5f, tint = meta?.tint ?: 0,
        video = Regex("(^|\\.)(youtube\\.com|youtu\\.be|tiktok\\.com)$").containsMatchIn(runCatching { URL(url).host }.getOrDefault("")),
        pic = if (image == null) null else { m ->
            val req = remember(image) { Links.picture(ctx, image) }
            AsyncImage(req, null, contentScale = ContentScale.Crop, modifier = m, onState = { st -> if (st is coil.compose.AsyncImagePainter.State.Error) { imgFailed = true; Links.refresh(url) } })
        },
    )
}

private fun plate(t: Tok): Color = if (t.dark) t.neutral else lerp(t.bg, t.ink, 0.065f)

/** The card before its details arrive: already about the size it will be, so the chat doesn't jump. */
@Composable
private fun LinkWaiting(style: String, modifier: Modifier) {
    val t = LocalTok.current
    val bar = t.ink.copy(alpha = 0.08f)
    @Composable fun line(w: Dp) = Box(Modifier.size(w, 11.dp).clip(RoundedCornerShape(6.dp)).background(bar))
    if (style == "Compact") Row(modifier.width(300.dp).background(plate(t)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(18.dp)).background(bar)); Spacer(Modifier.width(13.dp))
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { line(150.dp); line(96.dp) }
    } else Column(modifier.width(250.dp).background(plate(t))) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.25f).background(t.ink.copy(alpha = 0.04f)))
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) { line(180.dp); line(110.dp) }
    }
}

/** One card, drawn in the given look. [pic] draws the picture; without one it's a small tile with the site's icon. */
@Composable
internal fun LinkFace(style: String, says: LinkSays, icon: String?, modifier: Modifier, ratio: Float, tint: Int, video: Boolean, pic: (@Composable (Modifier) -> Unit)?) {
    val t = LocalTok.current
    val shape = RoundedCornerShape(24.dp)
    if (pic == null) {
        Row(modifier.width(260.dp).clip(shape).background(plate(t)).padding(start = 10.dp, end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(t.ink.copy(alpha = 0.07f)), contentAlignment = Alignment.Center) { SiteIcon(icon, 22.dp, t.ink) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(says.text, size = 15.sp, lineHeight = 19.sp, weight = FontWeight.SemiBold, maxLines = 2)
                T(says.by, size = 13.sp, color = t.soft, maxLines = 1)
            }
        }
        return
    }
    when (style) {
        "Full photo" -> Box(modifier.width(250.dp).clip(shape).aspectRatio(ratio.coerceIn(0.8f, 1.35f)).background(Color(0xFF1B1B20))) {
            pic(Modifier.fillMaxSize())
            // The bottom of the picture again, blurred, fading in from above: frost without a hard edge.
            Box(Modifier.fillMaxSize().fade(0.34f, 0.72f, show = true)) { pic(Modifier.fillMaxSize().blur(20.dp)) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xC20C0A12))))
            if (video) Play(52.dp, Modifier.align(Alignment.Center).offset(y = (-22).dp))
            Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(says.text, size = 16.sp, lineHeight = 20.5.sp, weight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = Color.White, maxLines = 2)
                By(says, icon, Color.White.copy(alpha = 0.86f))
            }
        }
        "Post" -> Column(modifier.width(250.dp).clip(shape).background(plate(t)).padding(8.dp)) {
            Row(Modifier.padding(start = 6.dp, end = 6.dp, top = 3.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                SiteIcon(icon, 24.dp, t.ink); Spacer(Modifier.width(9.dp))
                T(says.by, size = 14.5.sp, weight = FontWeight.SemiBold, maxLines = 1)
            }
            Box(Modifier.fillMaxWidth().aspectRatio(ratio.coerceIn(0.95f, 1.91f)).clip(RoundedCornerShape(18.dp))) { pic(Modifier.fillMaxSize()); if (video) Play(48.dp, Modifier.align(Alignment.Center)) }
            Column(Modifier.padding(start = 7.dp, end = 7.dp, top = 9.dp, bottom = 6.dp)) {
                T(says.text, size = 14.5.sp, lineHeight = 19.sp, maxLines = 3)
                if (says.extra.isNotEmpty()) T(says.extra, size = 13.sp, color = t.soft, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
            }
        }
        "Compact" -> Row(modifier.width(300.dp).clip(shape).background(plate(t)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(18.dp))) { pic(Modifier.fillMaxSize()); if (video) Play(32.dp, Modifier.align(Alignment.Center)) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(says.text, size = 15.sp, lineHeight = 19.5.sp, weight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, maxLines = 2)
                By(LinkSays(says.text, says.by), icon, t.soft)
            }
        }
        else -> {
            val ground = melted(tint, t.dark)
            Column(modifier.width(250.dp).clip(shape).background(ground)) {
                Box(Modifier.fillMaxWidth().aspectRatio(ratio.coerceIn(1f, 1.75f))) {
                    pic(Modifier.fillMaxSize().fade(0.55f, 1f, show = false))
                    if (video) Play(50.dp, Modifier.align(Alignment.Center))
                }
                Column(Modifier.padding(start = 17.dp, end = 17.dp, top = 2.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(says.text, size = 16.sp, lineHeight = 20.5.sp, weight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = if (t.dark) Color(0xFFF5F5F8) else Color(0xFF17151C), maxLines = 2)
                    By(says, icon, if (t.dark) Color.White.copy(alpha = 0.74f) else Color(0xB317151C))
                }
            }
        }
    }
}

/** Fades what's drawn in ([show]) or out between two heights, as fractions of it. */
private fun Modifier.fade(from: Float, to: Float, show: Boolean): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(from to if (show) Color.Transparent else Color.Black, to to if (show) Color.Black else Color.Transparent), blendMode = BlendMode.DstIn)
    }

/** The card's own color: the picture's main hue, kept deep in dark mode and pale in light mode so words always read. */
internal fun melted(tint: Int, dark: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(if (tint == 0) 0xFF6B7080.toInt() else tint, hsl)
    hsl[1] = if (dark) hsl[1].coerceAtMost(0.38f) else hsl[1].coerceAtMost(0.55f)
    hsl[2] = if (dark) 0.17f else 0.92f
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

@Composable
private fun By(says: LinkSays, icon: String?, color: Color) = Row(verticalAlignment = Alignment.CenterVertically) {
    SiteIcon(icon, 17.dp, color); Spacer(Modifier.width(7.dp))
    T(says.by + if (says.extra.isNotEmpty()) " · ${says.extra}" else "", size = 13.sp, color = color, maxLines = 1)
}

@Composable
private fun SiteIcon(icon: String?, size: Dp, ink: Color) {
    var failed by remember(icon) { mutableStateOf(false) }
    if (icon != null && !failed) AsyncImage(icon, null, onState = { st -> if (st is coil.compose.AsyncImagePainter.State.Error) failed = true }, modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.27f)))
    else Ico(Icons.link, ink, size * 0.9f, 2f)
}

@Composable
private fun Play(size: Dp, modifier: Modifier) = Box(modifier.size(size).clip(CircleShape).background(Color(0x8C14141C)), contentAlignment = Alignment.Center) {
    Box(Modifier.size(size * 0.36f).offset(x = size * 0.03f).drawBehind {
        val s = this.size
        drawPath(Path().apply { moveTo(s.width * 0.1f, 0f); lineTo(s.width, s.height / 2); lineTo(s.width * 0.1f, s.height); close() }, Color.White)
    })
}

// ---------- samples, for settings ----------

private val Dusk = Color(0xFFB4526A)

/** A little drawn sunset, standing in for a picture. */
@Composable
private fun SamplePic(m: Modifier) = Box(m.drawBehind {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6B5AA8), Color(0xFFD9687E), Color(0xFFFFB27A))))
    drawCircle(Color(0xFFFFE3B8), size.minDimension * 0.15f, Offset(size.width * 0.66f, size.height * 0.5f))
    fun hill(c: Color, y: Float, a: Float, b: Float) = drawPath(Path().apply {
        moveTo(0f, size.height * (y + a)); cubicTo(size.width * 0.3f, size.height * (y - b), size.width * 0.6f, size.height * (y + b), size.width, size.height * (y - a)); lineTo(size.width, size.height); lineTo(0f, size.height); close()
    }, c)
    hill(Color(0xFF9A4A74), 0.66f, 0.06f, 0.12f); hill(Color(0xFF5C2E5E), 0.82f, -0.04f, 0.1f)
})

/** The chosen look at full size, for the preview at the top of Chat style. */
@Composable
internal fun LinkSample(style: String) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    LinkFace(
        style, LinkSays("Golden hour from the ridge trail", "Nina Kask", "1.2K likes"), null, Modifier,
        ratio = when (style) { "Post" -> 1.91f; "Full photo" -> 1.2f; else -> 1.55f }, tint = Dusk.toArgb(), video = false,
    ) { SamplePic(it) }
}

/** The same four, as the small tiles you pick from. */
@Composable
internal fun LinkMini(style: String, t: Tok) {
    val ink = if (t.dark) Color.White else Color(0xFF17151C)
    @Composable fun line(w: Dp, a: Float, c: Color = ink) = Box(Modifier.size(w, 5.dp).clip(RoundedCornerShape(3.dp)).background(c.copy(alpha = a)))
    val r = RoundedCornerShape(13.dp)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (style) {
            "Full photo" -> Box(Modifier.size(88.dp, 96.dp).clip(r)) {
                SamplePic(Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xC20C0A12))))
                Column(Modifier.align(Alignment.BottomStart).padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { line(58.dp, 0.95f, Color.White); line(36.dp, 0.6f, Color.White) }
            }
            "Post" -> Column(Modifier.size(88.dp, 96.dp).clip(r).background(plate(t)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { Box(Modifier.size(10.dp).clip(CircleShape).background(t.p)); line(38.dp, 0.85f) }
                SamplePic(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)))
                line(58.dp, 0.5f)
            }
            "Compact" -> Row(Modifier.size(118.dp, 48.dp).clip(r).background(plate(t)).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                SamplePic(Modifier.fillMaxHeight().width(38.dp).clip(RoundedCornerShape(9.dp))); Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { line(52.dp, 0.85f); line(32.dp, 0.4f) }
            }
            else -> Column(Modifier.size(88.dp, 96.dp).clip(r).background(melted(Dusk.toArgb(), t.dark))) {
                SamplePic(Modifier.fillMaxWidth().weight(1f).fade(0.5f, 1f, show = false))
                Column(Modifier.padding(start = 9.dp, bottom = 9.dp, top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { line(58.dp, 0.9f); line(36.dp, 0.5f) }
            }
        }
    }
}
