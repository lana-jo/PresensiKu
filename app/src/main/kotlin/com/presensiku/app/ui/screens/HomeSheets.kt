package com.presensiku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.presensiku.app.domain.AttendanceRules
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.ui.AppViewModel
import com.presensiku.app.ui.components.FieldHint
import com.presensiku.app.ui.components.FormField
import com.presensiku.app.ui.components.PrimaryButton
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes
import kotlinx.coroutines.launch

/**
 * Sheet penandaan izin atau sakit: catatan opsional (satu baris, karakter
 * kontrol dibuang, maks 140 karakter saat mengetik/menempel) dan tombol simpan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LeaveSheet(
    type: AttendanceType,
    saving: Boolean,
    viewModel: AppViewModel,
    showMessage: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = presensiColors()
    val typography = localTypography()
    var note by rememberSaveable { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }
    val isLeave = type == AttendanceType.IZIN
    val title = if (isLeave) "Tandai Izin" else "Tandai Sakit"
    val saveLabel = if (isLeave) "Simpan catatan izin" else "Simpan catatan sakit"

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = presensiShapes().sheet,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = title, style = typography.title, color = colors.onSurface)
            Text(
                text = "Tulis catatan singkat bila perlu. Catatan ini hanya tersimpan di perangkatmu.",
                style = typography.body,
                color = colors.onSurfaceVariant,
            )
            FormField(
                value = note,
                onValueChange = { raw ->
                    note = raw.filterNot { it.isISOControl() }.take(AttendanceRules.MAX_NOTE_LENGTH)
                    inlineError = null
                },
                label = "Catatan (opsional)",
                supportingText = {
                    val error = inlineError
                    if (error != null) {
                        FieldHint(text = error, isError = true)
                    } else {
                        FieldHint(text = "${note.length}/${AttendanceRules.MAX_NOTE_LENGTH}")
                    }
                },
                isError = inlineError != null,
            )
            PrimaryButton(
                text = saveLabel,
                onClick = {
                    scope.launch {
                        val outcome = viewModel.markLeave(type, note)
                        if (outcome.success) {
                            onDismiss()
                            showMessage(outcome.message, true)
                        } else {
                            inlineError = outcome.message
                            showMessage(outcome.message, false)
                        }
                    }
                },
                enabled = !saving,
                loading = saving,
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(text = "Batal", style = typography.button)
            }
        }
    }
}
