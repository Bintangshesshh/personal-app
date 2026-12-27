# Dokumentasi teknis

## Struktur

- `app/src/main/java/com/personallife/app/feature` ? layar dan ViewModel per fitur.
- `core/data` ? entity, DAO, repository, dan preferensi.
- `core/designsystem` ? komponen Compose, tema, tipografi, dan animasi.
- `core/ui` ? navigasi dan ID pengujian.
- `app/schemas` ? skema Room historis hingga versi 12.
- `app/src/test` dan `app/src/androidTest` ? pengujian unit dan instrumentasi.
- `.maestro/flows` ? alur pengujian antarmuka.

## Data

Database Room menyimpan tugas, catatan, kebiasaan, sesi fokus, buku, makanan, latihan, dan langkah. DataStore menyimpan preferensi pengguna. Backup JSON memakai versi skema dan memvalidasi isi sebelum pemulihan.

Pertahankan skema historis. Perubahan database memerlukan migrasi eksplisit atau AutoMigration dan pengujian data lama. Versi database terpisah dari versi aplikasi.

## Pengujian

Jalankan `./gradlew assembleDebug testDebugUnitTest assembleDebugAndroidTest`. Pada Windows, `scripts/verify.ps1 -Flow 00_smoke` menjalankan pengujian pada emulator-5554. Alur Maestro membersihkan data paket debug di emulator.

## Desain dan rilis

- [Prototipe](design/personal-life-v3.html)
- [Pemeriksaan perangkat](DEVICE_CHECK.md)
- [Rilis APK](RELEASE.md)
- [Atribusi Bluetooth](../third_party/pedometer-watch5lite/NOTICE.md)
