package com.example.eventia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val Sage = Color(0xFF48602D)
internal val PaleSage = Color(0xFFD7E3C9)
internal val Ink = Color(0xFF182019)
internal val MutedInk = Color(0xFF465043)

private val EventiaColors = lightColorScheme(
    primary = Sage,
    onPrimary = Color.White,
    primaryContainer = PaleSage,
    onPrimaryContainer = Color(0xFF293A20),
    secondary = Sage,
    onSecondary = Color.White,
    secondaryContainer = PaleSage,
    onSecondaryContainer = Ink,
    tertiary = Sage,
    tertiaryContainer = PaleSage,
    onTertiaryContainer = Ink,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = MutedInk,
    surfaceVariant = PaleSage,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F9F4),
    surfaceContainer = Color(0xFFF1F5EC),
    surfaceContainerHigh = Color(0xFFE8EFE0),
    surfaceContainerHighest = PaleSage,
    outline = Color(0xFF78876F),
    outlineVariant = Color(0xFFCBD6C4)
)

private val EventiaDarkColors = darkColorScheme(
    primary = Color(0xFFB4CC99),
    onPrimary = Color(0xFF24351A),
    primaryContainer = Color(0xFF34482A),
    onPrimaryContainer = Color(0xFFD7E8C5),
    secondary = Color(0xFFBFCBB3),
    onSecondary = Color(0xFF2A3524),
    secondaryContainer = Color(0xFF3C4935),
    onSecondaryContainer = Color(0xFFDBE7D0),
    tertiary = Color(0xFFA9D0C2),
    onTertiary = Color(0xFF17372E),
    tertiaryContainer = Color(0xFF294B40),
    onTertiaryContainer = Color(0xFFC4EBDD),
    background = Color(0xFF141811),
    onBackground = Color(0xFFE3E8DE),
    surface = Color(0xFF141811),
    onSurface = Color(0xFFE3E8DE),
    surfaceVariant = Color(0xFF41493C),
    onSurfaceVariant = Color(0xFFC0CAB9),
    surfaceContainerLowest = Color(0xFF0F130D),
    surfaceContainerLow = Color(0xFF1B2118),
    surfaceContainer = Color(0xFF20261D),
    surfaceContainerHigh = Color(0xFF2B3227),
    surfaceContainerHighest = Color(0xFF363D31),
    outline = Color(0xFF899583),
    outlineVariant = Color(0xFF41493C)
)

@Composable
fun EventiaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) EventiaDarkColors else EventiaColors,
        typography = EventiaTypography,
        content = content
    )
}
