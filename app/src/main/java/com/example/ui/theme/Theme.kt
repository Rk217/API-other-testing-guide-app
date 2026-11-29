package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val QaDarkColorScheme = darkColorScheme(
    primary = QaPrimary,
    onPrimary = Color.White,
    primaryContainer = QaPrimaryContainerDark,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = QaSecondary,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF16324A),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = QaSuccess,
    onTertiary = Color(0xFF052E16),
    background = QaDarkBackground,
    onBackground = QaDarkText,
    surface = QaDarkSidebar,
    onSurface = QaDarkText,
    surfaceVariant = QaDarkCard,
    onSurfaceVariant = QaDarkTextMuted,
    surfaceContainerLow = QaDarkSidebar,
    surfaceContainer = QaDarkCard,
    surfaceContainerHigh = QaDarkCardElevated,
    outline = QaDarkBorder,
    outlineVariant = Color(0xFF1E293B),
    error = QaError,
    onError = Color.White,
    errorContainer = Color(0xFF451A1D),
    onErrorContainer = Color(0xFFFECACA)
)

private val QaLightColorScheme = lightColorScheme(
    primary = QaPrimary,
    onPrimary = Color.White,
    primaryContainer = QaPrimaryContainerLight,
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF16A34A),
    onTertiary = Color.White,
    background = QaLightBackground,
    onBackground = QaLightText,
    surface = QaLightSidebar,
    onSurface = QaLightText,
    surfaceVariant = QaLightCardElevated,
    onSurfaceVariant = QaLightTextMuted,
    surfaceContainerLow = QaLightSidebar,
    surfaceContainer = QaLightCard,
    surfaceContainerHigh = QaLightCardElevated,
    outline = QaLightBorder,
    outlineVariant = Color(0xFFCBD5E1),
    error = QaError,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun QaLabTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) QaDarkColorScheme else QaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
