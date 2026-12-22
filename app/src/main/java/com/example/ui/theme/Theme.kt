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
data class StudioExtraColors(
    val caution: Color,
    val cautionContainer: Color,
)

val LocalStudioExtraColors = staticCompositionLocalOf {
    StudioExtraColors(
        caution = AmberCautionLight,
        cautionContainer = AmberCautionContainerLight,
    )
}

private val StudioDarkColorScheme = darkColorScheme(
    primary = SignalCoralDark,
    onPrimary = SignalCoralOnDark,
    primaryContainer = SignalCoralDarkContainer,
    onPrimaryContainer = SignalCoralOnContainerDark,
    secondary = OfflineTealDark,
    onSecondary = OfflineTealOnDark,
    secondaryContainer = OfflineTealDarkContainer,
    onSecondaryContainer = OfflineTealOnContainerDark,
    tertiary = SlateBlueDark,
    onTertiary = SlateBlueOnDark,
    tertiaryContainer = SlateBlueDarkContainer,
    onTertiaryContainer = SlateBlueOnContainerDark,
    background = GraphiteBg,
    onBackground = IvoryInk,
    surface = GraphiteBg,
    onSurface = IvoryInk,
    surfaceVariant = GraphiteContainer,
    onSurfaceVariant = IvoryInkMuted,
    surfaceContainerLowest = GraphiteLowest,
    surfaceContainerLow = GraphiteLow,
    surfaceContainer = GraphiteContainer,
    surfaceContainerHigh = GraphiteHigh,
    surfaceContainerHighest = GraphiteHigh,
    outline = GraphiteOutline,
    outlineVariant = GraphiteOutlineVariant,
    error = ErrorCrimsonDark,
    onError = ErrorCrimsonOnDark,
    errorContainer = ErrorCrimsonDarkContainer,
    onErrorContainer = ErrorCrimsonOnContainerDark,
)

private val StudioLightColorScheme = lightColorScheme(
    primary = SignalCoralLight,
    onPrimary = StudioPaperLowest,
    primaryContainer = SignalCoralLightContainer,
    onPrimaryContainer = SignalCoralOnContainerLight,
    secondary = OfflineTealLight,
    onSecondary = StudioPaperLowest,
    secondaryContainer = OfflineTealLightContainer,
    onSecondaryContainer = OfflineTealOnContainerLight,
    tertiary = SlateBlueLight,
    onTertiary = StudioPaperLowest,
    tertiaryContainer = SlateBlueLightContainer,
    onTertiaryContainer = SlateBlueOnContainerLight,
    background = StudioPaper,
    onBackground = StudioInk,
    surface = StudioPaper,
    onSurface = StudioInk,
    surfaceVariant = StudioPaperContainer,
    onSurfaceVariant = StudioInkMuted,
    surfaceContainerLowest = StudioPaperLowest,
    surfaceContainerLow = StudioPaperLow,
    surfaceContainer = StudioPaperContainer,
    surfaceContainerHigh = StudioPaperHigh,
    surfaceContainerHighest = StudioPaperHigh,
    outline = StudioOutlineLight,
    outlineVariant = StudioOutlineVariantLight,
    error = ErrorCrimsonLight,
    onError = StudioPaperLowest,
    errorContainer = ErrorCrimsonLightContainer,
    onErrorContainer = ErrorCrimsonOnContainerLight,
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SttLokalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    val extraColors = if (darkTheme) {
        StudioExtraColors(
            caution = AmberCautionDark,
            cautionContainer = AmberCautionContainerDark,
        )
    } else {
        StudioExtraColors(
            caution = AmberCautionLight,
            cautionContainer = AmberCautionContainerLight,
        )
    }

    CompositionLocalProvider(LocalStudioExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = StudioShapes,
            content = content,
        )
    }
}
