package com.presensiku.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Sumber waktu dan zona waktu yang bisa diganti saat pengujian.
 * Default memakai jam dan zona perangkat.
 */
class AppClock(
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val zoneProvider: () -> ZoneId = { ZoneId.systemDefault() },
) {
    fun nowMillis(): Long = nowProvider()

    fun zone(): ZoneId = zoneProvider()

    fun nowDate(): LocalDate = localDateOf(nowMillis())

    fun localDateOf(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone()).toLocalDate()
}
