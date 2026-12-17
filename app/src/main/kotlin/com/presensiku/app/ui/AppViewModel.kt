package com.presensiku.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppResult
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.domain.AppSettings
import com.presensiku.app.domain.AttendanceRepository
import com.presensiku.app.domain.AttendanceRules
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.domain.Formatters
import com.presensiku.app.domain.MonthSummary
import com.presensiku.app.domain.SettingsRepository
import com.presensiku.app.domain.ThemeMode
import com.presensiku.app.core.*
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * ViewModel tunggal untuk Beranda, Riwayat, dan Pengaturan.
 * Semua aksi mengembalikan [ActionOutcome] berisi pesan awam; kegagalan
 * tidak pernah membocorkan detail internal (R86).
 */
class AppViewModel(
    private val attendance: AttendanceRepository,
    private val settings: SettingsRepository,
    private val clock: AppClock,
) : ViewModel() {
    private val _state = MutableStateFlow(AppUiState(currentMonth = YearMonth.from(clock.nowDate())))
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val loadMutex = Mutex()
    private var loadedOnce = false

    init {
        viewModelScope.launch { refresh() }
    }

    /**
     * Muat ulang data hari ini, bulan yang tampil, dan pengaturan.
     * Pemuatan pertama menampilkan state loading; panggilan beruntun
     * diantrekan agar tidak saling menimpa.
     */
    suspend fun refresh(): ActionOutcome {
        if (_state.value.saving) return OK_OUTCOME
        val error = loadMutex.withLock {
            val showLoading = !loadedOnce
            loadAll(showLoading).also { loadedOnce = true }
        }
        return error?.let { ActionOutcome(success = false, message = it.userMessage) } ?: OK_OUTCOME
    }

    /** Pindah ke bulan sebelumnya lalu muat catatannya. */
    suspend fun previousMonth(): ActionOutcome = switchMonth { it.minusMonths(1) }

    /** Pindah ke bulan berikutnya bila belum melewati bulan berjalan. */
    suspend fun nextMonth(): ActionOutcome = switchMonth { current ->
        if (current < YearMonth.from(clock.nowDate())) current.plusMonths(1) else null
    }

    /** Catat absen masuk hari ini. */
    suspend fun checkIn(): ActionOutcome = runSaving(
        block = { attendance.checkIn() },
        successMessage = { record ->
            record.checkInAt?.let { "Absen masuk tercatat pukul ${Formatters.timeOfDay(it, clock.zone())}." }
                ?: "Absen masuk tercatat."
        },
    )

    /** Catat absen pulang hari ini. */
    suspend fun checkOut(): ActionOutcome = runSaving(
        block = { attendance.checkOut() },
        successMessage = { record ->
            "Absen pulang tercatat. Total kerja ${Formatters.duration(record.durationMillis ?: 0L)}."
        },
    )

    /** Tandai hari ini izin atau sakit beserta catatan opsional. */
    suspend fun markLeave(type: AttendanceType, note: String): ActionOutcome = runSaving(
        block = { attendance.markLeave(type, note) },
        successMessage = {
            if (type == AttendanceType.IZIN) "Catatan izin tersimpan." else "Catatan sakit tersimpan."
        },
    )

    /** Ganti catatan pada satu catatan presensi. */
    suspend fun updateNote(id: Long, note: String): ActionOutcome = runSaving(
        block = { attendance.updateNote(id, note) },
        successMessage = { "Catatan tersimpan." },
    )

    /** Koreksi jam masuk dan/atau jam pulang satu catatan hadir. */
    suspend fun correctTimes(id: Long, checkInAt: Long?, checkOutAt: Long?): ActionOutcome = runSaving(
        block = { attendance.correctTimes(id, checkInAt, checkOutAt) },
        successMessage = { "Jam presensi diperbarui." },
    )

    /** Hapus satu catatan presensi. */
    suspend fun deleteRecord(id: Long): ActionOutcome = runSaving(
        block = { attendance.deleteRecord(id) },
        successMessage = { "Catatan dihapus." },
    )

    /** Hapus semua catatan dan pengaturan, lalu kembali ke bulan berjalan. */
    suspend fun clearAllData(): ActionOutcome = runSaving(
        block = {
            val result = attendance.clearAll()
            if (result is AppResult.Ok) {
                _state.update { previous ->
                    previous.copy(
                        currentMonth = YearMonth.from(clock.nowDate()),
                        monthRecords = emptyList(),
                        summary = MonthSummary.EMPTY,
                        today = null,
                        settings = AppSettings(),
                    )
                }
            }
            result
        },
        successMessage = { "Semua data sudah dihapus." },
    )

    /** Simpan nama panggilan; nama kosong berarti menghapus sapaan. */
    suspend fun saveName(rawName: String): ActionOutcome = runSaving(
        block = { settings.setName(rawName) },
        successMessage = { savedName ->
            if (savedName.isBlank()) "Nama panggilan dihapus." else "Nama tersimpan."
        },
    )

    /** Simpan target jam kerja harian (1 sampai 16 jam). */
    suspend fun saveTargetHours(rawHours: Int): ActionOutcome = runSaving(
        block = { settings.setTargetHours(rawHours) },
        successMessage = { "Target jam kerja tersimpan." },
    )

    /** Ganti tema tampilan; UI tidak menampilkan snackbar saat sukses. */
    suspend fun setTheme(mode: ThemeMode): ActionOutcome = runSaving(
        block = { settings.setThemeMode(mode) },
        successMessage = { "Tampilan diperbarui." },
    )

    private suspend fun switchMonth(next: (YearMonth) -> YearMonth?): ActionOutcome {
        if (_state.value.saving) return BUSY_OUTCOME
        return loadMutex.withLock {
            val target = next(_state.value.currentMonth) ?: return@withLock OK_OUTCOME
            when (val result = attendance.recordsForMonth(target)) {
                is AppResult.Ok -> {
                    val records = result.value
                    _state.update { previous ->
                        previous.copy(
                            currentMonth = target,
                            monthRecords = records,
                            summary = AttendanceRules.summarize(records),
                            canGoNextMonth = target < YearMonth.from(clock.nowDate()),
                        )
                    }
                    OK_OUTCOME
                }
                is AppResult.Fail -> ActionOutcome(success = false, message = result.error.userMessage)
            }
        }
    }

    /**
     * Muat hari ini, catatan bulan aktif, dan pengaturan. Bagian yang gagal
     * mempertahankan nilai sebelumnya; kode error pertama dikembalikan.
     */
    private suspend fun loadAll(showLoading: Boolean): ErrorCode? {
        if (showLoading) _state.update { it.copy(loading = true) }
        try {
            val month = _state.value.currentMonth
            val todayResult = attendance.recordForDate(Formatters.isoDate(clock.nowDate()))
            val recordsResult = attendance.recordsForMonth(month)
            val settingsResult = settings.load()
            val records = recordsResult.valueOrNull()
            val error = firstError(todayResult, recordsResult, settingsResult)
            _state.update { previous ->
                val sameMonth = previous.currentMonth == month
                previous.copy(
                    loading = false,
                    today = if (todayResult is AppResult.Fail) previous.today else todayResult.valueOrNull(),
                    monthRecords = if (records != null && sameMonth) records else previous.monthRecords,
                    summary = if (records != null && sameMonth) {
                        AttendanceRules.summarize(records)
                    } else {
                        previous.summary
                    },
                    settings = settingsResult.valueOrNull() ?: previous.settings,
                    canGoNextMonth = previous.currentMonth < YearMonth.from(clock.nowDate()),
                )
            }
            return error
        } finally {
            if (_state.value.loading) _state.update { it.copy(loading = false) }
        }
    }

    /**
     * Jalankan mutasi sambil menandai [AppUiState.saving], lalu muat ulang
     * state setelah sukses. Mengembalikan pesan sukses atau pesan awam error.
     */
    private suspend fun <T> runSaving(
        block: suspend () -> AppResult<T>,
        successMessage: (T) -> String,
    ): ActionOutcome {
        if (_state.value.saving) return BUSY_OUTCOME
        _state.update { it.copy(saving = true) }
        return try {
            when (val result = block()) {
                is AppResult.Ok -> {
                    val reloadError = loadMutex.withLock { loadAll(showLoading = false) }
                    if (reloadError == null) {
                        ActionOutcome(success = true, message = successMessage(result.value))
                    } else {
                        ActionOutcome(success = false, message = reloadError.userMessage)
                    }
                }
                is AppResult.Fail -> ActionOutcome(success = false, message = result.error.userMessage)
            }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    private fun firstError(vararg results: AppResult<*>): ErrorCode? =
        results.firstNotNullOfOrNull { (it as? AppResult.Fail)?.error }

    private companion object {
        val OK_OUTCOME = ActionOutcome(success = true, message = "")
        val BUSY_OUTCOME = ActionOutcome(
            success = false,
            message = "Tunggu sebentar, perubahan sebelumnya masih diproses.",
        )
    }
}
