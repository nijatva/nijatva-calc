package com.nijatva.calc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijatva.calc.BuildConfig
import com.nijatva.calc.CalcViewModel
import com.nijatva.calc.HistoryEntry
import com.nijatva.calc.engine.AngleUnit
import com.nijatva.calc.engine.Grouping
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --------------------------------------------------------------------- history

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(vm: CalcViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                if (vm.history.isNotEmpty()) {
                    Chip(label = "Clear all", onClick = { vm.clearHistory() })
                }
            }

            Spacer(Modifier.height(6.dp))

            if (vm.history.isEmpty()) {
                Text(
                    text = "Nothing yet. Press = and the calculation lands here, ready to reuse.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 460.dp)) {
                    items(vm.history) { entry ->
                        HistoryRow(
                            entry = entry,
                            onUse = {
                                vm.reuse(entry)
                                onDismiss()
                            },
                            onDelete = { vm.deleteHistory(entry) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry, onUse: () -> Unit, onDelete: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onUse)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.expression,
                color = scheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Text(
                text = "= " + entry.result,
                color = scheme.onSurface,
                fontSize = 19.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Text(
                text = time(entry.at),
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onDelete)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(text = "Delete", color = scheme.error, fontSize = 12.sp)
        }
    }
}

private fun time(at: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(at))

// --------------------------------------------------------------------- settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    vm: CalcViewModel,
    onDismiss: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenDeveloper: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Settings",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            SectionLabel("Nijatva")
            LinkRow(
                title = "Appearance",
                subtitle = "Theme, accent, pure black",
                onClick = {
                    onDismiss()
                    onOpenAppearance()
                }
            )
            LinkRow(
                title = "Developer",
                subtitle = "Who made this, and the rest of the suite",
                onClick = {
                    onDismiss()
                    onOpenDeveloper()
                }
            )

            SectionLabel("Numbers")
            SegmentedRow(
                title = "Angle",
                options = listOf("DEG", "RAD"),
                selected = if (vm.angle == AngleUnit.DEG) 0 else 1,
                onSelect = { vm.updateAngle(if (it == 0) AngleUnit.DEG else AngleUnit.RAD) }
            )
            SegmentedRow(
                title = "Digit grouping",
                options = listOf("None", "Intl", "Indian"),
                selected = when (vm.grouping) {
                    Grouping.NONE -> 0
                    Grouping.PLAIN -> 1
                    Grouping.INDIAN -> 2
                },
                onSelect = {
                    vm.updateGrouping(
                        when (it) {
                            0 -> Grouping.NONE
                            2 -> Grouping.INDIAN
                            else -> Grouping.PLAIN
                        }
                    )
                }
            )
            StepperRow(
                title = "Decimal places",
                value = vm.decimals,
                onChange = { vm.updateDecimals(it) }
            )

            SectionLabel("Keypad")
            SwitchRow(
                title = "Scientific keys",
                subtitle = "Trig, logs, powers, factorials, memory",
                checked = vm.scientific,
                onChange = { vm.updateScientific(it) }
            )
            SwitchRow(
                title = "Haptic feedback",
                subtitle = "A short tick on every key",
                checked = vm.haptics,
                onChange = { vm.updateHaptics(it) }
            )
            SwitchRow(
                title = "Keep screen on",
                subtitle = "For long sums on a table",
                checked = vm.keepAwake,
                onChange = { vm.updateKeepAwake(it) }
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Nijatva Calculator ${BuildConfig.VERSION_NAME}\n" +
                    "No internet permission. No accounts, no ads, no analytics. " +
                    "Everything stays on this device.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(Locale.US),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun LinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SegmentedRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = title,
            color = scheme.onSurface,
            fontSize = 15.sp
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { index, option ->
                val active = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) scheme.primary.copy(alpha = 0.18f) else scheme.surfaceVariant)
                        .clickable { onSelect(index) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        color = if (active) scheme.primary else scheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperRow(title: String, value: Int, onChange: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = scheme.onSurface,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        StepButton("−") { onChange((value - 1).coerceAtLeast(0)) }
        Text(
            text = value.toString(),
            color = scheme.onSurface,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(38.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        StepButton("+") { onChange((value + 1).coerceAtMost(12)) }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = scheme.onSurface, fontSize = 16.sp)
    }
}

