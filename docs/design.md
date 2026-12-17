# Design (UI/UX) — PresensiKu

> Status: v1.0.0, 2026-12-17. Aturan UI/UX (R95). Aksesibilitas WCAG 2.2 AA (R54).
> Anti-slop (R45/R75/R76). Semua nilai token di bawah sudah diukur kontrasnya
> dengan rumus WCAG relatif (lihat `docs/testing-guide.md`).

## 1. Design system & token

### 1.1 Warna — palet "Kartu Absen"
Konsep: kertas absen hangat + tinta hijau pinus + stempel terakota. Bukan
gradient ungu-biru, bukan template hero-fitur-harga. Material Design 3 (R3),
light + dark.

| Token | Light | Dark | Pemakaian |
|-------|-------|------|-----------|
| background | `#F4EFE6` | `#111714` | latar halaman |
| surface | `#FFFDF7` | `#18211D` | kartu, sheet, dialog |
| surfaceVariant | `#ECE4D4` | `#243029` | isian, tile ringkasan |
| onBackground / onSurface | `#1E2A24` | `#EEF2EC` | teks utama (kontras 12.99–16.04) |
| onSurfaceVariant (muted) | `#5C6B62` | `#A8B8AE` | teks sekunder (>= 4.45 di semua permukaan) |
| primary | `#1F5E4B` | `#7FD6B4` | tombol utama, aksen |
| onPrimary | `#FFFFFF` | `#06251A` | teks di tombol utama (7.61 / 9.46) |
| primaryContainer | `#CDE7DB` | `#1B3D31` | latar badge/netral |
| onPrimaryContainer | `#0B2A20` | `#C9EFDD` | teks di primaryContainer (11.75 / 9.60) |
| accent (stempel) | `#B4532A` | `#F0A07A` | stempel izin, aksen sekunder |
| accentContainer | `#F6DED2` | `#4A2A1C` | latar stempel izin |
| onAccentContainer | `#4A1F0F` | `#FFE2D3` | teks di accentContainer (10.91 / 10.41) |
| success | `#1F7A4D` | `#6FD69C` | status selesai |
| successContainer | `#D3EFDC` | `#173D2B` | latar badge selesai |
| onSuccessContainer | `#0A2E1B` | `#C8F3DA` | teks di successContainer |
| warning | `#8A5A12` | `#F0C36C` | status sakit/progres tertunda |
| warningContainer | `#F7E7C8` | `#463512` | latar badge sakit |
| onWarningContainer | `#3A2606` | `#FFE7B8` | teks di warningContainer (11.80 / 9.77) |
| error | `#A63D2F` | `#F2A196` | error, tombol hapus |
| errorContainer | `#F8DAD5` | `#5A231C` | latar pesan error |
| onErrorContainer | `#48150E` | `#FFDAD4` | teks error (11.50 / 9.59) |
| outline | `#7C8A81` | `#647A6F` | border field/kontrol (>= 3.0:1) |
| outlineVariant | `#D9CEBC` | `#3B4D44` | garis dekoratif, perforasi |

Larangan: warna neon (`#39FF14`, `#FF10F0`, `#00FFFF`) dan gradient default.

### 1.2 Tipografi
Font: **Plus Jakarta Sans** (400/500/600/700) dari `app/src/main/res/font/`.

| Style | Ukuran / line-height | Weight | Pemakaian |
|-------|----------------------|--------|-----------|
| displayClock | 46sp / 52sp, tnum, -0.5sp | 600 | jam besar di kartu absen |
| display | 28sp / 36sp, -0.56sp | 600 | judul layar |
| title | 22sp / 29sp, -0.33sp | 600 | judul kartu/dialog |
| section | 16.5sp / 23sp, -0.17sp | 600 | judul bagian |
| body | 14.5sp / 22sp | 400 | teks utama |
| bodyMedium | 15sp / 20sp | 500 | isi field/tombol sekunder |
| small | 13sp / 19sp | 400 | keterangan |
| button | 15.5sp / 20sp | 600 | label tombol |
| value | 19sp / 24sp | 700 | angka ringkasan |
| micro | 10.5sp / 14sp, 0.9sp | 700 | label huruf besar (KARTU ABSEN, HADIR) |

### 1.3 Spacing & layout
- Skala: 4 / 8 / 12 / 16 / 20 / 24 / 32 / 48 dp.
- Mobile-first: padding halaman 20dp, padding kartu 20dp, jarak antar-kartu 16dp.
- Konten dibatasi lebar maks 640dp dan ditengahkan (tablet tetap nyaman).
- Breakpoint: base < 600dp (1 kolom), sm 600–839dp (maks 640dp), md >= 840dp (maks 720dp).
- Sudut: kartu 20dp, kartu hero 26dp, sheet atas 30dp, tombol pill (999dp), field 16dp.

## 2. Penempatan teks (alignment & hierarki)

- Teks utama rata kiri. Angka jam di kartu absen rata kiri agar mudah dipindai.
- Hierarki: displayClock > display > title > section > body > small > micro.
- Label tombol memuat hasil aksi: "Absen Masuk", "Simpan nama", "Ya, absen pulang".
- Microcopy error = apa terjadi + apa yang harus dilakukan (R75/R86), bahasa awam.

## 3. Komponen & state

| Komponen | Spesifikasi | State |
|----------|-------------|-------|
| PrimaryButton | tinggi 56dp, pill, primary/onPrimary | default, pressed, disabled (saat menyimpan), loading (teks "Menyimpan...") |
| SecondaryButton | tinggi 52dp, outline primary | default, disabled |
| StampBadge | pill, huruf besar micro, border 1dp | BELUM ABSEN (surfaceVariant), SEDANG BEKERJA (primaryContainer), SELESAI (successContainer), IZIN (accentContainer), SAKIT (warningContainer) |
| Kartu Absen (hero) | surface, border 1dp outlineVariant, sudut 26dp, garis perforasi putus-putus + lubang setengah lingkaran di kiri-kanan | kosong, bekerja, selesai, izin, sakit |
| PerforatedDivider | garis putus 5dp/5dp, 1dp, outlineVariant + 2 lubang punch | dekoratif (tanpa semantics) |
| FormField | OutlinedTextField, sudut 16dp, border outline, maxlength preventif | default, fokus, error + teks pendukung |
| MetricTile | surfaceVariant, sudut 16dp | label + nilai |
| RecordRow | kartu surface, border outlineVariant, clickable role Button | default, pressed; riwayat kosong -> EmptyState |
| Sheet/Dialog | ModalBottomSheet / AlertDialog Material 3, surface | buka/tutup; konten scroll bila keyboard muncul |
| Snackbar | SnackbarHost root, durasi pendek untuk sukses, panjang untuk error | sukses/error |

Validasi preventif (R86):
- Catatan izin/koreksi: satu baris, karakter kontrol dibuang, maks 140 karakter
  dipotong saat mengetik/menempel.
- Nama panggilan: satu baris, karakter kontrol dibuang, maks 40 karakter.
- Target jam: hanya angka, maks 2 digit, rentang 1–16 (divalidasi ulang di domain).
- Tombol simpan/absen nonaktif selama `saving` mencegah klik ganda (R27).

## 4. Layar & state gagal/berhasil

| Layar/aksi | State berhasil | State gagal (pesan awam + aksi) |
|-----------|----------------|----------------------------------|
| Beranda — Absen Masuk | snackbar "Absen masuk tercatat pukul 08.05."; status jadi Sedang Bekerja | "Kamu sudah absen masuk hari ini. Tekan Absen Pulang saat selesai bekerja." |
| Beranda — Absen Pulang | dialog konfirmasi -> snackbar "Absen pulang tercatat. Total kerja 8 jam 12 mnt." | "Kamu belum absen masuk hari ini. Tekan Absen Masuk dulu." / "Jam pulang harus setelah jam masuk. Periksa kembali jam yang dipilih." |
| Beranda — Izin/Sakit | sheet -> snackbar "Catatan izin tersimpan." | "Catatan terlalu panjang. Maksimal 140 karakter." |
| Riwayat — pindah bulan | data bulan dimuat ulang | "Catatan belum bisa dibuka. Coba tutup lalu buka lagi aplikasinya." |
| Detail — Ubah catatan | snackbar "Catatan tersimpan." | pesan katalog; dialog tetap terbuka |
| Detail — Koreksi jam | snackbar "Jam presensi diperbarui." | "Jam masuk dan jam pulang harus berada di tanggal catatan yang sama." dll; dialog tetap terbuka |
| Detail — Hapus | snackbar "Catatan dihapus."; daftar & ringkasan diperbarui | "Catatan presensi tidak ditemukan. Muat ulang halaman lalu coba lagi." |
| Pengaturan — Simpan nama/target | snackbar "Nama tersimpan." / "Target jam kerja tersimpan." | "Nama terlalu panjang. Maksimal 40 karakter." / "Target jam kerja harus angka 1 sampai 16." |
| Pengaturan — Tema | langsung berubah | tidak berlaku |
| Pengaturan — Hapus semua data | dialog konfirmasi -> snackbar "Semua data sudah dihapus." | "Perubahan belum tersimpan. Coba lagi sebentar lagi." |
| Riwayat kosong | EmptyState: "Belum ada catatan di Desember 2026." + arahkan "Mulai dari Beranda; catatan pertamamu akan muncul di sini." + tombol "Ke Beranda" | - |

Dilarang bocor internals ke UI (R86): tidak ada stack trace, nama method/class,
query, path, versi kode, atau nama metode HTTP. Semua pesan berasal dari
`ErrorCode.userMessage`.

## 5. Aksesibilitas (R54)

- Kontras teks >= 4.5:1 (lihat tabel token; sudah dihitung).
- Border kontrol (`outline`) >= 3:1 terhadap surface; tidak ada informasi yang
  disampaikan hanya lewat warna — selalu ada label teks (mis. "SEDANG BEKERJA").
- Target sentuh minimal 48x48dp; tombol utama 56dp; area baris riwayat >= 64dp.
- Label pembaca layar: ikon-satunya tombol punya `contentDescription`
  ("Bulan sebelumnya", "Bulan berikutnya"); baris riwayat memakai
  `clickable(role = Role.Button, onClickLabel = "Buka detail")`.
- Urutan fokus mengikuti urutan visual; field punya label; error diumumkan
  lewat teks pendukung dan snackbar (live region bawaan SnackbarHost).
- Tidak ada konten berkedip (seizure trigger).

## 6. Anti-slop visual (R45)

- Kepribadian: kartu absen kertas dengan perforasi dan stempel status; palet
  hijau pinus + kertas hangat + terakota, bukan ungu-biru default.
- Tidak ada template hero -> fitur -> harga -> testimoni -> CTA, tidak ada stock
  photo, tidak ada 3 kartu identik, tidak ada CTA generik.
- Copy konkret: "Absen Masuk", "Tandai Izin", "Simpan target"; tidak ada
  "Welcome", "Get Started", "Learn More", "Something went wrong".
- Tidak ada data karangan: tidak ada angka dashboard palsu/testimoni/badge.

## 7. Animasi & micro-interaction

- Tidak ada animasi kustom di 1.0.0. Semua gerak berasal dari perilaku bawaan
  Material 3/Android: ripple, dialog, bottom sheet, snackbar, dan transisi
  keyboard. Alasan: frekuensi tinggi (dibuka setiap hari) dan target tetap
  ringan; state berubah instan sehingga tidak ada risiko jank.
- Reduced motion: karena tidak ada animasi kustom, pengaturan "Hapus animasi"
  Android otomatis memengaruhi animasi sistem tanpa kode tambahan.
- Properti yang dianimasikan: tidak ada (0 kustom).

## 8. Verifikasi visual

- **Status R96: belum diverifikasi di emulator/perangkat.** Mesin build tidak
  memiliki paket emulator, AVD, maupun perangkat ADB (`adb devices` kosong;
  `$ANDROID_HOME/emulator` tidak ada).
- Verifikasi yang sudah dilakukan: build `assembleDebug` sukses (bukti log di
  laporan akhir), kontras token dihitung, audit kode terhadap checklist ini.
- Langkah verifikasi lanjutan (wajib sebelum rilis): pasang APK di perangkat
  Android 8+ atau emulator, buka Beranda/Riwayat/Pengaturan dalam mode terang
  dan gelap, uji ukuran font 200%, TalkBack, lalu catat temuan di CHANGELOG.
