package com.presensiku.app.ui

import com.presensiku.app.domain.AppSettings
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.MonthSummary
import java.time.YearMonth

/**
 * Keadaan layar yang diamati UI. [loading] hanya untuk pemuatan awal/resume;
 * [saving] menandai aksi simpan sedang berjalan sehingga tombol bisa dinonaktifkan.
 */
data class AppUiState(
    val loading: Boolean = true,
    val today: AttendanceRecord? = null,
    val currentMonth: YearMonth,
    val monthRecords: List<AttendanceRecord> = emptyList(),
    val summary: MonthSummary = MonthSummary.EMPTY,
    val settings: AppSettings = AppSettings(),
    val saving: Boolean = false,
    val canGoNextMonth: Boolean = false,
)

/** Hasil satu aksi pengguna: berhasil atau tidak, plus pesan awam untuk ditampilkan. */
data class ActionOutcome(
    val success: Boolean,
    val message: String,
)
