package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EdithLightColorScheme = lightColorScheme(
    primary = FreshGreenDeep,
    onPrimary = Color.White,
    primaryContainer = FreshGreenSoft,
    onPrimaryContainer = CharcoalText,
    secondary = LightPurpleDeep,
    onSecondary = Color.White,
    secondaryContainer = LightPurpleSoft,
    onSecondaryContainer = CharcoalText,
    tertiary = LightPurple,
    onTertiary = Color.White,
    background = SoftOffWhite,
    onBackground = CharcoalText,
    surface = CardWhite,
    onSurface = CharcoalText,
    surfaceVariant = SoftSurfaceMuted,
    onSurfaceVariant = SoftGrayText,
    outline = SoftDivider,
    error = SoftAlertRed,
    onError = Color.White
)

@Composable
fun EdithTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EdithLightColorScheme,
        typography = EdithTypography,
        content = content
    )
}
