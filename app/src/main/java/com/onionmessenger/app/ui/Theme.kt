package com.onionmessenger.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Taken from the logo: onion orange for actions, visor teal for status, outline navy for the dark.
private val Light = lightColorScheme(
    primary = Color(0xFFA84A0C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC6),
    onPrimaryContainer = Color(0xFF331200),
    secondary = Color(0xFF006A62),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC3EFE9),
    onSecondaryContainer = Color(0xFF00201D),
    tertiary = Color(0xFF3E6B1F),
    background = Color(0xFFFFF9F5),
    onBackground = Color(0xFF211A17),
    surface = Color(0xFFFFF9F5),
    onSurface = Color(0xFF211A17),
    surfaceVariant = Color(0xFFF3E4DB),
    onSurfaceVariant = Color(0xFF5A4A41),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDF2EB),
    surfaceContainer = Color(0xFFF9EDE5),
    surfaceContainerHigh = Color(0xFFF5E7DE),
    surfaceContainerHighest = Color(0xFFEFE0D7),
    outline = Color(0xFF8A766B),
    outlineVariant = Color(0xFFE4D3C8),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB68D),
    onPrimary = Color(0xFF542100),
    primaryContainer = Color(0xFF7A3507),
    onPrimaryContainer = Color(0xFFFFDCC6),
    secondary = Color(0xFF6FE0D3),
    onSecondary = Color(0xFF003732),
    secondaryContainer = Color(0xFF124D48),
    onSecondaryContainer = Color(0xFFC3EFE9),
    tertiary = Color(0xFFA5D57F),
    background = Color(0xFF13111F),
    onBackground = Color(0xFFEAE4EE),
    surface = Color(0xFF13111F),
    onSurface = Color(0xFFEAE4EE),
    surfaceVariant = Color(0xFF38344B),
    onSurfaceVariant = Color(0xFFC6BFD2),
    surfaceContainerLowest = Color(0xFF0D0B17),
    surfaceContainerLow = Color(0xFF1A1829),
    surfaceContainer = Color(0xFF1F1C30),
    surfaceContainerHigh = Color(0xFF29263B),
    surfaceContainerHighest = Color(0xFF343046),
    outline = Color(0xFF8F889C),
    outlineVariant = Color(0xFF403B54),
)

@Composable
fun OnionTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (isSystemInDarkTheme()) Dark else Light,
    shapes = Shapes(medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp)),
    content = content,
)
