package com.taboia872.androidassist.memory

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * One memory entry. THREE kinds (the "skill" kind was REMOVED: the models
 * never managed to create one and the preferences already cover what it
 * was meant for):
 *  - "core":       standing INSTRUCTIONS the model must follow (rides the
 *                  system prompt every request, appended below the user's
 *                  fixed persona prompt — never replacing it)
 *  - "preference": short tastes/choices (also always in the prompt)
 *  - "fact":       world facts about the user (bus line, dentist name) —
 *                  retrievable via search_memories, not in the prompt
 */
data class Memory(
    val id: String,
    val kind: String,          // core | preference | fact
    val text: String,
    val source: String = "model",  // model | user
    val created: Long = System.currentTimeMillis()
) {
    companion object {
        /** The kinds the app accepts — anything else becomes a "fact". */
        val KINDS = listOf("core", "preference", "fact")

        /** Normalize the kind: unknown values (or the old "skill") = fact. */
        fun normalizeKind(raw: String): String {
            val k = raw.trim().lowercase()
            return if (k in KINDS) k else "fact"
        }
    }
}

/**
 * Persistent memories: one JSON file in filesDir, same family as ChatStore.
 * The chat's system prompt gains a dynamic block (core + preference) and
 * the model retrieves facts on demand via the search_memories tool.
 */
object MemoryStore {

    private const val FILE = "memories.json"

    private fun file(context: Context): File =
        File(context.filesDir, FILE)

    // ------------------------------------------------------------ load/save

    fun all(context: Context): MutableList<Memory> {
        val f = file(context)
        if (!f.exists()) return mutableListOf()
        return try {
            val arr = JSONArray(f.readText())
            val out = mutableListOf<Memory>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val text = o.optString("text")
                if (id.isBlank() || text.isBlank()) continue
                out.add(Memory(
                    id = id,
                    kind = Memory.normalizeKind(o.optString("kind")),
                    text = text,
                    source = o.optString("source", "model"),
                    created = o.optLong("created", 0L)
                ))
            }
            out
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    /** Replace the whole store (backup restore, UI edits). */
    fun replaceAll(context: Context, list: List<Memory>) {
        save(context, list)
    }

    private fun save(context: Context, list: List<Memory>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("kind", m.kind)
                put("text", m.text)
                put("source", m.source)
                put("created", m.created)
            })
        }
        file(context).writeText(arr.toString())
    }

    // ---------------------------------------------------------------- CRUD

    /**
     * Create a memory; dedupes identical (kind+text). Returns the memory.
     *
     * The kind is NORMALIZED here: an unknown kind (or the removed
     * "skill") becomes a "fact" — a memory the model saves can never end
     * up in an invisible kind (it would be stored but never read).
     */
    fun add(context: Context, kind: String, text: String, source: String = "model"): Memory {
        val list = all(context)
        val clean = text.trim()
        val realKind = Memory.normalizeKind(kind)
        val existing = list.firstOrNull { it.kind == realKind && it.text.equals(clean, ignoreCase = true) }
        if (existing != null) return existing
        val m = Memory(
            id = UUID.randomUUID().toString(),
            kind = realKind, text = clean, source = source
        )
        list.add(m)
        save(context, list)
        return m
    }

    fun update(context: Context, id: String, newText: String): Boolean {
        val list = all(context)
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return false
        list[i] = list[i].copy(text = newText.trim())
        save(context, list)
        return true
    }

    /** Delete by id, or by fuzzy text match (the forget_memory tool). */
    fun forget(context: Context, idOrText: String): Boolean {
        val list = all(context)
        val before = list.size
        val clean = idOrText.trim()
        val remaining = list.filter { m ->
            m.id != idOrText &&
                !m.text.equals(clean, ignoreCase = true) &&
                !m.text.contains(clean, ignoreCase = true)
        }
        save(context, remaining)
        return remaining.size < before
    }

    /** User-facing delete (exact id, no fuzzy). */
    fun delete(context: Context, id: String) {
        save(context, all(context).filter { it.id != id })
    }

    // --------------------------------------------------------------- search

    /**
     * Naive keyword search (offline, private — no embeddings): scores by
     * word overlap between query and text. Top [limit] results.
     */
    fun search(context: Context, query: String, limit: Int = 5): List<Memory> {
        val q = query.trim().lowercase().split(Regex("\\W+")).filter { it.length > 2 }
        if (q.isEmpty()) return all(context).sortedBy { it.created }.take(limit)
        return all(context).map { m ->
            val hay = m.text.lowercase()
            val score = q.count { hay.contains(it) }
            m to score
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    // ------------------------------------------------------- prompt block

    /**
     * The dynamic memory block for the system prompt: CORE (instructions)
     * and PREFERENCES always ride along. FACTS stay retrievable.
     * Never touches the user's fixed persona prompt — appended below it.
     */
    fun promptBlock(context: Context, mentionSearchTool: Boolean = true): String {
        val list = all(context)
        val core = list.filter { it.kind == "core" }
        val prefs = list.filter { it.kind == "preference" }
        if (core.isEmpty() && prefs.isEmpty()) return ""

        return buildString {
            append("\n\n## Persistent memories about the user\n")
            if (core.isNotEmpty()) {
                append("Standing instructions you MUST follow:\n")
                core.forEach { append("- ").append(it.text).append("\n") }
            }
            if (prefs.isNotEmpty()) {
                append("User preferences:\n")
                prefs.forEach { append("- ").append(it.text).append("\n") }
            }
            // Only tell the model to search its memories when (a) the
            // search tool is actually available and (b) there ARE
            // hidden memories (the facts) to find.
            val hidden = list.any { it.kind == "fact" }
            if (mentionSearchTool && hidden) {
                append(
                    "You also have memories you cannot see right now (facts). " +
                        "When the question seems to involve personal facts, " +
                        "call search_memories first.\n"
                )
            }
        }
    }
}
