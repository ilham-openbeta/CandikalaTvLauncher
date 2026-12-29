# Sunset Launcher

Sunset Launcher adalah launcher Android TV yang dibuat untuk TV box dan Smart TV berbasis Android. Launcher ini menampilkan jam, cuaca, waktu salat, kalender Hijriah, dan ayat harian di layar utama. Tampilannya memakai wallpaper animasi yang digambar langsung oleh kode, ditambah dukungan foto pribadi sebagai wallpaper.

## Fitur

- Jam dan tanggal dengan format 12 atau 24 jam.
- Cuaca saat ini dan pencarian kota, memakai [Open-Meteo](https://open-meteo.com).
- Waktu salat Subuh, Dzuhur, Ashar, Maghrib, dan Isya. Subuh bisa memakai metode Kemenag (20°) atau Muhammadiyah (18°), dengan koreksi menit untuk tiap waktu.
- Hitung mundur Ramadan, Idul Fitri, dan Idul Adha, serta tanggal Hijriah.
- Ayat hari ini dengan terjemahan, dari [alquran.cloud](https://alquran.cloud).
- 14 pilihan wallpaper: 13 pemandangan animasi dan satu gambar pribadi.
- Dok aplikasi yang bisa diatur, daftar semua aplikasi, dan menu tiap aplikasi (sematkan, geser, info, copot pemasangan).
- Notifikasi, kontrol pemutar musik, jendela gambar dalam gambar (picture-in-picture), dan daftar aplikasi terbaru.
- Tombol Home dari remote bisa diarahkan ke Sunset Launcher, termasuk pada perangkat yang firmware-nya tidak mengizinkan launcher pihak ketiga.
- Bahasa Indonesia dan Inggris. Bahasa mengikuti bahasa perangkat.

## Persyaratan

### Perangkat TV

- Android TV atau Google TV dengan Android 8.0 (API 26) atau lebih baru.
- Koneksi internet untuk cuaca, pencarian kota, dan ayat harian. Tanpa internet, waktu salat dan kalender tetap berjalan.
- Remote dengan tombol arah dan OK.

### Komputer untuk build

- JDK 17.
- Android SDK dengan Platform 37 (`compileSdk = 37`) dan Build Tools yang sesuai.
- Android Studio versi terbaru (opsional), atau cukup command line dengan variabel `ANDROID_HOME` yang sudah diatur.
- Koneksi internet saat build pertama untuk mengunduh dependency.
- Gradle wrapper sudah disertakan di proyek (Gradle 9.9.2), jadi Gradle tidak perlu dipasang manual.

## Cara Build

Jalankan perintah dari folder root proyek.

Build versi debug:

```bash
./gradlew assembleDebug
```

Hasil: `app/build/outputs/apk/debug/app-debug.apk`.

Build versi release:

```bash
./gradlew assembleRelease
```

Hasil: `app/build/outputs/apk/release/app-release.apk`.

Versi release memakai minify dan shrink resource. Sesuai catatan di `app/build.gradle.kts`, versi release ditandatangani dengan debug key karena aplikasi ini dipasang langsung ke perangkat (sideload), bukan lewat Play Store.

Jalankan unit test:

```bash
./gradlew testDebugUnitTest
```

Di Windows, ganti `./gradlew` menjadi `gradlew.bat`.

## Cara Install ke TV

Pilih salah satu cara berikut.

### 1. Lewat adb (disarankan)

1. Di TV, buka **Setelan → Tentang** lalu tekan **Build** 7 kali untuk mengaktifkan opsi pengembang.
2. Buka **Opsi pengembang** dan aktifkan **Debugging USB** atau **Debugging ADB** (nama bisa berbeda per perangkat). Catat juga alamat IP TV.
3. Dari komputer, sambungkan ke TV lalu pasang APK:

```bash
adb connect <IP_TV>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

Ganti `release` dengan `debug` jika memakai APK debug.

### 2. Tanpa komputer

1. Salin file APK ke TV lewat USB flashdisk, atau kirim lewat aplikasi seperti LocalSend.
2. Di TV, izinkan **Sumber tidak dikenal** untuk aplikasi pengelola file yang dipakai.
3. Buka APK tersebut dan pasang.

### 3. Menjadikan Sunset Launcher sebagai Home

1. Tekan tombol Home di remote. Jika muncul pilihan launcher, pilih **Sunset Launcher** lalu **Selalu**.
2. Jika pilihan itu tidak muncul dan tombol Home tetap membuka launcher bawaan, buka **Setelan → Izin → Tombol Home (aksesibilitas)** lalu aktifkan layanan Sunset Launcher. Layanan ini hanya membaca tombol remote dan tidak mengumpulkan data.
3. Untuk kembali ke launcher asli, buka **Setelan → Pakai launcher asli**. Aplikasi akan beralih ke launcher bawaan.

### Izin opsional

Semua izin di bawah ini opsional. Buka **Setelan → Izin** di dalam launcher, atau atur dari Setelan Android TV.

| Izin | Dipakai untuk |
| --- | --- |
| Akses notifikasi | Menampilkan notifikasi di layar utama dan kartu kontrol media/gambar dalam gambar. |
| Akses penggunaan | Menampilkan daftar aplikasi terbaru. |
| Tombol Home (aksesibilitas) | Membuka launcher saat tombol Home ditekan, untuk perangkat yang tidak mengizinkan launcher default diganti. |
| Lokasi perkiraan | Mengisi lokasi untuk waktu salat dan cuaca. Bisa diganti dengan mengetik nama kota. |
| Membaca gambar | Memilih foto pribadi sebagai wallpaper. |

Izin tambahan lewat adb, khusus agar menu gambar dalam gambar bisa memindahkan jendela:

```bash
adb shell pm grant id.web.ilham.tvlauncher android.permission.WRITE_SECURE_SETTINGS
```

### Catatan

- Lokasi default adalah Kota Salatiga. Ubah lewat **Setelan → Lokasi**.
- Waktu salat dihitung di perangkat untuk lokasi Anda, ditambah 2 menit sebagai kehati-hatian. Cocokkan dengan masjid setempat.
- Kalender Hijriah dan hitung mundur Ramadan/Eid mengikuti Kalender Hijriah Global Tunggal (KHGT) Muhammadiyah untuk 1448 H. Tahun lain diperkirakan dengan Umm al-Qura dan bisa berbeda satu hari.
- Tombol **Bersihkan memori** hanya muncul jika perangkat memiliki aplikasi pembersih bawaan (`com.yxt.memoryclean`).

## Lisensi

Proyek ini memakai lisensi [MIT](LICENSE).
