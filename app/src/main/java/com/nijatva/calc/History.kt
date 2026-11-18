package com.nijatva.calc

import org.json.JSONArray
import org.json.JSONObject

/**
 * One finished calculation.
 *
 * @param expression what was on screen, exactly as typed
 * @param result the formatted answer
 * @param at when it was calculated, so the list can be grouped by day
 */
data class HistoryEntry(
    val expression: String,
    val result: String,
    val at: Long
) {

    fun toJson(): JSONObject = JSONObject()
        .put("e", expression)
        .put("r", result)
        .put("t", at)

    companion object {

        fun fromJson(json: JSONObject): HistoryEntry? {
            val expression = json.optString("e", "")
            val result = json.optString("r", "")
            if (expression.isEmpty() || result.isEmpty()) return null
            return HistoryEntry(expression, result, json.optLong("t", 0L))
        }

        fun listToJson(entries: List<HistoryEntry>): String {
            val array = JSONArray()
            entries.forEach { array.put(it.toJson()) }
            return array.toString()
        }

        fun listFromJson(text: String?): List<HistoryEntry> {
            if (text.isNullOrEmpty()) return emptyList()
            return try {
                val array = JSONArray(text)
                (0 until array.length()).mapNotNull { index ->
                    array.optJSONObject(index)?.let { fromJson(it) }
                }
            } catch (e: Exception) {
                // A corrupt store must never stop the calculator from opening.
                emptyList()
            }
        }
    }
}
