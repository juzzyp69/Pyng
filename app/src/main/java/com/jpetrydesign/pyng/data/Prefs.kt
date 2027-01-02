package com.jpetrydesign.pyng.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** A color as hue (0-360), saturation (0-1) and lightness (0-1). */
data class Hsl(val h: Float, val s: Float, val l: Float) {
    fun json() = JSONObject().put("h", h.toDouble()).put("s", s.toDouble()).put("l", l.toDouble())

    companion object {
        fun from(o: JSONObject?, def: Hsl) = if (o == null) def else Hsl(
            o.optDouble("h", def.h.toDouble()).toFloat(),
            o.optDouble("s", def.s.toDouble()).toFloat(),
            o.optDouble("l", def.l.toDouble()).toFloat(),
        )
    }
}

/** A chat's own look: a palette key (or "chat-custom"), a wallpaper and custom colors. */
data class ChatLook(
    val key: String = "",
    val wall: String = "",
    val mode: String = "Mono",
    val c1: Hsl = Hsl(214f, 0.75f, 0.47f),
    val c2: Hsl = Hsl(340f, 0.62f, 0.62f),
    /** Colors set one by one under "Customize more": bg, inBg, inInk, outBg, outInk, accent. */
    val custom: Map<String, Hsl> = emptyMap(),
) {
    fun json(): JSONObject = JSONObject().put("key", key).put("wall", wall).put("mode", mode).put("c1", c1.json()).put("c2", c2.json())
        .put("custom", JSONObject().apply { custom.forEach { (k, v) -> put(k, v.json()) } })

    companion object {
        fun from(o: JSONObject) = ChatLook(
            o.optString("key"), o.optString("wall"), o.optString("mode", "Mono"),
            Hsl.from(o.optJSONObject("c1"), Hsl(214f, 0.75f, 0.47f)), Hsl.from(o.optJSONObject("c2"), Hsl(340f, 0.62f, 0.62f)),
            o.optJSONObject("custom")?.let { c -> c.keys().asSequence().associateWith { k -> Hsl.from(c.optJSONObject(k), Hsl(0f, 0f, 0.5f)) } } ?: emptyMap(),
        )
    }
}

data class ChatAlerts(val on: Boolean = true, val sound: String = "Default", val vibrate: String = "Default") {
    fun json(): JSONObject = JSONObject().put("on", on).put("sound", sound).put("vibrate", vibrate)

    companion object {
        fun from(o: JSONObject) = ChatAlerts(o.optBoolean("on", true), o.optString("sound", "Default"), o.optString("vibrate", "Default"))
    }
}

data class Starred(val msgId: String, val convId: String, val text: String, val ts: Long) {
    fun json(): JSONObject = JSONObject().put("msgId", msgId).put("convId", convId).put("text", text).put("ts", ts)

    companion object {
        fun from(o: JSONObject) = Starred(o.optString("msgId"), o.optString("convId"), o.optString("text"), o.optLong("ts"))
    }
}

/** A category you made for Home, with the chats in it. Unless [alsoPrimary], its chats leave Primary. */
data class Category(val id: String, val name: String, val chats: List<String> = emptyList(), val alsoPrimary: Boolean = false) {
    fun json(): JSONObject = JSONObject().put("id", id).put("name", name).put("chats", JSONArray(chats)).put("alsoPrimary", alsoPrimary)

    companion object {
        fun from(o: JSONObject) = Category(o.optString("id"), o.optString("name"), o.optJSONArray("chats")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(), o.optBoolean("alsoPrimary"))
    }
}

/** Something you deleted, kept 30 days in case you want it back. kind is "msg" or "conv". */
data class TrashItem(val kind: String, val id: String, val convId: String, val title: String, val text: String, val at: Long, val ts: Long, val fromMe: Boolean = false) {
    fun json(): JSONObject = JSONObject().put("kind", kind).put("id", id).put("convId", convId).put("title", title).put("text", text).put("at", at).put("ts", ts).put("fromMe", fromMe)

    companion object {
        fun from(o: JSONObject) = TrashItem(o.optString("kind"), o.optString("id"), o.optString("convId"), o.optString("title"), o.optString("text"), o.optLong("at"), o.optLong("ts"), o.optBoolean("fromMe"))
    }
}

data class Scheduled(val id: String, val convId: String, val text: String, val at: Long, val label: String) {
    fun json(): JSONObject = JSONObject().put("id", id).put("convId", convId).put("text", text).put("at", at).put("label", label)

    companion object {
        fun from(o: JSONObject) = Scheduled(o.optString("id"), o.optString("convId"), o.optString("text"), o.optLong("at"), o.optString("label"))
    }
}

val DEFAULT_TOGGLES = mapOf(
    "smart" to true, "micBtn" to true, "maskWords" to false, "typing" to true, "receipts" to true, "previews" to true, "enterSend" to false,
    "translate" to true, "pinchText" to true, "notif" to true, "sounds" to false, "vibrate" to true, "reactNotif" to true, "mentionsOnly" to false,
    "quick" to true, "counter" to true, "spam" to true, "otpChip" to true, "otpAuto" to true, "bioLock" to false, "hideSwitcher" to false,
    "reduceBlur" to false, "reduceMotion" to false, "boldText" to false, "highContrast" to false, "effects" to true,
    "alwaysOn" to false, "hideGmAlerts" to false, "smsLinks" to false,
    "undoSend" to true, "raiseListen" to true, "bubbles" to true, "cats" to false, "catPriority" to true, "catFavs" to true, "quiet" to false, "quietFavs" to true, "autoDelCodes" to false,
    "todayMatch" to true, "todaySoften" to true, "todayMove" to true, "todayCalendar" to false, "todayClock" to true,
)

val DEFAULT_OPTS = mapOf(
    "autoDl" to "Always", "quality" to "Original", "keepMedia" to "5 GB", "swipe" to "Archive", "swipeR" to "Read/Unread",
    "stamps" to "Grouped", "gifRating" to "pg", "gradient" to "Across the screen", "statusStyle" to "Icon and text", "sendStyle" to "Jelly", "photoGroups" to "Peek", "linkStyle" to "Melt", "font" to "Google",
    "quietFrom" to "22:00", "quietTo" to "07:00", "glass" to "Frost", "motion" to "Liquid",
    // Where Pyng opens ("startOn") has no default on purpose: without it, you're asked once.
    "todayBack" to "Ocean", "todayPart" to "Evening", "todayTint" to "", "todayColor" to "",
)

/** A theme you made and named, kept to use again for the app or any chat. */
data class SavedTheme(
    val id: String,
    val name: String,
    /** Mono, Duotone or Gradient. */
    val mode: String,
    val c1: Hsl,
    val c2: Hsl,
    /** Colors set one by one (bg, inBg, inInk, outBg, outInk, accent), when the theme came from a chat's Custom colors. */
    val custom: Map<String, Hsl> = emptyMap(),
    val at: Long = 0L,
) {
    fun json(): JSONObject = JSONObject().put("id", id).put("name", name).put("mode", mode).put("c1", c1.json()).put("c2", c2.json()).put("at", at)
        .put("custom", JSONObject().apply { custom.forEach { (k, v) -> put(k, v.json()) } })

    companion object {
        fun from(o: JSONObject) = SavedTheme(
            o.optString("id"), o.optString("name"), o.optString("mode", "Mono"),
            Hsl.from(o.optJSONObject("c1"), Hsl(214f, 0.75f, 0.47f)), Hsl.from(o.optJSONObject("c2"), Hsl(340f, 0.62f, 0.62f)),
            o.optJSONObject("custom")?.let { c -> c.keys().asSequence().associateWith { k -> Hsl.from(c.optJSONObject(k), Hsl(0f, 0f, 0.5f)) } } ?: emptyMap(),
            o.optLong("at"),
        )
    }
}

data class AppPrefs(
    val setupDone: Boolean = false,
    val themeKey: String = "Blue",
    val mode: String = "Match system",
    val c1: Hsl = Hsl(340f, 0.62f, 0.62f),
    val c2: Hsl = Hsl(42f, 0.72f, 0.42f),
    val pinStyle: String = "Badges",
    val pinLayout: String = "Grid",
    val bubble: String = "Rounded",
    val textSize: String = "M",
    val density: String = "Comfortable",
    val showPhotos: String = "Show",
    val defWall: String = "None",
    val appIcon: String = "Frost",
    val toggles: Map<String, Boolean> = DEFAULT_TOGGLES,
    val opts: Map<String, String> = DEFAULT_OPTS,
    val quickReacts: List<String> = listOf("❤️", "😂", "😮", "😢", "👍", "🔥"),
    val recents: List<String> = listOf("😂", "❤️", "🔥", "🥰", "😭", "👍", "✨", "😏", "🙏", "🫶", "💀", "😱"),
    val pinned: List<String> = emptyList(),
    val pinsSeeded: Boolean = false,
    val muted: Set<String> = emptySet(),
    val markedUnread: Set<String> = emptySet(),
    val starred: List<Starred> = emptyList(),
    val looks: Map<String, ChatLook> = emptyMap(),
    val alerts: Map<String, ChatAlerts> = emptyMap(),
    val drafts: Map<String, String> = emptyMap(),
    val scheduled: List<Scheduled> = emptyList(),
    val profileName: String = "",
    val profilePhoto: String = "",
    val dismissedUnknown: Set<String> = emptySet(),
    val notSpam: Set<String> = emptySet(),
    val permsAsked: Int = 0,
    val savedThemes: List<SavedTheme> = emptyList(),
    val trash: List<TrashItem> = emptyList(),
    val blockedWords: List<String> = emptyList(),
    val categories: List<Category> = emptyList(),
    val favs: Set<String> = emptySet(),
    /** Snoozed chats → when they come back. */
    val snoozed: Map<String, Long> = emptyMap(),
    /** One pinned message per chat. */
    val pinnedMsgs: List<Starred> = emptyList(),
    /** The newest version whose What's New you've seen. */
    val seenVersion: String = "",
) {
    fun on(key: String) = toggles[key] ?: DEFAULT_TOGGLES[key] ?: false
    fun opt(key: String) = opts[key] ?: DEFAULT_OPTS[key].orEmpty()
    fun isPinned(id: String) = id in pinned
    /** Muted, and not past the time it was muted until (if it was muted for a while rather than always). */
    fun isMuted(id: String) = id in muted && (opts["muteUntil:$id"]?.toLongOrNull()?.let { it > System.currentTimeMillis() } ?: true)
    /** When a timed mute ends, or 0 for always. */
    fun muteUntil(id: String) = opts["muteUntil:$id"]?.toLongOrNull() ?: 0L
    fun isStarred(id: String) = starred.any { it.msgId == id }
}

private fun <T> JSONArray?.mapEach(f: (Int) -> T): List<T> = if (this == null) emptyList() else (0 until length()).map(f)

private fun AppPrefs.toJson(): JSONObject = JSONObject().apply {
    put("setupDone", setupDone); put("themeKey", themeKey); put("mode", mode); put("c1", c1.json()); put("c2", c2.json())
    put("pinStyle", pinStyle); put("pinLayout", pinLayout); put("bubble", bubble); put("textSize", textSize)
    put("density", density); put("showPhotos", showPhotos); put("defWall", defWall); put("appIcon", appIcon)
    put("toggles", JSONObject(toggles as Map<*, *>)); put("opts", JSONObject(opts as Map<*, *>))
    put("quickReacts", JSONArray(quickReacts)); put("recents", JSONArray(recents)); put("pinned", JSONArray(pinned))
    put("pinsSeeded", pinsSeeded); put("muted", JSONArray(muted.toList())); put("markedUnread", JSONArray(markedUnread.toList()))
    put("starred", JSONArray(starred.map { it.json() }))
    put("looks", JSONObject().also { o -> looks.forEach { (k, v) -> o.put(k, v.json()) } })
    put("alerts", JSONObject().also { o -> alerts.forEach { (k, v) -> o.put(k, v.json()) } })
    put("drafts", JSONObject(drafts as Map<*, *>)); put("scheduled", JSONArray(scheduled.map { it.json() }))
    put("profileName", profileName); put("profilePhoto", profilePhoto)
    put("dismissedUnknown", JSONArray(dismissedUnknown.toList())); put("notSpam", JSONArray(notSpam.toList()))
    put("permsAsked", permsAsked)
    put("savedThemes", JSONArray(savedThemes.map { it.json() }))
    put("trash", JSONArray(trash.map { it.json() })); put("blockedWords", JSONArray(blockedWords))
    put("categories", JSONArray(categories.map { it.json() })); put("favs", JSONArray(favs.toList()))
    put("snoozed", JSONObject().also { o -> snoozed.forEach { (k, v) -> o.put(k, v) } })
    put("pinnedMsgs", JSONArray(pinnedMsgs.map { it.json() })); put("seenVersion", seenVersion)
}

private fun JSONObject.strList(k: String) = optJSONArray(k).mapEach { optJSONArray(k)!!.optString(it) }

private fun JSONObject.strMap(k: String): Map<String, String> {
    val o = optJSONObject(k) ?: return emptyMap()
    return o.keys().asSequence().associateWith { o.optString(it) }
}

private fun fromJson(o: JSONObject): AppPrefs {
    val d = AppPrefs()
    val tg = o.optJSONObject("toggles")
    val toggles = DEFAULT_TOGGLES + (tg?.keys()?.asSequence()?.associateWith { tg.optBoolean(it) } ?: emptyMap())
    val looksO = o.optJSONObject("looks")
    val alertsO = o.optJSONObject("alerts")
    return AppPrefs(
        setupDone = o.optBoolean("setupDone"),
        themeKey = o.optString("themeKey", d.themeKey),
        mode = o.optString("mode", d.mode),
        c1 = Hsl.from(o.optJSONObject("c1"), d.c1),
        c2 = Hsl.from(o.optJSONObject("c2"), d.c2),
        pinStyle = o.optString("pinStyle", d.pinStyle),
        pinLayout = o.optString("pinLayout", d.pinLayout),
        bubble = o.optString("bubble", d.bubble),
        textSize = o.optString("textSize", d.textSize),
        density = o.optString("density", d.density),
        showPhotos = o.optString("showPhotos", d.showPhotos),
        defWall = o.optString("defWall", d.defWall),
        appIcon = o.optString("appIcon", d.appIcon).let { if (it == "Classic") "Frost" else it },
        toggles = toggles,
        opts = DEFAULT_OPTS + o.strMap("opts"),
        quickReacts = o.strList("quickReacts").ifEmpty { d.quickReacts },
        recents = o.strList("recents").ifEmpty { d.recents },
        pinned = o.strList("pinned"),
        pinsSeeded = o.optBoolean("pinsSeeded"),
        muted = o.strList("muted").toSet(),
        markedUnread = o.strList("markedUnread").toSet(),
        starred = o.optJSONArray("starred").mapEach { Starred.from(o.optJSONArray("starred")!!.getJSONObject(it)) },
        looks = looksO?.keys()?.asSequence()?.associateWith { ChatLook.from(looksO.getJSONObject(it)) } ?: emptyMap(),
        alerts = alertsO?.keys()?.asSequence()?.associateWith { ChatAlerts.from(alertsO.getJSONObject(it)) } ?: emptyMap(),
        drafts = o.strMap("drafts"),
        scheduled = o.optJSONArray("scheduled").mapEach { Scheduled.from(o.optJSONArray("scheduled")!!.getJSONObject(it)) },
        profileName = o.optString("profileName"),
        profilePhoto = o.optString("profilePhoto"),
        dismissedUnknown = o.strList("dismissedUnknown").toSet(),
        notSpam = o.strList("notSpam").toSet(),
        permsAsked = o.optInt("permsAsked"),
        savedThemes = o.optJSONArray("savedThemes").mapEach { SavedTheme.from(o.optJSONArray("savedThemes")!!.getJSONObject(it)) },
        trash = o.optJSONArray("trash").mapEach { TrashItem.from(o.optJSONArray("trash")!!.getJSONObject(it)) },
        blockedWords = o.strList("blockedWords"),
        categories = o.optJSONArray("categories").mapEach { Category.from(o.optJSONArray("categories")!!.getJSONObject(it)) },
        favs = o.strList("favs").toSet(),
        snoozed = o.optJSONObject("snoozed")?.let { s -> s.keys().asSequence().associateWith { s.optLong(it) } } ?: emptyMap(),
        pinnedMsgs = o.optJSONArray("pinnedMsgs").mapEach { Starred.from(o.optJSONArray("pinnedMsgs")!!.getJSONObject(it)) },
        seenVersion = o.optString("seenVersion"),
    )
}

/** All of the app's own settings, observable from Compose and saved on every change. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("pyng", Context.MODE_PRIVATE)

    var state by mutableStateOf(
        runCatching { sp.getString("prefs", null)?.let { fromJson(JSONObject(it)) } }.getOrNull() ?: AppPrefs(),
    )
        private set

    @Synchronized
    fun edit(f: (AppPrefs) -> AppPrefs) {
        val next = f(state)
        if (next == state) return
        state = next
        sp.edit().putString("prefs", next.toJson().toString()).apply()
    }

    fun toggle(key: String) = edit { it.copy(toggles = it.toggles + (key to !it.on(key))) }

    /** Everything Pyng keeps on its own (settings, looks, categories, stars, Trash), as a file you can save. */
    fun exportJson(): String = state.toJson().put("pyngBackup", 1).put("savedAt", System.currentTimeMillis()).toString(2)

    /** Brings back a backup made by [exportJson]. False when the file isn't one. */
    fun importJson(text: String): Boolean = runCatching {
        val o = JSONObject(text)
        require(o.optInt("pyngBackup") == 1)
        val next = fromJson(o).copy(setupDone = true)
        edit { next }
        true
    }.getOrDefault(false)
    fun setOpt(key: String, value: String) = edit { it.copy(opts = it.opts + (key to value)) }
}

/** One app color: a named palette, or a custom color or duotone with its two colors. */
data class AppLook(val key: String, val c1: Hsl, val c2: Hsl)

private fun hslOf(s: String): Hsl? = s.split(',').mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 3 }?.let { Hsl(it[0], it[1], it[2]) }
private fun Hsl.flat() = "$h,$s,$l"

/** Light and dark set apart: only when Mode is Match system and you've turned it on. */
val AppPrefs.splitLooks get() = mode == "Match system" && opt("splitLooks") == "1"

/**
 * The app color for the light or dark look. With light and dark set apart, the dark look has its own
 * color (starting from the light one); otherwise both use the same color, lightened or deepened.
 */
fun AppPrefs.lookFor(dark: Boolean): AppLook =
    if (dark && splitLooks) AppLook(opt("dk:theme").ifBlank { themeKey }, hslOf(opt("dk:c1")) ?: c1, hslOf(opt("dk:c2")) ?: c2)
    else AppLook(themeKey, c1, c2)

/** Changes the light or dark look's color (the dark one only when they're set apart). */
fun Prefs.editLook(dark: Boolean, f: (AppLook) -> AppLook) = edit { p ->
    val now = p.lookFor(dark)
    val next = f(now)
    if (dark && p.splitLooks) p.copy(opts = p.opts + ("dk:theme" to next.key) + ("dk:c1" to next.c1.flat()) + ("dk:c2" to next.c2.flat()))
    else p.copy(themeKey = next.key, c1 = next.c1, c2 = next.c2)
}
