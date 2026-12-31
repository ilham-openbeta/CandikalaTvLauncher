# CLAUDE.md

Panduan untuk Claude Code saat bekerja di repositori ini.

## Gambaran Proyek

**Candikala Launcher** adalah launcher Android TV (Kotlin + Jetpack Compose). Nama aplikasi: Candikala Launcher. Application ID: `id.web.ilham.candikala`. Satu activity (`MainActivity`), tanpa library jaringan atau database pihak ketiga.

Fitur utama: jam, cuaca (Open-Meteo), waktu salat, kalender Hijriah, ayat harian (alquran.cloud), wallpaper animasi yang digambar dengan Canvas Compose, dok aplikasi, daftar semua aplikasi, notifikasi, kontrol media, gambar dalam gambar, aplikasi terbaru, dan layanan aksesibilitas untuk tombol Home.

## Perintah Penting

```bash
./gradlew assembleDebug          # APK debug: app/build/outputs/apk/debug/CandikalaTvLauncher-<versi>-debug.apk
./gradlew assembleRelease        # APK release: app/build/outputs/apk/release/CandikalaTvLauncher-<versi>.apk
./gradlew testDebugUnitTest      # unit test JUnit (CalendarTest)
```

Di Windows: `gradlew.bat`.

Tidak ada lint, formatter, atau CI khusus. Cukup build dan unit test.

## Versi dan Dependency

- `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, Java 17.
- AGP `9.5.3`, Kotlin Compose plugin `2.4.21`, Gradle wrapper `9.9.2`.
- Hanya dependency Compose (BOM `2026.06.00`), `activity-compose`, Material3, dan JUnit untuk test. Jangan tambah library baru tanpa alasan kuat; JSON memakai `org.json`, preferensi memakai `SharedPreferences`.
- Versi aplikasi ada di `app/build.gradle.kts` (`versionCode`, `versionName`). Naikkan keduanya untuk setiap rilis; `versionName` memakai semver (`MAJOR.MINOR.PATCH`) dan ikut menjadi nama file APK.
- Build release ditandatangani dengan `release-keystore.jks` lewat `keystore.properties` (keduanya di luar git). Jangan pernah commit, cetak, atau ganti kunci itu.

## Struktur File

Semua kode ada di `app/src/main/java/id/web/ilham/candikala/`:

- `MainActivity.kt` — activity tunggal, memuat daftar aplikasi di `onResume`, meneruskan tombol ke `PipControls`.
- `Launcher.kt` — seluruh UI Compose: header, kartu ayat, kontrol media, dok, drawer, semua dialog (Setelan, Lokasi, Wallpaper, Waktu salat, Izin, Tentang, Notifikasi, Aplikasi terbaru).
- `Data.kt` — model `City`, `Weather`, `App`; `Prefs` (SharedPreferences "launcher"); `Apps` (daftar aplikasi terpasang + favorit default); `OpenMeteo` (cuaca dan pencarian kota).
- `PrayerTimes.kt` — perhitungan astronomi waktu salat (Subuh -20°/-18°, Isya -18°, ihtiyat 2 menit, offset per waktu).
- `Hijri.kt` — konversi Hijriah dan tanggal Ramadan/Idul Fitri/Idul Adha (KHGT 1448 H, Umm al-Qura untuk tahun lain).
- `Ayah.kt` — ayat harian dari alquran.cloud, dengan cache.
- `Sky.kt`, `Wallpaper.kt`, `Scenes.kt`, `Styles.kt` — siklus langit, wallpaper, 13 scene animasi, dan gaya gambar.
- `DeviceLocation.kt` — lokasi perangkat.
- `Pictures.kt` — memilih foto pribadi untuk wallpaper.
- `Notifications.kt` — `NotificationService` (NotificationListenerService) untuk notifikasi dan jendela PiP.
- `NowPlaying.kt`, `Sound.kt` — kontrol media dari notifikasi dan deteksi suara yang masih berjalan.
- `PipControls.kt` — menu gambar dalam gambar; perlu `WRITE_SECURE_SETTINGS` lewat adb untuk memindahkan jendela.
- `HomeButtonService.kt` — AccessibilityService untuk tombol Home; Home ditahan atau ditekan dua kali membuka kontrol PiP.
- `Recent.kt` — daftar aplikasi terbaru dari UsageStats (butuh usage access).
- `Icons.kt` — ikon vektor yang digambar sendiri.
- `app/src/test/.../CalendarTest.kt` — unit test waktu salat dan kalender.

Resource: `app/src/main/res/values/strings.xml` (default, Inggris) dan `values-in/strings.xml` (Indonesia).

## Konvensi

- Ganti teks UI selalu di kedua file `strings.xml`, dengan kunci yang sama. Jangan hardcode teks yang terlihat pengguna.
- Komentar kode ditulis dalam bahasa Inggris yang singkat dan menjelaskan alasan, bukan mengulang kode.
- UI selalu memakai mode lanskap TV, fokus remote (D-pad): setiap elemen interaktif harus bisa difokus dan punya fokus kembali yang jelas.
- Semua panggilan jaringan dan I/O berat berjalan di `Dispatchers.IO` atau thread latar, lalu nilainya masuk state Compose di main thread.
- Perubahan logika waktu salat, Hijriah, atau kalender harus lulus `testDebugUnitTest`.
- Jangan mengubah izin di `AndroidManifest.xml` tanpa kebutuhan yang jelas; banyak izin bersifat opsional dan dijelaskan di dialog Izin.

## Bahasa

Pesan commit dan riwayat proyek memakai bahasa Inggris singkat. Dokumentasi pengguna (`README.md`) memakai bahasa Indonesia.
