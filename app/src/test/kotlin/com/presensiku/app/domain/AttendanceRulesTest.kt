package com.presensiku.app.domain

import com.presensiku.app.core.ErrorCode
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AttendanceRulesTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val day = LocalDate.of(2026, 12, 17)
    private val nowMillis = at(18)

    private fun at(hour: Int, date: LocalDate = day): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun record(
        type: AttendanceType = AttendanceType.HADIR,
        checkInAt: Long? = at(8),
        checkOutAt: Long? = null,
        date: String = "2026-12-17",
    ): AttendanceRecord = AttendanceRecord(
        id = 1,
        date = date,
        type = type,
        checkInAt = checkInAt,
        checkOutAt = checkOutAt,
        note = "",
        createdAt = at(8),
        updatedAt = at(8),
    )

    @Test
    fun `sanitize membuang karakter kontrol dan memangkas spasi`() {
        assertEquals("rapat pagi", AttendanceRules.sanitizeNote("  rapat\u0007 pagi\n "))
        assertEquals("", AttendanceRules.sanitizeNote(" \t\n "))
        assertEquals("Budi Santoso", AttendanceRules.sanitizeName("  Budi \tSantoso\u0000  "))
        assertEquals("", AttendanceRules.sanitizeName("  "))
    }

    @Test
    fun `noteError membatasi 140 karakter`() {
        assertNull(AttendanceRules.noteError(""))
        assertNull(AttendanceRules.noteError("a".repeat(140)))
        assertEquals(ErrorCode.NOTE_TOO_LONG, AttendanceRules.noteError("a".repeat(141)))
    }

    @Test
    fun `nameError membatasi 40 karakter`() {
        assertNull(AttendanceRules.nameError(""))
        assertNull(AttendanceRules.nameError("a".repeat(40)))
        assertEquals(ErrorCode.NAME_TOO_LONG, AttendanceRules.nameError("a".repeat(41)))
    }

    @Test
    fun `targetHoursError hanya menerima 1 sampai 16`() {
        assertNull(AttendanceRules.targetHoursError(1))
        assertNull(AttendanceRules.targetHoursError(16))
        assertEquals(ErrorCode.TARGET_HOURS_INVALID, AttendanceRules.targetHoursError(0))
        assertEquals(ErrorCode.TARGET_HOURS_INVALID, AttendanceRules.targetHoursError(17))
        assertEquals(ErrorCode.TARGET_HOURS_INVALID, AttendanceRules.targetHoursError(-3))
    }

    @Test
    fun `checkInError menolak catatan yang sudah ada`() {
        assertNull(AttendanceRules.checkInError(null))
        assertEquals(ErrorCode.ALREADY_CHECKED_IN, AttendanceRules.checkInError(record()))
        assertEquals(
            ErrorCode.DAY_OFF_RECORDED,
            AttendanceRules.checkInError(record(type = AttendanceType.IZIN, checkInAt = null)),
        )
        assertEquals(
            ErrorCode.DAY_OFF_RECORDED,
            AttendanceRules.checkInError(record(type = AttendanceType.SAKIT, checkInAt = null)),
        )
    }

    @Test
    fun `checkOutError hanya untuk hadir yang belum pulang`() {
        assertEquals(ErrorCode.NOT_CHECKED_IN, AttendanceRules.checkOutError(null))
        assertEquals(
            ErrorCode.NOT_CHECKED_IN,
            AttendanceRules.checkOutError(record(type = AttendanceType.IZIN, checkInAt = null)),
        )
        assertNull(AttendanceRules.checkOutError(record()))
        assertEquals(ErrorCode.ALREADY_CHECKED_OUT, AttendanceRules.checkOutError(record(checkOutAt = at(17))))
    }

    @Test
    fun `markLeaveError menolak tipe hadir dan catatan ganda`() {
        assertNull(AttendanceRules.markLeaveError(null, AttendanceType.IZIN))
        assertNull(AttendanceRules.markLeaveError(null, AttendanceType.SAKIT))
        assertEquals(ErrorCode.INVALID_LEAVE_TYPE, AttendanceRules.markLeaveError(null, AttendanceType.HADIR))
        assertEquals(
            ErrorCode.ALREADY_RECORDED_TODAY,
            AttendanceRules.markLeaveError(record(), AttendanceType.SAKIT),
        )
        assertEquals(
            ErrorCode.INVALID_LEAVE_TYPE,
            AttendanceRules.markLeaveError(record(), AttendanceType.HADIR),
        )
    }

    @Test
    fun `updateNoteError memeriksa catatan dan panjang`() {
        assertEquals(ErrorCode.RECORD_NOT_FOUND, AttendanceRules.updateNoteError(null, "aman"))
        assertNull(AttendanceRules.updateNoteError(record(), "a".repeat(140)))
        assertEquals(ErrorCode.NOTE_TOO_LONG, AttendanceRules.updateNoteError(record(), "a".repeat(141)))
    }

    @Test
    fun `correctTimesError memeriksa urutan validasi`() {
        val inTime = at(8)
        val outTime = at(17)
        assertEquals(
            ErrorCode.RECORD_NOT_FOUND,
            AttendanceRules.correctTimesError(null, inTime, outTime, nowMillis, zone),
        )
        assertEquals(
            ErrorCode.INVALID_RECORD_FOR_TIMES,
            AttendanceRules.correctTimesError(record(type = AttendanceType.IZIN, checkInAt = null), inTime, outTime, nowMillis, zone),
        )
        assertEquals(
            ErrorCode.CHECKIN_REQUIRED,
            AttendanceRules.correctTimesError(record(), null, outTime, nowMillis, zone),
        )
    }

    @Test
    fun `correctTimesError menolak jam di luar tanggal catatan`() {
        val tomorrow = day.plusDays(1)
        assertEquals(
            ErrorCode.TIME_OUTSIDE_DAY,
            AttendanceRules.correctTimesError(record(), at(8, tomorrow), null, at(12, tomorrow), zone),
        )
        assertEquals(
            ErrorCode.TIME_OUTSIDE_DAY,
            AttendanceRules.correctTimesError(record(), at(8), at(9, tomorrow), at(12, tomorrow), zone),
        )
    }

    @Test
    fun `correctTimesError menolak masa depan`() {
        assertEquals(
            ErrorCode.TIME_IN_FUTURE,
            AttendanceRules.correctTimesError(record(), at(19), null, nowMillis, zone),
        )
        assertEquals(
            ErrorCode.TIME_IN_FUTURE,
            AttendanceRules.correctTimesError(record(), at(8), at(19), nowMillis, zone),
        )
    }

    @Test
    fun `correctTimesError menolak pulang tidak setelah masuk`() {
        assertEquals(
            ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN,
            AttendanceRules.correctTimesError(record(), at(12), at(12), nowMillis, zone),
        )
        assertEquals(
            ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN,
            AttendanceRules.correctTimesError(record(), at(12), at(11), nowMillis, zone),
        )
    }

    @Test
    fun `correctTimesError menerima jam valid dan batas waktu sekarang`() {
        assertNull(AttendanceRules.correctTimesError(record(), at(8), at(17), nowMillis, zone))
        assertNull(AttendanceRules.correctTimesError(record(), at(8), null, nowMillis, zone))
        assertNull(AttendanceRules.correctTimesError(record(), at(8), nowMillis, nowMillis, zone))
        assertNull(AttendanceRules.correctTimesError(record(), nowMillis, null, nowMillis, zone))
    }

    @Test
    fun `summarize menghitung hari dan durasi lengkap`() {
        assertEquals(MonthSummary.EMPTY, AttendanceRules.summarize(emptyList()))
        val records = listOf(
            record(checkInAt = at(8), checkOutAt = at(16)),
            record(checkInAt = at(9), checkOutAt = null),
            record(type = AttendanceType.IZIN, checkInAt = null),
            record(type = AttendanceType.SAKIT, checkInAt = null),
        )
        val summary = AttendanceRules.summarize(records)
        assertEquals(2, summary.presentDays)
        assertEquals(1, summary.leaveDays)
        assertEquals(1, summary.sickDays)
        assertEquals(8 * 60 * 60 * 1000L, summary.totalWorkMillis)
        assertEquals(1, summary.incompleteDays)
    }
}
