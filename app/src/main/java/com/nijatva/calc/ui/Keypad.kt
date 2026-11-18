package com.nijatva.calc.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What a key is for, which decides its colour. */
enum class KeyKind {
    DIGIT,
    FUNCTION,
    OPERATOR,
    EQUALS,
    DANGER,
    MEMORY
}

/**
 * One key. [onPress] is the whole behaviour — the keypad itself holds no rules, so the
 * screen stays the only place that decides what a button does.
 */
data class CalcKey(
    val label: String,
    val kind: KeyKind = KeyKind.DIGIT,
    val onPress: () -> Unit,
    val onLongPress: (() -> Unit)? = null,
    val subLabel: String? = null
)

@Composable
fun KeypadRow(
    keys: List<CalcKey>,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        keys.forEach { key ->
            KeyButton(
                key = key,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeyButton(
    key: CalcKey,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val container = when (key.kind) {
        KeyKind.DIGIT -> scheme.surface
        KeyKind.FUNCTION -> scheme.surfaceVariant
        KeyKind.OPERATOR -> scheme.primary.copy(alpha = 0.16f)
        KeyKind.EQUALS -> scheme.primary
        KeyKind.DANGER -> scheme.error.copy(alpha = 0.14f)
        KeyKind.MEMORY -> Color.Transparent
    }
    val content = when (key.kind) {
        KeyKind.DIGIT -> scheme.onSurface
        KeyKind.FUNCTION -> scheme.onSurfaceVariant
        KeyKind.OPERATOR -> scheme.primary
        KeyKind.EQUALS -> scheme.onPrimary
        KeyKind.DANGER -> scheme.error
        KeyKind.MEMORY -> scheme.onSurfaceVariant
    }
    val size = when {
        key.subLabel != null -> 15.sp
        key.label.length >= 4 -> 14.sp
        key.label.length == 3 -> 17.sp
        else -> 22.sp
    }
    val feedback = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .padding(3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .combinedClickable(
                onClick = {
                    if (hapticsEnabled) {
                        feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    key.onPress()
                },
                onLongClick = key.onLongPress?.let { action ->
                    {
                        if (hapticsEnabled) {
                            feedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        action()
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = key.label,
            color = content,
            fontSize = size,
            fontWeight = if (key.kind == KeyKind.EQUALS) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
