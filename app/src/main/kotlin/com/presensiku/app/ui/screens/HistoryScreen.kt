package com.presensiku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import com.presensiku.app.domain.Formatters
import com.presensiku.app.domain.MonthSummary
import com.presensiku.app.ui.AppUiState
import com.presensiku.app.ui.AppViewModel
import com.presensiku.app.ui.components.EmptyState
import com.presensiku.app.ui.components.MetricTile
import com.presensiku.app.ui.components.RecordRow
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import java.time.YearMonth
import kotlinx.coroutines.launch

/**
 * Tab Riwayat: navigasi bulan, ringkasan bulanan 2x2, dan daftar catatan.
 * Mengetuk baris membuka detail catatan di bottom sheet.
 */
@Composable
fun HistoryScreen(
    state: AppUiState,
    clock: AppClock,
    viewModel: AppViewModel,
    showMessage: (String, Boolean) -> Unit,
    onOpenHome: () -> Unit,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val scope = rememberCoroutineScope()
    var selectedId by rememberSaveable { mutableStateOf(-1L) }
    val records = remember(state.monthRecords) { state.monthRecords.sortedByDescending { it.date } }
    val selected = records.firstOrNull { it.id == selectedId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "judul") {
            Text(text = "Riwayat", style = typography.display, color = colors.onSurface)
        }
        item(key = "bulan") {
            MonthNavigator(
                month = state.currentMonth,
                canGoNext = state.canGoNextMonth,
                onPrevious = {
                    scope.launch {
                        val outcome = viewModel.previousMonth()
                        if (!outcome.success) showMessage(outcome.message, false)
                    }
                },
                onNext = {
                    scope.launch {
                        val outcome = viewModel.nextMonth()
                        if (!outcome.success) showMessage(outcome.message, false)
                    }
                },
            )
        }
        item(key = "ringkasan") {
            SummaryGrid(summary = state.summary)
        }
        if (records.isEmpty()) {
            item(key = "kosong") {
                EmptyState(
                    title = "Belum ada catatan di ${Formatters.monthYear(state.currentMonth)}.",
                    message = "Mulai dari Beranda; catatan pertamamu akan muncul di sini.",
                    actionLabel = "Ke Beranda",
                    onAction = onOpenHome,
                )
            }
        } else {
            items(items = records, key = { it.id }) { record ->
                RecordRow(
                    record = record,
                    zone = clock.zone(),
                    onClick = { selectedId = record.id },
                )
            }
        }
    }

    if (selected != null) {
        RecordDetailSheet(
            record = selected,
            targetHours = state.settings.targetHours,
            clock = clock,
            saving = state.saving,
            viewModel = viewModel,
            showMessage = showMessage,
            onDismiss = { selectedId = -1L },
        )
    }
}

@Composable
private fun MonthNavigator(
    month: YearMonth,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = presensiColors()
    val typography = localTypography()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Bulan sebelumnya",
            )
        }
        Text(text = Formatters.monthYear(month), style = typography.title, color = colors.onSurface)
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Bulan berikutnya",
            )
        }
    }
}

@Composable
private fun SummaryGrid(summary: MonthSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "Hadir",
                value = "${summary.presentDays} hari",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Izin",
                value = "${summary.leaveDays} hari",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "Sakit",
                value = "${summary.sickDays} hari",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Total jam",
                value = Formatters.duration(summary.totalWorkMillis),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
