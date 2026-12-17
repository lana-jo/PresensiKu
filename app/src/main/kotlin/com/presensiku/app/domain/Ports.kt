package com.presensiku.app.domain

import com.presensiku.app.core.AppResult
import java.time.YearMonth

/** Pilihan tema tampilan. */
enum class ThemeMode(val storageValue: String, val label: String) {
    SYSTEM("system", "Ikut sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap"),
    ;

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

/** Pengaturan aplikasi yang tersimpan. */
data class AppSettings(
    val name: String = "",
    val targetHours: Int = DEFAULT_TARGET_HOURS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    companion object {
        const val DEFAULT_TARGET_HOURS = 8
    }
}

/** Kontrak operasi catatan presensi (validasi + penyimpanan). */
interface AttendanceRepository {
    suspend fun recordForDate(isoDate: String): AppResult<AttendanceRecord?>
    suspend fun recordsForMonth(yearMonth: YearMonth): AppResult<List<AttendanceRecord>>
    suspend fun checkIn(): AppResult<AttendanceRecord>
    suspend fun checkOut(): AppResult<AttendanceRecord>
    suspend fun markLeave(type: AttendanceType, note: String): AppResult<AttendanceRecord>
    suspend fun updateNote(recordId: Long, note: String): AppResult<AttendanceRecord>
    suspend fun correctTimes(
        recordId: Long,
        checkInAt: Long?,
        checkOutAt: Long?,
    ): AppResult<AttendanceRecord>

    suspend fun deleteRecord(recordId: Long): AppResult<Unit>
    suspend fun clearAll(): AppResult<Unit>
}

/** Kontrak operasi pengaturan aplikasi. */
interface SettingsRepository {
    suspend fun load(): AppResult<AppSettings>
    suspend fun setName(rawName: String): AppResult<String>
    suspend fun setTargetHours(rawHours: Int): AppResult<Int>
    suspend fun setThemeMode(mode: ThemeMode): AppResult<Unit>
}
