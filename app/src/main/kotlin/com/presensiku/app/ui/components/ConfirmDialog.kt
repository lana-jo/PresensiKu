package com.presensiku.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes

/**
 * Dialog konfirmasi dua pilihan. [destructive] mewarnai tombol konfirmasi
 * dengan token error untuk aksi hapus. [errorText] tampil di dalam dialog
 * sehingga dialog tetap terbuka saat aksi gagal.
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    errorText: String? = null,
) {
    val colors = presensiColors()
    val typography = localTypography()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = typography.title, color = colors.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = message, style = typography.body, color = colors.onSurfaceVariant)
                errorText?.let { error ->
                    Text(text = error, style = typography.small, color = colors.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (destructive) colors.error else colors.primary,
                ),
            ) {
                Text(text = confirmLabel, style = typography.button)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurfaceVariant),
            ) {
                Text(text = dismissLabel, style = typography.button)
            }
        },
        shape = presensiShapes().card,
        containerColor = colors.surface,
    )
}
