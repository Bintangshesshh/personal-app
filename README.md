# Personal Life

Aplikasi Android pribadi untuk catatan, tugas, dan aktivitas harian. Data disimpan di perangkat. Home dan Task berbagi daftar tugas lokal. Jurnal, Fitness dan You memiliki rute sementara untuk pengembangan bertahap.

## Menjalankan proyek

Gunakan JDK 17, Android SDK 36, Build Tools 35.0.0, dan perangkat Android API 28 atau lebih baru. Tetapkan `ANDROID_HOME` atau isi `sdk.dir` di `local.properties` lokal. Gunakan Gradle Wrapper yang disertakan.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
.\scripts\verify.ps1 -Flow 00_smoke
```

Pada Linux atau macOS gunakan `./gradlew`. APK debug ada di `app/build/outputs/apk/debug/app-debug.apk`. **Personal Life (debug)** memakai `com.personallife.app.debug` agar dapat dipasang bersama rilis `com.personallife.app`. Data masing-masing terpisah. Build debug Tahap 1 masih memakai ID lama dan tidak dihapus atau dimigrasi otomatis.

Di Windows, Executor hanya menjalankan verifikasi di `emulator-5554`. Maestro membersihkan data aplikasi debug di emulator itu. Laporan dan screenshot ada di `build/maestro/`. Hindari perintah instalasi atau pengujian Gradle yang memilih semua perangkat tersambung.

Khusus pemilik, jalankan `.\scripts\install-phone.ps1 -Device <serial-HP>` untuk memasang atau memperbarui APK debug di satu HP tanpa membuka aplikasi atau menghapus datanya. Skrip memisahkan build dari instalasi dengan `adb -s` agar perangkat lain tidak ikut terpasang. Jika pemilik menjalankan `verify.ps1` dengan serial fisik, hanya `-AllowPhysical` disertai konfirmasi ketik di terminal interaktif yang diterima. Jalur itu hanya memasang APK dan tidak menjalankan Maestro.

## Dokumentasi

- [Uji manual Xiaomi untuk Mi Fitness dan lokasi latar belakang](docs/PROBE.md)

- [Arsitektur, data, desain, dan proses rilis](docs/INDEX.md)
- [Spesifikasi aplikasi](AGENTS.md)
- [Papan tugas](docs/tasks/INDEX.md) dan [panduan Executor](docs/EXECUTOR.md)
- [Kendala terbuka](docs/BLOCKERS.md)
