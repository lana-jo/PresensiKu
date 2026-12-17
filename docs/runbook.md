# Runbook — PresensiKu

> v1.0.0, 2026-12-17. R92: deploy, rollback, health check, incident. Operasi
> memakai command yang bisa dijalankan di mesin build (semua lewat `rtk`, R0).
> Aplikasi offline lokal: tidak ada server/on-call terpusat; pemilik: Jon.

## 1. Arsitektur operasional ringkas

- Stack: Android Kotlin + Jetpack Compose + SQLDelight (SQLite lokal).
- Komponen: satu APK `app/build/outputs/apk/debug/app-debug.apk` (debug) atau
  `app-release.apk` (release). Tidak ada dependensi eksternal/backend.
- Kontak: pemilik proyek Jon (kanal internal). Tidak ada status page publik.

## 2. Environment

| Env | URL/aplikasi | Infra | Data |
|-----|--------------|-------|------|
| Dev | build lokal `assembleDebug` | Gradle + Android SDK 37 | dummy (unit test in-memory) |
| Staging | perangkat uji manual | APK debug | data uji dummy (R85) |
| Prod | perangkat pengguna | APK release | data pengguna lokal |

Parity: kode sama; perbedaan hanya signing/minify (R19).

## 3. Build & deploy

1. Pastikan SDK & JDK tersedia (`local.properties` menunjuk `sdk.dir`).
2. Build & test (dari root proyek; filesystem NTFS noexec -> panggil via `bash`):
   - `rtk err "bash ./gradlew :app:assembleDebug :app:testDebugUnitTest"`
   - `rtk err "bash ./gradlew :app:lintDebug"`
3. Pasang ke perangkat (bila ada perangkat ADB):
   - `bash ./gradlew :app:installDebug` atau `adb install -r app/build/outputs/apk/debug/app-debug.apk`
   - Status R96: mesin build belum punya emulator/AVD/perangkat ADB.
4. Release (belum tersedia signing key; `[pending]` sebelum distribusi):
   - Siapkan keystore rilis di luar repo + env kredensial (tidak di-commit, R16).
   - `bash ./gradlew :app:assembleRelease` -> APK di
     `app/build/outputs/apk/release/`.
5. Verifikasi pasca-pasang: buka aplikasi, cek alur inti (lihat
   `docs/testing-guide.md` §8).

## 4. Rollback

- Rollback aplikasi = pasang APK versi sebelumnya dengan kunci tanda tangan
  yang sama (Android menolak update lintas kunci).
- Database: skema v1 belum punya migrasi; bila rilis berikutnya mengubah skema
  dan bermasalah, pasang APK lama (data tetap kompatibel hanya bila migrasi
  belum dijalankan; backup manual file DB dulu bila perlu — belum ada fitur
  ekspor).
- Rencana rollback wajib diuji sebelum rilis (R19): pasang versi N, lalu versi
  N-1, pastikan data tetap terbaca.

## 5. Health check

- Tidak ada endpoint `/health` (tanpa server). Pemeriksaan setara:
  1. Aplikasi terbuka tanpa crash ke Beranda.
  2. Absen masuk -> catatan muncul -> tutup paksa aplikasi -> buka lagi ->
     catatan masih ada (bukti database lokal bekerja).
  3. Logcat tidak memuat nama/catatan pengguna:
     `adb logcat -s PresensiKu` (hanya event, kode, traceId, nama exception).

## 6. Observability & alerting (R15)

- Log lokal: `AppLog` -> Logcat tag `PresensiKu`, lihat
  `docs/observability.md`.
- Alert otomatis belum ada; crash dilaporkan pengguna/pemilik perangkat.

## 7. Incident response (R36)

Severity (lihat `docs/sla.md`):
- SEV1: data pengguna bocor/rusak massal -> hentikan distribusi, arahkan
  pengguna ke "Hapus semua data"/uninstall bila perlu, RCA wajib.
- SEV2: alur inti tidak bisa dipakai (absen gagal total) -> rilis perbaikan
  atau rollback APK; RCA wajib.
- SEV3: gangguan minor (mis. teks salah) -> perbaiki di rilis berikutnya.
- SEV4: pertanyaan/permintaan -> catat.

Time-box investigasi (R71): SEV1 1 jam, SEV2 4 jam, SEV3 1 hari. Lewat batas ->
mitigasi dulu (rollback APK/arahkan pengguna) lalu eskalasi.

Template postmortem: ringkasan insiden, timeline, akar masalah, perbaikan yang
dilakukan, pencegahan (regression test + update runbook), pemilik + tenggat.

## 8. Prosedur umum

### 8.1 Hapus data pengguna (permintaan pengguna)
Aplikasi -> Pengaturan -> Hapus semua data -> Hapus permanen. Atau uninstall
aplikasi. Tidak ada server yang perlu dihubungi.

### 8.2 Membersihkan build rusak
`bash ./gradlew clean` lalu build ulang. Cache Gradle ada di `~/.gradle`.

### 8.3 Rotasi kredensial
Tidak ada kredensial aplikasi. Bila keystore rilis dibuat: simpan di luar repo,
rotasi mengikuti Play App Signing (bila dipublikasikan); revoke akses < 24 jam
bila bocor (R63).

## 9. Escalation & komunikasi

- Semua isu naik ke pemilik proyek (Jon) lewat kanal internal. Tidak ada
  on-call bergilir/status page (aplikasi lokal, pengguna tunggal).

## 10. Checklist pre/post incident

- Pre-rilis: test unit lulus, build debug+release lulus, tidak ada izin
  berbahaya di manifest, perubahan tercatat di CHANGELOG (R87).
- Post-insiden: RCA selesai, regression test masuk (R70), runbook/docs
  diperbarui, changelog ditambah.
