package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.DayWindow
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusActiveReason
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusDndSync
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusEvaluation
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeScheduler
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusSchedule
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusScheduleEngine
import com.knownassurajit.app.launcher.voidlauncher.helper.LocalTimeSec
import com.knownassurajit.app.launcher.voidlauncher.helper.ScheduleMode
import com.knownassurajit.app.launcher.voidlauncher.ui.components.LocalSegmentPosition
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingActionItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingToggleItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingsSection
import com.knownassurajit.app.launcher.voidlauncher.ui.components.TimeSecWheelPickerDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

/**
 * Dedicated Focus Mode configuration screen hosted inside Settings:
 * - Live status card (active reason + exact end/next timestamp)
 * - Universal manual Focus Mode toggle (merges with same-day schedules or resets at midnight)
 * - Configurable hold-to-exit duration (5 s / 10 s / 15 s / 30 s)
 * - Master schedule toggle + Mon–Sun visual overview strip
 * - Exact-alarm permission banner when needed (API 31+)
 * - Multiple Repeat / Custom per-day HH:MM:SS schedules
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusModeConfigContent(
    prefs: Prefs,
    onEnterFocusMode: () -> Unit,
    onRequestEnableFocusMode: () -> Unit,
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var schedules by remember { mutableStateOf(prefs.focusModeSchedules) }
    var schedulesEnabled by remember { mutableStateOf(prefs.focusModeSchedulesEnabled) }
    var holdSeconds by remember { mutableIntStateOf(prefs.focusModeHoldSeconds) }
    var syncDnd by remember { mutableStateOf(prefs.focusModeSyncDnd) }
    var hasDndAccess by remember { mutableStateOf(FocusDndSync.hasPolicyAccess(context)) }
    var exactAlarmGranted by remember { mutableStateOf(FocusModeScheduler.canUseExactAlarm(context)) }
    var editingSchedule by remember { mutableStateOf<FocusSchedule?>(null) }
    var pendingDelete by remember { mutableStateOf<FocusSchedule?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        exactAlarmGranted = FocusModeScheduler.canUseExactAlarm(context)
        hasDndAccess = FocusDndSync.hasPolicyAccess(context)
        syncDnd = prefs.focusModeSyncDnd
        schedules = prefs.focusModeSchedules
        schedulesEnabled = prefs.focusModeSchedulesEnabled
        holdSeconds = prefs.focusModeHoldSeconds
        nowMillis = System.currentTimeMillis()
    }

    val evaluation = remember(nowMillis, schedules, schedulesEnabled) {
        prefs.evaluateFocusMode(nowMillis)
    }

    fun persistSchedules(updated: List<FocusSchedule>) {
        schedules = updated
        prefs.focusModeSchedules = updated
        FocusModeScheduler.syncAndSchedule(context)
        nowMillis = System.currentTimeMillis()
    }

    FocusStatusCard(
        evaluation = evaluation,
        schedulesEnabled = schedulesEnabled,
        hasEnabledSchedules = schedules.any { it.enabled && it.hasValidWindow() },
    )

    SettingsSection(
        title = null,
        items = listOf {
            SettingToggleItem(
                title = stringResource(R.string.settings_focus_mode),
                subtitle = stringResource(
                    if (schedulesEnabled) R.string.focus_manual_merged_subtitle
                    else R.string.focus_manual_indefinite_subtitle
                ),
                icon = { Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null) },
                checked = evaluation.isActive,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        onRequestEnableFocusMode()
                    } else {
                        prefs.exitFocusModeManually()
                        FocusModeScheduler.syncAndSchedule(context)
                        nowMillis = System.currentTimeMillis()
                    }
                },
            )
        },
    )

    SettingsSection(
        title = null,
        items = listOf {
            SettingToggleItem(
                title = stringResource(R.string.focus_dnd_sync_title),
                subtitle = stringResource(
                    if (syncDnd && !hasDndAccess) R.string.focus_dnd_access_required
                    else R.string.focus_dnd_sync_subtitle
                ),
                icon = { Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = null) },
                checked = syncDnd,
                onCheckedChange = { enabled ->
                    if (enabled && !FocusDndSync.hasPolicyAccess(context)) {
                        syncDnd = true
                        prefs.focusModeSyncDnd = true
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    } else {
                        syncDnd = enabled
                        prefs.focusModeSyncDnd = enabled
                        FocusModeScheduler.syncAndSchedule(context)
                    }
                },
            )
        },
    )

    // Hold-to-exit duration selector (M3 Expressive connected button group inside matching surface card)
    SettingsSection(
        title = stringResource(R.string.focus_hold_duration_title),
        description = stringResource(R.string.focus_hold_duration_subtitle),
        items = listOf {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = ListItemDefaults.segmentedShapes(0, 1).shape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VoidDimens.sectionSpacing, vertical = VoidDimens.rowSpacing),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    FocusScheduleEngine.ALLOWED_HOLD_SECONDS.forEachIndexed { index, seconds ->
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            FocusScheduleEngine.ALLOWED_HOLD_SECONDS.lastIndex ->
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = holdSeconds == seconds,
                            onCheckedChange = {
                                holdSeconds = seconds
                                prefs.focusModeHoldSeconds = seconds
                            },
                            shapes = shapes,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "${seconds}s",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
    )

    // Master schedule toggle + weekly overview strip
    val scheduleRows = mutableListOf<@Composable () -> Unit>()
    scheduleRows += {
        SettingToggleItem(
            title = stringResource(R.string.focus_schedules_master_title),
            subtitle = stringResource(R.string.focus_schedules_master_subtitle),
            icon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
            checked = schedulesEnabled,
            onCheckedChange = { enabled ->
                schedulesEnabled = enabled
                prefs.focusModeSchedulesEnabled = enabled
                val updated = FocusModeScheduler.syncAndSchedule(context)
                nowMillis = System.currentTimeMillis()
                if (updated.isActive && enabled && !evaluation.isActive) {
                    onEnterFocusMode()
                }
            },
        )
    }
    if (schedulesEnabled && schedules.any { it.enabled && it.hasValidWindow() }) {
        scheduleRows += {
            WeeklyOverviewStrip(schedules = schedules)
        }
    }
    SettingsSection(
        title = stringResource(R.string.focus_schedules_section),
        items = scheduleRows,
    )

    // Exact-alarm precision banner (only on API 31+ when missing and schedules are active)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        schedulesEnabled &&
        schedules.any { it.enabled } &&
        !exactAlarmGranted
    ) {
        SettingsSection(
            title = null,
            items = listOf {
                SettingActionItem(
                    title = stringResource(R.string.focus_exact_alarm_title),
                    subtitle = stringResource(R.string.focus_exact_alarm_body),
                    icon = { Icon(Icons.Outlined.Alarm, contentDescription = null) },
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    .setData("package:${context.packageName}".toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                )
            },
        )
    }

    // Schedules list + Add button
    val listRows = mutableListOf<@Composable () -> Unit>()
    if (schedules.isEmpty()) {
        listRows += {
            Text(
                text = stringResource(R.string.focus_schedules_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(VoidDimens.sectionSpacing),
            )
        }
    } else {
        schedules.forEach { schedule ->
            listRows += {
                ScheduleRow(
                    schedule = schedule,
                    onToggle = { enabled ->
                        persistSchedules(
                            schedules.map { if (it.id == schedule.id) it.copy(enabled = enabled) else it }
                        )
                    },
                    onEdit = { editingSchedule = schedule },
                    onDelete = { pendingDelete = schedule },
                )
            }
        }
    }
    listRows += {
        SettingActionItem(
            title = stringResource(R.string.focus_add_schedule),
            subtitle = stringResource(R.string.focus_add_schedule_subtitle),
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            onClick = {
                editingSchedule = FocusSchedule(
                    id = UUID.randomUUID().toString(),
                    label = "",
                    enabled = true,
                    mode = ScheduleMode.REPEAT,
                )
            },
        )
    }
    SettingsSection(title = stringResource(R.string.focus_saved_schedules), items = listRows)

    editingSchedule?.let { draft ->
        FocusScheduleEditorSheet(
            initial = draft,
            defaultLabel = stringResource(R.string.focus_default_schedule_label, schedules.size + 1),
            onDismiss = { editingSchedule = null },
            onSave = { saved ->
                val exists = schedules.any { it.id == saved.id }
                val updated = if (exists) {
                    schedules.map { if (it.id == saved.id) saved else it }
                } else {
                    schedules + saved
                }
                editingSchedule = null
                persistSchedules(updated)
            },
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.focus_delete_schedule_title)) },
            text = { Text(stringResource(R.string.focus_delete_schedule_body, target.label.ifBlank { stringResource(R.string.focus_schedule_generic) })) },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        persistSchedules(schedules.filterNot { it.id == target.id })
                    }
                ) {
                    Text(stringResource(R.string.delete_note))
                }
            },
        )
    }
}

@Composable
private fun FocusStatusCard(
    evaluation: FocusEvaluation,
    schedulesEnabled: Boolean,
    hasEnabledSchedules: Boolean,
) {
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US) }
    val dayTimeFmt = remember { DateTimeFormatter.ofPattern("EEE HH:mm:ss", Locale.US) }
    val zone = remember { ZoneId.systemDefault() }

    val title = stringResource(
        if (evaluation.isActive) R.string.focus_status_active else R.string.focus_status_inactive
    )
    val detail = when {
        evaluation.reason == FocusActiveReason.MANUAL_INDEFINITE ->
            stringResource(R.string.focus_status_manual_indefinite)
        evaluation.reason == FocusActiveReason.MANUAL_UNTIL_MIDNIGHT && evaluation.activeEndMillis != null ->
            stringResource(
                R.string.focus_status_until_time,
                Instant.ofEpochMilli(evaluation.activeEndMillis).atZone(zone).format(timeFmt),
            )
        evaluation.isActive && evaluation.activeEndMillis != null ->
            stringResource(
                R.string.focus_status_active_until,
                Instant.ofEpochMilli(evaluation.activeEndMillis).atZone(zone).format(dayTimeFmt),
            )
        !schedulesEnabled && hasEnabledSchedules ->
            stringResource(R.string.focus_status_schedules_paused)
        evaluation.nextScheduledStartMillis != null ->
            stringResource(
                R.string.focus_status_next_start,
                Instant.ofEpochMilli(evaluation.nextScheduledStartMillis).atZone(zone).format(dayTimeFmt),
            )
        else -> stringResource(R.string.focus_status_no_schedules)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (evaluation.isActive) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = VoidDimens.rowSpacing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(VoidDimens.sectionSpacing),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
        ) {
            Icon(
                imageVector = if (evaluation.isActive) Icons.Outlined.Verified else Icons.Outlined.EventAvailable,
                contentDescription = null,
                tint = if (evaluation.isActive) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (evaluation.isActive) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (evaluation.isActive) MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeeklyOverviewStrip(schedules: List<FocusSchedule>) {
    val seg = LocalSegmentPosition.current
    val dayLetters = listOf(
        1 to stringResource(R.string.day_short_mon),
        2 to stringResource(R.string.day_short_tue),
        3 to stringResource(R.string.day_short_wed),
        4 to stringResource(R.string.day_short_thu),
        5 to stringResource(R.string.day_short_fri),
        6 to stringResource(R.string.day_short_sat),
        7 to stringResource(R.string.day_short_sun),
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = MaterialTheme.colorScheme.onSurface

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = ListItemDefaults.segmentedShapes(seg.index, seg.count).shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = VoidDimens.sectionSpacing, vertical = VoidDimens.rowSpacing),
        verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing),
    ) {
        Text(
            text = stringResource(R.string.focus_weekly_overview),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            dayLetters.forEach { (day, label) ->
                val segments = FocusScheduleEngine.dayCoverageSegments(schedules, day)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    ) {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(color = trackColor, cornerRadius = radius)
                        segments.forEach { (startFrac, endFrac) ->
                            val x = size.width * startFrac.coerceIn(0f, 1f)
                            val w = (size.width * (endFrac - startFrac).coerceIn(0f, 1f)).coerceAtLeast(3f)
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset(x, 0f),
                                size = Size(w.coerceAtMost(size.width - x), size.height),
                                cornerRadius = radius,
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (segments.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScheduleRow(
    schedule: FocusSchedule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val seg = LocalSegmentPosition.current
    val summary = scheduleSummaryText(schedule)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = ListItemDefaults.segmentedShapes(seg.index, seg.count).shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(horizontal = VoidDimens.sectionSpacing, vertical = VoidDimens.rowSpacing),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = schedule.label.ifBlank { stringResource(R.string.focus_schedule_generic) },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.delete_note),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Switch(checked = schedule.enabled, onCheckedChange = onToggle)
    }
    }
}

@Composable
private fun scheduleSummaryText(schedule: FocusSchedule): String {
    val dayNames = mapOf(
        1 to stringResource(R.string.day_short_mon),
        2 to stringResource(R.string.day_short_tue),
        3 to stringResource(R.string.day_short_wed),
        4 to stringResource(R.string.day_short_thu),
        5 to stringResource(R.string.day_short_fri),
        6 to stringResource(R.string.day_short_sat),
        7 to stringResource(R.string.day_short_sun),
    )
    return when (schedule.mode) {
        ScheduleMode.REPEAT -> {
            val days = schedule.repeatDays.sorted().mapNotNull { dayNames[it] }.joinToString(", ")
            val overnight = if (schedule.repeatEnd <= schedule.repeatStart) " (+1d)" else ""
            "$days · ${schedule.repeatStart.format24()}–${schedule.repeatEnd.format24()}$overnight"
        }
        ScheduleMode.CUSTOM -> {
            val activeCount = schedule.customDays.count { it.enabled && it.start != it.end }
            stringResource(R.string.focus_custom_days_summary, activeCount)
        }
    }
}

private sealed interface ActiveWheelTarget {
    data object RepeatStart : ActiveWheelTarget
    data object RepeatEnd : ActiveWheelTarget
    data class CustomStart(val dayOfWeek: Int) : ActiveWheelTarget
    data class CustomEnd(val dayOfWeek: Int) : ActiveWheelTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun FocusScheduleEditorSheet(
    initial: FocusSchedule,
    defaultLabel: String,
    onDismiss: () -> Unit,
    onSave: (FocusSchedule) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember(initial) { mutableStateOf(initial.label) }
    var mode by remember(initial) { mutableStateOf(initial.mode) }
    var repeatDays by remember(initial) { mutableStateOf(initial.repeatDays) }
    var repeatStart by remember(initial) { mutableStateOf(initial.repeatStart) }
    var repeatEnd by remember(initial) { mutableStateOf(initial.repeatEnd) }
    val customDays = remember(initial) {
        mutableStateListOf<DayWindow>().apply {
            val existing = initial.customDays.associateBy { it.dayOfWeek }
            addAll((1..7).map { existing[it] ?: DayWindow(it, enabled = it in 1..5) })
        }
    }
    var wheelTarget by remember { mutableStateOf<ActiveWheelTarget?>(null) }
    var validationError by remember { mutableStateOf<Int?>(null) }

    val dayLabels = listOf(
        1 to stringResource(R.string.day_short_mon),
        2 to stringResource(R.string.day_short_tue),
        3 to stringResource(R.string.day_short_wed),
        4 to stringResource(R.string.day_short_thu),
        5 to stringResource(R.string.day_short_fri),
        6 to stringResource(R.string.day_short_sat),
        7 to stringResource(R.string.day_short_sun),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VoidDimens.screenPadding)
                .padding(bottom = VoidDimens.sectionSpacing)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
        ) {
            Text(
                text = stringResource(R.string.focus_editor_title),
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(stringResource(R.string.focus_label_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                ToggleButton(
                    checked = mode == ScheduleMode.REPEAT,
                    onCheckedChange = { mode = ScheduleMode.REPEAT; validationError = null },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.focus_mode_repeat))
                }
                ToggleButton(
                    checked = mode == ScheduleMode.CUSTOM,
                    onCheckedChange = { mode = ScheduleMode.CUSTOM; validationError = null },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.focus_mode_custom))
                }
            }

            if (mode == ScheduleMode.REPEAT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dayLabels.forEach { (day, name) ->
                        val selected = day in repeatDays
                        Surface(
                            onClick = {
                                repeatDays = if (selected) repeatDays - day else repeatDays + day
                                validationError = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (selected) null
                            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            androidx.compose.foundation.layout.Box(
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = name.take(2),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
                ) {
                    TimeChipButton(
                        title = stringResource(R.string.focus_start_time),
                        time = repeatStart,
                        modifier = Modifier.weight(1f),
                        onClick = { wheelTarget = ActiveWheelTarget.RepeatStart },
                    )
                    TimeChipButton(
                        title = stringResource(R.string.focus_end_time),
                        time = repeatEnd,
                        modifier = Modifier.weight(1f),
                        onClick = { wheelTarget = ActiveWheelTarget.RepeatEnd },
                    )
                }
                if (repeatEnd < repeatStart) {
                    Text(
                        text = stringResource(R.string.focus_overnight_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                dayLabels.forEach { (day, name) ->
                    val idx = customDays.indexOfFirst { it.dayOfWeek == day }
                    if (idx >= 0) {
                        val window = customDays[idx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.width(38.dp),
                            )
                            Switch(
                                checked = window.enabled,
                                onCheckedChange = { enabled ->
                                    customDays[idx] = window.copy(enabled = enabled)
                                    validationError = null
                                },
                            )
                            if (window.enabled) {
                                TextButton(
                                    onClick = { wheelTarget = ActiveWheelTarget.CustomStart(day) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        window.start.format24(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                    )
                                }
                                Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(
                                    onClick = { wheelTarget = ActiveWheelTarget.CustomEnd(day) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        window.end.format24(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            validationError?.let { errorRes ->
                Text(
                    text = stringResource(errorRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(VoidDimens.compactSpacing))
                TextButton(
                    onClick = {
                        val candidate = FocusSchedule(
                            id = initial.id,
                            label = label.trim().ifBlank { defaultLabel },
                            enabled = initial.enabled,
                            mode = mode,
                            repeatDays = repeatDays,
                            repeatStart = repeatStart,
                            repeatEnd = repeatEnd,
                            customDays = customDays.toList(),
                        )
                        when {
                            mode == ScheduleMode.REPEAT && repeatDays.isEmpty() ->
                                validationError = R.string.focus_error_no_days
                            mode == ScheduleMode.REPEAT && repeatStart == repeatEnd ->
                                validationError = R.string.focus_error_equal_times
                            mode == ScheduleMode.CUSTOM && !candidate.hasValidWindow() ->
                                validationError = R.string.focus_error_invalid_custom
                            else -> onSave(candidate)
                        }
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }

    wheelTarget?.let { target ->
        val (titleRes, initialTime) = when (target) {
            ActiveWheelTarget.RepeatStart -> R.string.focus_start_time to repeatStart
            ActiveWheelTarget.RepeatEnd -> R.string.focus_end_time to repeatEnd
            is ActiveWheelTarget.CustomStart -> {
                val w = customDays.firstOrNull { it.dayOfWeek == target.dayOfWeek }
                R.string.focus_start_time to (w?.start ?: LocalTimeSec.DEFAULT_START)
            }
            is ActiveWheelTarget.CustomEnd -> {
                val w = customDays.firstOrNull { it.dayOfWeek == target.dayOfWeek }
                R.string.focus_end_time to (w?.end ?: LocalTimeSec.DEFAULT_END)
            }
        }
        TimeSecWheelPickerDialog(
            title = stringResource(titleRes),
            initial = initialTime,
            onDismiss = { wheelTarget = null },
            onConfirm = { picked ->
                when (target) {
                    ActiveWheelTarget.RepeatStart -> { repeatStart = picked; validationError = null }
                    ActiveWheelTarget.RepeatEnd -> { repeatEnd = picked; validationError = null }
                    is ActiveWheelTarget.CustomStart -> {
                        val idx = customDays.indexOfFirst { it.dayOfWeek == target.dayOfWeek }
                        if (idx >= 0) customDays[idx] = customDays[idx].copy(start = picked)
                        validationError = null
                    }
                    is ActiveWheelTarget.CustomEnd -> {
                        val idx = customDays.indexOfFirst { it.dayOfWeek == target.dayOfWeek }
                        if (idx >= 0) customDays[idx] = customDays[idx].copy(end = picked)
                        validationError = null
                    }
                }
                wheelTarget = null
            },
        )
    }
}

@Composable
private fun TimeChipButton(
    title: String,
    time: LocalTimeSec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(VoidDimens.rowSpacing),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = time.format24(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
