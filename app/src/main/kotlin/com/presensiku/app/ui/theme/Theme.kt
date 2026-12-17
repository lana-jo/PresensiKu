package com.presensiku.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Sudut "Kartu Absen": kartu 20, hero 26, sheet atas 30, tombol pill, field 16. */
@Immutable
data class PresensiShapes(
    val card: RoundedCornerShape = RoundedCornerShape(20.dp),
    val hero: RoundedCornerShape = RoundedCornerShape(26.dp),
    val sheet: RoundedCornerShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    val button: RoundedCornerShape = RoundedCornerShape(999.dp),
    val field: RoundedCornerShape = RoundedCornerShape(16.dp),
)

/** Bentuk aktif; disediakan oleh [PresensiTheme]. */
val LocalPresensiShapes = staticCompositionLocalOf { PresensiShapes() }

/** Warna token aktif. */
@Composable
fun presensiColors(): PresensiColors = LocalPresensiColors.current

/** Tipografi token aktif. */
@Composable
fun localTypography(): PresensiTypography = LocalPresensiTypography.current

/** Bentuk token aktif. */
@Composable
fun presensiShapes(): PresensiShapes = LocalPresensiShapes.current

/**
 * Tema Material 3 PresensiKu: memetakan palet "Kartu Absen" ke ColorScheme,
 * tipografi Plus Jakarta Sans, dan bentuk kustom.
 */
@Composable
fun PresensiTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val tokens = if (darkTheme) DarkColors else LightColors
    val colorScheme = if (darkTheme) darkScheme(tokens) else lightScheme(tokens)
    val shapes = PresensiShapes()
    CompositionLocalProvider(
        LocalPresensiColors provides tokens,
        LocalPresensiTypography provides DefaultPresensiTypography,
        LocalPresensiShapes provides shapes,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = materialTypography(DefaultPresensiTypography),
            shapes = materialShapes(shapes),
            content = content,
        )
    }
}

private fun materialTypography(t: PresensiTypography): Typography = Typography(
    displayLarge = t.displayClock,
    displayMedium = t.display,
    displaySmall = t.display,
    headlineLarge = t.display,
    headlineMedium = t.title,
    headlineSmall = t.title,
    titleLarge = t.title,
    titleMedium = t.section,
    titleSmall = t.section,
    bodyLarge = t.body,
    bodyMedium = t.body,
    bodySmall = t.small,
    labelLarge = t.button,
    labelMedium = t.bodyMedium,
    labelSmall = t.micro,
)

private fun materialShapes(s: PresensiShapes): Shapes = Shapes(
    extraSmall = s.field,
    small = s.card,
    medium = s.card,
    large = s.hero,
    extraLarge = s.hero,
)

@Suppress("DEPRECATION")
private fun lightScheme(c: PresensiColors): ColorScheme = lightColorScheme(
    primary = c.primary,
    onPrimary = c.onPrimary,
    primaryContainer = c.primaryContainer,
    onPrimaryContainer = c.onPrimaryContainer,
    inversePrimary = DarkColors.primary,
    secondary = c.accent,
    onSecondary = c.onAccent,
    secondaryContainer = c.accentContainer,
    onSecondaryContainer = c.onAccentContainer,
    tertiary = c.success,
    onTertiary = c.onSuccess,
    tertiaryContainer = c.successContainer,
    onTertiaryContainer = c.onSuccessContainer,
    background = c.background,
    onBackground = c.onBackground,
    surface = c.surface,
    onSurface = c.onSurface,
    surfaceVariant = c.surfaceVariant,
    onSurfaceVariant = c.onSurfaceVariant,
    surfaceTint = c.primary,
    inverseSurface = c.onSurface,
    inverseOnSurface = c.surface,
    error = c.error,
    onError = c.onError,
    errorContainer = c.errorContainer,
    onErrorContainer = c.onErrorContainer,
    outline = c.outline,
    outlineVariant = c.outlineVariant,
    scrim = Color.Black,
    surfaceBright = c.surface,
    surfaceContainer = c.surfaceVariant,
    surfaceContainerHigh = c.surfaceVariant,
    surfaceContainerHighest = c.surfaceVariant,
    surfaceContainerLow = c.surface,
    surfaceContainerLowest = c.surface,
    surfaceDim = c.surfaceVariant,
    primaryFixed = c.primaryContainer,
    primaryFixedDim = c.primary,
    onPrimaryFixed = c.onPrimaryContainer,
    onPrimaryFixedVariant = c.onPrimaryContainer,
    secondaryFixed = c.accentContainer,
    secondaryFixedDim = c.accent,
    onSecondaryFixed = c.onAccentContainer,
    onSecondaryFixedVariant = c.onAccentContainer,
    tertiaryFixed = c.successContainer,
    tertiaryFixedDim = c.success,
    onTertiaryFixed = c.onSuccessContainer,
    onTertiaryFixedVariant = c.onSuccessContainer,
)

@Suppress("DEPRECATION")
private fun darkScheme(c: PresensiColors): ColorScheme = darkColorScheme(
    primary = c.primary,
    onPrimary = c.onPrimary,
    primaryContainer = c.primaryContainer,
    onPrimaryContainer = c.onPrimaryContainer,
    inversePrimary = LightColors.primary,
    secondary = c.accent,
    onSecondary = c.onAccent,
    secondaryContainer = c.accentContainer,
    onSecondaryContainer = c.onAccentContainer,
    tertiary = c.success,
    onTertiary = c.onSuccess,
    tertiaryContainer = c.successContainer,
    onTertiaryContainer = c.onSuccessContainer,
    background = c.background,
    onBackground = c.onBackground,
    surface = c.surface,
    onSurface = c.onSurface,
    surfaceVariant = c.surfaceVariant,
    onSurfaceVariant = c.onSurfaceVariant,
    surfaceTint = c.primary,
    inverseSurface = c.onSurface,
    inverseOnSurface = c.surface,
    error = c.error,
    onError = c.onError,
    errorContainer = c.errorContainer,
    onErrorContainer = c.onErrorContainer,
    outline = c.outline,
    outlineVariant = c.outlineVariant,
    scrim = Color.Black,
    surfaceBright = c.surface,
    surfaceContainer = c.surfaceVariant,
    surfaceContainerHigh = c.surfaceVariant,
    surfaceContainerHighest = c.surfaceVariant,
    surfaceContainerLow = c.surface,
    surfaceContainerLowest = c.surface,
    surfaceDim = c.surfaceVariant,
    primaryFixed = c.primaryContainer,
    primaryFixedDim = c.primary,
    onPrimaryFixed = c.onPrimaryContainer,
    onPrimaryFixedVariant = c.onPrimaryContainer,
    secondaryFixed = c.accentContainer,
    secondaryFixedDim = c.accent,
    onSecondaryFixed = c.onAccentContainer,
    onSecondaryFixedVariant = c.onAccentContainer,
    tertiaryFixed = c.successContainer,
    tertiaryFixedDim = c.success,
    onTertiaryFixed = c.onSuccessContainer,
    onTertiaryFixedVariant = c.onSuccessContainer,
)
