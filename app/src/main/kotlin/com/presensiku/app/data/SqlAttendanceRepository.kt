package com.presensiku.app.data

import com.presensiku.app.core.AppClock
import com.presensiku.app.core.AppLog
import com.presensiku.app.core.AppResult
import com.presensiku.app.core.ErrorCode
import com.presensiku.app.core.LocationProvider
import com.presensiku.app.core.TraceId
import com.presensiku.app.core.safeLogDetail
import com.presensiku.app.db.Attendance
import com.presensiku.app.db.PresensiDb
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.AttendanceRepository
import com.presensiku.app.domain.AttendanceRules
import com.presensiku.app.domain.AttendanceType
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Implementasi [AttendanceRepository] di atas SQLDelight.
 * Validasi domain dan penulisan berjalan dalam satu transaksi. Kegagalan
 * validasi dikembalikan sebagai [AppResult.Fail] tanpa log error; kegagalan
 * sistem dicatat ke [AppLog] tanpa PII.
 */
class SqlAttendanceRepository(
    private val db: PresensiDb?,
    private val clock: AppClock,
    private val log: AppLog,
    private val locationProvider: LocationProvider? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AttendanceRepository {

    override suspend fun recordForDate(isoDate: String): AppResult<AttendanceRecord?> =
        runDb<AttendanceRecord?>("recordForDate", ErrorCode.STORAGE_READ_FAILED) { database ->
            val row = database.presensiQueries.selectByDate(isoDate).executeAsOneOrNull()
                ?: return@runDb AppResult.Ok(null)
            val record = mapRow(row) ?: return@runDb corruptRow("recordForDate")
            AppResult.Ok(record)
        }

    override suspend fun recordsForMonth(yearMonth: YearMonth): AppResult<List<AttendanceRecord>> =
        runDb<List<AttendanceRecord>>("recordsForMonth", ErrorCode.STORAGE_READ_FAILED) { database ->
            val firstDate = yearMonth.atDay(1).toString()
            val lastDate = yearMonth.atEndOfMonth().toString()
            val rows = database.presensiQueries.selectByMonth(firstDate, lastDate).executeAsList()
            val records = ArrayList<AttendanceRecord>(rows.size)
            for (row in rows) {
                val record = mapRow(row) ?: return@runDb corruptRow("recordsForMonth")
                records += record
            }
            AppResult.Ok(records)
        }

    override suspend fun checkIn(): AppResult<AttendanceRecord> {
        val coords = locationProvider?.getCurrentLocation()
        return runDb<AttendanceRecord>("checkIn", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            val now = clock.nowMillis()
            val today = clock.localDateOf(now).toString()
            database.transactionWithResult<AppResult<AttendanceRecord>> {
                val row = database.presensiQueries.selectByDate(today).executeAsOneOrNull()
                val existing = row?.let { mapRow(it) }
                if (row != null && existing == null) return@transactionWithResult corruptRow("checkIn")
                val validation = AttendanceRules.checkInError(existing)
                if (validation != null) return@transactionWithResult reject(validation)
                database.presensiQueries.insertRecord(
                    date = today,
                    type = AttendanceType.HADIR.storageValue,
                    checkInAt = now,
                    checkOutAt = null,
                    note = "",
                    latitude = coords?.latitude,
                    longitude = coords?.longitude,
                    createdAt = now,
                    updatedAt = now,
                )
                val inserted = database.presensiQueries.selectByDate(today).executeAsOneOrNull()
                    ?: throw IllegalStateException("baris baru tidak ditemukan")
                mapRow(inserted)?.let { AppResult.Ok(it) } ?: corruptRow("checkIn")
            }
        }
    }

    override suspend fun checkOut(): AppResult<AttendanceRecord> =
        runDb<AttendanceRecord>("checkOut", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            val now = clock.nowMillis()
            val today = clock.localDateOf(now).toString()
            database.transactionWithResult<AppResult<AttendanceRecord>> {
                val row = database.presensiQueries.selectByDate(today).executeAsOneOrNull()
                val existing = row?.let { mapRow(it) }
                if (row != null && existing == null) return@transactionWithResult corruptRow("checkOut")
                val validation = AttendanceRules.checkOutError(existing)
                if (validation != null) return@transactionWithResult reject(validation)
                val active = existing ?: return@transactionWithResult reject(ErrorCode.NOT_CHECKED_IN)
                val checkInAt = active.checkInAt ?: return@transactionWithResult reject(ErrorCode.NOT_CHECKED_IN)
                if (now <= checkInAt) return@transactionWithResult reject(ErrorCode.CHECKOUT_NOT_AFTER_CHECKIN)
                database.presensiQueries.updateRecord(
                    type = active.type.storageValue,
                    checkInAt = checkInAt,
                    checkOutAt = now,
                    note = active.note,
                    latitude = active.latitude,
                    longitude = active.longitude,
                    updatedAt = now,
                    id = active.id,
                )
                readBack(database, active.id, "checkOut")
            }
        }

    override suspend fun markLeave(type: AttendanceType, note: String): AppResult<AttendanceRecord> =
        runDb<AttendanceRecord>("markLeave", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            val now = clock.nowMillis()
            val today = clock.localDateOf(now).toString()
            val cleanNote = AttendanceRules.sanitizeNote(note)
            database.transactionWithResult<AppResult<AttendanceRecord>> {
                val row = database.presensiQueries.selectByDate(today).executeAsOneOrNull()
                val existing = row?.let { mapRow(it) }
                if (row != null && existing == null) return@transactionWithResult corruptRow("markLeave")
                val typeValidation = AttendanceRules.markLeaveError(existing, type)
                if (typeValidation != null) return@transactionWithResult reject(typeValidation)
                val noteValidation = AttendanceRules.noteError(cleanNote)
                if (noteValidation != null) return@transactionWithResult reject(noteValidation)
                database.presensiQueries.insertRecord(
                    date = today,
                    type = type.storageValue,
                    checkInAt = null,
                    checkOutAt = null,
                    note = cleanNote,
                    latitude = null,
                    longitude = null,
                    createdAt = now,
                    updatedAt = now,
                )
                val inserted = database.presensiQueries.selectByDate(today).executeAsOneOrNull()
                    ?: throw IllegalStateException("baris baru tidak ditemukan")
                mapRow(inserted)?.let { AppResult.Ok(it) } ?: corruptRow("markLeave")
            }
        }

    override suspend fun updateNote(recordId: Long, note: String): AppResult<AttendanceRecord> =
        runDb<AttendanceRecord>("updateNote", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            val now = clock.nowMillis()
            val cleanNote = AttendanceRules.sanitizeNote(note)
            database.transactionWithResult<AppResult<AttendanceRecord>> {
                val row = database.presensiQueries.selectById(recordId).executeAsOneOrNull()
                    ?: return@transactionWithResult reject(ErrorCode.RECORD_NOT_FOUND)
                val existing = mapRow(row) ?: return@transactionWithResult corruptRow("updateNote")
                val validation = AttendanceRules.updateNoteError(existing, cleanNote)
                if (validation != null) return@transactionWithResult reject(validation)
                database.presensiQueries.updateRecord(
                    type = existing.type.storageValue,
                    checkInAt = existing.checkInAt,
                    checkOutAt = existing.checkOutAt,
                    note = cleanNote,
                    latitude = existing.latitude,
                    longitude = existing.longitude,
                    updatedAt = now,
                    id = recordId,
                )
                readBack(database, recordId, "updateNote")
            }
        }

    override suspend fun correctTimes(
        recordId: Long,
        checkInAt: Long?,
        checkOutAt: Long?,
    ): AppResult<AttendanceRecord> =
        runDb<AttendanceRecord>("correctTimes", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            val now = clock.nowMillis()
            database.transactionWithResult<AppResult<AttendanceRecord>> {
                val row = database.presensiQueries.selectById(recordId).executeAsOneOrNull()
                    ?: return@transactionWithResult reject(ErrorCode.RECORD_NOT_FOUND)
                val existing = mapRow(row) ?: return@transactionWithResult corruptRow("correctTimes")
                val validation = AttendanceRules.correctTimesError(existing, checkInAt, checkOutAt, now, clock.zone())
                if (validation != null) return@transactionWithResult reject(validation)
                database.presensiQueries.updateRecord(
                    type = existing.type.storageValue,
                    checkInAt = checkInAt,
                    checkOutAt = checkOutAt,
                    note = existing.note,
                    latitude = existing.latitude,
                    longitude = existing.longitude,
                    updatedAt = now,
                    id = recordId,
                )
                readBack(database, recordId, "correctTimes")
            }
        }

    override suspend fun deleteRecord(recordId: Long): AppResult<Unit> =
        runDb<Unit>("deleteRecord", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            database.transactionWithResult<AppResult<Unit>> {
                if (database.presensiQueries.selectById(recordId).executeAsOneOrNull() == null) {
                    return@transactionWithResult reject(ErrorCode.RECORD_NOT_FOUND)
                }
                database.presensiQueries.deleteRecord(recordId)
                AppResult.Ok(Unit)
            }
        }

    override suspend fun clearAll(): AppResult<Unit> =
        runDb<Unit>("clearAll", ErrorCode.STORAGE_WRITE_FAILED) { database ->
            database.transaction {
                database.presensiQueries.deleteAllRecords()
                database.presensiQueries.deleteAllSettings()
            }
            AppResult.Ok(Unit)
        }

    private suspend fun <T> runDb(
        operation: String,
        failure: ErrorCode,
        block: (PresensiDb) -> AppResult<T>,
    ): AppResult<T> = withContext(dispatcher) {
        val database = db ?: return@withContext AppResult.Fail(failure, TraceId.next())
        try {
            block(database)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val traceId = TraceId.next()
            log.error(TAG, operation, traceId, failure.code, e.safeLogDetail())
            AppResult.Fail(failure, traceId)
        }
    }

    private fun readBack(database: PresensiDb, recordId: Long, operation: String): AppResult<AttendanceRecord> {
        val row = database.presensiQueries.selectById(recordId).executeAsOneOrNull()
            ?: throw IllegalStateException("baris hilang setelah tulis")
        return mapRow(row)?.let { AppResult.Ok(it) } ?: corruptRow(operation)
    }

    private fun mapRow(row: Attendance): AttendanceRecord? {
        val type = AttendanceType.fromStorage(row.type) ?: return null
        return AttendanceRecord(
            id = row.id,
            date = row.date,
            type = type,
            checkInAt = row.checkInAt,
            checkOutAt = row.checkOutAt,
            note = row.note,
            latitude = row.latitude,
            longitude = row.longitude,
            createdAt = row.createdAt,
            updatedAt = row.updatedAt,
        )
    }

    private fun reject(code: ErrorCode): AppResult.Fail = AppResult.Fail(code, TraceId.next())

    private fun corruptRow(operation: String): AppResult.Fail {
        val traceId = TraceId.next()
        log.error(TAG, operation, traceId, ErrorCode.INTERNAL.code, "baris-tipe-tidak-dikenal")
        return AppResult.Fail(ErrorCode.INTERNAL, traceId)
    }

    private companion object {
        const val TAG = "AttendanceRepo"
    }
}
