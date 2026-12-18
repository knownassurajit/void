package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PanelMessage
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme

/** Shown in place of a panel whose capability this device lacks: the panel's [title], why it is missing, and a way back. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeatureUnavailableScreen(
    title: String,
    message: String,
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.screenBackSwipe(onBack),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                },
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = onBack,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        PanelMessage(
            title = stringResource(R.string.feature_unavailable),
            body = message,
            modifier = Modifier.padding(padding),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FeatureUnavailableScreenPreview() {
    VoidAppTheme(dynamicColor = false) {
        FeatureUnavailableScreen(
            title = "Widgets",
            message = "Widgets are unavailable on this device.",
            onBack = {},
        )
    }
}
