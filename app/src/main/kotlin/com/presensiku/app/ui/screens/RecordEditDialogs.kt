package com.presensiku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.presensiku.app.core.AppClock
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.AttendanceRules
import com.presensiku.app.domain.Formatters
import com.presensiku.app.ui.components.FieldHint
import com.presensiku.app.ui.components.FormField
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes
import java.time.LocalTime

/** Dialog pengeditan catatan (note). */
@Composable
internal fun NoteDialog(
    record: AttendanceRecord,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = presensiColors()
    val typography = localTypography()
    var note by rememberSaveable(record.id) { mutableStateOf(record.note) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = presensiShapes().card,
        containerColor = colors.surface,
        title = { Text(text = "Ubah catatan", style = typography.title, color = colors.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField(
                    value = note,
                    onValueChange = { raw ->
                        note = raw.filterNot { it.isISOControl() }.take(AttendanceRules.MAX_NOTE_LENGTH)
                        inlineError = null
                    },
                    label = "Catatan",
                    supportingText = {
                        val err = inlineError
                        if (err != null) {
                            FieldHint(text = err, isError = true)
                        } else {
                            FieldHint(text = "${note.length}/${AttendanceRules.MAX_NOTE_LENGTH}")
                        }
                    },
                    isError = inlineError != null,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(note) }) {
                Text(text = "Simpan", style = typography.button, color = colors.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", style = typography.button, color = colors.onSurfaceVariant)
            }
        },
    )
}

/** Dialog koreksi jam masuk dan jam pulang untuk catatan HADIR. */
@Composable
internal fun EditTimesDialog(
    record: AttendanceRecord,
    clock: AppClock,
    onDismiss: () -> Unit,
    onSave: (Long?, Long?) -> Unit,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val zone = clock.zone()
    val dateObj = Formatters.parseIsoDate(record.date)

    val initialIn = record.checkInAt?.let { Formatters.localTime(it, zone) } ?: LocalTime.of(8, 0)
    val initialOut = record.checkOutAt?.let { Formatters.localTime(it, zone) }

    var inHour by rememberSaveable { mutableStateOf(initialIn.hour) }
    var inMin by rememberSaveable { mutableStateOf(initialIn.minute) }

    var hasCheckOut by rememberSaveable { mutableStateOf(initialOut != null) }
    var outHour by rememberSaveable { mutableStateOf(initialOut?.hour ?: 17) }
    var outMin by rememberSaveable { mutableStateOf(initialOut?.minute ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = presensiShapes().card,
        containerColor = colors.surface,
        title = { Text(text = "Koreksi jam presensi", style = typography.title, color = colors.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Jam Masuk
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Jam Masuk", style = typography.section, color = colors.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FormField(
                            value = inHour.toString().padStart(2, '0'),
                            onValueChange = { raw ->
                                val h = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                                inHour = h.coerceIn(0, 23)
                            },
                            label = "Jam",
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        FormField(
                            value = inMin.toString().padStart(2, '0'),
                            onValueChange = { raw ->
                                val m = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                                inMin = m.coerceIn(0, 59)
                            },
                            label = "Menit",
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }

                // Jam Pulang
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "Jam Pulang", style = typography.section, color = colors.onSurface)
                        TextButton(onClick = { hasCheckOut = !hasCheckOut }) {
                            Text(
                                text = if (hasCheckOut) "Kosongkan" else "Isi jam pulang",
                                style = typography.small,
                                color = colors.primary,
                            )
                        }
                    }
                    if (hasCheckOut) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormField(
                                value = outHour.toString().padStart(2, '0'),
                                onValueChange = { raw ->
                                    val h = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                                    outHour = h.coerceIn(0, 23)
                                },
                                label = "Jam",
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            FormField(
                                value = outMin.toString().padStart(2, '0'),
                                onValueChange = { raw ->
                                    val m = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                                    outMin = m.coerceIn(0, 59)
                                },
                                label = "Menit",
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                    } else {
                        Text(
                            text = "Belum pulang (jam pulang dikosongkan)",
                            style = typography.body,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val inEpoch = Formatters.combine(dateObj, inHour, inMin, zone)
                    val outEpoch = if (hasCheckOut) Formatters.combine(dateObj, outHour, outMin, zone) else null
                    onSave(inEpoch, outEpoch)
                },
            ) {
                Text(text = "Simpan", style = typography.button, color = colors.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", style = typography.button, color = colors.onSurfaceVariant)
            }
        },
    )
}
