package com.presensiku.app.data

import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppLog
import com.presensiku.app.core.AppResult
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.core.TraceId
import com.presensiku.app.core.safeLogDetail
import com.presensiku.app.db.PresensiDb
import com.presensiku.app.domain.AppSettings
import com.presensiku.app.domain.AttendanceRules
import com.presensiku.app.domain.SettingsRepository
import com.presensiku.app.domain.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Implementasi [SettingsRepository] di atas SQLDelight.
 * Parameter clock dipertahankan agar signature seragam dengan repositori
 * lain; pengaturan tidak memakai waktu.
 */
class SqlSettingsRepository(
    private val db: PresensiDb?,
    @Suppress("UNUSED_PARAMETER") clock: AppClock,
    private val log: AppLog,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SettingsRepository {

    override suspend fun load(): AppResult<AppSettings> = withContext(dispatcher) {
        val database = db ?: return@withContext AppResult.Fail(ErrorCode.STORAGE_READ_FAILED, TraceId.next())
        try {
            val settings = database.transactionWithResult {
                val name = database.presensiQueries.selectSetting(KEY_NAME).executeAsOneOrNull() ?: ""
                val rawHours = database.presensiQueries.selectSetting(KEY_TARGET_HOURS).executeAsOneOrNull()
                val themeRaw = database.presensiQueries.selectSetting(KEY_THEME_MODE).executeAsOneOrNull()
                AppSettings(
                    name = name,
                    targetHours = parseTargetHours(rawHours),
                    themeMode = ThemeMode.fromStorage(themeRaw),
                )
            }
            AppResult.Ok(settings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val traceId = TraceId.next()
            log.error(TAG, "load", traceId, ErrorCode.STORAGE_READ_FAILED.code, e.safeLogDetail())
            AppResult.Fail(ErrorCode.STORAGE_READ_FAILED, traceId)
        }
    }

    override suspend fun setName(rawName: String): AppResult<String> = withContext(dispatcher) {
        val cleanName = AttendanceRules.sanitizeName(rawName)
        val validation = AttendanceRules.nameError(cleanName)
        if (validation != null) return@withContext AppResult.Fail(validation, TraceId.next())
        runWrite<String>("setName") { database ->
            database.presensiQueries.putSetting(KEY_NAME, cleanName)
            AppResult.Ok(cleanName)
        }
    }

    override suspend fun setTargetHours(rawHours: Int): AppResult<Int> = withContext(dispatcher) {
        val validation = AttendanceRules.targetHoursError(rawHours)
        if (validation != null) return@withContext AppResult.Fail(validation, TraceId.next())
        runWrite<Int>("setTargetHours") { database ->
            database.presensiQueries.putSetting(KEY_TARGET_HOURS, rawHours.toString())
            AppResult.Ok(rawHours)
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode): AppResult<Unit> = withContext(dispatcher) {
        runWrite<Unit>("setThemeMode") { database ->
            database.presensiQueries.putSetting(KEY_THEME_MODE, mode.storageValue)
            AppResult.Ok(Unit)
        }
    }

    private fun <T> runWrite(operation: String, block: (PresensiDb) -> AppResult<T>): AppResult<T> {
        val database = db ?: return AppResult.Fail(ErrorCode.STORAGE_WRITE_FAILED, TraceId.next())
        return try {
            block(database)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val traceId = TraceId.next()
            log.error(TAG, operation, traceId, ErrorCode.STORAGE_WRITE_FAILED.code, e.safeLogDetail())
            AppResult.Fail(ErrorCode.STORAGE_WRITE_FAILED, traceId)
        }
    }

    /** Nilai target jam rusak di database diganti default dan dicatat ke log. */
    private fun parseTargetHours(raw: String?): Int {
        val parsed = raw?.toIntOrNull()
        if (parsed != null && AttendanceRules.targetHoursError(parsed) == null) return parsed
        if (raw != null) {
            log.warn(TAG, "load-target-hours", TraceId.next(), ErrorCode.TARGET_HOURS_INVALID.code)
        }
        return AppSettings.DEFAULT_TARGET_HOURS
    }

    private companion object {
        const val TAG = "SettingsRepo"
        const val KEY_NAME = "name"
        const val KEY_TARGET_HOURS = "targetHours"
        const val KEY_THEME_MODE = "themeMode"
    }
}
