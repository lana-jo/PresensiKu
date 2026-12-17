# Changelog — PresensiKu

> Format mengikuti R87: tanggal, kategori, ringkasan bahasa awam, referensi.
> Kategori: Added / Changed / Fixed / Removed / Security / Deprecated.
> Tiap perubahan wajib punya entri di commit yang sama.

## 2026-12-17

### Added
- Aplikasi presensi Android ringan "PresensiKu" dibuat: absen masuk/pulang
  satu tap, tandai izin/sakit dengan catatan singkat, riwayat bulanan dengan
  ringkasan jam, koreksi jam/catatan, hapus catatan, serta pengaturan nama,
  target jam kerja, tema, dan hapus semua data. Semua data tersimpan di
  perangkat tanpa akun dan tanpa internet. Referensi: iterasi awal 2026-12-17
- Integrasi pelacakan koordinat GPS (latitude & longitude) otomatis saat absen
  masuk dengan manajemen izin runtime (`ACCESS_FINE_LOCATION` dan
  `ACCESS_COARSE_LOCATION`) secara mulus. Referensi: commit terkait pelacakan lokasi.
- Dokumentasi production-ready (R92/R97): PRD, arsitektur, desain, kontrak
  internal, error handling, keamanan, infra, observability, data governance,
  testing guide, runbook, user guide, functions reference, biaya, SLA, mobile.
  Referensi: iterasi awal 2026-12-17.

### Changed
- Tidak ada (rilis pertama).

### Fixed
- Pemulihan otomatis (auto-recover) database SQLite jika terjadi perbedaan skema
  saat peningkatan versi aplikasi, mencegah crash pada perangkat fisik.
  Referensi: commit a50b37c.

### Security
- Privasi bawaan: tanpa izin internet, `allowBackup=false`, log tanpa data
  pribadi, error hanya menampilkan pesan awam. Referensi: iterasi awal 2026-12-17.

### Removed
- Tidak ada.

### Deprecated
- Tidak ada.
