package com.example.tonecraft.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight history persistence via SharedPreferences + JSON.
 * Newest entries first. Caps at [MAX_ITEMS].
 */
class HistoryStore(
    private val prefs: SharedPreferences,
    private val maxItems: Int = MAX_ITEMS
) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun getAll(): List<RewriteResult> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching { decodeList(raw) }.getOrDefault(emptyList())
    }

    fun add(result: RewriteResult) {
        val updated = (listOf(result) + getAll())
            .distinctBy { it.id }
            .take(maxItems)
        persist(updated)
    }

    fun delete(id: String): RewriteResult? {
        val current = getAll()
        val removed = current.firstOrNull { it.id == id } ?: return null
        persist(current.filterNot { it.id == id })
        return removed
    }

    /**
     * Restores [item] at [index] (clamped), used for Snackbar Undo.
     */
    fun restore(item: RewriteResult, index: Int) {
        val current = getAll().toMutableList()
        val safeIndex = index.coerceIn(0, current.size)
        current.removeAll { it.id == item.id }
        current.add(safeIndex.coerceIn(0, current.size), item)
        persist(current.take(maxItems))
    }

    fun clear() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun size(): Int = getAll().size

    private fun persist(items: List<RewriteResult>) {
        prefs.edit().putString(KEY_HISTORY, encodeList(items)).apply()
    }

    companion object {
        const val PREFS_NAME = "tonecraft_history"
        const val KEY_HISTORY = "history_json"
        const val MAX_ITEMS = 50

        fun encodeList(items: List<RewriteResult>): String {
            val array = JSONArray()
            items.forEach { array.put(encodeItem(it)) }
            return array.toString()
        }

        fun decodeList(raw: String): List<RewriteResult> {
            val array = JSONArray(raw)
            val list = mutableListOf<RewriteResult>()
            for (i in 0 until array.length()) {
                list += decodeItem(array.getJSONObject(i))
            }
            return list
        }

        fun encodeItem(item: RewriteResult): JSONObject =
            JSONObject()
                .put("id", item.id)
                .put("originalText", item.originalText)
                .put("rewrittenText", item.rewrittenText)
                .put("tone", item.tone.name)
                .put("lengthLevel", item.lengthLevel.name)
                .put("createdAtMillis", item.createdAtMillis)

        fun decodeItem(obj: JSONObject): RewriteResult =
            RewriteResult(
                id = obj.getString("id"),
                originalText = obj.getString("originalText"),
                rewrittenText = obj.getString("rewrittenText"),
                tone = Tone.valueOf(obj.getString("tone")),
                lengthLevel = LengthLevel.valueOf(obj.getString("lengthLevel")),
                createdAtMillis = obj.getLong("createdAtMillis")
            )
    }
}
