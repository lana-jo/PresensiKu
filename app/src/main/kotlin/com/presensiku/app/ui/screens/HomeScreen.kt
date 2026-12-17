package com.presensiku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import com.presensiku.app.core.AppClock
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.domain.Formatters
import com.presensiku.app.ui.AppUiState
import com.presensiku.app.ui.AppViewModel
import com.presensiku.app.ui.components.ConfirmDialog
import com.presensiku.app.ui.components.PrimaryButton
import com.presensiku.app.ui.components.SecondaryButton
import com.presensiku.app.ui.components.SectionLabel
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import kotlinx.coroutines.launch

/**
 * Tab Beranda: sapaan, kartu absen hari ini, dan aksi sesuai status.
 * Semua tombol nonaktif selama [AppUiState.saving] mencegah klik ganda.
 */
@Composable
fun HomeScreen(
    state: AppUiState,
    clock: AppClock,
    viewModel: AppViewModel,
    showMessage: (String, Boolean) -> Unit,
    onOpenHistory: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = presensiColors()
    val typography = localTypography()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        scope.launch {
            val outcome = viewModel.checkIn()
            showMessage(outcome.message, outcome.success)
        }
    }
    var leaveTypeName by rememberSaveable { mutableStateOf("") }
    var showCheckOutDialog by remember { mutableStateOf(false) }
    var checkOutError by remember { mutableStateOf<String?>(null) }
    val today = state.today

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionLabel(text = "Kartu Absen")
            Text(
                text = Formatters.longDate(clock.nowDate()),
                style = typography.title,
                color = colors.onSurface,
            )
            Text(
                text = if (state.settings.name.isBlank()) "Halo" else "Halo, ${state.settings.name}",
                style = typography.body,
                color = colors.onSurfaceVariant,
            )
        }

        HeroCard(today = today, targetHours = state.settings.targetHours, clock = clock)

        val record = today
        if (record == null) {
            PrimaryButton(
                text = "Absen Masuk",
                onClick = {
                    val fineGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                    val coarseGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED

                    if (!fineGranted && !coarseGranted) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    } else {
                        scope.launch {
                            val outcome = viewModel.checkIn()
                            showMessage(outcome.message, outcome.success)
                        }
                    }
                },
                enabled = !state.saving,
                loading = state.saving,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(
                    text = "Tandai Izin",
                    onClick = { leaveTypeName = AttendanceType.IZIN.storageValue },
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
                SecondaryButton(
                    text = "Tandai Sakit",
                    onClick = { leaveTypeName = AttendanceType.SAKIT.storageValue },
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
            }
        } else if (record.type == AttendanceType.HADIR && record.checkOutAt == null) {
            PrimaryButton(
                text = "Absen Pulang",
                onClick = {
                    checkOutError = null
                    showCheckOutDialog = true
                },
                enabled = !state.saving,
                loading = state.saving,
            )
        } else if (record.type == AttendanceType.HADIR) {
            Text(
                text = "Presensi hari ini selesai.",
                style = typography.body,
                color = colors.onSurfaceVariant,
            )
            SecondaryButton(text = "Lihat Riwayat", onClick = onOpenHistory)
        } else {
            Text(
                text = "Hari ini tercatat ${record.type.label.lowercase()}.",
                style = typography.body,
                color = colors.onSurfaceVariant,
            )
            SecondaryButton(text = "Lihat di Riwayat", onClick = onOpenHistory)
        }
    }

    if (showCheckOutDialog) {
        val checkInAt = today?.checkInAt
        val workedMillis = if (checkInAt != null) {
            (clock.nowMillis() - checkInAt).coerceAtLeast(0L)
        } else {
            0L
        }
        ConfirmDialog(
            title = "Absen pulang sekarang?",
            message = "Kerja tercatat ${Formatters.duration(workedMillis)}. " +
                "Setelah tersimpan, jam pulang masih bisa dikoreksi lewat Riwayat.",
            confirmLabel = "Ya, absen pulang",
            dismissLabel = "Batal",
            confirmEnabled = !state.saving,
            errorText = checkOutError,
            onConfirm = {
                scope.launch {
                    val outcome = viewModel.checkOut()
                    if (outcome.success) {
                        showCheckOutDialog = false
                        checkOutError = null
                        showMessage(outcome.message, true)
                    } else {
                        checkOutError = outcome.message
                        showMessage(outcome.message, false)
                    }
                }
            },
            onDismiss = {
                showCheckOutDialog = false
                checkOutError = null
            },
        )
    }

    val leaveType = AttendanceType.fromStorage(leaveTypeName)
    if (leaveType != null) {
        LeaveSheet(
            type = leaveType,
            saving = state.saving,
            viewModel = viewModel,
            showMessage = showMessage,
            onDismiss = { leaveTypeName = "" },
        )
    }
}
