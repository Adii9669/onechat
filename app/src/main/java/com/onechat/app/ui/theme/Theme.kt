package com.onechat.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OnechatColors = darkColorScheme(
    primary = OcAccent,
    onPrimary = OcBgApp,
    primaryContainer = OcBgHover,
    onPrimaryContainer = OcAccentHover,
    secondary = OcTextSecondary,
    onSecondary = OcBgApp,
    secondaryContainer = OcBgHover,
    onSecondaryContainer = OcTextPrimary,
    background = OcBgApp,
    onBackground = OcTextPrimary,
    surface = OcBgApp,
    onSurface = OcTextPrimary,
    surfaceVariant = OcBgElevated,
    surfaceContainerLowest = OcBgApp,
    surfaceContainerLow = OcBgSidebar,
    surfaceContainer = OcBgElevated,
    surfaceContainerHigh = OcBgHover,
    surfaceContainerHighest = OcBorder,
    onSurfaceVariant = OcTextSecondary,
    outline = OcTextMuted,
    outlineVariant = OcBorderSubtle,
    error = OcDestructive,
    onError = OcBgApp,
)

private val OnechatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
internal fun OnechatTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = OnechatColors, shapes = OnechatShapes, content = content)
}
