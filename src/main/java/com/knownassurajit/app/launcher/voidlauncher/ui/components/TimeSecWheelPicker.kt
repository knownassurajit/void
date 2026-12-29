package com.knownassurajit.app.launcher.voidlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.helper.LocalTimeSec
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import java.util.Locale
import kotlinx.coroutines.launch

private val WHEEL_ITEM_HEIGHT = 44.dp
private const val VISIBLE_ROWS = 5
private val WHEEL_HEIGHT = WHEEL_ITEM_HEIGHT * VISIBLE_ROWS

/**
 * Always-24-hour 3-column scrollable wheel picker (`00–23` : `00–59` : `00–59`) for granular
 * Focus Mode schedule start and end times.
 */
@Composable
fun TimeSecWheelPickerDialog(
    title: String,
    initial: LocalTimeSec,
    onDismiss: () -> Unit,
    onConfirm: (LocalTimeSec) -> Unit,
) {
    var hour by remember(initial) { mutableIntStateOf(initial.hour) }
    var minute by remember(initial) { mutableIntStateOf(initial.minute) }
    var second by remember(initial) { mutableIntStateOf(initial.second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
            ) {
                Text(
                    text = LocalTimeSec(hour, minute, second).format24(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WheelHeader(stringResource(R.string.focus_wheel_hour), Modifier.width(68.dp))
                    Text(" ", Modifier.width(12.dp))
                    WheelHeader(stringResource(R.string.focus_wheel_minute), Modifier.width(68.dp))
                    Text(" ", Modifier.width(12.dp))
                    WheelHeader(stringResource(R.string.focus_wheel_second), Modifier.width(68.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WHEEL_HEIGHT),
                    contentAlignment = Alignment.Center,
                ) {
                    // Subtle center band highlighting the snapped 24h value.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WHEEL_ITEM_HEIGHT)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NumberWheelColumn(
                            count = 24,
                            selected = hour,
                            onSelectedChange = { hour = it },
                            modifier = Modifier.width(68.dp),
                        )
                        ColonSeparator()
                        NumberWheelColumn(
                            count = 60,
                            selected = minute,
                            onSelectedChange = { minute = it },
                            modifier = Modifier.width(68.dp),
                        )
                        ColonSeparator()
                        NumberWheelColumn(
                            count = 60,
                            selected = second,
                            onSelectedChange = { second = it },
                            modifier = Modifier.width(68.dp),
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTimeSec(hour, minute, second)) }) {
                Text(stringResource(R.string.done))
            }
        },
    )
}

@Composable
private fun WheelHeader(label: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ColonSeparator() {
    Text(
        text = ":",
        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun NumberWheelColumn(
    count: Int,
    selected: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceIn(0, count - 1))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val verticalPadding = WHEEL_ITEM_HEIGHT * (VISIBLE_ROWS / 2)

    val centerIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .minByOrNull { kotlin.math.abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index
                ?.coerceIn(0, count - 1)
                ?: selected
        }
    }

    LaunchedEffect(centerIndex) {
        if (centerIndex != selected) {
            onSelectedChange(centerIndex)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(WHEEL_HEIGHT),
    ) {
        items(count = count, key = { it }) { value ->
            val isSelected = value == centerIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_ITEM_HEIGHT)
                    .clickable {
                        scope.launch { listState.animateScrollToItem(value) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = String.format(Locale.US, "%02d", value),
                    style = (if (isSelected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge)
                        .copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
                )
            }
        }
    }
}
