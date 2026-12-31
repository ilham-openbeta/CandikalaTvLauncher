# Candikala Launcher

<img width="480" height="270" alt="banner" src="https://github.com/user-attachments/assets/0895887c-405e-43d9-b252-7848f34034fb" />

Candikala Launcher adalah launcher Android TV yang dibuat untuk TV box dan Smart TV berbasis Android. Launcher ini menampilkan jam, cuaca, waktu salat, kalender Hijriah, dan ayat harian di layar utama. Tampilannya memakai wallpaper animasi yang digambar langsung oleh kode, ditambah dukungan foto pribadi sebagai wallpaper.

Screenshot:
<img width="1920" height="1080" alt="tv" src="https://github.com/user-attachments/assets/ccd8010d-6b7e-4e4d-9c2d-52d0375b8848" />

## Fitur

- Jam dan tanggal dengan format 12 atau 24 jam.
- Cuaca saat ini dan pencarian kota, memakai [Open-Meteo](https://open-meteo.com).
- Waktu salat Subuh, Dzuhur, Ashar, Maghrib, dan Isya. Subuh bisa memakai metode Kemenag (20°) atau Muhammadiyah (18°), dengan koreksi menit untuk tiap waktu.
- Hitung mundur Ramadan, Idul Fitri, dan Idul Adha, serta tanggal Hijriah.
- Ayat hari ini dengan terjemahan, dari [alquran.cloud](https://alquran.cloud).
- 14 pilihan wallpaper: 13 pemandangan animasi dan satu gambar pribadi.
- Dok aplikasi yang bisa diatur, daftar semua aplikasi, dan menu tiap aplikasi (sematkan, geser, info, copot pemasangan).
- Notifikasi, kontrol pemutar musik, jendela gambar dalam gambar (picture-in-picture), dan daftar aplikasi terbaru.
- Tombol Home dari remote bisa diarahkan ke Candikala Launcher, termasuk pada perangkat yang firmware-nya tidak mengizinkan launcher pihak ketiga.
- Bahasa Indonesia dan Inggris. Bahasa mengikuti bahasa perangkat.

## Perangkat yang sudah diuji

- ZTE B866F (Android TV 14).

Perangkat lain dengan Android 8.0 ke atas belum tentu berperilaku sama.

## Cara Install ke TV (lewat adb)

Pasang lewat **adb**, jangan lewat pengelola file. Pada Android 13 ke atas, aplikasi yang dipasang dari file APK di TV masuk "setelan terbatas" (restricted settings), sehingga layanan aksesibilitas untuk tombol Home tidak bisa diaktifkan. Pemasangan lewat adb tidak terkena batasan itu.

### Persyaratan

- Android TV atau Google TV dengan Android 8.0 (API 26) atau lebih baru.
- Koneksi internet untuk cuaca, pencarian kota, dan ayat harian. Tanpa internet, waktu salat dan kalender tetap berjalan.
- Remote dengan tombol arah dan OK.
- Komputer dengan `adb`, dalam jaringan yang sama dengan TV.
- File APK release, hasil dari [Cara Build](#cara-build).

### 1. Siapkan TV dan komputer

1. Pasang [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) di komputer agar perintah `adb` tersedia.
2. Di TV, buka **Setelan → Tentang** lalu tekan **Build** 7 kali untuk mengaktifkan opsi pengembang.
3. Buka **Opsi pengembang** dan aktifkan **Debugging USB** atau **Debugging ADB** (nama bisa berbeda per perangkat). Catat alamat IP TV.
4. Sambungkan dari komputer, lalu pilih **Izinkan** pada dialog yang muncul di TV:

```bash
adb connect <IP_TV>:5555
adb devices
```

### 2. Pasang APK

```bash
adb install -r app/build/outputs/apk/release/CandikalaTvLauncher-1.20.0.apk
```

### 3. Aktifkan tombol Home (aksesibilitas)

Cek dulu layanan aksesibilitas yang sudah aktif:

```bash
adb shell settings get secure enabled_accessibility_services
```

Jika hasilnya `null` atau kosong:

```bash
adb shell settings put secure enabled_accessibility_services id.web.ilham.candikala/id.web.ilham.candikala.HomeButtonService
adb shell settings put secure accessibility_enabled 1
```

Jika sudah ada layanan lain, gabungkan dengan tanda titik dua agar layanan itu tidak mati (ganti `<LAYANAN_LAMA>` dengan hasil perintah pertama):

```bash
adb shell settings put secure enabled_accessibility_services <LAYANAN_LAMA>:id.web.ilham.candikala/id.web.ilham.candikala.HomeButtonService
```

Tekan tombol Home di remote untuk mencobanya. Jika muncul pilihan launcher, pilih **Candikala Launcher** lalu **Selalu**. Untuk kembali ke launcher asli, buka **Setelan → Pakai launcher asli**.

### 4. Berikan izin

Semua izin di bawah ini wajib diberikan jika ingin memanfaatkan semua fitur. Untuk izin membaca gambar, jalankan satu perintah saja sesuai versi Android TV:

| Izin | Dipakai untuk | Perintah |
| --- | --- | --- |
| Akses notifikasi | Notifikasi serta kartu kontrol media dan gambar dalam gambar | `adb shell cmd notification allow_listener id.web.ilham.candikala/id.web.ilham.candikala.NotificationService` |
| Akses penggunaan | Daftar aplikasi terbaru | `adb shell appops set id.web.ilham.candikala GET_USAGE_STATS allow` |
| Pengaturan aman | Menu gambar dalam gambar agar bisa memindahkan jendela | `adb shell pm grant id.web.ilham.candikala android.permission.WRITE_SECURE_SETTINGS` |
| Lokasi perkiraan | Lokasi untuk waktu salat dan cuaca (bisa juga mengetik nama kota) | `adb shell pm grant id.web.ilham.candikala android.permission.ACCESS_COARSE_LOCATION` |
| Membaca gambar (Android 13+) | Foto pribadi sebagai wallpaper | `adb shell pm grant id.web.ilham.candikala android.permission.READ_MEDIA_IMAGES` |
| Membaca gambar (Android 12 ke bawah) | Foto pribadi sebagai wallpaper | `adb shell pm grant id.web.ilham.candikala android.permission.READ_EXTERNAL_STORAGE` |

### Jika APK sudah terlanjur dipasang dari pengelola file

Buka batasannya lewat adb, lalu ulangi langkah 3:

```bash
adb shell appops set id.web.ilham.candikala ACCESS_RESTRICTED_SETTINGS allow
```

### Catatan

- Lokasi default adalah Kota Salatiga. Ubah lewat **Setelan → Lokasi**.
- Waktu salat dihitung di perangkat untuk lokasi Anda, ditambah 2 menit sebagai kehati-hatian. Cocokkan dengan masjid setempat.
- Kalender Hijriah dan hitung mundur Ramadan/Eid mengikuti Kalender Hijriah Global Tunggal (KHGT) Muhammadiyah untuk 1448 H. Tahun lain diperkirakan dengan Umm al-Qura dan bisa berbeda satu hari.
- Tombol **Bersihkan memori** hanya muncul jika perangkat memiliki aplikasi pembersih bawaan (`com.yxt.memoryclean`).

## Cara Build

### Persyaratan

- JDK 17.
- Android SDK dengan Platform 37 (`compileSdk = 37`) dan Build Tools yang sesuai.
- Android Studio versi terbaru (opsional), atau cukup command line dengan variabel `ANDROID_HOME` yang sudah diatur.
- Koneksi internet saat build pertama untuk mengunduh dependency.
- Gradle wrapper sudah disertakan di proyek (Gradle 9.9.2), jadi Gradle tidak perlu dipasang manual.

### Perintah build

Jalankan perintah dari folder root proyek.

Build versi debug:

```bash
./gradlew assembleDebug
```

Hasil: `app/build/outputs/apk/debug/CandikalaTvLauncher-1.20.0-debug.apk`.

Build versi release (signed):

```bash
./gradlew assembleRelease
```

Hasil: `app/build/outputs/apk/release/CandikalaTvLauncher-1.20.0.apk`. Versi release memakai minify dan shrink resource.

Nomor pada nama file APK mengikuti `versionName` di `app/build.gradle.kts`, dengan format [semver](https://semver.org) (`MAJOR.MINOR.PATCH`). Sesuaikan nama file pada perintah di atas dengan versi yang Anda build.

### Kunci tanda tangan (signing)

Versi release ditandatangani dengan kunci sendiri. Gradle membacanya dari dua file di folder root proyek, yang sengaja tidak ikut disimpan di git:

- `release-keystore.jks`: keystore.
- `keystore.properties`: lokasi keystore, alias, dan kata sandinya.

**Cadangkan kedua file itu di tempat aman.** Jika hilang, pembaruan tidak bisa dipasang di atas aplikasi yang sudah ada; aplikasi harus dicopot dulu dan semua pengaturannya hilang.

Jika membangun dari salinan proyek tanpa kedua file itu, buat kunci sendiri:

```bash
keytool -genkeypair -keystore release-keystore.jks -storetype PKCS12 -alias candikala -keyalg RSA -keysize 4096 -validity 10000
```

Lalu buat `keystore.properties`:

```properties
storeFile=release-keystore.jks
storePassword=KATA_SANDI_ANDA
keyAlias=candikala
keyPassword=KATA_SANDI_ANDA
```

Tanpa `keystore.properties`, APK release tidak ditandatangani dan tidak bisa dipasang.

Jalankan unit test:

```bash
./gradlew testDebugUnitTest
```

Di Windows, ganti `./gradlew` menjadi `gradlew.bat`.

## Lisensi

Proyek ini memakai lisensi [MIT](LICENSE).
