# PresensiKu

Aplikasi presensi Android ringan dengan Kotlin + Jetpack Compose. Offline
penuh: absen masuk/pulang satu tap, tandai izin/sakit, riwayat bulanan dengan
rekap jam, koreksi jam/catatan, dan pengaturan sederhana. Tanpa akun, tanpa
izin internet, data tersimpan di perangkat.

## Build & test

Filesystem proyek ini NTFS (`noexec`), jadi jalankan wrapper lewat `bash`:

```bash
bash ./gradlew :app:assembleDebug
bash ./gradlew :app:testDebugUnitTest
bash ./gradlew :app:lintDebug
```

- APK debug: `app/build/outputs/apk/debug/app-debug.apk`
- Versi single source: `version.properties` (`versionCode`, `versionName`).
- Butuh Android SDK 37 + build-tools (lihat `local.properties`), JDK 17+.

## Stack

- Kotlin (AGP 9 built-in Kotlin) 2.4.21, AGP 9.5.1, Gradle 9.9.1
- Jetpack Compose (UI 1.12.1, Material3 1.4.0), activity-compose 1.13.0,
  lifecycle 2.11.0
- SQLDelight 2.4.1 + SQLite lokal (`presensiku.db`)
- Tanpa library navigasi, tanpa backend, tanpa izin internet

## Struktur

```
app/src/main/kotlin/com/presensiku/app/
  core/      AppResult + ErrorCode (katalog error), AppLog, AppClock
  domain/    model, port repository, AttendanceRules, Formatters
  data/      implementasi SQLDelight, AppContainer
  ui/        tema, komponen, ViewModel, layar (Beranda, Riwayat, Pengaturan)
  MainActivity.kt, PresensiApplication.kt
app/src/main/sqldelight/com/presensiku/app/db/Presensi.sq
app/src/test/kotlin/com/presensiku/app/  (unit test JVM)
docs/        dokumentasi production-ready (mulai dari docs/00-INDEX.md)
```

## Status verifikasi

- Build & unit test: lihat hasil terakhir di `docs/testing-guide.md` §2.
- Verifikasi visual di emulator/perangkat: **belum dilakukan** (mesin build
  tidak memiliki paket emulator, AVD, maupun perangkat ADB). Langkah wajib
  sebelum rilis ada di `docs/design.md` §8 dan `docs/mobile.md` §11.
- Keystore rilis & pipeline CI: `[pending]`.
