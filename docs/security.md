# Security — PresensiKu

> v1.0.0, 2026-12-17. R11 security per lapis, R90 anti-attack-surface, R16/R26/
> R42–R44/R62/R63 secrets & data, R88 anti-fraud. Threat model disusun sebelum
> implementasi dan diperbarui di sesi yang sama bila berubah.

## 1. Threat model

- **Aset yang dilindungi**: catatan presensi (tanggal, jam, tipe, catatan) dan
  nama panggilan (PII ringan); integritas rekap jam (dipakai pengguna untuk
  bukti kerja/lembur).
- **Trust boundary**: proses aplikasi <-> penyimpanan internal perangkat <->
  pengguna fisik perangkat. Tidak ada batas jaringan (tidak ada server, tidak
  ada izin INTERNET).
- **Analisis STRIDE per lapis**:

| Lapis | Spoofing | Tampering | Repudiation | Info disclosure | DoS | Elevation |
|-------|----------|-----------|-------------|-----------------|-----|-----------|
| UI | Tidak ada login; pengguna fisik = pemilik data | Input dibatasi preventif + validasi domain | Perubahan mencatat `updatedAt` | Pesan hanya `userMessage`, tanpa internals | Tombol nonaktif saat `saving`; list dibatasi per bulan | Tidak ada komponen exported selain launcher |
| Domain/Repository | - | Validasi aturan + transaksi SQLite + CHECK constraint | `traceId` untuk log kegagalan | Log tanpa PII | Batas panjang input; query berindeks | Tidak ada jalur bypass validasi |
| Database (SQLite internal) | - | CHECK tipe, CHECK jam, UNIQUE tanggal; transaksi | `createdAt`/`updatedAt` | Sandbox aplikasi; `allowBackup=false` | Ukuran data kecil (1 baris/hari) | Hanya proses aplikasi yang bisa akses |
| Perangkat/OS | Kunci layar perangkat (di luar kendali aplikasi) | Enkripsi penyimpanan perangkat (di luar kendali aplikasi) | - | Data hilang bila aplikasi di-uninstall | - | - |

- **Risiko teratas + mitigasi**:
  1. Kehilangan data saat uninstall -> didokumentasikan di user-guide; tidak ada
     backup cloud (trade-off privasi ADR-001); ekspor-impor di roadmap 1.1.0.
  2. Jam perangkat salah -> validasi pulang > masuk; koreksi jam lewat Riwayat.
  3. Kebocoran isi catatan ke log -> `AppLog` hanya mencatat event/kode/traceId/
     nama kelas exception; dilarang mencatat note/nama (dites di review).

## 2. Autentikasi & sesi (R2)

Tidak relevan: aplikasi pribadi satu pengguna di perangkat, tanpa akun, tanpa
sesi, tanpa token, tanpa multi-tenant. Tidak ada permukaan login, sehingga
anti-enumeration/brute-force/password hashing tidak berlaku (tidak ada
dampak). Perlindungan akses fisik diserahkan ke kunci layar Android.

## 3. Otorisasi (BOLA/BFLA, R59/R89)

Tidak relevan: tidak ada server/API/multi-tenant. Semua data berada dalam
sandbox aplikasi dan hanya diakses proses aplikasi. Tidak ada export/download
lintas tenant.

## 4. Input & injection

- Validasi + sanitasi di lapis domain/repository (R86): buang karakter kontrol,
  batas panjang (catatan 140, nama 40), rentang target 1–16, validasi waktu.
- SQLDelight memakai prepared statement untuk semua query -> tidak ada
  string SQL yang dirangkai dari input (anti-SQLi, terverifikasi di review).
- Tidak ada WebView/HTML rendering, tidak ada file upload, tidak ada URL dari
  input -> XSS/XXE/SSRF/open-redirect tidak berlaku.
- Nilai `type` dipetakan lewat enum + CHECK constraint; nilai tak dikenal
  menghasilkan `ATT_500` tanpa diproses.

## 5. Secret & kredensial (R16/R63)

- Tidak ada secret/API key di kode maupun resource. Aplikasi tidak memakai
  layanan eksternal.
- Signing key rilis tidak di-commit (`.gitignore` memblokir `*.keystore`,
  `*.jks`, `.env`); belum ada keystore rilis (`[pending]` sebelum distribusi).
- Rotasi kredensial tidak relevan (tidak ada kredensial).

## 6. Enkripsi (R42–R44)

- Transit: tidak ada lalu lintas jaringan; manifest tidak memuat izin INTERNET.
- Rest: database berada di penyimpanan internal aplikasi; enkripsi
  at-rest mengandalkan enkripsi perangkat Android (File-Based Encryption).
  Aplikasi tidak menambah enkripsi SQLCipher (tidak ada dependensi) — data
  hanya bisa dibaca setelah perangkat terbuka; risiko akses fisik dengan
  perangkat root di luar model ancaman. Status: `[pending]` keputusan apakah
  1.1.0 perlu enkripsi lapis aplikasi.
- App layer: tidak ada password/PAN/NIK yang disimpan (hanya nama panggilan
  dan catatan bebas; pengguna diingatkan di panduan untuk tidak menulis data
  sensitif di catatan).

## 7. Anti-fraud & finansial (R88)

Tidak relevan: tidak ada transaksi finansial. Prinsip yang tetap diterapkan:
state dihitung/diambil dari domain + database (bukan input UI), transisi state
divalidasi (tidak bisa pulang tanpa masuk), mutasi idempoten terhadap klik ganda.

## 8. Webhook & integrasi (R60/R53/R32)

Tidak relevan: tidak ada integrasi pihak ketiga/webhook/HTTP client.

## 9. Dependency & supply chain (R13/R17/R65)

- Versi dipin di `gradle/libs.versions.toml` (AGP 9.5.1, Kotlin 2.4.21,
  Compose UI 1.12.1, Material3 1.4.0, SQLDelight 2.4.1, coroutines 1.9.0,
  activity 1.13.0, lifecycle 2.11.0, icons-core 1.7.6) dan diverifikasi
  tersedia di cache Gradle mesin build; belum dilakukan audit CVE penuh
  (`[pending]` — jalankan `dependencyCheck`/`gradle dependencyUpdates` saat
  pipeline CI dibuat).
- Gradle wrapper 9.9.1 (sama dengan proyek TaskKu di mesin ini).
- SBOM + signing APK: `[pending]` sebelum distribusi.

## 10. Observability keamanan (R62/R15)

- `LogcatAppLog` hanya menulis tag `PresensiKu`, event, kode error, traceId,
  dan nama kelas exception. Tidak ada nama pengguna, catatan, atau waktu
  presensi di log. Verifikasi: audit kode + review security.

## 11. Compliance & retensi

- UU PDP: data tersimpan lokal di perangkat pengguna sendiri, tidak ada
  transfer ke pihak lain. Hak hapus dipenuhi lewat tombol "Hapus semua data"
  (menghapus tabel catatan + pengaturan) dan hapus per catatan.
- Retensi: sampai pengguna menghapus. Tidak ada log permanen.

## 12. Security testing

- Unit test katalog error memastikan pesan UI bebas jargon/internal.
- Test repository memastikan constraint DB menolak data invalid dan kegagalan
  mengembalikan kode + traceId.
- Audit kode: tidak ada komponen exported selain MainActivity launcher; tidak
  ada izin berbahaya; `allowBackup=false`; `fullBackupContent=false`.
- Pen-test formal & dependency scan: `[pending]` (belum dijalankan; emulator
  tidak tersedia).

## 13. OWASP Top 10 mapping (ceklist wajib)

| OWASP | Kontrol di project ini | Status |
|-------|------------------------|--------|
| A01 Broken Access Control | Tidak ada multi-user/API; sandbox Android; MainActivity satu-satunya komponen exported (launcher) | `[x]` (desain) |
| A02 Cryptographic Failures | Tanpa jaringan; enkripsi at-rest perangkat; tidak ada rahasia tersimpan | `[x]` (desain; enkripsi app-layer `[pending]`) |
| A03 Injection | Prepared statement SQLDelight; sanitasi input domain; tanpa WebView | `[x]` (audit kode + test) |
| A04 Insecure Design | Threat model + ADR; validasi state domain + constraint DB | `[x]` |
| A05 Security Misconfiguration | `allowBackup=false`, tanpa izin INTERNET, tanpa komponen exported berlebih | `[x]` |
| A06 Vulnerable Components | Versi dipin; audit CVE penuh `[pending]` | `[pending]` |
| A07 ID & Auth Failures | Tidak ada autentikasi (aplikasi pribadi lokal) — tidak berlaku, pemicu: tanpa akun/server | N/A |
| A08 Integrity Failures | Constraint DB + transaksi; tanpa webhook | `[x]` |
| A09 Logging/Monitoring Failures | Log tanpa PII + traceId; tanpa pemantauan server (tidak ada server) | `[x]` (lokal) |
| A10 SSRF | Tanpa HTTP client/jaringan | N/A (pemicu: tanpa izin internet) |

## 14. Cakupan 19-layer (security-hardener)

- Cloud/IAM: N/A (tanpa cloud) — pemicu: ADR-001 offline.
- Edge/DNS: N/A. Network/Perimeter: N/A. Service Mesh/mTLS: N/A.
- Container/K8s: N/A. Supply Chain/CI-CD: `[pending]` (pipeline belum ada).
- API Gateway: N/A. Identity/Auth: N/A. Authorization/BOLA: N/A.
- Financial/Logic: `[x]` (validasi state domain; tanpa finansial).
- Input/SSRF: `[x]` sanitasi + prepared statement; SSRF N/A.
- DB/Encryption: `[x]` constraint + transaksi; enkripsi app-layer `[pending]`.
- Cache/Queue: N/A. Third-party/Webhooks: N/A.
- Observability/Audit: `[x]` log lokal tanpa PII.
- AI/LLM Security: N/A. Backup/DR: `[x]` tanpa backup (didokumentasikan).
- Governance/Access: `[x]` dokumen ini + review.
- Client-side UI/UX & Mobile: `[x]` tanpa izin berbahaya, validasi preventif,
  komponen exported minimal.

## 15. Security incident response

- Kebocoran data = SEV1 (R59/R89): perangkat hilang/root -> pengguna menghapus
  data lewat "Hapus semua data" atau uninstall; tidak ada server untuk di-freeze.
- Temuan kode: perbaiki di sesi yang sama + regression test (R70) + changelog.
- Prosedur lengkap: `docs/runbook.md`, `docs/sla.md`.

## 16. Gate di pipeline (R64/R25)

- Pipeline CI belum ada (`[pending]`). Rencana gate sebelum rilis: unit test,
  `assembleRelease`, inspeksi manifest (tanpa izin berbahaya), secret scan,
  dependency audit. Gagal = blokir rilis; waiver wajib tertulis + ADR.
