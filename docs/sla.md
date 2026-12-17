# SLA & Status — PresensiKu

> v1.0.0, 2026-12-17. R57: SEV1–4 + SLA + on-call + status page; R50 auto-
> rollback; R56 synthetic; R58 ADR. Aplikasi offline lokal: tidak ada layanan
> jaringan ber-SLA; SLA di bawah berlaku untuk dukungan internal.

## 1. Layanan & kontrak

| Layanan | Availability | Latency | Redeem | Periode |
|---------|--------------|---------|--------|---------|
| PresensiKu (aplikasi lokal di perangkat) | 100% offline (bergantung perangkat pengguna) | simpan lokal target P95 < 200 ms | tidak ada kredit | per pemakaian |
| Dukungan perbaikan bug (internal) | target respons sesuai severity | - | - | - |

- Tidak ada SLA jaringan/uptime server karena tidak ada server (ADR-001).

## 2. Severity & respons

| Severity | Definisi | Target respons | Target resolution |
|----------|----------|----------------|-------------------|
| SEV1 | kebocoran data / kehilangan data massal / aplikasi tidak bisa dipasang | 15 menit | 1 jam (mitigasi dulu) |
| SEV2 | alur inti gagal (absen masuk/pulang/riwayat tidak berfungsi) | 30 menit | 4 jam |
| SEV3 | gangguan minor (teks salah, tampilan tidak rapi) | 1 hari | rilis berikutnya |
| SEV4 | pertanyaan/permintaan fitur | 1 hari | sesuai prioritas |

Aturan (R71): investigasi dibatasi — SEV1 1 jam, SEV2 4 jam, SEV3 1 hari; lewat
batas -> mitigasi dulu (rollback APK / arahkan pengguna) + eskalasi.

## 3. On-call & rotasi

- On-call: pemilik proyek (Jon), satu orang, tanpa rotasi bergilir (skala
  pengguna pribadi). Handoff: catatan di changelog + commit.
- Kontak: kanal internal pemilik proyek; status page: tidak ada (aplikasi lokal).

## 4. Status page & komunikasi

- Status page: tidak relevan (tidak ada layanan publik). Pemicu: ADR-001.
- Komunikasi perubahan ke pengguna: entri `CHANGELOG.md` (bahasa awam) tiap
  rilis; tanpa overclaim (R77/R84).

## 5. Auto-rollback gates (R50)

- Tidak ada server yang bisa di-rollback otomatis. Rollback aplikasi = pasang
  APK versi sebelumnya dengan kunci sama (manual, teruji sebelum rilis).
- Bila kelak ada backend/sinkronisasi: SLO breach/error spike/health fail
  dalam 5–15 menit wajib rollback otomatis (traffic shift) + alert + RCA.

## 6. RCA & postmortem (R36)

- SEV1/SEV2 wajib RCA: ringkasan, timeline, akar masalah, aksi pencegahan
  (minimal regression test + update docs), pemilik + tenggat. Fokus sistem,
  bukan menyalahkan orang.

## 7. Review SLA secara berkala

- Bulanan: evaluasi bug yang dilaporkan vs target respons; perubahan SLA
  butuh ADR. Untuk 1.0.0 belum ada data capaian (`[pending]`).
