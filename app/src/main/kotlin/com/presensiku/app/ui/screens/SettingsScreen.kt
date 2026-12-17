package com.presensiku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.presensiku.app.BuildConfig
import com.presensiku.app.domain.AttendanceRules
import com.presensiku.app.domain.ThemeMode
import com.presensiku.app.ui.AppUiState
import com.presensiku.app.ui.AppViewModel
import com.presensiku.app.ui.components.ConfirmDialog
import com.presensiku.app.ui.components.FieldHint
import com.presensiku.app.ui.components.FormField
import com.presensiku.app.ui.components.PrimaryButton
import com.presensiku.app.ui.components.SectionLabel
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import kotlinx.coroutines.launch

/**
 * Tab Pengaturan: profil (nama panggilan), target jam kerja, pilihan tema,
 * informasi data privat, dan hapus semua data.
 */
@Composable
fun SettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    showMessage: (String, Boolean) -> Unit,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val scope = rememberCoroutineScope()

    var nameDraft by rememberSaveable(state.settings.name) { mutableStateOf(state.settings.name) }
    var nameError by remember { mutableStateOf<String?>(null) }

    var targetDraft by rememberSaveable(state.settings.targetHours) { mutableStateOf(state.settings.targetHours.toString()) }
    var targetError by remember { mutableStateOf<String?>(null) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(text = "Pengaturan", style = typography.display, color = colors.onSurface)

        // Bagian Profil
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = "PROFIL")
            FormField(
                value = nameDraft,
                onValueChange = { raw ->
                    nameDraft = raw.filterNot { it.isISOControl() }.take(AttendanceRules.MAX_NAME_LENGTH)
                    nameError = null
                },
                label = "Nama panggilan",
                supportingText = {
                    val error = nameError
                    if (error != null) {
                        FieldHint(text = error, isError = true)
                    } else {
                        FieldHint(text = "Dipakai untuk sapaan di Beranda (maks 40 karakter).")
                    }
                },
                isError = nameError != null,
            )
            PrimaryButton(
                text = "Simpan nama",
                onClick = {
                    scope.launch {
                        val outcome = viewModel.saveName(nameDraft)
                        if (outcome.success) {
                            showMessage(outcome.message, true)
                        } else {
                            nameError = outcome.message
                            showMessage(outcome.message, false)
                        }
                    }
                },
                enabled = !state.saving && nameDraft != state.settings.name,
                loading = state.saving,
            )
        }

        // Bagian Kerja
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = "TARGET KERJA")
            FormField(
                value = targetDraft,
                onValueChange = { raw ->
                    targetDraft = raw.filter { it.isDigit() }.take(2)
                    targetError = null
                },
                label = "Target jam per hari",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    val error = targetError
                    if (error != null) {
                        FieldHint(text = error, isError = true)
                    } else {
                        FieldHint(text = "Rentang angka 1 sampai 16 jam.")
                    }
                },
                isError = targetError != null,
            )
            PrimaryButton(
                text = "Simpan target",
                onClick = {
                    val hours = targetDraft.toIntOrNull()
                    if (hours == null) {
                        targetError = "Target jam kerja harus angka 1 sampai 16."
                        return@PrimaryButton
                    }
                    scope.launch {
                        val outcome = viewModel.saveTargetHours(hours)
                        if (outcome.success) {
                            showMessage(outcome.message, true)
                        } else {
                            targetError = outcome.message
                            showMessage(outcome.message, false)
                        }
                    }
                },
                enabled = !state.saving && targetDraft.toIntOrNull() != state.settings.targetHours,
                loading = state.saving,
            )
        }

        // Bagian Tampilan
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = "TAMPILAN")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = state.settings.themeMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    scope.launch {
                                        viewModel.setTheme(mode)
                                    }
                                },
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(text = mode.label, style = typography.bodyMedium, color = colors.onSurface)
                    }
                }
            }
        }

        // Bagian Data
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = "DATA & PRIVASI")
            Text(
                text = "Semua catatan presensi tersimpan hanya di perangkat ini dan tidak dikirim ke mana pun. Aplikasi ini tidak meminta izin internet.",
                style = typography.body,
                color = colors.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.saving,
            ) {
                Text(text = "Hapus semua data", style = typography.button, color = colors.error)
            }
        }

        // Bagian Tentang
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionLabel(text = "TENTANG")
            Text(
                text = "PresensiKu versi ${BuildConfig.VERSION_NAME}",
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = "Aplikasi presensi ringan tanpa akun dan tanpa internet.",
                style = typography.small,
                color = colors.onSurfaceVariant,
            )
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Hapus semua data?",
            message = "Semua catatan presensi dan pengaturan akan dihapus permanen dari perangkat ini. Tindakan ini tidak bisa dibatalkan.",
            confirmLabel = "Hapus permanen",
            dismissLabel = "Batal",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    val outcome = viewModel.clearAllData()
                    showMessage(outcome.message, outcome.success)
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
