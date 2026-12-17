package com.presensiku.app.domain

/** Jenis catatan presensi harian. */
enum class AttendanceType(val storageValue: String, val label: String) {
    HADIR("HADIR", "Hadir"),
    IZIN("IZIN", "Izin"),
    SAKIT("SAKIT", "Sakit"),
    ;

    companion object {
        fun fromStorage(value: String?): AttendanceType? =
            entries.firstOrNull { it.storageValue == value }
    }
}

/**
 * Satu catatan presensi untuk satu tanggal lokal.
 * [date] berformat ISO `yyyy-MM-dd`; waktu berupa epoch milidetik.
 */
data class AttendanceRecord(
    val id: Long,
    val date: String,
    val type: AttendanceType,
    val checkInAt: Long?,
    val checkOutAt: Long?,
    val note: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /** Durasi kerja bila jam masuk dan jam pulang sama-sama terisi. */
    val durationMillis: Long?
        get() = if (checkInAt != null && checkOutAt != null) checkOutAt - checkInAt else null
}

/** Ringkasan satu bulan untuk layar Riwayat. */
data class MonthSummary(
    val presentDays: Int,
    val leaveDays: Int,
    val sickDays: Int,
    val totalWorkMillis: Long,
    val incompleteDays: Int,
) {
    companion object {
        val EMPTY = MonthSummary(
            presentDays = 0,
            leaveDays = 0,
            sickDays = 0,
            totalWorkMillis = 0L,
            incompleteDays = 0,
        )
    }
}
