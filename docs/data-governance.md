# Data Governance — PresensiKu

> v1.0.0, 2026-12-17. R26 PII, R55 retensi + hapus, R43 enkripsi rest, R62 log
> redaksi, R89 anti-leak, UU PDP. Data berubah -> update sesi yang sama.

## 1. Inventaris data

| Data | Klasifikasi | Lokasi simpan | Tujuan pemakaian |
|------|-------------|---------------|------------------|
| Tanggal catatan (`date`) | internal | SQLite internal `presensiku.db` tabel `attendance` | pengelompokan harian/bulanan |
| Tipe (`HADIR`/`IZIN`/`SAKIT`) | internal | tabel `attendance` | status kehadiran |
| `checkInAt`, `checkOutAt` | internal (kebiasaan kerja) | tabel `attendance` | hitung durasi kerja |
| Catatan bebas (`note`) | PII ringan (bisa memuat data pribadi bila pengguna mengetiknya) | tabel `attendance` | konteks izin/sakit/koreksi |
| `createdAt`, `updatedAt` | internal | tabel `attendance` | jejak perubahan |
| Nama panggilan | PII ringan | tabel `settings` key `name` | sapaan di Beranda |
| Target jam kerja | internal | tabel `settings` key `targetHours` | progres harian |
| Mode tema | internal | tabel `settings` key `themeMode` | tampilan |
| Log kegagalan (`traceId`, kode, kelas exception) | internal | Logcat perangkat (tidak permanen) | diagnosis lokal |

Tidak ada data lokasi, kontak, foto, akun, atau iklan.

## 2. Klasifikasi & perlindungan

- PII ringan (nama, catatan bebas): hanya di penyimpanan internal aplikasi
  (sandbox Android); `allowBackup=false` + `fullBackupContent=false` mencegah
  backup otomatis keluar perangkat. Tidak ada transfer keluar (tanpa izin
  INTERNET, tanpa SDK pihak ketiga).
- Ultra-sensitive (PAN/NIK/password): tidak dikumpulkan. Pengguna diarahkan
  untuk tidak menulis data sensitif di catatan.
- Enkripsi rest: enkripsi perangkat Android (FBE); enkripsi lapis aplikasi
  (SQLCipher) belum dipakai — `[pending]` keputusan 1.1.0.
- Dev/staging tidak memakai data prod: test memakai database in-memory dengan
  data dummy (R26/R85).

## 3. Anti-leak (R89)

- UI hanya menerima `ErrorCode.userMessage`; detail teknis tidak pernah tampil.
- Log tanpa PII (nama, catatan, waktu presensi) — diverifikasi di review.
- Tidak ada response API/export/download. Cache key tidak berlaku (tanpa cache
  jaringan); tidak ada signed URL; tidak ada file upload.
- `MainActivity` satu-satunya komponen exported (launcher); tanpa
  FileProvider/ContentProvider, jadi aplikasi lain tidak bisa membaca database.

## 4. Masa simpan & penghapusan (R55)

| Data | Masa simpan | Kebijakan hapus | Mekanisme |
|------|-------------|-----------------|-----------|
| Catatan presensi | sampai pengguna menghapus | hapus per catatan (detail -> "Hapus catatan") atau semua | `deleteRecord`, `clearAll` (transaksi SQLite) |
| Pengaturan | sampai pengguna menghapus | "Hapus semua data" menghapus `attendance` + `settings` | `clearAll` |
| Log | buffer Logcat sistem | otomatis oleh sistem | tidak disimpan aplikasi |

- Hak hapus permanen terpenuhi: baris dihapus dari SQLite; tidak ada salinan
  di cloud/backup. Sisa data di area bebas SQLite mengikuti perilaku OS.

## 5. Access & authorization

- Akses data hanya oleh proses aplikasi (sandbox Android + kunci layar
  perangkat). Tidak ada peran/multi-pengguna; review kuartalan tidak relevan.
- Audit akses PII tidak ada karena tidak ada akses jaringan/pihak lain.

## 6. Transfer data (transit)

- Tidak ada transfer data (tanpa izin INTERNET, tanpa SDK jaringan). Tidak ada
  PII di URL/cache. R42 (TLS 1.3) tidak berlaku — pemicu: tanpa lalu lintas
  jaringan.

## 7. Backup & recovery (R23/R43)

- Tidak ada backup cloud/otomatis (privasi + `allowBackup=false`). Pemulihan
  dilakukan manual oleh pengguna (input ulang/koreksi jam). Ekspor-impor
  terenkripsi adalah kandidat 1.1.0 (`[pending]`).

## 8. Kepatuhan

- UU PDP: data disimpan lokal atas kendali pengguna; tidak ada pemroses pihak
  ketiga; hak hapus dipenuhi lewat fitur aplikasi. Consent eksplisit tidak
  diperlukan karena tidak ada pengumpulan/transfer ke pihak lain.
- Jika kelak ada sinkronisasi cloud: wajib DPIA, consent, enkripsi transit +
  rest, dan kebijakan retensi terpisah (ADR baru).

## 9. Incident data

- Kebocoran = SEV1 (R59/R89): jika perangkat hilang, pengguna menghapus data
  lewat "Hapus semua data" atau uninstall; tidak ada server untuk di-freeze.
  RCA + perbaikan + regression test wajib dicatat (R36).
