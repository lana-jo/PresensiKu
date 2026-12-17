package com.presensiku.app.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppResult
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.core.NoopAppLog
import com.presensiku.app.core.valueOrNull
import com.presensiku.app.db.PresensiDb
import com.presensiku.app.domain.AttendanceType
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class SqlAttendanceRepositoryTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val today = LocalDate.of(2026, 12, 17)
    private var nowMillis = at(today, 9)
    private val clock = AppClock(nowProvider = { nowMillis }, zoneProvider = { zone })

    private fun at(day: LocalDate, hour: Int, minute: Int = 0): Long =
        day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun newDatabase(): PresensiDb {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PresensiDb.Schema.create(driver)
        return PresensiDb(driver)
    }

    private fun newRepository(db: PresensiDb?): SqlAttendanceRepository =
        SqlAttendanceRepository(db, clock, NoopAppLog, locationProvider = null, dispatcher = Dispatchers.Unconfined)

    private fun <T> okValue(result: AppResult<T>): T = when (result) {
        is AppResult.Ok -> result.value
        is AppResult.Fail -> error("diharapkan sukses, didapat ${result.error}")
    }

    private fun errorOf(result: AppResult<*>): ErrorCode? = (result as? AppResult.Fail)?.error

    @Test
    fun `checkIn mencatat hadir dengan waktu sekarang`() = runBlocking {
        val repo = newRepository(newDatabase())
        val record = okValue(repo.checkIn())
        assertEquals("2026-12-17", record.date)
        assertEquals(AttendanceType.HADIR, record.type)
        assertEquals(nowMillis, record.checkInAt)
        assertNull(record.checkOutAt)
        assertEquals("", record.note)
        assertEquals(record, repo.recordForDate("2026-12-17").valueOrNull())
    }

    @Test
    fun `checkIn mencatat koordinat lokasi GPS dengan benar`() = runBlocking {
        val locationProvider = object : com.presensiku.app.core.LocationProvider {
            override suspend fun getCurrentLocation(): com.presensiku.app.core.LocationCoords? {
                return com.presensiku.app.core.LocationCoords(-6.2000, 106.8166)
            }
        }
        val repo = SqlAttendanceRepository(newDatabase(), clock, NoopAppLog, locationProvider = locationProvider, dispatcher = Dispatchers.Unconfined)
        val record = okValue(repo.checkIn())
        assertEquals(-6.2000, record.latitude)
        assertEquals(106.8166, record.longitude)
    }

    @Test
    fun `checkIn menolak catatan ganda`() = runBlocking {
        val repo = newRepository(newDatabase())
        okValue(repo.checkIn())
        val duplicate = repo.checkIn()
        assertEquals(ErrorCode.ALREADY_CHECKED_IN, errorOf(duplicate))
        assertEquals(8, (duplicate as AppResult.Fail).traceId.length)
        val leaveRepo = newRepository(newDatabase())
        okValue(leaveRepo.markLeave(AttendanceType.IZIN, ""))
        assertEquals(ErrorCode.DAY_OFF_RECORDED, errorOf(leaveRepo.checkIn()))
    }

    @Test
    fun `checkOut mengisi jam pulang dan durasi benar`() = runBlocking {
        val repo = newRepository(newDatabase())
        val created = okValue(repo.checkIn())
        nowMillis = at(today, 17, 15)
        val updated = okValue(repo.checkOut())
        assertEquals(created.id, updated.id)
        assertEquals(nowMillis, updated.checkOutAt)
        assertEquals(at(today, 17, 15) - at(today, 9), updated.durationMillis)
        assertEquals(updated, repo.recordForDate("2026-12-17").valueOrNull())
    }

    @Test
    fun `checkOut menolak tanpa catatan atau sudah pulang`() = runBlocking {
        val repo = newRepository(newDatabase())
        assertEquals(ErrorCode.NOT_CHECKED_IN, errorOf(repo.checkOut()))
        okValue(repo.checkIn())
        nowMillis = at(today, 17)
        okValue(repo.checkOut())
        assertEquals(ErrorCode.ALREADY_CHECKED_OUT, errorOf(repo.checkOut()))
    }

    @Test
    fun `checkOut menolak saat jam mundur`() = runBlocking {
        val repo = newRepository(newDatabase())
        okValue(repo.checkIn())
        nowMillis = at(today, 8)
        assertEquals(ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN, errorOf(repo.checkOut()))
        assertNull(repo.recordForDate("2026-12-17").valueOrNull()?.checkOutAt)
    }

    @Test
    fun `markLeave mencatat izin dan sakit tanpa jam`() = runBlocking {
        val izinRepo = newRepository(newDatabase())
        val izin = okValue(izinRepo.markLeave(AttendanceType.IZIN, "  keperluan\u0007 keluarga "))
        assertEquals(AttendanceType.IZIN, izin.type)
        assertEquals("keperluan keluarga", izin.note)
        assertNull(izin.checkInAt)
        assertNull(izin.checkOutAt)
        val sakitRepo = newRepository(newDatabase())
        val sakit = okValue(sakitRepo.markLeave(AttendanceType.SAKIT, ""))
        assertEquals(AttendanceType.SAKIT, sakit.type)
    }

    @Test
    fun `markLeave menolak konflik dan tipe hadir`() = runBlocking {
        val repo = newRepository(newDatabase())
        assertEquals(ErrorCode.INVALID_LEAVE_TYPE, errorOf(repo.markLeave(AttendanceType.HADIR, "")))
        okValue(repo.checkIn())
        assertEquals(ErrorCode.ALREADY_RECORDED_TODAY, errorOf(repo.markLeave(AttendanceType.SAKIT, "")))
        assertEquals(ErrorCode.INVALID_LEAVE_TYPE, errorOf(repo.markLeave(AttendanceType.HADIR, "")))
    }

    @Test
    fun `markLeave menolak catatan kepanjangan`() = runBlocking {
        val repo = newRepository(newDatabase())
        assertEquals(ErrorCode.NOTE_TOO_LONG, errorOf(repo.markLeave(AttendanceType.IZIN, "a".repeat(141))))
        assertNull(repo.recordForDate("2026-12-17").valueOrNull())
    }

    @Test
    fun `updateNote mengganti catatan tersanitasi`() = runBlocking {
        val repo = newRepository(newDatabase())
        val record = okValue(repo.checkIn())
        nowMillis = at(today, 10)
        val updated = okValue(repo.updateNote(record.id, "  rapat pagi\n"))
        assertEquals("rapat pagi", updated.note)
        assertEquals(nowMillis, updated.updatedAt)
        assertEquals(record.checkInAt, updated.checkInAt)
        assertEquals(updated, repo.recordForDate("2026-12-17").valueOrNull())
    }

    @Test
    fun `updateNote menolak terlalu panjang dan id hilang`() = runBlocking {
        val repo = newRepository(newDatabase())
        val record = okValue(repo.checkIn())
        assertEquals(ErrorCode.NOTE_TOO_LONG, errorOf(repo.updateNote(record.id, "b".repeat(141))))
        assertEquals("", repo.recordForDate("2026-12-17").valueOrNull()?.note)
        assertEquals(ErrorCode.RECORD_NOT_FOUND, errorOf(repo.updateNote(999, "catatan")))
    }
}
