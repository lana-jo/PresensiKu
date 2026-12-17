package com.presensiku.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors

/**
 * Keadaan kosong yang mengarahkan ke aksi berikutnya: judul singkat,
 * penjelasan, dan satu tombol tujuan.
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = presensiColors()
    val typography = localTypography()
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = typography.title,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = typography.body,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        SecondaryButton(
            text = actionLabel,
            onClick = onAction,
            modifier = Modifier.padding(top = 12.dp).widthIn(max = 280.dp),
        )
    }
}
