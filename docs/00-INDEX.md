# Daftar Dokumen — PresensiKu

Dokumentasi production-ready (R92/R93/R95/R97) untuk aplikasi presensi Android
ringan PresensiKu. Versi 1.0.0, 2026-12-17.

| # | Dokumen | Isi |
|---|---------|-----|
| 1 | [PRD.md](PRD.md) | masalah, tujuan, scope, acceptance criteria |
| 2 | [architecture.md](architecture.md) | konteks, ERD, ADR, alur, keamanan, SLO |
| 3 | [design.md](design.md) | token warna/typography, komponen, layar, a11y, anti-slop |
| 4 | [api-spec.md](api-spec.md) | kontrak internal (tanpa API jaringan), envelope, kode error |
| 5 | [error-handling-spec.md](error-handling-spec.md) | katalog error terpusat + pesan UI + validasi preventif |
| 6 | [security.md](security.md) | threat model, kontrol per lapis, OWASP mapping |
| 7 | [infra.md](infra.md) | build, env, CI rencana, rollback, tanpa server |
| 8 | [observability.md](observability.md) | log lokal, SLO, alert, synthetic |
| 9 | [data-governance.md](data-governance.md) | inventaris data, PII, retensi, hapus |
| 10 | [testing-guide.md](testing-guide.md) | strategi, kasus uji per fitur, hasil nyata |
| 11 | [runbook.md](runbook.md) | build/deploy, rollback, health check, insiden |
| 12 | [user-guide.md](user-guide.md) | langkah pemakaian + pesan gagal bahasa awam |
| 13 | [../CHANGELOG.md](../CHANGELOG.md) | riwayat perubahan (R87) |
| 14 | [functions-reference.md](functions-reference.md) | penjelasan seluruh function (R93) |
| 15 | [cost.md](cost.md) | biaya (Rp0, tanpa server) |
| 16 | [sla.md](sla.md) | SLA internal, severity, RCA |
| 17 | [mobile.md](mobile.md) | platform, offline, performa, rilis |

Catatan status:
- Verifikasi visual emulator/perangkat: `[pending]` (tidak ada emulator/AVD/\n  perangkat di mesin build; lihat `design.md` §8).
- Pipeline CI, keystore rilis, publikasi Play Store: `[pending]`.
