package com.presensiku.app.core

import android.util.Log

/**
 * Implementasi [AppLog] ke Logcat dengan tag tetap `PresensiKu`.
 * Hanya event, kode, traceId, dan detail aman yang ditulis; isi catatan,
 * nama pengguna, dan waktu presensi tidak pernah masuk log (R62).
 */
object LogcatAppLog : AppLog {
    private const val TAG = "PresensiKu"

    override fun warn(tag: String, event: String, traceId: String, code: String) {
        Log.w(TAG, line(tag, event, traceId, code, detail = null))
    }

    override fun error(tag: String, event: String, traceId: String, code: String, detail: String) {
        Log.e(TAG, line(tag, event, traceId, code, detail))
    }

    private fun line(tag: String, event: String, traceId: String, code: String, detail: String?): String {
        val base = "$tag | event=$event | kode=$code | trace=$traceId"
        if (detail.isNullOrBlank()) return base
        return "$base | detail=$detail"
    }
}
