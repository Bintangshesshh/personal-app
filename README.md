# Personal Life

**Tugas, fokus, jurnal, dan progres harian dalam satu aplikasi Android.**

[![Rilis terbaru](https://img.shields.io/github/v/release/Bintangshesshh/personal-app?label=Unduh%20APK&logo=android&logoColor=white)](https://github.com/Bintangshesshh/personal-app/releases/latest/download/app-release.apk) [![Build](https://github.com/Bintangshesshh/personal-app/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/Bintangshesshh/personal-app/actions/workflows/android.yml)

[Semua rilis](https://github.com/Bintangshesshh/personal-app/releases) · [Dokumentasi](docs/INDEX.md)

![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white) ![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white) ![Offline first](https://img.shields.io/badge/data-lokal-2F6BFF)

Personal Life membantu kamu menjalani hari tanpa harus menyebar catatan ke banyak tempat. Buat tugas, mulai sesi fokus, simpan catatan, lalu lihat perkembangan empat pilar: Akademik, Coding, Baca, dan Olahraga.

## Mulai dari hari ini

1. **Catat yang perlu dilakukan** di Task atau simpan ide dan catatan di Jurnal.
2. **Pilih satu hal untuk dikerjakan** dan catat waktunya dengan timer fokus.
3. **Lihat progres harian** di Home, lalu lanjutkan dari sana besok.

## Fitur

- **Home** — insight harian, progres empat pilar, streak, pintasan aplikasi, dan tugas berikutnya.
- **Task** — tugas dengan prioritas, tenggat, pengingat, dan habit.
- **Timer fokus** — sesi belajar atau membaca tercatat ke pilar terkait.
- **Jurnal** — catatan dengan tag, foto, pencarian, serta Reading Tracker untuk buku dan halaman.
- **Fitness** — nutrisi dan air, catatan workout, langkah, serta riwayat rute.
- **You** — profil, aplikasi, kontak favorit, target, tampilan, dan backup data.

## Akses cepat

Ketuk ikon catatan di header Home untuk langsung menulis. Tekan lama ikon Personal Life di launcher Android untuk memilih **Catatan cepat** atau **Tambah tugas**. Launcher yang mendukung shortcut juga dapat menempatkan pintasan tersebut di layar utama.

## Sinkronisasi langkah

Buka Fitness → Langkah → Sambungkan. Pilih Mi Fitness melalui Health Connect, sensor langkah HP, atau Redmi Watch 5 Lite. Untuk koneksi langsung ke jam, gunakan alamat Bluetooth dan auth key perangkat sendiri sesuai formulir pengaturan. Aktifkan Bluetooth dan izin perangkat sekitar saat diperlukan.

## Data tetap di perangkat

Personal Life menyimpan data utama secara lokal dan tidak memerlukan akun. Backup dapat diekspor dan dipulihkan lewat berkas JSON. Koneksi internet dipakai saat membuka peta; aplikasi eksternal hanya dibuka ketika kamu memilih pintasannya.

## Unduh dan pasang

Personal Life berjalan di **Android 9 (API 28) atau lebih baru**.

1. [Unduh APK produksi terbaru](https://github.com/Bintangshesshh/personal-app/releases/latest/download/app-release.apk).
2. Buka berkas APK dan izinkan pemasangan dari aplikasi yang kamu gunakan bila Android memintanya.
3. Saat memperbarui, pasang APK produksi di atas versi produksi yang sudah ada agar data dan tanda tangan aplikasinya tetap cocok.

Debug APK memakai ID aplikasi berbeda dari produksi, jadi keduanya dapat dipasang berdampingan dan memiliki data terpisah.

## Build dari sumber

Persyaratan: JDK 17, Android SDK 36, Build Tools 35.0.0, dan Android 9 atau lebih baru untuk menjalankan aplikasi.

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

macOS atau Linux:

```bash
./gradlew assembleDebug testDebugUnitTest
```

APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Atur `ANDROID_HOME` atau isi `sdk.dir` di `local.properties` bila Gradle tidak menemukan Android SDK.

## Dibangun dengan

Kotlin, Jetpack Compose, Material 3, Navigation Compose, Hilt, Room, dan DataStore. Aplikasi memakai satu activity dengan pemisahan fitur dan komponen desain bersama.

## Dokumentasi

- [Riwayat perubahan](CHANGELOG.md)
- [Daftar dokumentasi](docs/INDEX.md)
- [Prototipe desain V3](docs/design/personal-life-v3.html)
- [Panduan rilis](docs/RELEASE.md)
- [Pemeriksaan perangkat dan izin](docs/DEVICE_CHECK.md)
- [Atribusi adapter Redmi Watch](third_party/pedometer-watch5lite/NOTICE.md)
