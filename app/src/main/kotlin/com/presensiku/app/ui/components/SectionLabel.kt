package com.presensiku.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors

/** Label bagian huruf besar (gaya micro) dengan warna teks sekunder. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = localTypography().micro,
        color = presensiColors().onSurfaceVariant,
    )
}
