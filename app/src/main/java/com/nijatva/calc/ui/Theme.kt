package com.nijatva.calc.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nijatva.signature.SignatureTheme

/**
 * The calculator's colours, taken from the suite's shared Appearance screen.
 *
 * <p>Nothing is themed here that the user cannot already change: the four surfaces
 * (System, Dark, Light, Black) and the three accents (Green, Saffron, Indigo) come from
 * [SignatureTheme], which is the same store every Nijatva app reads. That means the
 * calculator matches the rest of the suite, and picking an accent in Appearance re-tints
 * the keypad without a second theme engine to keep in step.
 */
@Composable
fun CalcTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = SignatureTheme.isDark(context)
    val pureBlack = SignatureTheme.theme(context) == SignatureTheme.BLACK
    val accent = Color(SignatureTheme.accent(context))
    val onAccent = Color(SignatureTheme.onAccent(SignatureTheme.accent(context)))

    val background = when {
        !dark -> Color(0xFFF6F5F2)
        pureBlack -> Color(0xFF000000)
        else -> Color(0xFF0B0B0C)
    }
    val surface = when {
        !dark -> Color(0xFFFFFFFF)
        pureBlack -> Color(0xFF121214)
        else -> Color(0xFF16161A)
    }
    val surfaceVariant = when {
        !dark -> Color(0xFFEDECE7)
        pureBlack -> Color(0xFF1C1C1F)
        else -> Color(0xFF232329)
    }
    val onBackground = if (dark) Color(0xFFF4F4F6) else Color(0xFF121214)
    val onSurfaceVariant = if (dark) Color(0xFFB4B4BC) else Color(0xFF4A4A52)

    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            error = Color(0xFFFF6B6B),
            onError = Color(0xFF1A0000)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF)
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = calcTypography(),
        content = content
    )
}

/** Tabular figures: digits must not shift sideways as an answer grows. */
private fun calcTypography(): Typography {
    val base = Typography()
    val mono = FontFamily.Monospace
    return base.copy(
        displayLarge = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Normal,
            fontSize = 56.sp,
            letterSpacing = (-1).sp
        ),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium)
    )
}
