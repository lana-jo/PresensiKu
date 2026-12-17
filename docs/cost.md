# Cost — PresensiKu

> v1.0.0, 2026-12-17. R22: limit CPU/RAM, non-prod mati saat nganggur, alert
> tagihan ON. Aplikasi offline lokal: tidak ada komponen berbayar.

## 1. Komponen biaya

| Item | Estimasi/bulan | Basis | Cara kontrol |
|------|----------------|-------|--------------|
| Compute server | Rp0 | tidak ada server (ADR-001) | N/A |
| DB/storage terkelola | Rp0 | SQLite di perangkat pengguna | N/A |
| Network/egress | Rp0 | tanpa izin INTERNET | N/A |
| SaaS/third-party | Rp0 | tanpa SDK pihak ketiga | N/A |
| CI/Actions | `[pending]` | belum ada pipeline CI | cache Gradle, job hanya saat push bila CI dibuat |
| Mesin build developer | `[pending]` | biaya waktu + listrik/build lokal | build incremental, cache Gradle |
| Play Store (bila publikasi) | `[pending]` | biaya pendaftaran developer (bukan langganan bulanan) | putuskan sebelum distribusi publik |

## 2. Budget & tagihan

- Budget infrastruktur: Rp0/bulan — tidak ada sumber daya cloud yang ditagih.
- Alert tagihan: tidak relevan (tidak ada akun cloud). Pemicu: ADR-001.

## 3. Kontrol biaya

- Tanpa backend/DB terkelola -> tidak ada biaya variabel.
- Waktu build ditekan dengan cache Gradle + incremental build; test memakai
  database in-memory (cepat, tanpa emulator).
- Review bulanan pemakaian tidak relevan; evaluasi fitur tak terpakai tetap
  dilakukan sebelum menambah fitur (R40).

## 4. Metrik bisnis vs biaya

- Aplikasi gratis untuk pemilik/pengguna pribadi; tidak ada pendapatan.
  Unit economics tidak berlaku (`[pending]` bila ada monetisasi).

## 5. Overflow/SLO budget

- Tidak ada SLO budget berbayar. Bila kelak ada backend/sinkronisasi, budget
  SLO + biaya wajib dihitung di ADR baru sebelum implementasi.
