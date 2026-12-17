# Testing Guide — PresensiKu

> v1.0.0, 2026-12-17. R14 unit+integrasi+e2e+load, R85 isolasi tes, R70
> regression. Status: kasus uji tersedia; hasil nyata dicatat di §10.

## 1. Strategi & piramida tes

| Level | Cakupan | Framework | Target |
|-------|---------|-----------|--------|
| Unit domain | `AttendanceRules`, `Formatters`, katalog error | JUnit4 + kotlin.test (JVM) | semua cabang logika |
| Integration data | repository SQLDelight + SQLite in-memory (JDBC) | JUnit4 + kotlin.test | semua operasi + constraint |
| E2E/UI | alur Beranda/Riwayat/Pengaturan di perangkat | manual di emulator/perangkat | `[pending]` — belum ada emulator |
| Load | tidak relevan (tanpa server; operasi lokal) | - | pemicu: ADR-001 |

- Coverage keseluruhan: target 100% untuk lapisan domain + data (R14).
  Lapisan UI diuji manual di perangkat (belum terverifikasi di sesi ini).
- Gap yang disadari: UI Compose tidak punya UI test otomatis (tidak ada
  emulator/perangkat di mesin build).

## 2. Cara menjalankan

Semua perintah dari root proyek (filesystem NTFS noexec -> pakai `bash`):

```bash
rtk err "bash ./gradlew :app:testDebugUnitTest"
rtk err "bash ./gradlew :app:assembleDebug"
rtk err "bash ./gradlew :app:lintDebug"
```

- Isolasi tes (R85): unit/integration test memakai SQLite **in-memory** dan
  jam palsu (`AppClock` tetap) — tidak menyentuh data asli pengguna.
- CI/CD: belum ada workflow (`[pending]`).

## 3. Isolasi tes (R85)

- Database uji: `JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)` + skema dibuat
  ulang tiap test; tidak memakai file `presensiku.db` perangkat.
- Waktu uji: `AppClock` dengan nilai tetap + `ZoneId.of("Asia/Jakarta")`;
  tidak bergantung jam/zona mesin.
- Tidak ada akun/aset/API asli yang dipakai.

## 4. Kasus uji per fitur (peta user story -> test)

| US | Kasus | Input | Expected | Layer |
|----|-------|-------|----------|-------|
| US-1 | check-in sukses | belum ada catatan, now 08:05 | Ok, record HADIR, checkInAt = now, note "" | unit + integration |
| US-1 | check-in kedua | sudah HADIR | Fail ATT_101 ALREADY_CHECKED_IN | unit + integration |
| US-1 | check-in saat izin/sakit | sudah IZIN | Fail ATT_104 DAY_OFF_RECORDED | unit + integration |
| US-2 | check-out sukses | HADIR 08:05, now 17:10 | Ok, checkOutAt = now, durasi 9j05m | unit + integration |
| US-2 | check-out tanpa check-in | tidak ada catatan | Fail ATT_103 NOT_CHECKED_IN | unit + integration |
| US-2 | check-out kedua | sudah pulang | Fail ATT_102 ALREADY_CHECKED_OUT | unit + integration |
| US-2 | check-out jam mundur | now <= checkInAt | Fail ATT_109 CHECKOUT_NOT_AFTER_CHECKIN | integration |
| US-3 | tandai izin sukses | type IZIN, note "Kontrol dokter" | Ok, tanpa jam, note tersimpan | integration |
| US-3 | tandai sakit sukses | type SAKIT | Ok, tanpa jam | integration |
| US-3 | tandai saat sudah ada catatan | sudah HADIR | Fail ATT_105 ALREADY_RECORDED_TODAY | integration |
| US-3 | type HADIR ditolak | type HADIR | Fail ATT_107 INVALID_LEAVE_TYPE | unit |
| US-3 | catatan > 140 | 141 karakter | Fail ATT_201 NOTE_TOO_LONG | unit + integration |
| US-3 | sanitasi catatan | newline/tab/control char + spasi tepi | control char dibuang, trim | unit |
| US-4 | rekap bulan | 2 HADIR lengkap, 1 HADIR tanpa pulang, 1 IZIN, 1 SAKIT | hadir 3, izin 1, sakit 1, total = jumlah durasi lengkap, incomplete 1 | unit + integration |
| US-4 | query bulan | catatan bulan lain + bulan ini | hanya bulan ini, urut tanggal menurun | integration |
| US-5 | ubah catatan sukses | note valid | Ok, updatedAt berubah | integration |
| US-5 | ubah catatan record hilang | id tidak ada | Fail ATT_106 RECORD_NOT_FOUND | integration |
| US-5 | koreksi jam sukses | masuk 08:00, pulang 17:00 di tanggal record | Ok | unit + integration |
| US-5 | koreksi tanpa jam masuk | checkInAt null | Fail ATT_108 CHECKIN_REQUIRED | unit |
| US-5 | koreksi pulang <= masuk | pulang 07:00 | Fail ATT_109 | unit + integration |
| US-5 | koreksi waktu masa depan | jam > now | Fail ATT_110 TIME_IN_FUTURE | unit |
| US-5 | koreksi beda tanggal | jam di hari lain | Fail ATT_111 TIME_OUTSIDE_DAY | unit |
| US-5 | koreksi catatan izin | type IZIN | Fail ATT_112 INVALID_RECORD_FOR_TIMES | unit + integration |
| US-5 | hapus catatan | id ada | Ok; selectById null | integration |
| US-5 | hapus catatan hilang | id tidak ada | Fail ATT_106 | integration |
| US-6 | simpan nama | "  Budi  " | Ok "Budi" | integration |
| US-6 | nama kosong | "   " | Ok "" (hapus sapaan nama) | integration |
| US-6 | nama > 40 | 41 karakter | Fail ATT_202 | unit + integration |
| US-6 | target jam batas | 1 dan 16 | Ok | unit + integration |
| US-6 | target jam invalid | 0 dan 17 | Fail ATT_203 | unit + integration |
| US-6 | tema tersimpan | DARK lalu load | themeMode DARK | integration |
| US-7 | hapus semua data | ada catatan + settings | semua kosong, settings default | integration |
| US-7 | hapus semua data saat kosong | data kosong | tetap Ok (idempoten) | integration |
| US-8 | tanpa internet | manifest | tidak ada izin INTERNET | inspeksi manifest |
| Error | katalog error | semua enum | kode unik ATT_nnn, pesan tanpa jargon/emoji | unit |
| DB | constraint DB | insert checkOut < checkIn langsung | SQLite menolak | integration |
| Format | durasi/jam/tanggal | nilai tetap Asia/Jakarta | format Indonesia benar | unit |

**Setiap error path dipasangkan dengan success path** pada tabel di atas.

## 5. Matrix regression

| Komponen | Regression test | Fail-before | Pass-after | Di CI |
|----------|-----------------|-------------|------------|-------|
| Validasi domain | `AttendanceRulesTest` | n/a (fitur baru) | ya (lihat §10) | belum ada CI |
| Repository + DB | `SqlAttendanceRepositoryTest` | n/a (fitur baru) | ya (lihat §10) | belum ada CI |
| Pengaturan | `SqlSettingsRepositoryTest` | n/a (fitur baru) | ya (lihat §10) | belum ada CI |
| Formatter | `FormattersTest` | n/a (fitur baru) | ya (lihat §10) | belum ada CI |
| Katalog error | `ErrorCatalogTest` | n/a (fitur baru) | ya (lihat §10) | belum ada CI |

## 6. Skenario load & stress

Tidak relevan untuk server (tanpa backend; pemicu ADR-001). Operasi lokal
dengan data <= ~1 baris/hari. Target latensi simpan P95 < 200 ms diukur di
perangkat nyata: `[pending]`.

## 7. A11y & visual test

- Otomatis: kontras token dihitung dengan rumus WCAG (lihat `design.md` §1.1).
- Manual (wajib sebelum rilis, `[pending]`): TalkBack, ukuran font 200%,
  mode gelap/terang, touch target di emulator/perangkat (R96).
- Axe/Lighthouse tidak berlaku (aplikasi native, bukan web).

## 8. Uji asap manual di perangkat (checklist)

1. Pasang APK debug, buka aplikasi -> Beranda tampil tanpa crash.
2. Absen Masuk -> snackbar sukses, status Sedang Bekerja, jam masuk terisi.
3. Tutup paksa (Recents -> swipe) lalu buka lagi -> catatan masih ada.
4. Absen Pulang -> dialog konfirmasi -> status selesai, durasi tampil.
5. Riwayat -> pindah bulan -> detail -> ubah catatan -> koreksi jam -> hapus.
6. Tandai Izin/Sakit -> catatan muncul di riwayat tanpa jam.
7. Pengaturan -> ubah nama/target/tema (terang + gelap) -> konsisten setelah
   buka ulang.
8. Hapus semua data -> Beranda kembali "Belum absen", pengaturan default.

## 9. Security test

- Unit/integration: pesan error bebas internals (`ErrorCatalogTest`),
  constraint DB menolak state invalid, sanitasi input.
- Inspeksi: manifest tanpa izin INTERNET/berbahaya, hanya MainActivity yang
  exported, `allowBackup=false`, tidak ada secret di repo.
- Pen-test formal/dependency scan CI: `[pending]`.

## 10. Hasil nyata & coverage

- Perintah dijalankan: lihat laporan akhir sesi 2026-12-17 dan log build lokal
  (`.build-logs/`, tidak di-commit).
- Hasil: `[diisi setelah run]` — jumlah test lulus/gagal, ukuran APK debug,
  ukuran APK release bila sudah dibuat.
- Klaim lolos hanya sah bila output nyata dirujuk (R77/R84).
