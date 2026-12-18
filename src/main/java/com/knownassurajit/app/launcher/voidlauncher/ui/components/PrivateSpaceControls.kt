package com.knownassurajit.app.launcher.voidlauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceUi
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAlpha
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.resolve

/**
 * The Private Space controls, identical wherever they are placed (search bar or bottom header):
 * a 48 dp concentric capsule holding a 40 dp circular lock toggle (with a subtle pressed squish)
 * and, while unlocked, the 40 dp Private Space settings action. Both buttons preserve full 48 dp
 * accessible hit targets and semantics bounds while keeping 4 dp concentric padding inside the
 * outer capsule.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrivateSpaceControls(
    isLocked: Boolean,
    hasSettings: Boolean,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    iconColor: HomeColor = HomeColor.Default,
) {
    val lockState = stringResource(if (isLocked) R.string.private_space_locked else R.string.private_space_unlocked)
    val lockActionLabel = stringResource(if (isLocked) R.string.unlock_private_space else R.string.lock_private_space)
    val settingsLabel = stringResource(R.string.private_space_settings)
    val colors = privateSpaceColors(iconColor)
    val motionScheme = MaterialTheme.motionScheme
    val containerColor by animateColorAsState(
        targetValue = colors.container,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "private_pill_container",
    )
    val contentColor by animateColorAsState(
        targetValue = colors.content,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "private_pill_content",
    )
    val activeToggleContainer by animateColorAsState(
        targetValue = if (!isLocked) colors.accent.copy(alpha = VoidAlpha.pillWash) else Color.Transparent,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "private_lock_container",
    )
    val lockInteraction = remember { MutableInteractionSource() }
    val lockPressed by lockInteraction.collectIsPressedAsState()
    val lockCornerRadius by animateDpAsState(
        targetValue = if (lockPressed) VoidDimens.pillPressedCorner else VoidDimens.minTouchTarget / 2,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "private_lock_shape",
    )
    val lockVisualShape = RoundedCornerShape(lockCornerRadius)

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier =
            modifier
                .heightIn(min = VoidDimens.minTouchTarget)
                .semantics { stateDescription = lockState },
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides VoidDimens.pillControlButtonSize) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(VoidDimens.minTouchTarget)
                            .toggleable(
                                value = !isLocked,
                                interactionSource = lockInteraction,
                                indication = null,
                                role = Role.Switch,
                                onValueChange = { onToggle() },
                            ).semantics { contentDescription = lockActionLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(VoidDimens.pillControlButtonSize)
                                .clip(lockVisualShape)
                                .background(activeToggleContainer)
                                .indication(lockInteraction, ripple()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = contentColor,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = PrivateSpaceUi.settingsActionVisible(isLocked, hasSettings),
                    enter =
                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                            expandHorizontally(
                                animationSpec = motionScheme.fastSpatialSpec(),
                                expandFrom = Alignment.Start,
                            ),
                    exit =
                        fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                            shrinkHorizontally(
                                animationSpec = motionScheme.fastSpatialSpec(),
                                shrinkTowards = Alignment.Start,
                            ),
                ) {
                    val settingsInteraction = remember { MutableInteractionSource() }
                    val settingsPressed by settingsInteraction.collectIsPressedAsState()
                    val settingsCornerRadius by animateDpAsState(
                        targetValue = if (settingsPressed) VoidDimens.pillPressedCorner else VoidDimens.minTouchTarget / 2,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "private_settings_shape",
                    )
                    val settingsVisualShape = RoundedCornerShape(settingsCornerRadius)
                    Box(
                        modifier =
                            Modifier
                                .size(VoidDimens.minTouchTarget)
                                .clickable(
                                    interactionSource = settingsInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = settingsLabel,
                                    onClick = onOpenSettings,
                                ).semantics { contentDescription = settingsLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(VoidDimens.pillControlButtonSize)
                                    .clip(settingsVisualShape)
                                    .indication(settingsInteraction, ripple()),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The Private Space section header in the app list. With [controls] it carries the
 * [PrivateSpaceControls] (bottom placement); without, it only labels the private apps below it
 * (search-bar placement, where the controls live next to the search field).
 */
@Composable
fun PrivateSpaceHeader(
    modifier: Modifier = Modifier,
    iconColor: HomeColor = HomeColor.Default,
    controls: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = VoidDimens.rowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = privateSpaceColors(iconColor).accent,
        )
        Spacer(modifier = Modifier.width(VoidDimens.rowSpacing))
        Text(
            text = stringResource(R.string.private_space),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        controls?.invoke()
    }
}

/** The colors of the Private Space controls for the chosen icon [color]. */
@Immutable
data class PrivateSpaceColors(
    val container: Color,
    val content: Color,
    val accent: Color,
)

/**
 * The theme default keeps the tertiary tonal pair; any other choice tints the icons with it and
 * draws the pill in a translucent wash of the same color, so it stays apart from the plain gear.
 */
@Composable
fun privateSpaceColors(color: HomeColor): PrivateSpaceColors {
    if (color == HomeColor.Default) {
        return PrivateSpaceColors(
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            accent = MaterialTheme.colorScheme.tertiary,
        )
    }
    val tint = color.resolve()
    return PrivateSpaceColors(
        container = tint.copy(alpha = VoidAlpha.pillWash),
        content = tint,
        accent = tint,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PrivateSpaceControlsLockedPreview() {
    VoidAppTheme(dynamicColor = false) {
        PrivateSpaceControls(
            isLocked = true,
            hasSettings = true,
            onToggle = {},
            onOpenSettings = {},
            modifier = Modifier.padding(VoidDimens.rowSpacing),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PrivateSpaceControlsUnlockedPreview() {
    VoidAppTheme(dynamicColor = false) {
        PrivateSpaceControls(
            isLocked = false,
            hasSettings = true,
            onToggle = {},
            onOpenSettings = {},
            modifier = Modifier.padding(VoidDimens.rowSpacing),
        )
    }
}
