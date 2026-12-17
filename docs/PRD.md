# PRD — PresensiKu

> Status: Approved (permintaan pengguna 2026-12-17). Pemilik: Jon. Versi: 1.0.0. Tanggal: 2026-12-17.
> Dokumen ini mengikuti template production-ready (R92/R95/R97).

## 1. Ringkasan eksekutif

PresensiKu adalah aplikasi Android ringan untuk mencatat kehadiran kerja harian
secara pribadi: absen masuk dan pulang dengan satu tap, tandai izin atau sakit,
lalu lihat riwayat dan rekap jam per bulan. Semua data tersimpan di perangkat;
aplikasi tidak meminta akun, tidak meminta izin internet, dan tidak mengirim
data ke mana pun. Dibangun dengan Kotlin dan Jetpack Compose.

## 2. Masalah (problem statement)

- Kondisi saat ini: banyak pekerja mencatat jam masuk/pulang di kertas, chat,
  atau mengandalkan ingatan. Rekap jam bulanan dihitung manual.
- Dampak ke pengguna/bisnis: catatan mudah hilang dan rekap upah/lembur
  memakan waktu. Besaran dampak: `[pending]` — belum ada survei pengguna.
- Bukti masalah: permintaan pengguna langsung (2026-12-17); riset pengguna
  formal belum dilakukan.

## 3. Tujuan (goals) & Non-goals

**Goals (terukur):**

| # | Tujuan | Metrik keberhasilan | Target | Cara ukur |
|---|--------|--------------------|--------|-----------|
| G1 | Catat kehadiran cepat | Jumlah interaksi dari buka aplikasi sampai absen masuk tercatat | 1 tap tombol utama | Uji manual (checklist testing-guide) |
| G2 | Rekap bulanan akurat | Selisih total jam hasil aplikasi vs hitung manual | 0 menit | Unit test `AttendanceRulesTest` + `FormattersTest` |
| G3 | Ringan & privat | Izin berbahaya di manifest; ukuran APK release | 0 izin; target <= 10 MB (belum terverifikasi sampai APK rilis diukur) | Inspeksi manifest + `ls -l` APK hasil build |
| G4 | Data tidak hilang saat aplikasi ditutup | Catatan tetap ada setelah proses dibuka ulang | 100% | Integration test repository (SQLite) + uji manual |

**Non-goals (eksplisit tidak dikerjakan di 1.0.0):**

- GPS, geofencing, selfie, atau verifikasi lokasi — butuh izin sensitif dan backend.
- Sinkronisasi cloud, akun, dan panel admin — aplikasi pribadi offline.
- Penggajian/lembur otomatis dan ekspor CSV — kandidat 1.1.0.
- Pengingat notifikasi — butuh izin notifikasi; ditunda agar tetap ringan.
- iOS/web — fokus Android dulu.

**Batasan teknis/non-fungsional:**

- Offline penuh, tanpa izin INTERNET.
- Waktu simpan lokal < 200 ms P95 (target R30; diukur lewat test JVM, hasil perangkat `[pending]`).
- Aksesibilitas WCAG 2.2 AA (kontras, target sentuh >= 48dp, label pembaca layar).
- Data hanya di penyimpanan internal aplikasi; backup otomatis dimatikan (`allowBackup=false`).

## 4. Target pengguna & persona

| Persona | Peran | Kebutuhan | Pain point |
|---------|-------|-----------|------------|
| Pekerja kantor/hybrid | Karyawan | Catat masuk/pulang cepat, lihat rekap jam | Lupa jam pulang, rekap manual |
| Pekerja lapangan | Teknisi/kurir | Catat jam kerja tanpa internet | Sinyal buruk, aplikasi berat |
| Pekerja lepas | Freelancer | Bukti jam kerja pribadi | Tidak ada absensi kantor |

## 5. Scope

**In scope:**

- Absen masuk dan pulang satu tap dengan waktu perangkat.
- Tandai izin atau sakit untuk hari ini (catatan opsional maks 140 karakter).
- Riwayat per bulan + ringkasan (hadir, izin, sakit, total jam).
- Detail catatan: ubah catatan, koreksi jam (khusus hadir), hapus catatan.
- Pengaturan: nama panggilan, target jam kerja harian (1–16), tema
  (ikut sistem/terang/gelap), hapus semua data.
- Database lokal SQLite (SQLDelight) dengan constraint (satu catatan per tanggal,
  jam pulang > jam masuk).

**Out of scope:**

- Semua non-goals di atas.

## 6. User stories & acceptance criteria

| ID | User story | Acceptance criteria (Given/When/Then) |
|----|-----------|----------------------------------------|
| US-1 | Sebagai pekerja, saya ingin absen masuk satu tap agar jam masuk tercatat. | GIVEN belum ada catatan hari ini WHEN saya menekan "Absen Masuk" THEN catatan HADIR tersimpan dengan jam masuk = waktu sekarang dan tombol berubah menjadi "Absen Pulang". |
| US-2 | Sebagai pekerja, saya ingin absen pulang agar durasi kerja terhitung. | GIVEN sudah absen masuk dan belum pulang WHEN saya menekan "Absen Pulang" lalu konfirmasi THEN jam pulang tersimpan, durasi tampil, status menjadi selesai. |
| US-3 | Sebagai pekerja, saya ingin menandai izin/sakit agar hari tidak kosong. | GIVEN belum ada catatan hari ini WHEN saya memilih Izin atau Sakit dan mengisi catatan opsional (<= 140 karakter) THEN catatan tersimpan tanpa jam dan tampil di riwayat. |
| US-4 | Sebagai pekerja, saya ingin melihat riwayat dan rekap bulanan agar tahu total jam. | GIVEN ada catatan di bulan berjalan WHEN saya membuka tab Riwayat THEN daftar catatan dan ringkasan (jumlah hadir/izin/sakit, total jam) tampil; pindah bulan memuat data bulan itu. |
| US-5 | Sebagai pekerja, saya ingin mengoreksi jam/catatan agar salah input bisa diperbaiki. | GIVEN catatan hadir ada WHEN saya mengubah catatan atau jam lalu menyimpan THEN perubahan tersimpan; jam pulang harus setelah jam masuk, tidak di masa depan, dan di tanggal yang sama; pelanggaran menampilkan pesan awam dan data lama tidak berubah. |
| US-6 | Sebagai pekerja, saya ingin mengatur nama, target jam, dan tema. | GIVEN di tab Pengaturan WHEN saya menyimpan nama/target atau memilih tema THEN nilai tersimpan dan tampilan mengikuti; target di luar 1–16 ditolak dengan pesan. |
| US-7 | Sebagai pekerja, saya ingin menghapus semua data bila perlu. | GIVEN ada data WHEN saya menekan "Hapus semua data" dan konfirmasi THEN seluruh catatan dan pengaturan terhapus; aplikasi kembali ke keadaan awal. |
| US-8 | Sebagai pengguna, saya ingin data tetap ada tanpa internet. | GIVEN perangkat tanpa jaringan WHEN saya memakai semua fitur THEN semua fitur bekerja tanpa izin internet. |

## 7. Alur pengguna (flow inti)

1. Buka aplikasi -> Beranda menampilkan jam berjalan dan status "Belum absen".
2. Tekan "Absen Masuk" -> tercatat, status "Sedang bekerja", tombol jadi "Absen Pulang".
3. Saat selesai, tekan "Absen Pulang" -> dialog konfirmasi -> tercatat, durasi dan progres target tampil.
4. Buka Riwayat -> pilih bulan -> ketuk catatan untuk detail/koreksi/hapus.
5. Pengaturan -> atur nama, target jam, tema, atau hapus data.

State gagal tiap langkah dijelaskan di `docs/error-handling-spec.md`.

## 8. Metrik keberhasilan / KPIs

| KPI | Baseline | Target | Timeframe |
|-----|----------|--------|-----------|
| Waktu catat masuk | Tidak ada data | <= 1 tap dari Beranda | Rilis 1.0.0 |
| Akurasi rekap bulanan | Manual | 0 selisih menit | Rilis 1.0.0 |
| Crash saat alur inti | `[pending]` | 0 | 30 hari setelah rilis |
| Ukuran APK release | `[pending]` | <= 10 MB | Rilis 1.0.0 |

## 9. Risiko & mitigasi

| Risiko | Kemungkinan | Dampak | Mitigasi |
|--------|------------|--------|----------|
| Jam perangkat salah/berubah | M | M | Validasi jam tidak boleh mundur saat pulang; koreksi jam lewat detail |
| Data hilang saat uninstall | M | H | Dijelaskan di Panduan Pengguna; backup otomatis dimatikan demi privasi |
| Kesalahan tap "Absen Pulang" | M | L | Dialog konfirmasi + koreksi jam di Riwayat |
| Aplikasi terasa berat | L | L | Tanpa backend, tanpa library navigasi, dependency minimal |

## 10. Dependensi & prasyarat

- Android 8.0+ (minSdk 26), perangkat dengan penyimpanan internal.
- JDK 17 target, Android SDK 37 untuk build; Gradle 9.9.1.
- Tidak ada layanan eksternal.

## 11. Estimasi & rencana

- Estimasi: 1 hari kerja satu orang — **estimasi**, bukan fakta (R83).
- M1 (2026-12-17): dokumen + scaffold + data/domain + UI + test.

## 12. Pertanyaan terbuka

- Apakah 1.1.0 perlu ekspor CSV dan pengingat harian? `[pending]` keputusan pengguna.
- Apakah perlu dukungan beberapa profil/pengguna dalam satu perangkat? `[pending]`.

## 13. Lampiran

- Arsitektur & ERD: `docs/architecture.md`
- Desain UI/UX: `docs/design.md`
- Kontrak & error: `docs/api-spec.md`, `docs/error-handling-spec.md`
- Lainnya: lihat `docs/00-INDEX.md`.
