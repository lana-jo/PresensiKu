package com.presensiku.app.data

import android.content.Context
import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppLog
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.core.LogcatAppLog
import com.presensiku.app.core.TraceId
import com.presensiku.app.core.safeLogDetail
import com.presensiku.app.db.PresensiDb
import com.presensiku.app.domain.AttendanceRepository
import com.presensiku.app.domain.SettingsRepository

/**
 * Perakit dependensi manual satu kali per proses.
 * Bila database gagal dibuka, aplikasi tidak crash: repositori mengembalikan
 * kegagalan penyimpanan dan penyebabnya dicatat ke log.
 */
class AppContainer(context: Context) {
    val clock: AppClock = AppClock()
    val log: AppLog = LogcatAppLog

    private val db: PresensiDb? = runCatching {
        PresensiDb(createPresensiDriver(context))
    }.recoverCatching { e ->
        if (e is android.database.sqlite.SQLiteException || e.message?.contains("SQLiteException") == true) {
            context.deleteDatabase(DB_NAME)
            PresensiDb(createPresensiDriver(context))
        } else {
            throw e
        }
    }.onFailure {
        log.error(
            "AppContainer",
            "init-db",
            TraceId.next(),
            ErrorCode.STORAGE_READ_FAILED.code,
            it.safeLogDetail(),
        )
    }.getOrNull()

    private val locationProvider = AndroidLocationProvider(context)

    val attendanceRepository: AttendanceRepository = SqlAttendanceRepository(db, clock, log, locationProvider)
    val settingsRepository: SettingsRepository = SqlSettingsRepository(db, clock, log)
}
