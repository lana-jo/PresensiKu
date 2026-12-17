package com.presensiku.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Token warna palet "Kartu Absen" (docs/design.md 1.1): kertas hangat,
 * tinta hijau pinus, dan stempel terakota. Nilai kontras sudah diukur di dokumen.
 */
@Immutable
data class PresensiColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val outline: Color,
    val outlineVariant: Color,
)

/** Palet terang. */
val LightColors: PresensiColors = PresensiColors(
    background = Color(0xFFF4EFE6),
    surface = Color(0xFFFFFDF7),
    surfaceVariant = Color(0xFFECE4D4),
    onBackground = Color(0xFF1E2A24),
    onSurface = Color(0xFF1E2A24),
    onSurfaceVariant = Color(0xFF5C6B62),
    primary = Color(0xFF1F5E4B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE7DB),
    onPrimaryContainer = Color(0xFF0B2A20),
    accent = Color(0xFFB4532A),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFF6DED2),
    onAccentContainer = Color(0xFF4A1F0F),
    success = Color(0xFF1F7A4D),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD3EFDC),
    onSuccessContainer = Color(0xFF0A2E1B),
    warning = Color(0xFF8A5A12),
    warningContainer = Color(0xFFF7E7C8),
    onWarningContainer = Color(0xFF3A2606),
    error = Color(0xFFA63D2F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF8DAD5),
    onErrorContainer = Color(0xFF48150E),
    outline = Color(0xFF7C8A81),
    outlineVariant = Color(0xFFD9CEBC),
)

/** Palet gelap. */
val DarkColors: PresensiColors = PresensiColors(
    background = Color(0xFF111714),
    surface = Color(0xFF18211D),
    surfaceVariant = Color(0xFF243029),
    onBackground = Color(0xFFEEF2EC),
    onSurface = Color(0xFFEEF2EC),
    onSurfaceVariant = Color(0xFFA8B8AE),
    primary = Color(0xFF7FD6B4),
    onPrimary = Color(0xFF06251A),
    primaryContainer = Color(0xFF1B3D31),
    onPrimaryContainer = Color(0xFFC9EFDD),
    accent = Color(0xFFF0A07A),
    onAccent = Color(0xFF3A1509),
    accentContainer = Color(0xFF4A2A1C),
    onAccentContainer = Color(0xFFFFE2D3),
    success = Color(0xFF6FD69C),
    onSuccess = Color(0xFF0A2E1B),
    successContainer = Color(0xFF173D2B),
    onSuccessContainer = Color(0xFFC8F3DA),
    warning = Color(0xFFF0C36C),
    warningContainer = Color(0xFF463512),
    onWarningContainer = Color(0xFFFFE7B8),
    error = Color(0xFFF2A196),
    onError = Color(0xFF3A0F08),
    errorContainer = Color(0xFF5A231C),
    onErrorContainer = Color(0xFFFFDAD4),
    outline = Color(0xFF647A6F),
    outlineVariant = Color(0xFF3B4D44),
)

/** Token warna aktif; disediakan oleh [PresensiTheme]. */
val LocalPresensiColors = staticCompositionLocalOf { LightColors }
