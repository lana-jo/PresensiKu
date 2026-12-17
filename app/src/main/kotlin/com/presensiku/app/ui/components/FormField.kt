package com.presensiku.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes

/**
 * Isian teks bergaya "Kartu Absen": OutlinedTextField sudut 16dp, border outline,
 * satu baris. Validasi panjang dilakukan preventif di pemanggil saat mengetik
 * atau menempel. [supportingText] diisi [FieldHint] untuk petunjuk atau error.
 */
@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val colors = presensiColors()
    val typography = localTypography()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = label, style = typography.small) },
        supportingText = supportingText,
        isError = isError,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        shape = presensiShapes().field,
        textStyle = typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            errorTextColor = colors.onSurface,
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            cursorColor = colors.primary,
            errorCursorColor = colors.error,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline,
            errorBorderColor = colors.error,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.onSurfaceVariant,
            errorLabelColor = colors.error,
            focusedSupportingTextColor = colors.onSurfaceVariant,
            unfocusedSupportingTextColor = colors.onSurfaceVariant,
            errorSupportingTextColor = colors.error,
        ),
    )
}

/** Teks pendukung kecil di bawah isian; memakai warna error bila [isError]. */
@Composable
fun FieldHint(text: String, isError: Boolean = false) {
    val colors = presensiColors()
    Text(
        text = text,
        style = localTypography().small,
        color = if (isError) colors.error else colors.onSurfaceVariant,
    )
}
