package com.presensiku.app.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pengujian [Formatters] dengan tanggal dan zona tetap (tanpa jam sistem). */
class FormattersTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val kamis = LocalDate.of(2026, 12, 17)

    private fun epochAt(hour: Int, minute: Int, second: Int = 0): Long =
        ZonedDateTime.of(kamis, LocalTime.of(hour, minute, second), jakarta).toInstant().toEpochMilli()

    @Test
    fun tanggalPanjangMemakaiBahasaIndonesia() {
        assertEquals("Kamis, 17 Desember 2026", Formatters.longDate(kamis))
    }

    @Test
    fun namaHariSingkat() {
        assertEquals("Kam", Formatters.shortWeekday(kamis))
    }

    @Test
    fun bulanDanTahun() {
        assertEquals("Desember 2026", Formatters.monthYear(YearMonth.of(2026, 12)))
    }

    @Test
    fun jamTanpaDanDenganDetik() {
        assertEquals("08:05", Formatters.timeOfDay(epochAt(8, 5), jakarta))
        assertEquals("00:00", Formatters.timeOfDay(epochAt(0, 0), jakarta))
        assertEquals("17:10", Formatters.timeOfDay(epochAt(17, 10), jakarta))
        assertEquals("08:05:09", Formatters.timeWithSeconds(epochAt(8, 5, 9), jakarta))
    }

    @Test
    fun jamDariPasanganJamMenit() {
        assertEquals("08:05", Formatters.clockTime(8, 5))
        assertEquals("00:00", Formatters.clockTime(0, 0))
        assertEquals("23:59", Formatters.clockTime(23, 59))
    }

    @Test
    fun durasiSelaluMenit() {
        assertEquals("8 jam 15 mnt", Formatters.duration(8 * 3_600_000L + 15 * 60_000L))
        assertEquals("8 jam", Formatters.duration(8 * 3_600_000L))
        assertEquals("45 mnt", Formatters.duration(45 * 60_000L))
        assertEquals("0 mnt", Formatters.duration(0L))
        assertEquals("0 mnt", Formatters.duration(59_999L))
        assertEquals("0 mnt", Formatters.duration(-600_000L))
    }

    @Test
    fun tanggalIsoBolakBalik() {
        assertEquals("2026-12-17", Formatters.isoDate(kamis))
        assertEquals(kamis, Formatters.parseIsoDate("2026-12-17"))
    }

    @Test
    fun combineDanBacaUlangJam() {
        val checkIn = Formatters.combine(kamis, 8, 5, jakarta)
        assertEquals(epochAt(8, 5), checkIn)
        assertEquals("08:05", Formatters.timeOfDay(checkIn, jakarta))
        assertEquals(LocalTime.of(17, 10), Formatters.localTime(Formatters.combine(kamis, 17, 10, jakarta), jakarta))
    }

    @Test
    fun progresDibatasiNolSampaiSatu() {
        assertEquals(0f, Formatters.progressFraction(0L, 8))
        assertEquals(0.5f, Formatters.progressFraction(4 * 3_600_000L, 8), 0.0001f)
        assertEquals(1f, Formatters.progressFraction(8 * 3_600_000L, 8))
        assertEquals(1f, Formatters.progressFraction(10 * 3_600_000L, 8))
        assertEquals(0f, Formatters.progressFraction(-3_600_000L, 8))
        assertEquals(0f, Formatters.progressFraction(4 * 3_600_000L, 0))
    }
}
