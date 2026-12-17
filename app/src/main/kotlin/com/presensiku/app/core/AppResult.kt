package com.presensiku.app.core

import java.util.UUID

/**
 * Katalog error terpusat (R86). Semua kegagalan yang bisa dilihat pengguna
 * memakai pesan dari [userMessage]; detail teknis hanya untuk log.
 */
enum class ErrorCode(
    val code: String,
    val userMessage: String,
    val logDetail: String,
) {
    ALREADY_CHECKED_IN(
        code = "ATT_101",
        userMessage = "Kamu sudah absen masuk hari ini. Tekan Absen Pulang saat selesai bekerja.",
        logDetail = "check-in ditolak: catatan HADIR dengan jam masuk sudah ada",
    ),
    ALREADY_CHECKED_OUT(
        code = "ATT_102",
        userMessage = "Absen pulang hari ini sudah tercatat.",
        logDetail = "check-out ditolak: jam pulang sudah terisi",
    ),
    NOT_CHECKED_IN(
        code = "ATT_103",
        userMessage = "Kamu belum absen masuk hari ini. Tekan Absen Masuk dulu.",
        logDetail = "check-out ditolak: tidak ada catatan HADIR aktif",
    ),
    DAY_OFF_RECORDED(
        code = "ATT_104",
        userMessage = "Hari ini sudah ditandai izin atau sakit. Hapus catatan itu dulu di Riwayat bila ingin absen masuk.",
        logDetail = "check-in ditolak: catatan izin/sakit sudah ada untuk tanggal ini",
    ),
    ALREADY_RECORDED_TODAY(
        code = "ATT_105",
        userMessage = "Hari ini sudah punya catatan presensi. Hapus catatan itu dulu di Riwayat bila ingin menggantinya.",
        logDetail = "tandai izin/sakit ditolak: catatan tanggal ini sudah ada",
    ),
    RECORD_NOT_FOUND(
        code = "ATT_106",
        userMessage = "Catatan presensi tidak ditemukan. Muat ulang lalu coba lagi.",
        logDetail = "operasi catatan ditolak: id tidak ditemukan",
    ),
    INVALID_LEAVE_TYPE(
        code = "ATT_107",
        userMessage = "Pilihan ini hanya untuk izin atau sakit. Pilih Izin atau Sakit.",
        logDetail = "tandai izin/sakit ditolak: tipe bukan IZIN/SAKIT",
    ),
    CHECKIN_REQUIRED(
        code = "ATT_108",
        userMessage = "Isi jam masuk dulu sebelum menyimpan.",
        logDetail = "koreksi jam ditolak: jam masuk kosong",
    ),
    CHECKOUT_NOT_AFTER_CHECKIN(
        code = "ATT_109",
        userMessage = "Jam pulang harus setelah jam masuk. Periksa kembali jam yang dipilih.",
        logDetail = "validasi waktu ditolak: jam pulang <= jam masuk",
    ),
    TIME_IN_FUTURE(
        code = "ATT_110",
        userMessage = "Jam tidak boleh melewati waktu sekarang. Periksa jam di perangkat lalu coba lagi.",
        logDetail = "validasi waktu ditolak: waktu melewati nowMillis",
    ),
    TIME_OUTSIDE_DAY(
        code = "ATT_111",
        userMessage = "Jam masuk dan jam pulang harus berada di tanggal catatan yang sama.",
        logDetail = "validasi waktu ditolak: tanggal lokal jam berbeda dengan tanggal catatan",
    ),
    INVALID_RECORD_FOR_TIMES(
        code = "ATT_112",
        userMessage = "Koreksi jam hanya berlaku untuk catatan hadir.",
        logDetail = "koreksi jam ditolak: tipe catatan bukan HADIR",
    ),
    NOTE_TOO_LONG(
        code = "ATT_201",
        userMessage = "Catatan terlalu panjang. Maksimal 140 karakter.",
        logDetail = "validasi catatan ditolak: panjang > 140 karakter",
    ),
    NAME_TOO_LONG(
        code = "ATT_202",
        userMessage = "Nama terlalu panjang. Maksimal 40 karakter.",
        logDetail = "validasi nama ditolak: panjang > 40 karakter",
    ),
    TARGET_HOURS_INVALID(
        code = "ATT_203",
        userMessage = "Target jam kerja harus angka 1 sampai 16.",
        logDetail = "validasi target jam ditolak: di luar rentang 1..16",
    ),
    STORAGE_READ_FAILED(
        code = "ATT_501",
        userMessage = "Catatan belum bisa dibuka. Coba tutup lalu buka lagi aplikasinya.",
        logDetail = "gagal membaca database lokal",
    ),
    STORAGE_WRITE_FAILED(
        code = "ATT_502",
        userMessage = "Perubahan belum tersimpan. Coba lagi sebentar lagi.",
        logDetail = "gagal menulis database lokal",
    ),
    INTERNAL(
        code = "ATT_500",
        userMessage = "Terjadi kendala di aplikasi. Coba lagi; bila masih berulang, buka ulang aplikasi.",
        logDetail = "kegagalan internal tak terduga",
    ),
    ;

    companion object {
        fun fromCode(code: String): ErrorCode? = entries.firstOrNull { it.code == code }
    }
}

/** Hasil operasi internal: sukses berisi nilai, gagal berisi kode + traceId. */
sealed interface AppResult<out T> {
    data class Ok<T>(val value: T) : AppResult<T>
    data class Fail(val error: ErrorCode, val traceId: String) : AppResult<Nothing>
}

/** Nilai bila sukses, null bila gagal. */
fun <T> AppResult<T>.valueOrNull(): T? = (this as? AppResult.Ok)?.value

/** Pembuat traceId pendek (8 karakter heksadesimal) untuk korelasi log lokal. */
object TraceId {
    fun next(): String = UUID.randomUUID().toString().replace("-", "").take(8)
}
