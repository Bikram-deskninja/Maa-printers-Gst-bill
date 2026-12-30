package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PressBlue,
    onPrimary = Color.White,
    primaryContainer = PressBlueContainer,
    onPrimaryContainer = OnPressBlueContainer,
    secondary = CyanInk,
    onSecondary = Color.White,
    secondaryContainer = CyanInkContainer,
    onSecondaryContainer = OnCyanInkContainer,
    tertiary = MagentaInk,
    onTertiary = Color.White,
    tertiaryContainer = MagentaInkContainer,
    onTertiaryContainer = OnMagentaInkContainer,
    background = PaperCanvas,
    onBackground = InkPrimary,
    surface = PaperCard,
    onSurface = InkPrimary,
    surfaceVariant = PaperCardMuted,
    onSurfaceVariant = InkSecondary,
    outline = InkBorderStrong,
    outlineVariant = InkBorder,
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onError = Color.White,
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = PressBlueDark,
    onPrimary = Color(0xFF002D6B),
    primaryContainer = PressBlueDarkContainer,
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = CyanInkDark,
    onSecondary = Color(0xFF00354F),
    secondaryContainer = CyanInkDarkContainer,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = MagentaInkDark,
    onTertiary = Color(0xFF560024),
    tertiaryContainer = MagentaInkDarkContainer,
    onTertiaryContainer = Color(0xFFFFD9E3),
    background = SlateCanvas,
    onBackground = SlateText,
    surface = SlateCard,
    onSurface = SlateText,
    surfaceVariant = SlateCardMuted,
    onSurfaceVariant = SlateTextSecondary,
    outline = Color(0xFF475569),
    outlineVariant = SlateBorder,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MppBillingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
