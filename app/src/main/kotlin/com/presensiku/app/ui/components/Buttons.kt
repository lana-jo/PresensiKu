package com.presensiku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes

/**
 * Tombol utama pill tinggi 56dp: hijau pinus, teks putih.
 * Saat [loading] tombol nonaktif dan menampilkan "Menyimpan...".
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = presensiColors()
    val typography = localTypography()
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        enabled = enabled && !loading,
        shape = presensiShapes().button,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surfaceVariant,
            disabledContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(
            text = if (loading) "Menyimpan..." else text,
            style = typography.button,
        )
    }
}

/**
 * Tombol sekunder outline pill tinggi 52dp dengan border warna primary.
 * Saat [loading] tombol nonaktif dan menampilkan "Menyimpan...".
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = presensiColors()
    val typography = localTypography()
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled && !loading,
        shape = presensiShapes().button,
        border = BorderStroke(1.dp, if (enabled && !loading) colors.primary else colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = colors.primary,
            disabledContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = if (loading) "Menyimpan..." else text,
            style = typography.button,
        )
    }
}

/**
 * Tombol aksi merusak (hapus) bergaya outline pill 52dp dengan warna error.
 * Nonaktif saat [enabled] false tanpa mengubah label.
 */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = presensiColors()
    val typography = localTypography()
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled,
        shape = presensiShapes().button,
        border = BorderStroke(1.dp, if (enabled) colors.error else colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = colors.error,
            disabledContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(text = text, style = typography.button)
    }
}
