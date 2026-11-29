package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = IndigoAccent,
    onPrimary = Color.White,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = IndigoDeep,
    secondary = VioletAccent,
    onSecondary = Color.White,
    secondaryContainer = VioletSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoft,
    onTertiaryContainer = EmeraldDark,
    background = SlateBackground,
    onBackground = InkPrimary,
    surface = SlateSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = SlateBorderStrong,
    outlineVariant = SlateBorder,
    error = RoseAccent,
    onError = Color.White,
    errorContainer = RoseSoft,
    onErrorContainer = RoseDark
)

private val DarkColors = darkColorScheme(
    primary = IndigoAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF282A5C),
    onPrimaryContainer = IndigoSoft,
    secondary = VioletAccent,
    onSecondary = Color.White,
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    background = SidebarDark,
    onBackground = Color(0xFFF1F5F9),
    surface = SidebarDarkElevated,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = RoseAccent,
    onError = Color.White
)

private val ServiceShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ServiceMotoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ServiceTypography,
        shapes = ServiceShapes,
        content = content
    )
}
