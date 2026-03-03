package com.remoteshot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RemoteShotColorScheme = darkColorScheme(
    primary        = RsAccent,
    onPrimary      = RsOnPrimary,
    secondary      = RsSecondary,
    background     = RsBackground,
    surface        = RsSurface,
    onBackground   = RsTextPrimary,
    onSurface      = RsTextPrimary,
    error          = RsError,
    primaryContainer = RsSurface,
    onPrimaryContainer = RsTextPrimary
)

@Composable
fun RemoteShotTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RemoteShotColorScheme,
        typography  = RemoteShotTypography,
        content     = content
    )
}
