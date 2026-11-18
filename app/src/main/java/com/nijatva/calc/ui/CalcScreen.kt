package com.nijatva.calc.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijatva.calc.CalcViewModel
import com.nijatva.calc.engine.AngleUnit
import com.nijatva.calc.engine.Grouping

/**
 * The calculator: one screen, no navigation, everything reachable in one tap.
 *
 * <p>Above the keypad sits the expression (what you typed) and the answer. While you
 * type, the answer is a live preview in a quieter colour; after =, it is the answer and
 * moves into the history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalcScreen(
    vm: CalcViewModel,
    onOpenAppearance: () -> Unit,
    onOpenDeveloper: () -> Unit
) {
    var showHistory by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    KeepScreenOn(vm.keepAwake)

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val root = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 8.dp, vertical = 4.dp)

    if (landscape) {
        // Two panes: the sum on the left, the keypad on the right. A phone on its side
        // has more width than height, and stacking the pads under the display would
        // squeeze the answer into a strip.
        Row(modifier = root) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                TopBar(
                    vm = vm,
                    onHistory = { showHistory = true },
                    onSettings = { showSettings = true }
                )
                DisplayArea(vm = vm, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1.15f).fillMaxHeight()) {
                if (vm.scientific) {
                    ScientificPad(vm = vm, modifier = Modifier.weight(0.95f))
                }
                BasicPad(vm = vm, modifier = Modifier.weight(1.45f))
            }
        }
    } else {
        Column(modifier = root) {
            TopBar(
                vm = vm,
                onHistory = { showHistory = true },
                onSettings = { showSettings = true }
            )

            DisplayArea(
                vm = vm,
                modifier = Modifier.weight(if (vm.scientific) 0.95f else 1.2f)
            )

            if (vm.scientific) {
                ScientificPad(vm = vm, modifier = Modifier.weight(0.95f))
            }

            BasicPad(vm = vm, modifier = Modifier.weight(1.45f))
        }
    }

    if (showHistory) {
        HistorySheet(vm = vm, onDismiss = { showHistory = false })
    }
    if (showSettings) {
        SettingsSheet(
            vm = vm,
            onDismiss = { showSettings = false },
            onOpenAppearance = onOpenAppearance,
            onOpenDeveloper = onOpenDeveloper
        )
    }
}

// --------------------------------------------------------------------- chrome

@Composable
private fun TopBar(vm: CalcViewModel, onHistory: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Nijatva",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.weight(1f))
        Chip(label = "History", onClick = onHistory)
        Spacer(Modifier.width(6.dp))
        Chip(
            label = if (vm.angle == AngleUnit.DEG) "DEG" else "RAD",
            active = vm.angle == AngleUnit.RAD,
            onClick = { vm.toggleAngle() }
        )
        Spacer(Modifier.width(6.dp))
        Chip(
            label = "fx",
            active = vm.scientific,
            onClick = { vm.updateScientific(!vm.scientific) }
        )
        Spacer(Modifier.width(6.dp))
        Chip(label = "Settings", onClick = onSettings)
    }
}

@Composable
fun Chip(label: String, active: Boolean = false, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) scheme.primary.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (active) scheme.primary else scheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// --------------------------------------------------------------------- display

@Composable
private fun DisplayArea(vm: CalcViewModel, modifier: Modifier) {
    val scroll = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(vm.expression) {
        scroll.scrollTo(Int.MAX_VALUE)
    }

    val answer = vm.error ?: vm.result ?: vm.preview ?: ""
    val isPreview = vm.error == null && vm.result == null && vm.preview != null
    val answerColor = when {
        vm.error != null -> MaterialTheme.colorScheme.error
        isPreview -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val answerSize = when {
        answer.length <= 9 -> 46.sp
        answer.length <= 13 -> 38.sp
        answer.length <= 18 -> 30.sp
        else -> 24.sp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Chip(
                label = "⌫",
                onClick = { vm.backspace() }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .horizontalScroll(scroll),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = if (vm.expression.isEmpty()) "0" else vm.expression,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 30.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        Spacer(Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(12.dp))
                .longPressCopy(answer, clipboard, context),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = answer,
                color = answerColor,
                fontSize = answerSize,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isPreview) FontWeight.Normal else FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

/** Long-press on the answer copies it, the one thing a calculator is often used for. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.longPressCopy(
    text: String,
    clipboard: androidx.compose.ui.platform.ClipboardManager,
    context: Context
): Modifier = this.then(
    Modifier.combinedClickable(
        onClick = {},
        onLongClick = {
            if (text.isNotEmpty()) {
                clipboard.setText(AnnotatedString(text))
                android.widget.Toast
                    .makeText(context, "Copied $text", android.widget.Toast.LENGTH_SHORT)
                    .show()
            }
        }
    )
)

// --------------------------------------------------------------------- keypads

@Composable
private fun BasicPad(vm: CalcViewModel, modifier: Modifier) {
    val rows = listOf(
        listOf(
            CalcKey("AC", KeyKind.DANGER, onPress = { vm.clear() }),
            CalcKey("( )", KeyKind.FUNCTION, onPress = { vm.bracket() }),
            CalcKey("%", KeyKind.FUNCTION, onPress = { vm.insert("%") }),
            CalcKey("÷", KeyKind.OPERATOR, onPress = { vm.insert("÷") })
        ),
        listOf(
            CalcKey("7", onPress = { vm.insert("7") }),
            CalcKey("8", onPress = { vm.insert("8") }),
            CalcKey("9", onPress = { vm.insert("9") }),
            CalcKey("×", KeyKind.OPERATOR, onPress = { vm.insert("×") })
        ),
        listOf(
            CalcKey("4", onPress = { vm.insert("4") }),
            CalcKey("5", onPress = { vm.insert("5") }),
            CalcKey("6", onPress = { vm.insert("6") }),
            CalcKey("−", KeyKind.OPERATOR, onPress = { vm.insert("−") })
        ),
        listOf(
            CalcKey("1", onPress = { vm.insert("1") }),
            CalcKey("2", onPress = { vm.insert("2") }),
            CalcKey("3", onPress = { vm.insert("3") }),
            CalcKey("+", KeyKind.OPERATOR, onPress = { vm.insert("+") })
        ),
        listOf(
            CalcKey("±", KeyKind.FUNCTION, onPress = { vm.toggleSign() }),
            CalcKey("0", onPress = { vm.insert("0") }),
            CalcKey(".", onPress = { vm.insert(".") }),
            CalcKey("=", KeyKind.EQUALS, onPress = { vm.equalsPressed() })
        )
    )
    PadColumn(rows = rows, haptics = vm.haptics, modifier = modifier)
}

@Composable
private fun ScientificPad(vm: CalcViewModel, modifier: Modifier) {
    val second = vm.second
    val rows = listOf(
        listOf(
            CalcKey(
                label = "2nd",
                kind = if (second) KeyKind.OPERATOR else KeyKind.MEMORY,
                onPress = { vm.updateSecond(!second) }
            ),
            CalcKey(if (second) "asin" else "sin", KeyKind.FUNCTION, onPress = { vm.insert(if (second) "asin(" else "sin(") }),
            CalcKey(if (second) "acos" else "cos", KeyKind.FUNCTION, onPress = { vm.insert(if (second) "acos(" else "cos(") }),
            CalcKey(if (second) "atan" else "tan", KeyKind.FUNCTION, onPress = { vm.insert(if (second) "atan(" else "tan(") }),
            CalcKey("π", KeyKind.FUNCTION, onPress = { vm.insert("π") })
        ),
        listOf(
            CalcKey(if (second) "exp" else "ln", KeyKind.FUNCTION, onPress = { vm.insert(if (second) "exp(" else "ln(") }),
            CalcKey(if (second) "10^" else "log", KeyKind.FUNCTION, onPress = { vm.insert(if (second) "10^" else "log(") }),
            CalcKey(if (second) "cbrt" else "√", KeyKind.FUNCTION, onPress = { vm.insert(if (second) "cbrt(" else "√") }),
            CalcKey("x^y", KeyKind.OPERATOR, onPress = { vm.insert("^") }),
            CalcKey("e", KeyKind.FUNCTION, onPress = { vm.insert("e") })
        ),
        listOf(
            CalcKey("x!", KeyKind.FUNCTION, onPress = { vm.insert("!") }),
            CalcKey("1/x", KeyKind.FUNCTION, onPress = { vm.insert("1/") }),
            CalcKey("|x|", KeyKind.FUNCTION, onPress = { vm.insert("abs(") }),
            CalcKey("ANS", KeyKind.FUNCTION, onPress = { vm.insert("(" + vm.answerToken() + ")") }),
            CalcKey(
                label = if (vm.angle == AngleUnit.DEG) "DEG" else "RAD",
                kind = KeyKind.FUNCTION,
                onPress = { vm.toggleAngle() }
            )
        ),
        listOf(
            CalcKey("MC", KeyKind.MEMORY, onPress = { vm.memoryClear() }),
            CalcKey("MR", KeyKind.MEMORY, onPress = { vm.memoryRecall() }),
            CalcKey("M+", KeyKind.MEMORY, onPress = { vm.memoryAdd() }),
            CalcKey("M−", KeyKind.MEMORY, onPress = { vm.memorySubtract() }),
            CalcKey("MS", KeyKind.MEMORY, onPress = { vm.memoryStore() })
        )
    )
    PadColumn(rows = rows, haptics = vm.haptics, modifier = modifier)
}

@Composable
private fun PadColumn(rows: List<List<CalcKey>>, haptics: Boolean, modifier: Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        rows.forEach { row ->
            KeypadRow(
                keys = row,
                hapticsEnabled = haptics,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// --------------------------------------------------------------------- window

/** FLAG_KEEP_SCREEN_ON needs no permission, which is why this is a window flag. */
@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(enabled, activity) {
        val window = activity?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
