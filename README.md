# Personal Life

Aplikasi Android pribadi untuk catatan, tugas, dan aktivitas harian. Data disimpan di perangkat. Proyek masih pada tahap fondasi, dengan lima tab untuk menguji navigasi.

## Menjalankan proyek

Gunakan JDK 17, Android SDK 36, Build Tools 35.0.0, dan perangkat Android API 28 atau lebih baru. Tetapkan `ANDROID_HOME` atau isi `sdk.dir` di `local.properties` lokal. Gunakan Gradle Wrapper yang disertakan.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

Pada Linux atau macOS gunakan `./gradlew`. APK debug ada di `app/build/outputs/apk/debug/app-debug.apk`. Pasang dengan `adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`. APK debug dan rilis menggunakan ID yang sama dengan kunci berbeda. Gunakan emulator terpisah untuk data uji.

Untuk menguji navigasi di Windows dengan Maestro dan emulator aktif, jalankan `.\scripts\verify.ps1 -Flow 00_smoke`. Skrip membersihkan data aplikasi **di emulator**. Hasil uji berada di `build/maestro/`.

## Dokumentasi

- [Arsitektur, data, desain, dan proses rilis](docs/INDEX.md)
- [Spesifikasi aplikasi](AGENTS.md)
- [Papan tugas](docs/tasks/INDEX.md) dan [panduan Executor](docs/EXECUTOR.md)
- [Kendala terbuka](docs/BLOCKERS.md)
