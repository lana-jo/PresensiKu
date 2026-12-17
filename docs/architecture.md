# Architecture — PresensiKu

> Status: v1.0.0, 2026-12-17. Keputusan arsitektur + ERD + alur (R95).
> Perubahan desain/arsitektur wajib memperbarui file ini di sesi yang sama.

## 1. Ringkasan arsitektur

Aplikasi Android satu modul (`:app`) dengan pola MVVM sederhana dan pemisahan
lapisan: UI Compose -> ViewModel -> port repository -> implementasi SQLDelight
-> SQLite lokal. Tidak ada server, tidak ada jaringan. Keputusan utama:
offline-first, dependency minimal (tanpa Hilt/Room/Navigation/WorkManager),
validasi berlapis (UI preventif, domain sebagai gate, constraint SQLite sebagai
lapis akhir). Trade-off: sinkronisasi antar-perangkat tidak tersedia; semua data
hilang bila aplikasi di-uninstall.

## 2. Diagram konteks (C4 level 1)

```mermaid
graph TD
  User[Pengguna] --> UI[UI Compose]
  UI --> VM[AppViewModel]
  VM --> Port[AttendanceRepository / SettingsRepository]
  Port --> Impl[SQLDelight Repository]
  Impl --> DB[(SQLite internal presensiku.db)]
  Impl --> Log[AppLog -> Logcat]
  VM --> Clock[AppClock: waktu + zona perangkat]
```

Tidak ada koneksi keluar: manifest tidak memuat izin INTERNET.

## 3. ERD

```mermaid
erDiagram
  ATTENDANCE {
    INTEGER id PK
    TEXT date UK "ISO yyyy-MM-dd, unik"
    TEXT type "HADIR | IZIN | SAKIT (CHECK)"
    INTEGER checkInAt "epoch ms, nullable"
    INTEGER checkOutAt "epoch ms, nullable"
    TEXT note "maks 140 karakter (validasi domain)"
    INTEGER createdAt
    INTEGER updatedAt
  }
  SETTINGS {
    TEXT settingKey PK
    TEXT value
  }
```

Aturan skema:
- `attendance.date` UNIQUE: satu catatan per tanggal lokal.
- `CHECK (type IN ('HADIR','IZIN','SAKIT'))`.
- `CHECK (type = 'HADIR' OR (checkInAt IS NULL AND checkOutAt IS NULL))`:
  izin/sakit tidak boleh punya jam.
- `CHECK (checkOutAt IS NULL OR (checkInAt IS NOT NULL AND checkOutAt > checkInAt))`:
  durasi tidak boleh negatif.
- Waktu disimpan epoch milidetik (UTC); tanggal lokal dihitung saat menulis
  memakai zona perangkat. Tidak ada tabel terpisah untuk pengguna (single-user).
- Retensi: data disimpan sampai pengguna menghapus catatan atau seluruh data.
- Indeks: `date` sudah unik (indeks otomatis); query bulan memakai range `date`,
  cukup untuk jumlah baris <= puluhan ribu.

## 4. Komponen & tanggung jawab

| Komponen | Teknologi | Tanggung jawab |
|----------|-----------|----------------|
| `MainActivity` | Activity Compose | edge-to-edge, memasang tema + root UI |
| `PresensiApplication` | Application | membuat `AppContainer` sekali per proses |
| `ui/PresensiApp` | Compose | 3 tab, SnackbarHost, tema |
| `ui/AppViewModel` | ViewModel + StateFlow | state layar, aksi, pemanggilan repository, pesan hasil |
| `domain/AttendanceRules` | Kotlin murni | validasi bisnis, sanitasi, ringkasan bulanan |
| `domain/Formatters` | java.time | format tanggal/jam/durasi bahasa Indonesia |
| `domain/Ports` | Kotlin | kontrak `AttendanceRepository`, `SettingsRepository` |
| `data/SqlAttendanceRepository` | SQLDelight | transaksi + validasi + pemetaan error |
| `data/SqlSettingsRepository` | SQLDelight | nama, target jam, tema |
| `data/PresensiDatabase` | SQLDelight/AndroidSqliteDriver | driver + skema |
| `core/AppResult`, `ErrorCode` | Kotlin | katalog error terpusat + traceId |
| `core/AppLog` | Android Logcat | log teknis tanpa PII |
| `core/AppClock` | java.time | sumber waktu/zona yang bisa diganti saat test |

## 5. ADR (Architecture Decision Records)

### ADR-001 — Offline lokal, tanpa backend
Status: Accepted.
Konteks: aplikasi presensi pribadi, permintaan "ringan", tidak ada kebutuhan
admin/payroll. Alternatif: backend + akun + sinkronisasi.
Keputusan: data hanya di SQLite internal perangkat; tanpa izin INTERNET.
Konsekuensi: privasi maksimal dan biaya nol; tidak ada multi-perangkat,
tidak ada pemulihan otomatis saat uninstall. Alternatif ditolak: backend
menambah kompleksitas, biaya, dan permukaan serangan tanpa kebutuhan nyata.

### ADR-002 — SQLDelight, bukan Room/Hilt/Navigation
Status: Accepted.
Konteks: butuh query SQL teruji JVM, dependency minimal, versi sudah terbukti
di proyek TaskKu pada mesin ini. Alternatif: Room (butuh KSP), Hilt (butuh
kodegen + memperbesar build), Navigation Compose (3 layar tidak butuh).
Keputusan: SQLDelight + driver JDBC untuk test; DI manual `AppContainer`;
navigasi tab via state Compose.
Konsekuensi: build ringan dan test repository cepat; boilerplate DI kecil dan
terbaca. Alternatif ditolak: menambah dependency dan waktu build.

### ADR-003 — Waktu epoch milidetik + tanggal ISO lokal
Status: Accepted.
Konteks: butuh durasi akurat dan pengelompokan per hari lokal.
Keputusan: simpan `checkInAt`/`checkOutAt` sebagai epoch ms; simpan `date`
ISO `yyyy-MM-dd` menurut zona perangkat saat catatan dibuat. Koreksi jam
memvalidasi tanggal lokal hasil konversi harus sama dengan `date`.
Konsekuensi: durasi tidak terpengaruh DST/perubahan zona; perubahan zona
setelah catatan dibuat tidak memindahkan catatan ke tanggal lain.
Alternatif ditolak: menyimpan jam "08:05" sebagai teks (rawan parsing dan
tidak menyimpan tanggal lengkap).

### ADR-004 — Katalog error terpusat + traceId
Status: Accepted.
Konteks: R86 mewajibkan pesan UI awam, detail teknis hanya di log, dan
korelasi error.
Keputusan: `enum ErrorCode` berisi kode, pesan UI, dan detail log; setiap
kegagalan membawa `traceId` 8 karakter; UI hanya menampilkan pesan UI.
Konsekuensi: pesan konsisten dan tidak membocorkan internals; kode baru wajib
ditambahkan ke katalog dan test katalog.
Alternatif ditolak: string error tersebar (tidak konsisten, mudah bocor).

### ADR-005 — Tanpa animasi kustom
Status: Accepted.
Konteks: aplikasi dibuka setiap hari, target ringan, tidak ada kebutuhan
motion untuk memahami state.
Keputusan: hanya animasi bawaan Material 3/Android; tidak ada animasi kustom.
Konsekuensi: tidak ada biaya frame tambahan dan otomatis menghormati
pengaturan animasi sistem. Alternatif ditolak: animasi status kartu
(menambah kompleksitas dan risiko jank tanpa manfaat yang terukur).

## 6. Alur data & sequence

### 6.1 Absen masuk
```mermaid
sequenceDiagram
  participant U as Pengguna
  participant UI as HomeScreen
  participant VM as AppViewModel
  participant R as SqlAttendanceRepository
  participant D as SQLite
  U->>UI: tap "Absen Masuk"
  UI->>VM: checkIn()
  VM->>R: checkIn()
  R->>R: validasi AttendanceRules.checkInError + sanitasi
  R->>D: BEGIN; SELECT by date; INSERT; COMMIT
  D-->>R: record baru
  R-->>VM: Ok(record)
  VM->>VM: refresh state (today, bulan, ringkasan)
  VM-->>UI: ActionOutcome(success, "Absen masuk tercatat pukul 08.05.")
  UI-->>U: snackbar + status Sedang Bekerja
```

### 6.2 Absen pulang
Sama seperti 6.1, dengan validasi tambahan: harus ada catatan HADIR tanpa jam
pulang, dan waktu sekarang harus setelah jam masuk. Durasi = pulang - masuk.

### 6.3 Koreksi jam / hapus
UI membuka detail -> dialog -> `correctTimes`/`updateNote`/`deleteRecord`.
Repository memvalidasi terhadap record yang ada, lalu update/delete dalam
transaksi; kegagalan mengembalikan kode error tanpa mengubah data lama.

## 7. Keamanan (threat model ringkas)

- Aset: catatan kehadiran + nama panggilan (PII ringan). Trust boundary:
  aplikasi/perangkat, tanpa server.
- STRIDE: spoofing (tidak ada auth; aplikasi pribadi, akses mengikuti kunci
  layar perangkat), tampering (data internal aplikasi, tidak diekspos),
  information disclosure (tanpa izin internet, `allowBackup=false`, log tanpa
  isi catatan/nama), DoS (input dibatasi, database kecil), elevation (tidak
  ada komponen exported selain launcher activity).
- Anti-leak: error UI hanya pesan katalog; log hanya kode + traceId + kelas
  exception (tanpa pesan mentah/nama/catatan).
- Detail lengkap: `docs/security.md`.

## 8. Non-fungsional & SLO

| Aspek | Target |
|-------|--------|
| Latensi simpan lokal | P95 < 200 ms (target; belum diukur di perangkat) |
| Startup | < 1.5 dtk ke layar Beranda (target; belum diukur di perangkat) |
| Ukuran APK release | <= 10 MB (target; diukur setelah APK rilis dibuat) |
| Availability | 100% offline (tidak bergantung layanan eksternal) |
| Aksesibilitas | WCAG 2.2 AA (R54) |

## 9. Deployment & env

- Hanya build lokal/CI menjadi APK; tidak ada server. Tidak ada environment
  dev/staging/prod terpisah karena tidak ada backend; data uji memakai database
  in-memory/JVM (R85).
- Rilis: `assembleRelease` (minify + shrink), tanda tangan kunci rilis (belum
  disiapkan; `[pending]`), distribusi manual/Play internal (belum ada).

## 10. Observability

- Log lokal (Logcat) dengan tag `PresensiKu`, hanya event + kode + traceId,
  tanpa PII. Tidak ada metrik/tracing jaringan karena tidak ada jaringan.
- Detail: `docs/observability.md`.

## 11. DR & backup

- Tidak ada backup cloud (privasi + `allowBackup=false`). Pemulihan dilakukan
  manual oleh pengguna lewat input ulang/koreksi. Ekspor-impor menjadi kandidat
  1.1.0. Backup database file tidak diekspos ke aplikasi lain.

## 12. Utang teknis & roadmap

| Utang | Pemilik | Jadwal |
|-------|---------|--------|
| Verifikasi visual di emulator/perangkat (R96) | Jon | sebelum rilis |
| Ukur ukuran APK + startup di perangkat | Jon | sebelum rilis |
| Ekspor CSV + pengingat harian | Jon | kandidat 1.1.0, menunggu keputusan |
| Kunci rilis + pipeline CI | Jon | sebelum distribusi |
