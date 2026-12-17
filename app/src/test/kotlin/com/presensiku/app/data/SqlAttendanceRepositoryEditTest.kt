package com.presensiku.app.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppResult
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.core.NoopAppLog
import com.presensiku.app.core.valueOrNull
import com.presensiku.app.db.PresensiDb
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.domain.ThemeMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class SqlAttendanceRepositoryEditTest {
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
    fun `correctTimes menyimpan jam koreksi`() = runBlocking {
        val repo = newRepository(newDatabase())
        nowMillis = at(today, 18)
        val record = okValue(repo.checkIn())
        val newIn = at(today, 8, 30)
        val newOut = at(today, 16, 45)
        val updated = okValue(repo.correctTimes(record.id, newIn, newOut))
        assertEquals(newIn, updated.checkInAt)
        assertEquals(newOut, updated.checkOutAt)
        assertEquals(newOut - newIn, updated.durationMillis)
        assertEquals(record.createdAt, updated.createdAt)
    }

    @Test
    fun `correctTimes menolak catatan bukan hadir dan id hilang`() = runBlocking {
        val repo = newRepository(newDatabase())
        val leave = okValue(repo.markLeave(AttendanceType.IZIN, ""))
        assertEquals(ErrorCode.INVALID_RECORD_FOR_TIMES, errorOf(repo.correctTimes(leave.id, at(today, 8), null)))
        assertEquals(ErrorCode.RECORD_NOT_FOUND, errorOf(repo.correctTimes(999, at(today, 8), null)))
    }

    @Test
    fun `correctTimes menolak jam masuk kosong`() = runBlocking {
        val repo = newRepository(newDatabase())
        val record = okValue(repo.checkIn())
        assertEquals(ErrorCode.CHECKIN_REQUIRED, errorOf(repo.correctTimes(record.id, null, null)))
    }

    @Test
    fun `correctTimes menolak tanggal berbeda`() = runBlocking {
        val repo = newRepository(newDatabase())
        nowMillis = at(today, 9)
        val record = okValue(repo.checkIn())
        nowMillis = at(today.plusDays(1), 12)
        assertEquals(ErrorCode.TIME_OUTSIDE_DAY, errorOf(repo.correctTimes(record.id, at(today.plusDays(1), 8), null)))
        assertEquals(ErrorCode.TIME_OUTSIDE_DAY, errorOf(repo.correctTimes(record.id, at(today, 8), at(today.plusDays(1), 9))))
    }

    @Test
    fun `correctTimes menolak waktu masa depan`() = runBlocking {
        val repo = newRepository(newDatabase())
        nowMillis = at(today, 18)
        val record = okValue(repo.checkIn())
        assertEquals(ErrorCode.TIME_IN_FUTURE, errorOf(repo.correctTimes(record.id, at(today, 19), null)))
        assertEquals(ErrorCode.TIME_IN_FUTURE, errorOf(repo.correctTimes(record.id, at(today, 8), at(today, 19))))
    }

    @Test
    fun `correctTimes menolak pulang tidak setelah masuk`() = runBlocking {
        val repo = newRepository(newDatabase())
        nowMillis = at(today, 18)
        val record = okValue(repo.checkIn())
        assertEquals(ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN, errorOf(repo.correctTimes(record.id, at(today, 12), at(today, 12))))
        assertEquals(ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN, errorOf(repo.correctTimes(record.id, at(today, 12), at(today, 11))))
    }

    @Test
    fun `deleteRecord menghapus dan menolak id hilang`() = runBlocking {
        val repo = newRepository(newDatabase())
        val record = okValue(repo.checkIn())
        assertEquals(AppResult.Ok(Unit), repo.deleteRecord(record.id))
        assertNull(repo.recordForDate("2026-12-17").valueOrNull())
        assertEquals(ErrorCode.RECORD_NOT_FOUND, errorOf(repo.deleteRecord(record.id)))
    }

    @Test
    fun `recordsForMonth hanya bulan diminta urut menurun`() = runBlocking {
        val repo = newRepository(newDatabase())
        for (day in listOf(
            LocalDate.of(2026, 11, 30),
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 17),
            LocalDate.of(2027, 1, 2),
        )) {
            nowMillis = at(day, 9)
            okValue(repo.checkIn())
        }
        val records = okValue(repo.recordsForMonth(YearMonth.of(2026, 12)))
        assertEquals(listOf("2026-12-17", "2026-12-01"), records.map { it.date })
    }

    @Test
    fun `clearAll menghapus catatan dan pengaturan`() = runBlocking {
        val db = newDatabase()
        val attendance = newRepository(db)
        val settings = SqlSettingsRepository(db, clock, NoopAppLog, Dispatchers.Unconfined)
        okValue(attendance.checkIn())
        okValue(settings.setName("Budi"))
        okValue(settings.setTargetHours(7))
        okValue(settings.setThemeMode(ThemeMode.DARK))
        assertEquals(AppResult.Ok(Unit), attendance.clearAll())
        assertNull(attendance.recordForDate("2026-12-17").valueOrNull())
        val loaded = okValue(settings.load())
        assertEquals("", loaded.name)
        assertEquals(8, loaded.targetHours)
        assertEquals(ThemeMode.SYSTEM, loaded.themeMode)
    }

    @Test
    fun `database menolak jam pulang sebelum jam masuk`() {
        val db = newDatabase()
        assertFailsWith<Exception> {
            db.presensiQueries.insertRecord(
                date = "2026-12-20",
                type = "HADIR",
                checkInAt = at(today, 10),
                checkOutAt = at(today, 8),
                note = "",
                latitude = null,
                longitude = null,
                createdAt = at(today, 9),
                updatedAt = at(today, 9),
            )
        }
        assertTrue(db.presensiQueries.selectAll().executeAsList().isEmpty())
    }

    @Test
    fun `repository tanpa database mengembalikan storage gagal`() = runBlocking {
        val repo = newRepository(null)
        assertEquals(ErrorCode.STORAGE_READ_FAILED, errorOf(repo.recordForDate("2026-12-17")))
        assertEquals(ErrorCode.STORAGE_READ_FAILED, errorOf(repo.recordsForMonth(YearMonth.of(2026, 12))))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.checkIn()))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.checkOut()))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.markLeave(AttendanceType.IZIN, "")))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.updateNote(1, "")))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.correctTimes(1, null, null)))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.deleteRecord(1)))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.clearAll()))
    }
}
