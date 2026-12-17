# Mobile — PresensiKu

> v1.0.0, 2026-12-17. R96 (wajib buka emulator saat kerja tampilan), R54 a11y,
> R64 budget FE, rilis store. Platform: Android native.

## 1. Platform & tech stack

- Android native, Kotlin (AGP 9.5.1 built-in Kotlin, Kotlin 2.4.21),
  Jetpack Compose (UI/foundation 1.12.1, Material3 1.4.0), activity-compose
  1.13.0, lifecycle 2.11.0, SQLDelight 2.4.1.
- minSdk 26 (Android 8.0), targetSdk 36, compileSdk 37.
- Orientasi: portrait dan landscape mengikuti sistem; konten dibatasi lebar
  640dp dan ditengahkan sehingga tablet tetap nyaman.
- Hanya satu Activity (`MainActivity`), tanpa library navigasi.

## 2. Environment & jalankan

- Build: `bash ./gradlew :app:assembleDebug` (filesystem proyek NTFS `noexec`,
  jadi wrapper dipanggil via `bash`).
- Test: `bash ./gradlew :app:testDebugUnitTest`.
- Emulator/perangkat: **belum tersedia di mesin build** — `$ANDROID_HOME`
  tidak punya paket `emulator`, tidak ada AVD, `adb devices` kosong. Status R96:
  verifikasi visual di emulator/perangkat **belum dilakukan**; lihat
  `docs/design.md` §8 untuk langkah wajib sebelum rilis.
- Config build: debug (default), release (minify + shrink resources, signing
  rilis `[pending]`).

## 3. Navigasi & arsitektur layar

- Navigasi: 3 tab di `NavigationBar` (Beranda, Riwayat, Pengaturan) dengan
  state `rememberSaveable`; tanpa deep link/back stack kompleks. Sheet/dialog
  dibuka lokal di layar masing-masing.
- State management: satu `AppViewModel` (`StateFlow<AppUiState>`) + aksi
  `suspend` yang mengembalikan `ActionOutcome`; state bertahan saat rotasi
  karena ViewModel hidup di Activity scope.
- Layar & state gagal/berhasil: `docs/design.md` §4.

## 4. Platform capabilities

- Izin Android: **tidak ada izin berbahaya**; manifest tanpa INTERNET,
  lokasi, kamera, atau notifikasi. Alasan: fitur 1.0.0 murni lokal.
- Tidak ada push notification, background task, biometric, atau secure
  storage khusus (data di sandbox internal + enkripsi perangkat).
- Penyimpanan: SQLite internal (`presensiku.db`), `allowBackup=false`.

## 5. Offline & sync

- Offline penuh; tidak ada sinkronisasi jaringan. Semua operasi baca/tulis
  langsung ke SQLite lokal melalui transaksi.
- Idempotensi: satu catatan per tanggal (UNIQUE) + validasi state; tombol
  nonaktif selama `saving`.

## 6. Performa (R64)

- Budget: APK release <= 10 MB (target; ukur setelah build release dengan
  signing), startup < 1.5 dtk ke Beranda (target; ukur di perangkat nyata),
  simpan lokal P95 < 200 ms (target).
- Desain ringan: tanpa library navigasi, tanpa image loader, tanpa backend.
- Pengukuran nyata di perangkat: `[pending]` — belum ada emulator/perangkat.
  Yang sudah terukur: ukuran APK debug & waktu build (lihat
  `docs/testing-guide.md` §10).

## 7. A11y (R54)

- Target sentuh >= 48dp; tombol utama 56dp; baris riwayat >= 64dp.
- Kontras token dihitung >= 4.5:1 teks dan >= 3:1 border kontrol.
- Label TalkBack: icon-only button punya contentDescription; baris riwayat
  memakai `clickable(role = Button, onClickLabel = "Buka detail")`; status
  selalu punya teks (tidak hanya warna).
- Dynamic type: teks memakai `sp` mengikuti skala font sistem; hindari layout
  tinggi tetap pada teks. Reduced motion: tidak ada animasi kustom.
- Uji TalkBack/axe setara (Accessibility Scanner) `[pending]` di perangkat.

## 8. Keamanan mobile

- Tanpa secret di client (tidak ada API key/endpoint).
- Tanpa izin jaringan; data tidak bisa diekspor aplikasi lain (tidak ada
  ContentProvider/FileProvider).
- `allowBackup=false`, `fullBackupContent=false`.
- Signing rilis + Play App Signing `[pending]`.

## 9. Store release (R46)

- 1.0.0: distribusi manual APK. Play Store internal testing `[pending]`.
- Sebelum publikasi: keystore rilis (tidak di-commit), privacy policy
  (data lokal, tanpa pengumpulan), release notes dari changelog, data safety
  form: tidak ada data dikumpulkan/dibagikan.

## 10. Update & rollback

- Update: pasang APK versi baru di atas versi lama (kunci tanda tangan sama).
  Belum ada mekanisme update otomatis/OTA.
- Rollback: pasang APK versi sebelumnya. Feature flag belum ada; perubahan
  perilaku lewat rilis versi. Tes mutasi/update wajib di perangkat uji.

## 11. Test mobile

- Unit test JVM: domain, repository (SQLDelight JDBC in-memory), formatter,
  katalog error — berjalan di CI lokal.
- Integration/E2E di emulator/perangkat (`[pending]`): alur US-1..US-7,
  TalkBack, mode gelap, rotasi, ukuran font 200%, tutup paksa aplikasi.
- Detail kasus uji: `docs/testing-guide.md`.
