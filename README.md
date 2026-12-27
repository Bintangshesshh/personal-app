# Personal Life

Aplikasi Android untuk mengelola kegiatan sehari-hari, belajar, dan menjaga kebiasaan dalam satu tempat.

[Unduh APK terbaru](https://github.com/Bintangshesshh/personal-app/releases/latest)

## Fitur

- **Home** ? insight harian, progres empat pilar, streak, dan pintasan aplikasi.
- **Jurnal** ? catatan, foto, tag, dan reading tracker.
- **Task** ? tugas, pengingat, habit, serta timer fokus.
- **Fitness** ? latihan, nutrisi, langkah, dan rute jalan.
- **You** ? profil, rapor mingguan, kontak favorit, pengaturan, dan backup.

Data utama disimpan di perangkat menggunakan Room dan DataStore. Aplikasi tidak membutuhkan akun. Koneksi internet digunakan untuk layanan eksternal seperti peta. Sinkronisasi langkah mendukung Health Connect, sensor HP, dan koneksi Bluetooth Redmi Watch 5 Lite yang telah dikonfigurasi.

## Build

Diperlukan JDK 17, Android SDK 36, Build Tools 35.0.0, dan Android 9 (API 28) atau lebih baru. Atur `ANDROID_HOME` atau `sdk.dir` di `local.properties`.

```bash
./gradlew assembleDebug testDebugUnitTest
```

Di Windows, gunakan `gradlew.bat`. APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Paket debug dan produksi memiliki ID aplikasi berbeda sehingga data keduanya terpisah.

## Teknologi

Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore dan Navigation Compose. Satu modul Android dengan pemisahan fitur dan komponen bersama.

## Dokumentasi

- [Arsitektur dan pengujian](docs/INDEX.md)
- [Prototipe antarmuka](docs/design/personal-life-v3.html)
- [Proses rilis APK](docs/RELEASE.md)
- [Pemeriksaan perangkat](docs/DEVICE_CHECK.md)
- [Atribusi adapter Redmi Watch](third_party/pedometer-watch5lite/NOTICE.md)
