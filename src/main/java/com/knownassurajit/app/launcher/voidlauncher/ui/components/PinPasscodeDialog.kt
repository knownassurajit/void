package com.knownassurajit.app.launcher.voidlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsSecurityQuestion
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens

enum class PinDialogMode {
    VERIFY,
    CREATE,
}

/**
 * Monochrome 4-digit PIN entry dialog used to protect Hidden Apps (independent of Private Space).
 *
 * - In [PinDialogMode.VERIFY], invokes [onVerify] once 4 digits are entered; on true, calls [onSuccess].
 * - In [PinDialogMode.CREATE], prompts twice to confirm the new PIN, then calls [onSuccess].
 */
@Composable
fun PinPasscodeDialog(
    title: String,
    subtitle: String? = null,
    mode: PinDialogMode,
    onDismiss: () -> Unit,
    onVerify: (String) -> Boolean = { false },
    onSuccess: (String) -> Unit,
    forgotActionLabel: String? = null,
    onForgotClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    var digits by remember(mode, title) { mutableStateOf("") }
    var firstEntry by remember(mode, title) { mutableStateOf<String?>(null) }
    var errorRes by remember(mode, title) { mutableStateOf<Int?>(null) }

    val promptText = when {
        mode == PinDialogMode.CREATE && firstEntry != null -> stringResource(R.string.hidden_pin_confirm_prompt)
        subtitle != null -> subtitle
        mode == PinDialogMode.CREATE -> stringResource(R.string.hidden_pin_create_prompt)
        else -> stringResource(R.string.hidden_pin_enter_prompt)
    }

    fun handleDigit(digit: String) {
        if (digits.length >= HiddenAppsHelper.PIN_LENGTH) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorRes = null
        val next = digits + digit
        digits = next
        if (next.length == HiddenAppsHelper.PIN_LENGTH) {
            when (mode) {
                PinDialogMode.VERIFY -> {
                    if (onVerify(next)) {
                        onSuccess(next)
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorRes = R.string.hidden_pin_incorrect
                        digits = ""
                    }
                }
                PinDialogMode.CREATE -> {
                    val saved = firstEntry
                    if (saved == null) {
                        firstEntry = next
                        digits = ""
                    } else if (saved == next) {
                        onSuccess(next)
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorRes = R.string.hidden_pin_mismatch
                        firstEntry = null
                        digits = ""
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
            ) {
                Text(
                    text = promptText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(VoidDimens.sectionSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = VoidDimens.compactSpacing),
                ) {
                    repeat(HiddenAppsHelper.PIN_LENGTH) { index ->
                        val filled = index < digits.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (filled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape,
                                )
                        )
                    }
                }
                if (errorRes != null) {
                    Text(
                        text = stringResource(errorRes!!),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Spacer(Modifier.height(16.dp))
                }
                PinKeypad(
                    onDigit = ::handleDigit,
                    onBackspace = {
                        if (digits.isNotEmpty()) {
                            digits = digits.dropLast(1)
                            errorRes = null
                        }
                    },
                )
            }
        },
        dismissButton = {
            if (forgotActionLabel != null && onForgotClick != null) {
                TextButton(onClick = onForgotClick) {
                    Text(forgotActionLabel)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun PinKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "del"),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(VoidDimens.sectionSpacing)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(56.dp))
                        "del" -> Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBackspace),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                    contentDescription = stringResource(R.string.clear),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        else -> Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable { onDigit(key) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun securityQuestionLabel(question: HiddenAppsSecurityQuestion): String = stringResource(
    when (question) {
        HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION -> R.string.hidden_sq_destination
        HiddenAppsSecurityQuestion.FIRST_CRUSH -> R.string.hidden_sq_first_crush
        HiddenAppsSecurityQuestion.LOST_VIRGINITY_AGE -> R.string.hidden_sq_first_time_age
    }
)

/**
 * Dialog prompting the user to answer at least one of the 3 security questions during PIN setup.
 */
@Composable
fun SecurityQuestionsSetupDialog(
    onDismiss: () -> Unit,
    onSave: (Map<HiddenAppsSecurityQuestion, String>) -> Unit,
) {
    val answers = remember { mutableStateMapOf<HiddenAppsSecurityQuestion, String>() }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hidden_sq_setup_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
            ) {
                Text(
                    text = stringResource(R.string.hidden_sq_setup_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HiddenAppsSecurityQuestion.entries.forEach { question ->
                    OutlinedTextField(
                        value = answers[question].orEmpty(),
                        onValueChange = {
                            answers[question] = it
                            showError = false
                        },
                        label = { Text(securityQuestionLabel(question)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (showError) {
                    Text(
                        text = stringResource(R.string.hidden_sq_require_one),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val snapshot = answers.toMap()
                    if (HiddenAppsHelper.hasAtLeastOneAnswer(snapshot)) {
                        onSave(snapshot)
                    } else {
                        showError = true
                    }
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
    )
}

/**
 * Security-question reset dialog displaying a single randomly chosen configured question.
 * Verifies the answer strictly against [question]; zero fallback or bypass controls exist.
 */
@Composable
fun SecurityQuestionResetDialog(
    question: HiddenAppsSecurityQuestion,
    onDismiss: () -> Unit,
    onVerifyAnswer: (HiddenAppsSecurityQuestion, String) -> Boolean,
    onVerified: () -> Unit,
) {
    var answer by remember(question) { mutableStateOf("") }
    var showIncorrect by remember(question) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hidden_sq_recover_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
            ) {
                Text(
                    text = stringResource(R.string.hidden_sq_recover_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = {
                        answer = it
                        showIncorrect = false
                    },
                    label = { Text(securityQuestionLabel(question)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showIncorrect) {
                    Text(
                        text = stringResource(R.string.hidden_sq_incorrect),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onVerifyAnswer(question, answer)) {
                        onVerified()
                    } else {
                        showIncorrect = true
                    }
                }
            ) {
                Text(stringResource(R.string.hidden_sq_verify_action))
            }
        },
    )
}
