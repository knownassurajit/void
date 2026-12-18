package com.knownassurajit.app.launcher.voidlauncher.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens

/**
 * Shared visual tokens for single-line search and capture fields ([VoidSearchField],
 * [DrawerPreviewContent], and Notes capture), so previews and live fields stay visually aligned.
 */
object VoidSearchBarDefaults {
    @Composable
    fun shape(): Shape = MaterialTheme.shapes.extraLarge

    @Composable
    fun containerColor(): Color = MaterialTheme.colorScheme.surfaceContainer

    @Composable
    fun borderColor(): Color = MaterialTheme.colorScheme.outlineVariant

    @Composable
    fun textStyle(): TextStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface)

    @Composable
    fun colors(): TextFieldColors =
        OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.outline,
            unfocusedBorderColor = borderColor(),
            focusedContainerColor = containerColor(),
            unfocusedContainerColor = containerColor(),
        )
}

/**
 * The rounded single-line search field used by Settings, the app library, the widget picker and the
 * font picker, so every search box has the same icon on the same side.
 *
 * @param leadingIconDescription spoken label of the search icon; null keeps the icon decorative.
 * @param clearDescription spoken label of the clear button; null shows no clear button.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VoidSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    leadingIconDescription: String? = null,
    clearDescription: String? = null,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = leadingIconDescription) },
        trailingIcon =
            if (clearDescription != null && query.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onQueryChange("") },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = clearDescription)
                    }
                }
            } else {
                null
            },
        singleLine = true,
        shape = VoidSearchBarDefaults.shape(),
        colors = VoidSearchBarDefaults.colors(),
        textStyle = VoidSearchBarDefaults.textStyle(),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun VoidSearchFieldEmptyPreview() {
    VoidAppTheme(dynamicColor = false) {
        VoidSearchField(
            query = "",
            onQueryChange = {},
            hint = "Search",
            modifier = Modifier.padding(VoidDimens.rowSpacing),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun VoidSearchFieldQueryPreview() {
    VoidAppTheme(dynamicColor = false) {
        VoidSearchField(
            query = "Browser",
            onQueryChange = {},
            hint = "Search",
            clearDescription = "Clear search",
            modifier = Modifier.padding(VoidDimens.rowSpacing),
        )
    }
}
