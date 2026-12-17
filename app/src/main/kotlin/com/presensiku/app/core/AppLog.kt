package com.presensiku.app.core

/**
 * Log teknis aplikasi. Implementasi tidak boleh menulis PII (nama, isi catatan,
 * waktu presensi) ke log (R62); hanya event, kode, traceId, dan detail aman.
 */
interface AppLog {
    fun warn(tag: String, event: String, traceId: String, code: String)
    fun error(tag: String, event: String, traceId: String, code: String, detail: String)
}

/** Implementasi tanpa efek untuk unit test. */
object NoopAppLog : AppLog {
    override fun warn(tag: String, event: String, traceId: String, code: String) = Unit
    override fun error(tag: String, event: String, traceId: String, code: String, detail: String) = Unit
}

/** Detail aman untuk log: nama kelas exception saja, tanpa pesan mentah. */
fun Throwable.safeLogDetail(): String = this::class.simpleName ?: "Exception"
