package com.presensiku.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pemformat tanggal, jam, dan durasi untuk seluruh UI.
 * Murni Java time: tidak bergantung pada Android maupun jam sistem,
 * sehingga zona waktu selalu bisa diberikan lewat parameter.
 */
object Formatters {

    private val INDONESIAN: Locale = Locale.forLanguageTag("id-ID")

    private val TIME_OF_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", INDONESIAN)
    private val TIME_WITH_SECONDS: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", INDONESIAN)
    private val LONG_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", INDONESIAN)
    private val SHORT_WEEKDAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", INDONESIAN)
    private val MONTH_YEAR: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", INDONESIAN)
    private val ISO_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /** Jam "08:05" dari epoch milidetik. */
    fun timeOfDay(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        TIME_OF_DAY.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    /** Jam "08:05:09" dari epoch milidetik. */
    fun timeWithSeconds(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        TIME_WITH_SECONDS.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    /** Jam "08:05" dari pasangan jam dan menit. */
    fun clockTime(hour: Int, minute: Int): String =
        "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    /** Tanggal panjang "Kamis, 17 Desember 2026". */
    fun longDate(date: LocalDate): String = LONG_DATE.format(date)

    /** Nama hari singkat "Kam". */
    fun shortWeekday(date: LocalDate): String = SHORT_WEEKDAY.format(date)

    /** Bulan dan tahun "Desember 2026". */
    fun monthYear(month: YearMonth): String = MONTH_YEAR.format(month)

    /**
     * Durasi ringkas: "8 jam 15 mnt", "8 jam", "45 mnt", atau "0 mnt".
     * Nilai negatif diperlakukan sebagai "0 mnt".
     */
    fun duration(millis: Long): String {
        val totalMinutes = if (millis <= 0L) 0L else millis / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "$hours jam $minutes mnt"
            hours > 0L -> "$hours jam"
            else -> "$minutes mnt"
        }
    }

    /** Tanggal ISO "2026-12-17" yang dipakai sebagai kunci penyimpanan. */
    fun isoDate(date: LocalDate): String = date.format(ISO_DATE)

    /** Membaca kembali tanggal ISO "2026-12-17". */
    fun parseIsoDate(iso: String): LocalDate = LocalDate.parse(iso, ISO_DATE)

    /** Jam lokal dari epoch milidetik. */
    fun localTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()

    /** Epoch milidetik untuk tanggal dan jam lokal tertentu. */
    fun combine(date: LocalDate, hour: Int, minute: Int, zone: ZoneId): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    /**
     * Fraksi progres kerja terhadap target harian, dibatasi 0f..1f.
     * Target tidak valid (<= 0 jam) menghasilkan 0f.
     */
    fun progressFraction(workedMillis: Long, targetHours: Int): Float {
        if (targetHours <= 0) return 0f
        val targetMillis = targetHours * 3_600_000L
        val worked = workedMillis.coerceAtLeast(0L)
        return (worked.toFloat() / targetMillis.toFloat()).coerceIn(0f, 1f)
    }
}
