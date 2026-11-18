package com.nijatva.calc

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.nijatva.calc.engine.AngleUnit
import com.nijatva.calc.engine.CalcException
import com.nijatva.calc.engine.Engine
import com.nijatva.calc.engine.Fmt
import com.nijatva.calc.engine.Grouping
import java.math.BigDecimal

/**
 * Everything the screen shows, and the rules for editing it.
 *
 * <p>Held in a ViewModel so a rotation or a theme change does not lose the sum you were
 * halfway through. The expression is a plain string: the parser in [Engine] is the only
 * thing that decides whether it means something, so the buttons only ever append and
 * delete characters.
 */
class CalcViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)

    var expression by mutableStateOf(prefs.expression)
        private set

    /** The last answer, shown large. Null while the user is still typing. */
    var result by mutableStateOf<String?>(null)
        private set

    /** The live answer to what is on screen, shown while typing. */
    var preview by mutableStateOf<String?>(null)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var history by mutableStateOf(prefs.history())
        private set

    var memory by mutableStateOf(prefs.memory)
        private set

    var angle by mutableStateOf(prefs.angle)
        private set

    var grouping by mutableStateOf(prefs.grouping)
        private set

    var decimals by mutableStateOf(prefs.decimals)
        private set

    var scientific by mutableStateOf(prefs.scientific)
        private set

    var haptics by mutableStateOf(prefs.haptics)
        private set

    var keepAwake by mutableStateOf(prefs.keepAwake)
        private set

    /** The 2nd key: inverse trig, e^x, 10^x, cube root. */
    var second by mutableStateOf(prefs.second)
        private set

    /** True between pressing = and the next keystroke. */
    private var answered = false

    /** The answer as a number, so an operator can continue from it. */
    private var lastValue: BigDecimal? = null

    init {
        refreshPreview()
    }

    // ------------------------------------------------------------------ editing

    fun insert(token: String) {
        error = null
        // A second decimal point in the same number would only be refused later; stop it here.
        if (token == "." && !answered && trailingNumberHasPoint(expression)) return
        if (answered) {
            val startsFresh = token == "(" || token == "π" || token == "e" ||
                token.firstOrNull()?.let { it.isDigit() || it == '.' } == true
            expression = if (startsFresh) "" else lastValue?.let { Fmt.plain(it, decimals) } ?: ""
            answered = false
            result = null
        }
        expression += token
        commit()
    }

    fun clear() {
        expression = ""
        result = null
        preview = null
        error = null
        answered = false
        lastValue = null
        commit()
    }

    fun backspace() {
        error = null
        if (answered) {
            clear()
            return
        }
        if (expression.isEmpty()) return
        expression = dropLastToken(expression)
        commit()
    }

    /** Long-press on ⌫: wipe the expression, keep the history. */
    fun clearEntry() {
        error = null
        expression = ""
        result = null
        preview = null
        answered = false
        lastValue = null
        commit()
    }

    fun toggleSign() {
        error = null
        if (answered) {
            expression = lastValue?.let { Fmt.plain(it.negate(), decimals) } ?: ""
            answered = false
            result = null
            commit()
            return
        }
        val text = expression
        if (text.isEmpty()) {
            expression = "-"
            commit()
            return
        }
        // Find the number the sign belongs to: the trailing run of digits and dots.
        var start = text.length
        while (start > 0 && (text[start - 1].isDigit() || text[start - 1] == '.')) start--
        if (start == text.length) {
            // Nothing numeric at the end: put a minus before whatever comes next.
            if (text.last() in "+-×÷^(") {
                expression = text
            } else {
                expression = text + "-"
            }
            commit()
            return
        }
        val before = text.substring(0, start)
        val number = text.substring(start)
        expression = if (before.endsWith("-") && (before.length == 1 || before[before.length - 2] in "+-×÷^(")) {
            before.dropLast(1) + number
        } else {
            before + "-" + number
        }
        commit()
    }

    /** One key for both brackets: opens when something is open, closes when it is not. */
    fun bracket() {
        error = null
        val text = expression
        val open = text.count { it == '(' }
        val close = text.count { it == ')' }
        val last = text.lastOrNull()
        val token = when {
            open > close && (last == null || last.isDigit() || last == ')' || last == '.' ||
                last == 'π' || last == 'e' || last == '!') -> ")"
            last == null || last in "+-×÷^(" -> "("
            last.isDigit() || last == ')' || last == '.' || last == 'π' || last == 'e' || last == '!' -> "×("
            else -> "("
        }
        insert(token)
    }

    fun equalsPressed() {
        if (expression.isBlank()) return
        try {
            val value = Engine.evaluate(expression, angle)
            val shown = Fmt.format(value, grouping, decimals)
            lastValue = value
            result = shown
            preview = null
            error = null
            answered = true
            remember(HistoryEntry(expression, shown, System.currentTimeMillis()))
        } catch (e: CalcException) {
            error = e.message ?: "That does not work"
            result = null
        } catch (e: Exception) {
            error = "That does not work"
            result = null
        }
    }

    /** Pulls an old calculation back onto the screen, ready to edit. */
    fun reuse(entry: HistoryEntry) {
        expression = entry.expression
        result = null
        error = null
        answered = false
        commit()
    }

    // ------------------------------------------------------------------ memory

    fun memoryClear() {
        memory = null
        prefs.memory = null
    }

    fun memoryStore() {
        val value = currentValue() ?: return
        memory = value
        prefs.memory = value
    }

    fun memoryAdd() {
        val value = currentValue() ?: return
        val next = memory?.add(value) ?: value
        memory = next
        prefs.memory = next
    }

    fun memorySubtract() {
        val value = currentValue() ?: return
        val next = memory?.subtract(value) ?: value.negate()
        memory = next
        prefs.memory = next
    }

    /**
     * The last answer as a plain number, for the ANS key. Not the formatted string: the
     * display may group digits or go to 1.5E12, and neither belongs inside an expression.
     */
    fun answerToken(): String = Fmt.plain(lastValue ?: BigDecimal.ZERO, decimals)

    fun memoryRecall() {
        val value = memory ?: return
        insert(Fmt.plain(value, decimals))
    }

    // ------------------------------------------------------------------ settings

    fun updateAngle(value: AngleUnit) {
        angle = value
        prefs.angle = value
        refreshPreview()
    }

    fun toggleAngle() = updateAngle(if (angle == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG)

    fun updateGrouping(value: Grouping) {
        grouping = value
        prefs.grouping = value
        refreshPreview()
    }

    fun updateDecimals(value: Int) {
        decimals = value.coerceIn(0, 12)
        prefs.decimals = decimals
        refreshPreview()
    }

    fun updateScientific(value: Boolean) {
        scientific = value
        prefs.scientific = value
    }

    fun updateHaptics(value: Boolean) {
        haptics = value
        prefs.haptics = value
    }

    fun updateKeepAwake(value: Boolean) {
        keepAwake = value
        prefs.keepAwake = value
    }

    fun updateSecond(value: Boolean) {
        second = value
        prefs.second = value
    }

    // ------------------------------------------------------------------ history

    fun deleteHistory(entry: HistoryEntry) {
        history = history.filterNot { it === entry }
        prefs.saveHistory(history)
    }

    fun clearHistory() {
        history = emptyList()
        prefs.saveHistory(history)
    }

    // ------------------------------------------------------------------ internals

    private fun remember(entry: HistoryEntry) {
        val withoutDuplicate = history.filterNot {
            it.expression == entry.expression && it.result == entry.result
        }
        history = (listOf(entry) + withoutDuplicate).take(MAX_HISTORY)
        prefs.saveHistory(history)
    }

    /** The value the memory keys act on: the answer if there is one, else the preview. */
    private fun currentValue(): BigDecimal? {
        val text = if (answered) result else preview
        if (text == null) return null
        return try {
            Engine.evaluate(expression, angle)
        } catch (e: CalcException) {
            null
        }
    }

    private fun commit() {
        prefs.expression = expression
        refreshPreview()
    }

    private fun refreshPreview() {
        val text = expression
        if (text.isBlank()) {
            preview = null
            return
        }
        preview = try {
            Fmt.format(Engine.evaluate(text, angle), grouping, decimals)
        } catch (e: CalcException) {
            null
        }
    }

    private fun trailingNumberHasPoint(text: String): Boolean {
        var index = text.length
        while (index > 0 && (text[index - 1].isDigit() || text[index - 1] == '.')) index--
        return text.substring(index).contains('.')
    }

    /** Deletes the last character, and the whole "sin(" if that is what is at the end. */
    private fun dropLastToken(text: String): String {
        if (!text.endsWith("(")) return text.dropLast(1)
        var start = text.length - 1
        while (start > 0 && text[start - 1].isLetter()) start--
        return if (start == text.length - 1) text.dropLast(1) else text.substring(0, start)
    }

    private companion object {
        const val MAX_HISTORY = 200
    }
}
