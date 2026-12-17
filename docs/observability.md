# Observability — PresensiKu

> v1.0.0, 2026-12-17. R15 log terstruktur + metrik + tracing + alert; R56
> synthetic; R62 redaksi; R57 SLA. Aplikasi offline lokal: tidak ada backend,
> jadi observability terbatas pada log perangkat dan verifikasi lokal.

## 1. Logging

- Implementasi: `core/LogcatAppLog.kt` (tag `PresensiKu`) untuk error sistem;
  log berjalan di perangkat pengguna (Logcat), tidak dikirim ke mana pun.
- Format: `event=<namaOperasi> code=<ATT_nnn> traceId=<8 hex> detail=<NamaKelasException>`.
- Jenis log: hanya log aplikasi untuk kegagalan repository/DB. Tidak ada log
  akses jaringan (tidak ada jaringan) dan audit trail jaringan.
- **Redaksi di titik tulis (R62)**: tidak pernah menulis nama panggilan, isi
  catatan, jam presensi, atau pesan exception mentah. `safeLogDetail()` hanya
  mengambil nama kelas exception.
- Retensi: log mengikuti buffer Logcat sistem (dibersihkan otomatis); aplikasi
  tidak menyimpan file log sendiri. Tidak ada log permanen (R55).

## 2. Metrics

- Tidak ada metrics server/Prometheus (tidak ada server). Metrik yang sudah
  diukur saat rilis: hasil unit test repository/domain, ukuran APK hasil build
  (dicatat di laporan/testing-guide), waktu build.
- Rencana bila kelak ada sinkronisasi: RED per endpoint + metrik bisnis
  (jumlah check-in/hari) tanpa identifier sensitif. Status: `[pending]`.

## 3. Tracing (OTel)

- Tidak ada distributed tracing (single process, tanpa jaringan).
- Korelasi lokal: `traceId` 8 karakter pada setiap `AppResult.Fail`, muncul di
  log dan bisa dirujuk saat melaporkan masalah.

## 4. Alerting

| Rule | Metrik | Threshold | Durasi | Severity | On-call |
|------|--------|-----------|--------|----------|---------|
| Crash aplikasi (Play vitals/manual) | crash rate | > 1% sesi | 24 jam | SEV2 | Jon |
| Kegagalan simpan berulang | log `ATT_502` | > 3 kejadian di satu sesi | langsung | SEV3 | Jon |

- Alert otomatis belum terpasang (belum ada Crashlytics/Play track);
  pemantauan awal lewat laporan pengguna + Logcat saat uji manual. `[pending]`.

## 5. SLO (R30/R57)

| SLO | Target | Window |
|-----|--------|--------|
| Keberhasilan simpan catatan (normal) | 99.9% | 30 hari |
| Latensi simpan lokal P95 | < 200 ms | 30 hari (diukur saat verifikasi perangkat) |
| Ketersediaan fitur offline | 100% tanpa jaringan | setiap pemakaian |
| Crash-free sesi | >= 99% | 30 hari |

- Budget habis -> stop fitur baru, stabilkan dulu (R30).
- Catatan: angka capaian belum diukur di perangkat; `[pending]` sampai ada
  verifikasi emulator/perangkat nyata.

## 6. Synthetic monitoring (R56)

- Tidak ada probe eksternal (tidak ada layanan jaringan). Pengganti: checklist
  uji asap manual di perangkat (`docs/testing-guide.md` §8) dan unit test
  repository di CI lokal.
- Sintetis otomatis (mis. macrobenchmark startup) `[pending]`.

## 7. Incident & on-call (R57)

- Severity, SLA, dan RCA: lihat `docs/sla.md`.
- On-call: pemilik proyek (Jon). Tidak ada status page publik (aplikasi lokal).

## 8. Dashboards

- Belum ada dashboard (tidak ada telemetri terpusat). Ringkasan hasil test
  dicatat di `docs/testing-guide.md`.
