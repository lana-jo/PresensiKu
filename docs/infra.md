# Infra — PresensiKu

> v1.0.0, 2026-12-17. R19 env parity, R48 IaC, R49/R50 progressive delivery +
> auto-rollback, R51 HA, R21/R29 publikasi aman, R22 cost.
> Aplikasi Android offline lokal: tidak ada server, container, database
> terkelola, CDN, atau cloud. Bagian yang tidak relevan disebut pemicunya.

## 1. Topologi & komponen

```mermaid
graph TD
  Dev[Developer / CI lokal] -->|Gradle build| APK[APK PresensiKu]
  APK -->|pasang manual| Device[Perangkat Android]
  Device --> DB[(SQLite internal aplikasi)]
```

- Komponen: satu modul Gradle `:app`, satu APK, satu database lokal.
- Infrastruktur sebagai kode (R48): seluruh konfigurasi build ada di repo
  (`settings.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`,
  `version.properties`, wrapper Gradle 9.9.1). Tidak ada perubahan manual
  konsol/cloud. Drift terdeteksi lewat review perubahan file build.

## 2. Environment (R19)

| Env | Infra | Data | Konfigurasi |
|-----|-------|------|-------------|
| Dev (lokal) | Gradle + Android SDK 37 | data dummy di test in-memory | build debug |
| Staging | tidak ada server; APK debug di perangkat uji | data uji dummy (R85) | `assembleDebug` |
| Prod | APK release di perangkat pengguna | data pengguna lokal | `assembleRelease` (minify + shrink) |

- Dev = staging = prod dalam hal kode yang sama; perbedaan hanya signing/minify.
  Tidak ada environment server yang perlu diparitas.

## 3. CI/CD (R46/R25)

- Pipeline CI **belum ada** (`[pending]`): repo lokal belum terhubung git/remote.
- Rencana alur saat CI dibuat: `assembleDebug` -> `testDebugUnitTest` ->
  `lintDebug` -> `assembleRelease` -> inspeksi manifest (tanpa izin berbahaya)
  -> secret scan -> dependency audit -> artefak APK + checksum.
- Build immutable: artefak dari commit tertentu; dilarang push langsung ke
  distribusi. Auth CI via OIDC saat memakai GitHub Actions (R39).

## 4. Deploy strategy (R49/R50)

- Distribusi 1.0.0: pasang APK manual (sideload) di perangkat pengguna.
- Canary/blue-green tidak berlaku untuk aplikasi lokal tanpa backend; rollout
  bertahap dapat memakai Play internal testing track bila kelak dipublikasikan.
- Auto-rollback (R50): tidak ada server untuk di-rollback; rollback aplikasi =
  pasang APK versi sebelumnya (harus ditandatangani kunci yang sama). Prosedur
  ada di `docs/runbook.md`.
- Feature flag (R31): belum ada; perubahan perilaku dikendalikan lewat rilis
  versi. Kandidat: flag lokal di `settings` bila fitur eksperimental ditambah.

## 5. Scaling & HA (R51)

Tidak relevan: tidak ada layanan yang di-host; aplikasi single-process di
perangkat pengguna. Pemicu: ADR-001 offline lokal.

## 6. Jaringan & edge (R21/R29)

Tidak relevan: aplikasi tidak membuka port/jaringan dan tidak meminta izin
INTERNET. Pemicu: ADR-001.

## 7. Database & data stores

- SQLite lokal via SQLDelight + `AndroidSqliteDriver` (`presensiku.db`).
- Transaksi untuk setiap mutasi; constraint CHECK/UNIQUE di skema.
- Pooling/query timeout server tidak berlaku (akses single-process, query
  sederhana). Ukuran data kecil (<= 1 baris per hari).
- Migrasi versi: skema v1; perubahan skema wajib file migrasi SQLDelight +
  test. Backup sebelum migrasi: salin file database (belum ada fitur ekspor).
- Retensi & enkripsi: lihat `docs/data-governance.md`.

## 8. Backup & DR (R23/R43)

- Backup otomatis dimatikan (`allowBackup=false`). Tidak ada backup offsite
  (tidak ada data di server). DR: pengguna memasang ulang APK dan input ulang
  data. Tes restore: N/A; diputuskan sadar sebagai trade-off privasi.

## 9. Cost (R22)

- Biaya infrastruktur: Rp0 (tidak ada server/cloud). Waktu build lokal/CI
  memakai mesin developer. Detail: `docs/cost.md`.

## 10. Monitoring infra

- Tidak ada monitoring infra. Log lokal perangkat dijelaskan di
  `docs/observability.md`.

## 11. Access & audit (R39/R46)

- Akses repo/build milik developer lokal; tidak ada akun layanan. Signing key
  rilis belum dibuat (`[pending]`) dan tidak boleh di-commit. Review perubahan
  build file wajib sebelum rilis.

## 12. Infra runbook

- Lihat `docs/runbook.md` (build, pasang, rollback, insiden).
