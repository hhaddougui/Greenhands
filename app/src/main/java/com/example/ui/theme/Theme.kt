package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BotanicalExtendedColors(
    val pending: Color,
    val pendingContainer: Color,
    val reviewed: Color,
    val reviewedContainer: Color,
    val added: Color,
    val addedContainer: Color,
    val whatsapp: Color,
    val whatsappContainer: Color
)

private val LightBotanicalExtendedColors = BotanicalExtendedColors(
    pending = MarigoldTertiary,
    pendingContainer = MarigoldContainer,
    reviewed = ReviewedTealLight,
    reviewedContainer = ReviewedTealContainerLight,
    added = LeafGreenPrimary,
    addedContainer = SproutContainer,
    whatsapp = WhatsAppGreenLight,
    whatsappContainer = WhatsAppContainerLight
)

private val DarkBotanicalExtendedColors = BotanicalExtendedColors(
    pending = AmberTertiaryDark,
    pendingContainer = AmberContainerDark,
    reviewed = ReviewedTealDark,
    reviewedContainer = ReviewedTealContainerDark,
    added = MossPrimaryDark,
    addedContainer = MossContainerDark,
    whatsapp = WhatsAppGreenDark,
    whatsappContainer = WhatsAppContainerDark
)

val LocalBotanicalColors = staticCompositionLocalOf { LightBotanicalExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LeafGreenPrimary,
    onPrimary = LeafGreenOnPrimary,
    primaryContainer = SproutContainer,
    onPrimaryContainer = OnSproutContainer,
    secondary = SageSecondary,
    onSecondary = OnSageSecondary,
    secondaryContainer = MintSecondaryContainer,
    onSecondaryContainer = OnMintSecondaryContainer,
    tertiary = MarigoldTertiary,
    onTertiary = OnMarigoldTertiary,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = OnMarigoldContainer,
    background = BotanicalCanvasLight,
    onBackground = ForestInkLight,
    surface = BotanicalSurfaceLight,
    onSurface = ForestInkLight,
    surfaceVariant = BotanicalSurfaceVariantLight,
    onSurfaceVariant = ForestMutedInkLight,
    surfaceContainerLowest = BotanicalSurfaceLight,
    surfaceContainerLow = BotanicalSurfaceContainerLowLight,
    surfaceContainer = BotanicalSurfaceVariantLight,
    surfaceContainerHigh = BotanicalSurfaceContainerHighLight,
    outline = BotanicalOutlineLight,
    outlineVariant = BotanicalOutlineVariantLight,
    error = BotanicalErrorLight,
    onError = BotanicalOnErrorLight,
    errorContainer = BotanicalErrorContainerLight,
    onErrorContainer = BotanicalOnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MossPrimaryDark,
    onPrimary = OnMossPrimaryDark,
    primaryContainer = MossContainerDark,
    onPrimaryContainer = OnMossContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = OnSageSecondaryDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = BotanicalCanvasDark,
    onBackground = SoftMintInkDark,
    surface = BotanicalSurfaceDark,
    onSurface = SoftMintInkDark,
    surfaceVariant = BotanicalSurfaceVariantDark,
    onSurfaceVariant = SoftMintMutedInkDark,
    surfaceContainerLowest = BotanicalCanvasDark,
    surfaceContainerLow = BotanicalSurfaceContainerLowDark,
    surfaceContainer = BotanicalSurfaceDark,
    surfaceContainerHigh = BotanicalSurfaceContainerHighDark,
    outline = BotanicalOutlineDark,
    outlineVariant = BotanicalOutlineVariantDark,
    error = BotanicalErrorDark,
    onError = BotanicalOnErrorDark,
    errorContainer = BotanicalErrorContainerDark,
    onErrorContainer = BotanicalOnErrorContainerDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GreenHandsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkBotanicalExtendedColors else LightBotanicalExtendedColors

    CompositionLocalProvider(LocalBotanicalColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
