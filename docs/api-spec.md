# API Spec (kontrak) — PresensiKu

> Versi kontrak internal: v1 (2026-12-17). Aplikasi offline: **tidak ada API
> jaringan**. Kontrak yang berlaku adalah port repository internal + skema
> database. Format envelope/kode error tetap mengikuti R52/R86 agar konsisten
> bila sinkronisasi ditambahkan kelak. Endpoint HTTP: tidak relevan (tidak ada
> server, tidak ada izin INTERNET).

## 1. Envelope hasil internal

Semua operasi repository mengembalikan `AppResult<T>`:

```kotlin
sealed interface AppResult<out T> {
    data class Ok<T>(val value: T) : AppResult<T>
    data class Fail(val error: ErrorCode, val traceId: String) : AppResult<Nothing>
}
```

Padanan JSON (bila kelak ada sinkronisasi; belum dipakai di 1.0.0):

```json
{
  "success": true,
  "data": { "...": "..." },
  "error": null,
  "meta": { "traceId": "a1b2c3d4", "version": "v1" }
}
```

```json
{
  "success": false,
  "data": null,
  "error": { "code": "ATT_101", "message": "Kamu sudah absen masuk hari ini. Tekan Absen Pulang saat selesai bekerja." },
  "meta": { "traceId": "a1b2c3d4", "version": "v1" }
}
```

- `message` selalu `ErrorCode.userMessage` (bahasa awam, aksionabel).
- `traceId` 8 karakter untuk korelasi log lokal.
- Detail teknis (kelas exception, kode) hanya masuk log, tanpa PII.

## 2. Versioning (R37)

- Kontrak internal diberi versi `v1`; perubahan breaking (mis. field wajib
  baru pada record) menaikkan versi dan menyertakan migrasi database.
- Skema database saat ini versi 1 (tanpa migrasi). Perubahan skema wajib
  menambah file migrasi SQLDelight + test migrasi.
- Tidak ada silent schema change.

## 3. Autentikasi & otorisasi

- Tidak ada autentikasi aplikasi: data milik pengguna perangkat, dilindungi
  kunci layar Android dan sandbox aplikasi.
- Tidak ada RBAC/multi-tenant. Akses data hanya dari proses aplikasi sendiri.
- Rate limit tidak relevan (tanpa jaringan). Pencegahan klik ganda dilakukan
  di UI (`saving`) dan validasi idempotensi state (satu catatan per tanggal).

## 4. Port `AttendanceRepository`

Semua fungsi `suspend`, berjalan di dispatcher IO.

### `recordForDate(isoDate: String): AppResult<AttendanceRecord?>`
- Deskripsi: ambil catatan satu tanggal lokal (`yyyy-MM-dd`).
- Idempotency: read-only.
- Error: `ATT_501` (baca gagal).

### `recordsForMonth(yearMonth: YearMonth): AppResult<List<AttendanceRecord>>`
- Deskripsi: catatan dalam rentang awal..akhir bulan, urut tanggal menurun.
- Pagination: tidak perlu (satu bulan maks ~31 baris).
- Error: `ATT_501`.

### `checkIn(): AppResult<AttendanceRecord>`
- Deskripsi: catat HADIR hari ini dengan jam masuk = waktu sekarang.
- Idempotency: ya — panggilan kedua gagal `ATT_101`, bukan membuat baris baru.
- Error: `ATT_101`, `ATT_104`, `ATT_501`, `ATT_502`.

### `checkOut(): AppResult<AttendanceRecord>`
- Deskripsi: isi jam pulang pada catatan HADIR hari ini.
- Idempotency: ya — panggilan kedua gagal `ATT_102`.
- Error: `ATT_102`, `ATT_103`, `ATT_109`, `ATT_501`, `ATT_502`.

### `markLeave(type: AttendanceType, note: String): AppResult<AttendanceRecord>`
- Deskripsi: catat IZIN/SAKIT hari ini, tanpa jam; catatan opsional.
- Idempotency: ya — bila sudah ada catatan hari ini gagal `ATT_105`.
- Error: `ATT_105`, `ATT_106`, `ATT_201`, `ATT_501`, `ATT_502`.

### `updateNote(recordId: Long, note: String): AppResult<AttendanceRecord>`
- Deskripsi: ganti catatan (disanitasi, maks 140 karakter).
- Error: `ATT_106` (record tidak ada), `ATT_201`, `ATT_501`, `ATT_502`.

### `correctTimes(recordId: Long, checkInAt: Long?, checkOutAt: Long?): AppResult<AttendanceRecord>`
- Deskripsi: koreksi jam masuk/pulang catatan HADIR.
- Aturan: record harus HADIR; jam masuk wajib; jam pulang opsional; keduanya
  di tanggal lokal record, tidak di masa depan, pulang > masuk.
- Error: `ATT_106`, `ATT_108`–`ATT_112`, `ATT_501`, `ATT_502`.

### `deleteRecord(recordId: Long): AppResult<Unit>`
- Deskripsi: hapus satu catatan.
- Error: `ATT_106`, `ATT_501`, `ATT_502`.

### `clearAll(): AppResult<Unit>`
- Deskripsi: hapus seluruh catatan presensi dan pengaturan (dipakai tombol
  "Hapus semua data").
- Idempotency: ya — data kosong tetap sukses.
- Error: `ATT_501`, `ATT_502`.

## 5. Port `SettingsRepository`

### `load(): AppResult<AppSettings>`
- Deskripsi: baca nama, target jam (default 8), tema (default ikut sistem).
- Error: `ATT_501` (nilai rusak/tidak terbaca -> default + log).

### `setName(rawName: String): AppResult<String>`
- Deskripsi: sanitasi + simpan nama panggilan (maks 40, boleh kosong).
- Error: `ATT_202`, `ATT_501`, `ATT_502`.

### `setTargetHours(rawHours: Int): AppResult<Int>`
- Deskripsi: simpan target jam kerja 1–16.
- Error: `ATT_203`, `ATT_501`, `ATT_502`.

### `setThemeMode(mode: ThemeMode): AppResult<Unit>`
- Deskripsi: simpan mode tema (`system`/`light`/`dark`).
- Error: `ATT_501`, `ATT_502`.

## 6. Skema data

Lihat ERD di `docs/architecture.md` §3. Kontrak kolom:

| Kolom | Tipe | Null | Aturan |
|-------|------|------|--------|
| id | INTEGER | tidak | PK autoincrement |
| date | TEXT | tidak | ISO `yyyy-MM-dd`, UNIQUE |
| type | TEXT | tidak | CHECK HADIR/IZIN/SAKIT |
| checkInAt | INTEGER | ya | epoch ms; wajib untuk HADIR yang dikoreksi |
| checkOutAt | INTEGER | ya | epoch ms; > checkInAt bila ada |
| note | TEXT | tidak | default ''; maks 140 (domain) |
| createdAt | INTEGER | tidak | epoch ms |
| updatedAt | INTEGER | tidak | epoch ms |
| settings.settingKey | TEXT | tidak | PK (`name`, `targetHours`, `themeMode`) |
| settings.value | TEXT | tidak | nilai tersimpan |

## 7. Contoh flow (request-response internal)

```
checkIn()
  -> AppResult.Ok(AttendanceRecord(id=1, date="2026-12-17", type=HADIR,
       checkInAt=..., checkOutAt=null, note="", ...))

checkIn() lagi
  -> AppResult.Fail(ALREADY_CHECKED_IN, traceId="1f2e3d4c")

checkOut()
  -> AppResult.Ok(AttendanceRecord(... checkOutAt=...))

correctTimes(id=1, checkInAt=<besok>, checkOutAt=null)
  -> AppResult.Fail(TIME_IN_FUTURE, traceId="...")
```

## 8. Batasan & rate limit

- Tidak ada rate limit jaringan. Batas input: catatan 140 karakter, nama 40,
  target 1–16, satu catatan per tanggal.
- Tidak ada webhook (tidak ada integrasi eksternal).

## 9. Break / deprecation log

| Versi | Tanggal | Perubahan |
|-------|---------|-----------|
| v1 | 2026-12-17 | Kontrak awal (rilis 1.0.0) |
