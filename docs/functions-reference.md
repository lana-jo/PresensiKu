# Functions Reference — PresensiKu

> Status: v1.0.0, 2026-12-17. Dokumen wajib R93 (strict zcode & antigravity) dan R97
> (template production-ready): katalog fungsi utama di seluruh codebase.
> Aturan: wajib dibaca sebelum mengubah kode, dan diperbarui bila fungsi diubah.

## 1. Core (`com.presensiku.app.core`)

### `AppClock`
- `nowMillis(): Long`: mengembalikan waktu saat ini dalam epoch milidetik (default `System.currentTimeMillis()`).
- `zone(): ZoneId`: mengembalikan zona waktu aktif (default `ZoneId.systemDefault()`).
- `nowDate(): LocalDate`: mengembalikan tanggal lokal saat ini menurut zona aktif.
- `localDateOf(epochMillis: Long): LocalDate`: mengonversi epoch milidetik ke `LocalDate` pada zona aktif.

### `AppLog` / `LogcatAppLog` / `NoopAppLog`
- `warn(tag, event, traceId, code)`: mencatat peringatan ke Logcat tanpa PII.
- `error(tag, event, traceId, code, detail)`: mencatat error sistem ke Logcat dengan nama kelas exception yang aman (`Throwable.safeLogDetail()`).

### `AppResult` / `ErrorCode` / `TraceId`
- `ErrorCode.fromCode(code: String)`: mencari enum berdasarkan kode string (mis. `"ATT_101"`).
- `AppResult.valueOrNull()`: mengembalikan nilai jika `Ok`, atau `null` jika `Fail`.
- `TraceId.next()`: menghasilkan string heksadesimal 8 karakter untuk korelasi log.

---

## 2. Domain (`com.presensiku.app.domain`)

### `AttendanceRules`
- `sanitizeNote(raw: String): String`: membuang karakter kontrol ISO (termasuk newline/tab) lalu `trim()` pada catatan.
- `sanitizeName(raw: String): String`: membuang karakter kontrol ISO lalu `trim()` pada nama panggilan.
- `noteError(sanitized: String): ErrorCode?`: mengembalikan `NOTE_TOO_LONG` jika panjang > 140 karakter.
- `nameError(sanitized: String): ErrorCode?`: mengembalikan `NAME_TOO_LONG` jika panjang > 40 karakter.
- `targetHoursError(hours: Int): ErrorCode?`: mengembalikan `TARGET_HOURS_INVALID` jika di luar rentang 1..16.
- `checkInError(existing: AttendanceRecord?): ErrorCode?`: memvalidasi apakah absen masuk diizinkan (gagal jika sudah ada catatan HADIR atau IZIN/SAKIT).
- `checkOutError(existing: AttendanceRecord?): ErrorCode?`: memvalidasi apakah absen pulang diizinkan (gagal jika tidak ada catatan HADIR aktif atau sudah pulang).
- `markLeaveError(existing: AttendanceRecord?, type: AttendanceType): ErrorCode?`: memvalidasi penandaan izin/sakit (gagal jika sudah ada catatan di tanggal tersebut atau tipe bukan IZIN/SAKIT).
- `updateNoteError(existing: AttendanceRecord?, cleanNote: String): ErrorCode?`: memvalidasi perubahan catatan (gagal jika catatan kepanjangan).
- `correctTimesError(existing: AttendanceRecord?, inAt: Long?, outAt: Long?, nowMillis: Long, zone: ZoneId): ErrorCode?`: memvalidasi koreksi jam (harus catatan HADIR, jam masuk wajib, berada di tanggal yang sama dengan catatan, tidak di masa depan, dan pulang > masuk).
- `summarize(records: List<AttendanceRecord>): MonthSummary`: menghitung rekap bulanan (jumlah hari hadir, izin, sakit, total durasi kerja, dan hari hadir belum pulang).

### `Formatters`
- `timeOfDay(epochMillis: Long, zone: ZoneId): String`: format jam `"HH:mm"`.
- `timeWithSeconds(epochMillis: Long, zone: ZoneId): String`: format jam `"HH:mm:ss"`.
- `longDate(date: LocalDate): String`: format tanggal `"Kamis, 17 Desember 2026"` (ID).
- `shortWeekday(date: LocalDate): String`: format hari `"Kam"`.
- `monthYear(month: YearMonth): String`: format bulan `"Desember 2026"`.
- `duration(millis: Long): String`: format durasi `"8 jam 15 mnt"` atau `"45 mnt"`.
- `isoDate(date: LocalDate): String`: format ISO `"yyyy-MM-dd"`.
- `parseIsoDate(iso: String): LocalDate`: mengurai string ISO ke `LocalDate`.
- `combine(date: LocalDate, hour: Int, minute: Int, zone: ZoneId): Long`: menggabungkan tanggal dan jam menjadi epoch milidetik.
- `progressFraction(workedMillis: Long, targetHours: Int): Float`: menghitung rasio progres 0f..1f terhadap target jam.

---

## 3. Data & Repository (`com.presensiku.app.data`)

### `SqlAttendanceRepository`
- `recordForDate(isoDate: String): AppResult<AttendanceRecord?>`: mengambil catatan satu tanggal.
- `recordsForMonth(yearMonth: YearMonth): AppResult<List<AttendanceRecord>>`: mengambil catatan satu bulan.
- `checkIn(): AppResult<AttendanceRecord>`: mencatat hadir dan jam masuk.
- `checkOut(): AppResult<AttendanceRecord>`: mengisi jam pulang.
- `markLeave(type, note): AppResult<AttendanceRecord>`: menandai izin atau sakit.
- `updateNote(recordId, note): AppResult<AttendanceRecord>`: memperbarui catatan bebas.
- `correctTimes(recordId, inAt, outAt): AppResult<AttendanceRecord>`: mengoreksi jam masuk/pulang.
- `deleteRecord(recordId): AppResult<Unit>`: menghapus satu catatan.
- `clearAll(): AppResult<Unit>`: menghapus seluruh catatan presensi dan pengaturan.

### `SqlSettingsRepository`
- `load(): AppResult<AppSettings>`: membaca nama, target jam, dan tema.
- `setName(rawName: String): AppResult<String>`: menyimpan nama panggilan.
- `setTargetHours(rawHours: Int): AppResult<Int>`: menyimpan target jam kerja.
- `setThemeMode(mode: ThemeMode): AppResult<Unit>`: menyimpan mode tema.

### `AppContainer`
- Menyediakan instans `clock`, `log`, `attendanceRepository`, dan `settingsRepository` satu kali per proses aplikasi.

---

## 4. UI / Compose (`com.presensiku.app.ui`)

### `AppViewModel`
- Mengelola state layar (`AppUiState`), memuat ulang data saat init dan resume, serta mengeksekusi aksi repository dan mengembalikan `ActionOutcome`.

### Komponen (`ui/components`)
- `PrimaryButton`: tombol utama tinggi 56dp berbentuk pill dengan indikator muat opsional.
- `SecondaryButton`: tombol sekunder bergaris pinggir.
- `StampBadge`: lencana status dengan warna kontras (Belum absen, Sedang bekerja, Selesai, Izin, Sakit).
- `PerforatedDivider`: garis pemisah dekoratif berlubang di sisi kiri-kanan (tanpa semantics).
- `FormField`: pembungkus `OutlinedTextField` dengan validasi dan batas input.
- `ConfirmDialog`: dialog konfirmasi standar atau destruktif.

### Layar (`ui/screens`)
- `HomeScreen`: kartu absen hero (jam berjalan, tombol aksi, progres target, catatan).
- `HistoryScreen`: rekap bulanan (2x2 grid) dan daftar riwayat dengan navigator bulan.
- `RecordDetailSheet`: sheet detail catatan untuk ubah catatan, koreksi jam, atau hapus.
- `SettingsScreen`: pengaturan profil, target jam, tema, dan hapus semua data.
