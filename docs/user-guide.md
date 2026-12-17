# User Guide — PresensiKu

> v1.0.0, 2026-12-17. Ditulis untuk pengguna (R4/R86): bahasa awam, tanpa
> jargon, semua pesan error memberi tahu apa yang harus dilakukan.

## 1. Tentang produk

PresensiKu mencatat jam kerja harianmu langsung di ponsel. Cukup satu tap untuk
absen masuk dan satu tap untuk absen pulang; izin atau sakit bisa ditandai
dengan catatan singkat. Semua data tersimpan di ponselmu sendiri — aplikasi
tidak butuh akun, tidak butuh internet, dan tidak mengirim data ke mana pun.

## 2. Peran & langkah per peran

### 2.1 Pengguna (pemilik ponsel)

1. **Pasang aplikasi**: buka berkas APK PresensiKu di ponsel Android 8.0 atau
   lebih baru, lalu ikuti permintaan pemasangan dari sistem.
2. **Mulai bekerja**: buka aplikasi -> di Beranda tekan **Absen Masuk**.
   Jam masuk tercatat dan status berubah menjadi *Sedang bekerja*.
3. **Selesai bekerja**: tekan **Absen Pulang**, periksa durasi kerja di
   dialog, lalu tekan **Ya, absen pulang**.
4. **Tidak masuk kerja**: di Beranda tekan **Tandai Izin** atau **Tandai
   Sakit**, tulis catatan bila perlu (maksimal 140 karakter), lalu simpan.
5. **Melihat riwayat**: buka tab **Riwayat**. Geser bulan dengan tombol panah
   kiri/kanan. Ketuk satu catatan untuk melihat detail, mengubah catatan,
   mengoreksi jam, atau menghapusnya.
6. **Mengatur aplikasi**: buka tab **Pengaturan** untuk mengisi nama
   panggilan, target jam kerja per hari (1–16 jam), tema (ikut sistem, terang,
   atau gelap), atau menghapus semua data.

## 3. Alur inti (berhasil)

| Langkah | Aksi | Hasil yang terlihat |
|---------|------|---------------------|
| 1 | Buka aplikasi | Beranda menampilkan jam berjalan dan status "Belum absen" |
| 2 | Tekan "Absen Masuk" | Muncul pesan "Absen masuk tercatat pukul 08.05." dan status "Sedang bekerja" |
| 3 | Tekan "Absen Pulang" lalu konfirmasi | Muncul pesan "Absen pulang tercatat. Total kerja 8 jam 12 mnt." |
| 4 | Buka Riwayat | Catatan hari ini muncul; ringkasan bulan bertambah |
| 5 | Ketuk catatan | Detail tampil; tombol "Ubah catatan", "Koreksi jam", "Hapus catatan" tersedia |

## 4. Alur gagal — apa yang user lihat & lakukan

| Situasi | Pesan yang muncul (awam) | Tindakan user |
|---------|--------------------------|---------------|
| Sudah absen masuk lalu menekan absen masuk lagi | "Kamu sudah absen masuk hari ini. Tekan Absen Pulang saat selesai bekerja." | Tekan Absen Pulang saat selesai |
| Absen pulang sebelum absen masuk | "Kamu belum absen masuk hari ini. Tekan Absen Masuk dulu." | Tekan Absen Masuk |
| Sudah absen pulang, lalu menekan absen pulang lagi | "Absen pulang hari ini sudah tercatat." | Tidak perlu apa-apa; koreksi lewat Riwayat bila perlu |
| Hari ini sudah ditandai izin/sakit, lalu mau absen masuk | "Hari ini sudah ditandai izin atau sakit. Hapus catatan itu dulu di Riwayat bila ingin absen masuk." | Hapus catatan izin/sakit di Riwayat, lalu absen masuk |
| Mau menandai izin/sakit padahal sudah ada catatan | "Hari ini sudah punya catatan presensi. Hapus catatan itu dulu di Riwayat bila ingin menggantinya." | Hapus catatan lama dulu |
| Catatan lebih dari 140 karakter | "Catatan terlalu panjang. Maksimal 140 karakter." | Pendekkan catatan (kotak isian sudah berhenti di 140) |
| Nama lebih dari 40 karakter | "Nama terlalu panjang. Maksimal 40 karakter." | Pendekkan nama |
| Target jam di luar 1–16 | "Target jam kerja harus angka 1 sampai 16." | Isi angka 1 sampai 16 |
| Jam pulang tidak setelah jam masuk | "Jam pulang harus setelah jam masuk. Periksa kembali jam yang dipilih." | Pilih jam pulang yang lebih lambat |
| Jam koreksi melewati waktu sekarang | "Jam tidak boleh melewati waktu sekarang. Periksa jam di perangkat lalu coba lagi." | Periksa jam ponsel, pilih jam yang sudah lewat |
| Jam koreksi beda tanggal dengan catatan | "Jam masuk dan jam pulang harus berada di tanggal catatan yang sama." | Pilih jam di tanggal catatan tersebut |
| Catatan tidak ditemukan (sudah dihapus) | "Catatan presensi tidak ditemukan. Muat ulang lalu coba lagi." | Tutup detail dan buka ulang daftar |
| Catatan gagal dimuat | "Catatan belum bisa dibuka. Coba tutup lalu buka lagi aplikasinya." | Tutup paksa lalu buka lagi aplikasi |
| Perubahan gagal disimpan | "Perubahan belum tersimpan. Coba lagi sebentar lagi." | Coba simpan sekali lagi |

Catatan: pesan di aplikasi tidak pernah menampilkan detail teknis.

## 5. FAQ

| Pertanyaan | Jawaban |
|------------|---------|
| Apakah data saya dikirim ke internet? | Tidak. Aplikasi tidak meminta izin internet dan tidak punya akun. |
| Apakah data hilang jika aplikasi di-uninstall? | Ya. Data tersimpan hanya di ponsel; hapus aplikasi berarti data ikut terhapus. |
| Bisakah saya mengoreksi jam yang salah? | Bisa. Buka Riwayat -> ketuk catatan -> Koreksi jam (khusus catatan hadir). |
| Kenapa hanya bisa satu catatan per hari? | Supaya rekap harian tidak dobel. Untuk mengganti catatan, hapus dulu catatan hari itu di Riwayat. |
| Apakah ada pengingat otomatis? | Belum ada di versi 1.0.0. |
| Bagaimana cara menghapus semua data? | Pengaturan -> Hapus semua data -> Hapus permanen. |
| Apakah aplikasi butuh lokasi atau kamera? | Tidak. Aplikasi tidak meminta izin lokasi, kamera, maupun internet. |

## 6. Kontak bantuan

- Belum ada kanal dukungan resmi (`[pending]`). Sampaikan kendala ke pemilik
  proyek (Jon) beserta jenis ponsel dan versi Android.

## 7. Catatan versi untuk user

- Lihat `CHANGELOG.md` di root repo untuk ringkasan tiap rilis.
