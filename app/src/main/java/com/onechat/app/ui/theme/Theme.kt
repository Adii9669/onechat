package com.onechat.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

private val OnechatColors = darkColorScheme(
    primary = OcAccentHover,
    onPrimary = OcBgApp,
    inverseSurface = OcTextPrimary,
    inverseOnSurface = OcBgApp,
    inversePrimary = OcBgInput,
    surfaceTint = OcTextSecondary,
    primaryContainer = Color(0xFF2B2343),
    onPrimaryContainer = OcAccentHover,
    secondary = OcTextSecondary,
    onSecondary = OcBgApp,
    secondaryContainer = OcBgHover,
    onSecondaryContainer = OcTextPrimary,
    tertiary = OcTextSecondary,
    onTertiary = OcBgApp,
    tertiaryContainer = OcBgInput,
    onTertiaryContainer = OcTextPrimary,
    background = OcBgApp,
    onBackground = OcTextPrimary,
    surface = OcBgApp,
    onSurface = OcTextPrimary,
    surfaceVariant = OcBgElevated,
    surfaceContainerLowest = OcBgApp,
    surfaceContainerLow = OcBgSidebar,
    surfaceContainer = OcBgElevated,
    surfaceContainerHigh = OcBgHover,
    surfaceContainerHighest = Color(0xFF323238),
    onSurfaceVariant = OcTextSecondary,
    outline = OcTextMuted,
    outlineVariant = OcBorderSubtle,
    error = OcDestructive,
    onError = OcBgApp,
    errorContainer = OcBgInput,
    onErrorContainer = OcDestructive,
)

private val OnechatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private val defaults = Typography()
private val OnechatType = defaults.copy(
    headlineMedium = defaults.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineSmall = defaults.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.35).sp),
    titleMedium = defaults.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = defaults.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
internal fun OnechatTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = OnechatColors, shapes = OnechatShapes, typography = OnechatType, content = content)
}

@Composable
internal fun onechatFieldColors(container: Color = OcBgInput, focus: Color = OcAccentHover) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = container,
    unfocusedContainerColor = container,
    disabledContainerColor = OcBgElevated,
    errorContainerColor = container,
    focusedBorderColor = focus,
    unfocusedBorderColor = OcBorder,
    disabledBorderColor = OcBorderSubtle,
    focusedLabelColor = OcTextPrimary,
    unfocusedLabelColor = OcTextSecondary,
)
