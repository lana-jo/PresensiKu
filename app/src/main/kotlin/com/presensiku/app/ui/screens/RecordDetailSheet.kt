package com.presensiku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.presensiku.app.core.AppClock
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.domain.Formatters
import com.presensiku.app.ui.AppViewModel
import com.presensiku.app.ui.components.ConfirmDialog
import com.presensiku.app.ui.components.PrimaryButton
import com.presensiku.app.ui.components.StampBadge
import com.presensiku.app.ui.components.StampTone
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes
import kotlinx.coroutines.launch

/**
 * Bottom sheet detail catatan presensi: menampilkan tanggal, status, jam,
 * durasi, dan catatan, serta tombol untuk ubah catatan, koreksi jam, atau hapus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDetailSheet(
    record: AttendanceRecord,
    targetHours: Int,
    clock: AppClock,
    saving: Boolean,
    viewModel: AppViewModel,
    showMessage: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val scope = rememberCoroutineScope()

    var showNoteDialog by remember { mutableStateOf(false) }
    var showTimesDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val dateObj = Formatters.parseIsoDate(record.date)
    val dateString = Formatters.longDate(dateObj)
    val zone = clock.zone()

    val tone = when (record.type) {
        AttendanceType.HADIR -> if (record.checkOutAt != null) StampTone.DONE else StampTone.WORK
        AttendanceType.IZIN -> StampTone.LEAVE
        AttendanceType.SAKIT -> StampTone.SICK
    }
    val badgeLabel = when (record.type) {
        AttendanceType.HADIR -> if (record.checkOutAt != null) "SELESAI" else "SEDANG BEKERJA"
        AttendanceType.IZIN -> "IZIN"
        AttendanceType.SAKIT -> "SAKIT"
    }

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = dateString, style = typography.title, color = colors.onSurface)
                    StampBadge(text = badgeLabel, tone = tone)
                }
            }

            if (record.type == AttendanceType.HADIR) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val inText = record.checkInAt?.let { Formatters.timeOfDay(it, zone) } ?: "--:--"
                    val outText = record.checkOutAt?.let { Formatters.timeOfDay(it, zone) } ?: "Belum pulang"
                    Text(text = "Jam masuk: $inText", style = typography.bodyMedium, color = colors.onSurface)
                    Text(text = "Jam pulang: $outText", style = typography.bodyMedium, color = colors.onSurface)
                    val dur = record.durationMillis
                    if (dur != null) {
                        Text(text = "Durasi kerja: ${Formatters.duration(dur)}", style = typography.bodyMedium, color = colors.onSurface)
                    }
                }
            }

            val note = record.note
            if (note.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "Catatan", style = typography.small, color = colors.onSurfaceVariant)
                    Text(text = note, style = typography.body, color = colors.onSurface)
                }
            }

            if (record.latitude != null && record.longitude != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "Koordinat GPS", style = typography.small, color = colors.onSurfaceVariant)
                    Text(
                        text = String.format(java.util.Locale.US, "%.4f, %.4f", record.latitude, record.longitude),
                        style = typography.body,
                        color = colors.onSurface,
                    )
                }
            }

            // Tombol Aksi
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PrimaryButton(
                    text = "Ubah catatan",
                    onClick = { showNoteDialog = true },
                    enabled = !saving,
                )
                if (record.type == AttendanceType.HADIR) {
                    OutlinedButton(
                        onClick = { showTimesDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                    ) {
                        Text(text = "Koreksi jam", style = typography.button, color = colors.primary)
                    }
                }
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    enabled = !saving,
                ) {
                    Text(text = "Hapus catatan", style = typography.button, color = colors.error)
                }
            }
        }
    }

    if (showNoteDialog) {
        NoteDialog(
            record = record,
            onDismiss = { showNoteDialog = false },
            onSave = { newNote ->
                scope.launch {
                    val outcome = viewModel.updateNote(record.id, newNote)
                    if (outcome.success) {
                        showNoteDialog = false
                        onDismiss()
                        showMessage(outcome.message, true)
                    } else {
                        showMessage(outcome.message, false)
                    }
                }
            },
        )
    }

    if (showTimesDialog) {
        EditTimesDialog(
            record = record,
            clock = clock,
            onDismiss = { showTimesDialog = false },
            onSave = { inMillis, outMillis ->
                scope.launch {
                    val outcome = viewModel.correctTimes(record.id, inMillis, outMillis)
                    if (outcome.success) {
                        showTimesDialog = false
                        onDismiss()
                        showMessage(outcome.message, true)
                    } else {
                        showMessage(outcome.message, false)
                    }
                }
            },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Hapus catatan ini?",
            message = "Catatan presensi tanggal $dateString akan dihapus permanen dari perangkat ini.",
            confirmLabel = "Hapus",
            dismissLabel = "Batal",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    val outcome = viewModel.deleteRecord(record.id)
                    if (outcome.success) {
                        onDismiss()
                        showMessage(outcome.message, true)
                    } else {
                        showMessage(outcome.message, false)
                    }
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
