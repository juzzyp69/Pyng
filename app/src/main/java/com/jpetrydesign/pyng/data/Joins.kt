package com.jpetrydesign.pyng.data

import androidx.compose.runtime.derivedStateOf
import org.json.JSONObject

/**
 * One person, more than one number. Google Messages keeps a separate chat for every number, so when
 * two one-to-one chats belong to the same contact card on your phone, Pyng shows them as one chat.
 *
 * - Once joined, Pyng remembers it, so deleting the old number from the card keeps the old messages
 *   with the person (labelled with that number) instead of turning them into a stranger's chat.
 * - A number taken off the card is history only from then on: if it texts again (numbers get given
 *   to new people), that chat stands on its own.
 * - "Separate chats" splits them back up for good.
 * Nothing changes in Google Messages; this is only how Pyng shows them.
 */
class Joins(private val repo: Repo) {
    class State(
        /** Every chat that's joined, to all the chats of that person (newest first). */
        val group: Map<String, List<String>> = emptyMap(),
        /** Chats whose number was taken off the card: messages after this time aren't theirs. */
        val cut: Map<String, Long> = emptyMap(),
        /** The person each joined chat belongs to. */
        val key: Map<String, String> = emptyMap(),
    )

    private fun digits(n: String) = n.filter(Char::isDigit).takeLast(10)

    private fun saved(): Map<String, Pair<String, Long>> = runCatching {
        val o = JSONObject(repo.prefs.state.opt("joins").ifBlank { "{}" })
        o.keys().asSequence().associateWith { k -> o.getString(k).let { v -> v.substringBefore('|') to (v.substringAfter('|', "0").toLongOrNull() ?: 0L) } }
    }.getOrDefault(emptyMap())

    private fun apart(): Set<String> = repo.prefs.state.opt("joinsApart").split(',').filter { it.isNotBlank() }.toSet()

    private val derived = derivedStateOf { compute() }
    val state: State get() = derived.value

    private fun compute(): State {
        val saved = saved()
        val apart = apart()
        val loaded = repo.contactsLoaded
        // Only your phone's own contact cards decide who's the same person.
        val byNumber = HashMap<String, String>()
        repo.contacts.forEach { c -> if (c.id.startsWith("dev:") && c.contactId.isNotBlank()) { val d = digits(c.number); if (d.length >= 7) byNumber.putIfAbsent(d, c.contactId) } }
        val key = HashMap<String, String>()
        val cut = HashMap<String, Long>()
        for (c in repo.convs.values) {
            if (c.group || c.others.size != 1) continue
            val o = c.others[0]
            val d = digits(o.number.ifBlank { o.formatted })
            // Until your contacts have loaded, only joins already made count.
            val live = if (loaded) byNumber[d] else saved[c.id]?.first
            val s = saved[c.id]
            val k = live ?: s?.first ?: continue
            if (k in apart) continue
            if (live == null && s != null) {
                // Taken off the card: keep its history with the person, up to when that happened.
                val at = s.second.takeIf { it > 0 } ?: System.currentTimeMillis()
                if (c.ts > at + 60_000L) continue // it's texted since: someone new may have this number
                cut[c.id] = at
            }
            key[c.id] = k
        }
        val group = HashMap<String, List<String>>()
        // A card with lots of chats on it (a shared or business card) isn't one person texting from a couple of numbers.
        key.entries.groupBy({ it.value }, { it.key }).values.filter { it.size in 2..4 }.forEach { ids ->
            val sorted = ids.sortedByDescending { repo.convs[it]?.ts ?: 0L }
            sorted.forEach { group[it] = sorted }
        }
        return State(group, cut.filterKeys { it in group }, key.filterKeys { it in group })
    }

    /** Writes down who's joined (and when a number was taken off a card), so it's remembered. */
    fun remember() {
        val st = state
        if (st.group.isEmpty()) return
        val saved = saved()
        var changed = false
        val o = JSONObject()
        saved.forEach { (id, v) -> o.put(id, v.first + "|" + v.second) }
        st.key.forEach { (id, k) ->
            val want = k + "|" + (st.cut[id] ?: 0L)
            if (o.optString(id) != want) { o.put(id, want); changed = true }
        }
        if (changed) repo.prefs.setOpt("joins", o.toString())
    }

    fun groupOf(convId: String): List<String> = state.group[convId] ?: listOf(convId)
    fun joined(convId: String) = state.group[convId] != null
    /** The chat that stands for the person on Home: the one with the newest message. */
    fun primaryOf(convId: String): String = state.group[convId]?.firstOrNull() ?: convId
    fun cutOf(convId: String): Long = state.cut[convId] ?: 0L
    /** Numbers you can still text (not taken off the card). */
    fun sendable(convId: String): List<String> = groupOf(convId).filter { cutOf(it) == 0L }

    /** Which number a new message goes to: the one you picked, unless they've texted from another since. */
    fun sendTo(convId: String): String {
        val ids = sendable(convId)
        if (ids.size <= 1) return ids.firstOrNull() ?: convId
        val k = state.key[convId].orEmpty()
        val pick = repo.prefs.state.opt("joinTo:$k")
        val pickId = pick.substringBefore('|'); val pickAt = pick.substringAfter('|', "0").toLongOrNull() ?: 0L
        val newestIncoming = ids.filter { repo.convs[it]?.fromMe == false }.maxByOrNull { repo.convs[it]?.ts ?: 0L }
        val inAt = newestIncoming?.let { repo.convs[it]?.ts } ?: 0L
        return when {
            pickId in ids && (newestIncoming == null || inAt <= pickAt || newestIncoming == pickId) -> pickId
            newestIncoming != null -> newestIncoming
            else -> ids.first()
        }
    }

    fun choose(convId: String, target: String) {
        val k = state.key[convId] ?: return
        repo.prefs.setOpt("joinTo:$k", target + "|" + System.currentTimeMillis())
    }

    /** Splits a person's chats back apart, for good. */
    fun separate(convId: String) {
        val k = state.key[convId] ?: return
        val left = saved().filterValues { it.first != k }
        val o = JSONObject(); left.forEach { (id, v) -> o.put(id, v.first + "|" + v.second) }
        repo.prefs.setOpt("joins", o.toString())
        repo.prefs.setOpt("joinsApart", (apart() + k).joinToString(","))
    }

    /** A number as people read it. */
    fun numberOf(convId: String): String = repo.convs[convId]?.number.orEmpty()

    fun last4(convId: String): String = numberOf(convId).filter(Char::isDigit).takeLast(4)
}
