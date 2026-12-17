package com.presensiku.app.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppResult
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.core.NoopAppLog
import com.presensiku.app.db.PresensiDb
import com.presensiku.app.domain.AppSettings
import com.presensiku.app.domain.ThemeMode
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class SqlSettingsRepositoryTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val clock = AppClock(nowProvider = { 0L }, zoneProvider = { zone })

    private fun newDatabase(): PresensiDb {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PresensiDb.Schema.create(driver)
        return PresensiDb(driver)
    }

    private fun newRepository(db: PresensiDb?): SqlSettingsRepository =
        SqlSettingsRepository(db, clock, NoopAppLog, Dispatchers.Unconfined)

    private fun <T> okValue(result: AppResult<T>): T = when (result) {
        is AppResult.Ok -> result.value
        is AppResult.Fail -> error("diharapkan sukses, didapat ${result.error}")
    }

    private fun errorOf(result: AppResult<*>): ErrorCode? = (result as? AppResult.Fail)?.error

    @Test
    fun `load mengembalikan default saat database kosong`() = runBlocking {
        assertEquals(AppSettings(), okValue(newRepository(newDatabase()).load()))
    }

    @Test
    fun `setName menyanitasi memangkas dan mengizinkan kosong`() = runBlocking {
        val repo = newRepository(newDatabase())
        assertEquals("Budi Santoso", okValue(repo.setName("  Budi\u0007 Santoso \n")))
        assertEquals("Budi Santoso", okValue(repo.load()).name)
        assertEquals("", okValue(repo.setName("   ")))
        assertEquals("", okValue(repo.load()).name)
    }

    @Test
    fun `setName menolak lebih dari 40 karakter`() = runBlocking {
        val repo = newRepository(newDatabase())
        okValue(repo.setName("Sari"))
        assertEquals(ErrorCode.NAME_TOO_LONG, errorOf(repo.setName("a".repeat(41))))
        assertEquals("Sari", okValue(repo.load()).name)
    }

    @Test
    fun `setTargetHours menerima batas 1 dan 16`() = runBlocking {
        val repo = newRepository(newDatabase())
        assertEquals(1, okValue(repo.setTargetHours(1)))
        assertEquals(1, okValue(repo.load()).targetHours)
        assertEquals(16, okValue(repo.setTargetHours(16)))
        assertEquals(16, okValue(repo.load()).targetHours)
    }

    @Test
    fun `setTargetHours menolak di luar rentang`() = runBlocking {
        val repo = newRepository(newDatabase())
        assertEquals(ErrorCode.TARGET_HOURS_INVALID, errorOf(repo.setTargetHours(0)))
        assertEquals(ErrorCode.TARGET_HOURS_INVALID, errorOf(repo.setTargetHours(17)))
        assertEquals(AppSettings.DEFAULT_TARGET_HOURS, okValue(repo.load()).targetHours)
    }

    @Test
    fun `setThemeMode menyimpan semua nilai`() = runBlocking {
        val repo = newRepository(newDatabase())
        for (mode in ThemeMode.entries) {
            assertEquals(AppResult.Ok(Unit), repo.setThemeMode(mode))
            assertEquals(mode, okValue(repo.load()).themeMode)
        }
    }

    @Test
    fun `load memakai default bila target jam tersimpan rusak`() = runBlocking {
        val db = newDatabase()
        val repo = newRepository(db)
        for (corrupt in listOf("abc", "0", "17", "")) {
            db.presensiQueries.putSetting("targetHours", corrupt)
            assertEquals(AppSettings.DEFAULT_TARGET_HOURS, okValue(repo.load()).targetHours)
        }
    }

    @Test
    fun `load mengabaikan tema tersimpan yang tidak dikenal`() = runBlocking {
        val db = newDatabase()
        db.presensiQueries.putSetting("themeMode", "neon")
        assertEquals(ThemeMode.SYSTEM, okValue(newRepository(db).load()).themeMode)
    }

    @Test
    fun `clearAll mengembalikan pengaturan ke default`() = runBlocking {
        val db = newDatabase()
        val settings = newRepository(db)
        val attendance = SqlAttendanceRepository(db, clock, NoopAppLog, locationProvider = null, dispatcher = Dispatchers.Unconfined)
        okValue(settings.setName("Budi"))
        okValue(settings.setTargetHours(7))
        okValue(settings.setThemeMode(ThemeMode.DARK))
        assertEquals(AppResult.Ok(Unit), attendance.clearAll())
        assertEquals(AppSettings(), okValue(settings.load()))
    }

    @Test
    fun `repository tanpa database mengembalikan storage gagal`() = runBlocking {
        val repo = newRepository(null)
        assertEquals(ErrorCode.STORAGE_READ_FAILED, errorOf(repo.load()))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.setName("Budi")))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.setTargetHours(8)))
        assertEquals(ErrorCode.STORAGE_WRITE_FAILED, errorOf(repo.setThemeMode(ThemeMode.DARK)))
    }
}
