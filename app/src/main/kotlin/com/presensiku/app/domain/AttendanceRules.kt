package com.presensiku.app.domain

import com.presensiku.app.core.ErrorCode
import java.time.Instant
import java.time.ZoneId

/**
 * Aturan bisnis presensi yang murni (tanpa Android/DB): sanitasi teks,
 * validasi per aksi, dan ringkasan bulanan. Dipakai UI sebagai validasi
 * preventif dan lapisan data sebagai gate kebenaran.
 */
object AttendanceRules {
    const val MAX_NOTE_LENGTH = 140
    const val MAX_NAME_LENGTH = 40
    const val MIN_TARGET_HOURS = 1
    const val MAX_TARGET_HOURS = 16

    /** Buang karakter kontrol ISO (termasuk newline/tab) lalu trim. */
    fun sanitizeNote(raw: String): String = cleanText(raw)

    /** Buang karakter kontrol ISO (termasuk newline/tab) lalu trim. */
    fun sanitizeName(raw: String): String = cleanText(raw)

    fun noteError(sanitized: String): ErrorCode? =
        if (sanitized.length > MAX_NOTE_LENGTH) ErrorCode.NOTE_TOO_LONG else null

    fun nameError(sanitized: String): ErrorCode? =
        if (sanitized.length > MAX_NAME_LENGTH) ErrorCode.NAME_TOO_LONG else null

    fun targetHoursError(hours: Int): ErrorCode? =
        if (hours !in MIN_TARGET_HOURS..MAX_TARGET_HOURS) ErrorCode.TARGET_HOURS_INVALID else null

    fun checkInError(existing: AttendanceRecord?): ErrorCode? = when (existing?.type) {
        null -> null
        AttendanceType.HADIR -> ErrorCode.ALREADY_CHECKED_IN
        AttendanceType.IZIN, AttendanceType.SAKIT -> ErrorCode.DAY_OFF_RECORDED
    }

    fun checkOutError(existing: AttendanceRecord?): ErrorCode? = when {
        existing == null || existing.type != AttendanceType.HADIR -> ErrorCode.NOT_CHECKED_IN
        existing.checkOutAt != null -> ErrorCode.ALREADY_CHECKED_OUT
        else -> null
    }

    fun markLeaveError(existing: AttendanceRecord?, type: AttendanceType): ErrorCode? = when {
        type == AttendanceType.HADIR -> ErrorCode.INVALID_LEAVE_TYPE
        existing != null -> ErrorCode.ALREADY_RECORDED_TODAY
        else -> null
    }

    fun updateNoteError(record: AttendanceRecord?, sanitizedNote: String): ErrorCode? {
        if (record == null) return ErrorCode.RECORD_NOT_FOUND
        return noteError(sanitizedNote)
    }

    /**
     * Urutan validasi koreksi jam: catatan -> tipe -> jam masuk wajib ->
     * jam masuk di tanggal catatan -> jam pulang (bila ada) di tanggal catatan
     * dan setelah jam masuk -> kedua jam tidak melewati waktu sekarang.
     */
    fun correctTimesError(
        record: AttendanceRecord?,
        checkInAt: Long?,
        checkOutAt: Long?,
        nowMillis: Long,
        zone: ZoneId,
    ): ErrorCode? {
        if (record == null) return ErrorCode.RECORD_NOT_FOUND
        if (record.type != AttendanceType.HADIR) return ErrorCode.INVALID_RECORD_FOR_TIMES
        if (checkInAt == null) return ErrorCode.CHECKIN_REQUIRED
        if (localDateOf(checkInAt, zone) != record.date) return ErrorCode.TIME_OUTSIDE_DAY
        if (checkOutAt != null) {
            if (localDateOf(checkOutAt, zone) != record.date) return ErrorCode.TIME_OUTSIDE_DAY
            if (checkOutAt <= checkInAt) return ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN
        }
        if (checkInAt > nowMillis) return ErrorCode.TIME_IN_FUTURE
        if (checkOutAt != null && checkOutAt > nowMillis) return ErrorCode.TIME_IN_FUTURE
        return null
    }

    /** Ringkasan bulanan: hari hadir/izin/sakit, total durasi lengkap, hari belum pulang. */
    fun summarize(records: List<AttendanceRecord>): MonthSummary {
        var presentDays = 0
        var leaveDays = 0
        var sickDays = 0
        var totalWorkMillis = 0L
        var incompleteDays = 0
        for (record in records) {
            when (record.type) {
                AttendanceType.HADIR -> {
                    presentDays++
                    val duration = record.durationMillis
                    if (duration == null) {
                        incompleteDays++
                    } else {
                        totalWorkMillis += duration
                    }
                }
                AttendanceType.IZIN -> leaveDays++
                AttendanceType.SAKIT -> sickDays++
            }
        }
        return MonthSummary(
            presentDays = presentDays,
            leaveDays = leaveDays,
            sickDays = sickDays,
            totalWorkMillis = totalWorkMillis,
            incompleteDays = incompleteDays,
        )
    }

    private fun cleanText(raw: String): String = raw.filterNot { it.isISOControl() }.trim()

    private fun localDateOf(epochMillis: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toString()
}
