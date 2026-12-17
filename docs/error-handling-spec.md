# Error Handling Spec — PresensiKu

> v1.0.0, 2026-12-17. R92/R86: response chain utuh UI -> ViewModel -> domain ->
> database, validasi berlapis, anti-leak, katalog error terpusat.
> Sumber tunggal kode error: `app/src/main/kotlin/com/presensiku/app/core/AppResult.kt`
> (`enum class ErrorCode`). Dilarang hardcode string error di tempat lain.

## 1. Prinsip

1. **Success & error utuh di tiap lapis**: UI (feedback + validasi preventif),
   ViewModel (`ActionOutcome`), domain (`AttendanceRules` -> `ErrorCode?`),
   database (CHECK/UNIQUE constraint + `AppResult.Fail`).
2. **Validasi berlapis**: UI/UX mencegah input invalid sejak mengetik; domain
   adalah gerbang kebenaran; SQLite constraint lapis terakhir.
3. **Anti-leak (R86)**: UI hanya menerima `ErrorCode.userMessage`. Stack trace,
   nama class/method, query, path, versi kode, dan istilah HTTP tidak pernah
   tampil di UI.
4. **Pesan UI = awam + aksionabel** (apa terjadi + apa harus dilakukan).
5. **Log teknis + traceId**, tanpa secret/PII (R62): hanya event, kode,
   traceId, dan nama kelas exception (`Throwable.safeLogDetail()`).
6. **Fail fast di boundary**: validasi sebelum tulis; tidak ada state invalid
   yang diproses.
7. **Idempotensi** (R27): absen masuk kedua, absen pulang kedua, dan tandai
   izin/sakit kedua ditolak dengan kode stabil; tombol dinonaktifkan saat
   `saving` mencegah klik ganda.

## 2. Validasi preventif input (R86) — sisi klien hanya UX

| Field | Aturan preventif saat ketik/paste | Validasi domain (gate) |
|-------|-----------------------------------|------------------------|
| Catatan izin/sakit/edit | satu baris, karakter kontrol dibuang, dipotong saat mengetik/menempel maks 140 | `sanitizeNote` + `noteError` -> `ATT_201` |
| Nama panggilan | satu baris, karakter kontrol dibuang, maks 40 | `sanitizeName` + `nameError` -> `ATT_202` |
| Target jam per hari | hanya digit, maks 2 karakter, rentang 1–16 dicek saat simpan | `targetHoursError` -> `ATT_203` |
| Jam koreksi | dipilih lewat pemilih jam (tidak ada teks bebas) | `correctTimesError` -> `ATT_106`, `ATT_108`–`ATT_112` |
| Tombol absen/simpan | nonaktif selama `saving` | validasi state (satu catatan per tanggal) |

Tidak ada field email/no HP/password di aplikasi ini, sehingga aturan khusus
field tersebut tidak berlaku (tidak ada dampak).

## 3. Katalog error (pusat)

Format kode `ATT_nnn`. Kolom "Pesan UI" adalah `ErrorCode.userMessage` apa
adanya; kolom "Penyebab (log saja)" adalah `logDetail` internal.

| Kode | Enum | Lapisan | Pesan UI (awam, aksionabel) | Penyebab (log saja) |
|------|------|---------|------------------------------|---------------------|
| ATT_101 | ALREADY_CHECKED_IN | domain | Kamu sudah absen masuk hari ini. Tekan Absen Pulang saat selesai bekerja. | check-in ditolak: catatan HADIR dengan jam masuk sudah ada |
| ATT_102 | ALREADY_CHECKED_OUT | domain | Absen pulang hari ini sudah tercatat. | jam pulang sudah terisi |
| ATT_103 | NOT_CHECKED_IN | domain | Kamu belum absen masuk hari ini. Tekan Absen Masuk dulu. | check-out tanpa catatan HADIR aktif |
| ATT_104 | DAY_OFF_RECORDED | domain | Hari ini sudah ditandai izin atau sakit. Hapus catatan itu dulu di Riwayat bila ingin absen masuk. | check-in saat catatan izin/sakit ada |
| ATT_105 | ALREADY_RECORDED_TODAY | domain | Hari ini sudah punya catatan presensi. Hapus catatan itu dulu di Riwayat bila ingin menggantinya. | tandai izin/sakit saat catatan sudah ada |
| ATT_106 | RECORD_NOT_FOUND | domain | Catatan presensi tidak ditemukan. Muat ulang lalu coba lagi. | id catatan tidak ditemukan |
| ATT_107 | INVALID_LEAVE_TYPE | domain | Pilihan ini hanya untuk izin atau sakit. Pilih Izin atau Sakit. | tipe bukan IZIN/SAKIT |
| ATT_108 | CHECKIN_REQUIRED | domain | Isi jam masuk dulu sebelum menyimpan. | koreksi jam tanpa jam masuk |
| ATT_109 | CHECKOUT_NOT_AFTER_CHECKIN | domain | Jam pulang harus setelah jam masuk. Periksa kembali jam yang dipilih. | jam pulang <= jam masuk |
| ATT_110 | TIME_IN_FUTURE | domain | Jam tidak boleh melewati waktu sekarang. Periksa jam di perangkat lalu coba lagi. | waktu > now |
| ATT_111 | TIME_OUTSIDE_DAY | domain | Jam masuk dan jam pulang harus berada di tanggal catatan yang sama. | tanggal lokal waktu != tanggal catatan |
| ATT_112 | INVALID_RECORD_FOR_TIMES | domain | Koreksi jam hanya berlaku untuk catatan hadir. | koreksi pada catatan izin/sakit |
| ATT_201 | NOTE_TOO_LONG | domain | Catatan terlalu panjang. Maksimal 140 karakter. | panjang catatan > 140 |
| ATT_202 | NAME_TOO_LONG | domain | Nama terlalu panjang. Maksimal 40 karakter. | panjang nama > 40 |
| ATT_203 | TARGET_HOURS_INVALID | domain | Target jam kerja harus angka 1 sampai 16. | target di luar 1..16 |
| ATT_500 | INTERNAL | data | Terjadi kendala di aplikasi. Coba lagi; bila masih berulang, buka ulang aplikasi. | kegagalan internal/baris korup |
| ATT_501 | STORAGE_READ_FAILED | data | Catatan belum bisa dibuka. Coba tutup lalu buka lagi aplikasinya. | exception saat baca SQLite |
| ATT_502 | STORAGE_WRITE_FAILED | data | Perubahan belum tersimpan. Coba lagi sebentar lagi. | exception saat tulis SQLite |

## 4. Bentuk hasil per lapis

- Repository: `AppResult.Ok(value)` atau `AppResult.Fail(error, traceId)`.
- ViewModel: `ActionOutcome(success: Boolean, message: String)`; `message`
  sukses ditulis ViewModel, `message` gagal = `error.userMessage`.
- UI: snackbar untuk umpan balik aksi; dialog tetap terbuka + teks error inline
  berwarna `error` bila aksi dari dialog gagal. State tidak berubah saat gagal.

## 5. Katalog per aksi

| Aksi | Success (UI) | Kode error yang mungkin | Perilaku UI saat gagal |
|------|--------------|-------------------------|------------------------|
| Absen masuk | snackbar "Absen masuk tercatat pukul HH:mm." + status Sedang Bekerja | ATT_101, ATT_104, ATT_501, ATT_502 | snackbar pesan; state tetap |
| Absen pulang | dialog konfirmasi -> snackbar "Absen pulang tercatat. Total kerja X." | ATT_102, ATT_103, ATT_109, ATT_501, ATT_502 | dialog tetap + inline error |
| Tandai izin/sakit | sheet -> snackbar "Catatan izin/sakit tersimpan." | ATT_105, ATT_107, ATT_201, ATT_501, ATT_502 | sheet tetap + inline error |
| Ubah catatan | snackbar "Catatan tersimpan." | ATT_106, ATT_201, ATT_501, ATT_502 | dialog tetap + inline error |
| Koreksi jam | snackbar "Jam presensi diperbarui." | ATT_106, ATT_108–ATT_112, ATT_501, ATT_502 | dialog tetap + inline error |
| Hapus catatan | snackbar "Catatan dihapus." | ATT_106, ATT_501, ATT_502 | dialog tetap + inline error |
| Simpan nama | snackbar "Nama tersimpan." / "Nama panggilan dihapus." | ATT_202, ATT_501, ATT_502 | snackbar pesan; draft tetap |
| Simpan target jam | snackbar "Target jam kerja tersimpan." | ATT_203, ATT_501, ATT_502 | error inline di field |
| Ganti tema | langsung berubah (tanpa snackbar sukses) | ATT_501, ATT_502 | snackbar pesan; pilihan tetap |
| Hapus semua data | dialog -> snackbar "Semua data sudah dihapus." | ATT_501, ATT_502 | snackbar pesan |
| Muat Beranda/Riwayat | data tampil | ATT_501, ATT_500 | state kosong + snackbar saat refresh manual |

## 6. Anti-fraud (R88) — penerapan pada domain presensi

- Nilai/state (tanggal, jam, tipe, durasi) dihitung di domain/repository, bukan
  dari input UI; UI hanya mengirim intent (mis. "checkIn", pilihan jam koreksi).
- Transisi state divalidasi: tidak boleh lompat (pulang tanpa masuk ditolak),
  satu catatan per tanggal (UNIQUE).
- Mutasi idempoten dari sisi klik ganda: `saving` guard + validasi state.
- Tidak ada transaksi finansial/pembayaran di aplikasi ini (tidak relevan);
  tidak ada webhook/pihak ketiga.

## 7. Logging & observability error

- Format log lokal: `event=<nama> code=<ATT_nnn> traceId=<8 hex> detail=<NamaKelasException>`.
- Dilarang menulis nama, isi catatan, jam presensi, atau isi exception mentah
  ke log (R62).
- Alert produksi tidak ada (aplikasi lokal); pemantauan lewat log perangkat
  saat pengujian manual.

## 8. Matrix uji error

Setiap kode di §3 punya kasus uji di `docs/testing-guide.md` §4 (unit domain,
repository in-memory, dan katalog error) dipasangkan dengan jalur suksesnya.
