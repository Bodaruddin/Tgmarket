package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TeleMarketDarkColorScheme = darkColorScheme(
    primary = TeleCyan,
    onPrimary = Color(0xFF001E2E),
    primaryContainer = TeleCyanContainerDark,
    onPrimaryContainer = TeleCyanLight,
    secondary = AiViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = AiVioletContainerDark,
    onSecondaryContainer = AiVioletLight,
    tertiary = LiveEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = LiveEmeraldContainerDark,
    onTertiaryContainer = LiveEmeraldLight,
    error = SignalCrimson,
    onError = Color(0xFFFFFFFF),
    errorContainer = SignalCrimsonContainerDark,
    onErrorContainer = SignalCrimsonLight,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurfaceLow,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SlateSurfaceHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant,
)

private val TeleMarketLightColorScheme = lightColorScheme(
    primary = TeleCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EFFF),
    onPrimaryContainer = Color(0xFF002B42),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF047857),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = CloudBg,
    onBackground = TextPrimaryLight,
    surface = CloudSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = CloudSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    outline = CloudOutline,
    outlineVariant = Color(0xFFDDE8F0),
)

val TeleMarketShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TeleMarketTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) TeleMarketDarkColorScheme else TeleMarketLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TeleMarketTypography,
        shapes = TeleMarketShapes,
        content = content,
    )
}
