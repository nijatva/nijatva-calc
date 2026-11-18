package com.nijatva.calc

import android.content.Context
import android.content.SharedPreferences
import com.nijatva.calc.engine.AngleUnit
import com.nijatva.calc.engine.Grouping
import java.math.BigDecimal

/**
 * Everything this app remembers, in one private file. No account, no sync, no network:
 * the store is a SharedPreferences file that goes away when the app is uninstalled.
 *
 * <p>Theme and accent are not here. They live in the suite store that the shared
 * Appearance screen writes (see [com.nijatva.signature.SignatureTheme]), so the
 * calculator looks the same as the rest of the suite without keeping a second copy.
 */
class Prefs(context: Context) {

    private val store: SharedPreferences =
        context.getSharedPreferences("nijatva_calc", Context.MODE_PRIVATE)

    var angle: AngleUnit
        get() = if (store.getString(KEY_ANGLE, "deg") == "rad") AngleUnit.RAD else AngleUnit.DEG
        set(value) = store.edit().putString(KEY_ANGLE, if (value == AngleUnit.RAD) "rad" else "deg").apply()

    var grouping: Grouping
        get() = when (store.getString(KEY_GROUPING, "plain")) {
            "none" -> Grouping.NONE
            "indian" -> Grouping.INDIAN
            else -> Grouping.PLAIN
        }
        set(value) = store.edit().putString(
            KEY_GROUPING,
            when (value) {
                Grouping.NONE -> "none"
                Grouping.INDIAN -> "indian"
                Grouping.PLAIN -> "plain"
            }
        ).apply()

    var decimals: Int
        get() = store.getInt(KEY_DECIMALS, 10).coerceIn(0, 12)
        set(value) = store.edit().putInt(KEY_DECIMALS, value.coerceIn(0, 12)).apply()

    var scientific: Boolean
        get() = store.getBoolean(KEY_SCIENTIFIC, false)
        set(value) = store.edit().putBoolean(KEY_SCIENTIFIC, value).apply()

    var haptics: Boolean
        get() = store.getBoolean(KEY_HAPTICS, true)
        set(value) = store.edit().putBoolean(KEY_HAPTICS, value).apply()

    var keepAwake: Boolean
        get() = store.getBoolean(KEY_AWAKE, false)
        set(value) = store.edit().putBoolean(KEY_AWAKE, value).apply()

    var second: Boolean
        get() = store.getBoolean(KEY_SECOND, false)
        set(value) = store.edit().putBoolean(KEY_SECOND, value).apply()

    var expression: String
        get() = store.getString(KEY_EXPRESSION, "") ?: ""
        set(value) = store.edit().putString(KEY_EXPRESSION, value).apply()

    var memory: BigDecimal?
        get() = store.getString(KEY_MEMORY, null)?.let {
            try {
                BigDecimal(it)
            } catch (e: NumberFormatException) {
                null
            }
        }
        set(value) = store.edit().putString(KEY_MEMORY, value?.toPlainString()).apply()

    fun history(): List<HistoryEntry> = HistoryEntry.listFromJson(store.getString(KEY_HISTORY, null))

    fun saveHistory(entries: List<HistoryEntry>) =
        store.edit().putString(KEY_HISTORY, HistoryEntry.listToJson(entries)).apply()

    private companion object {
        const val KEY_ANGLE = "angle"
        const val KEY_GROUPING = "grouping"
        const val KEY_DECIMALS = "decimals"
        const val KEY_SCIENTIFIC = "scientific"
        const val KEY_HAPTICS = "haptics"
        const val KEY_AWAKE = "keep_awake"
        const val KEY_SECOND = "second"
        const val KEY_EXPRESSION = "expression"
        const val KEY_MEMORY = "memory"
        const val KEY_HISTORY = "history"
    }
}
