# Panduan Executor

1. Baca [AGENTS.md](../AGENTS.md), [papan tugas](tasks/INDEX.md), lalu kontrak yang ditunjuk tugas. Ambil satu tugas yang ditunjuk dengan status `todo` dan semua dependensi `done`. Jangan melewati REVIEW GATE tanpa persetujuan pemilik.
2. Ubah hanya berkas yang diizinkan. Gunakan ulang kontrak dan komponen `core/designsystem`. Jangan refactor, mengubah versi, menambah library, atau menebak layar yang belum didesain.
3. Pasang ID stabil dari `core/ui/TestTags.kt` pada setiap kontrol interaktif. Jangan melemahkan test atau mengubah selector, menghapus langkah, atau menambah `optional` untuk meloloskan Maestro. Tambahkan flow hanya jika tugas memintanya. Gunakan `extendedWaitUntil` bila diperlukan, tanpa jeda buatan.
4. Pastikan `adb devices` menampilkan `emulator-5554 device`. Jalankan hanya `.\scripts\verify.ps1 -Flow <nama>` sesuai tugas, lalu `.\scripts\verify.ps1 -Flow 00_smoke` sebelum commit. Skrip menjalankan build debug, unit test, instalasi, cek sintaks dan Maestro. Jangan menjalankan Maestro langsung kecuali `maestro hierarchy` untuk memeriksa `resource-id`.
5. Periksa log, laporan JUnit, dan screenshot di `build/maestro/`. Perbaiki kode aplikasi. Jika emulator tidak siap, flow keliru, atau kesalahan yang sama gagal diperbaiki tiga kali, berhenti dan catat di [BLOCKERS.md](BLOCKERS.md).
6. Perbarui status di `docs/tasks/INDEX.md`. Commit dengan subjek `T-0XX: <judul>` dan nama flow yang lulus di badan commit. Laporkan hasil dan berhenti. Perubahan administratif indeks dan catatan kendala diperbolehkan.

## Batas verifikasi

Emulator dapat menguji navigasi, CRUD, kalkulasi, izin dasar, reminder, backup dan GPS tiruan. Sinkronisasi jam Mi Fitness, akurasi sensor, ketahanan GPS di HyperOS/MIUI dan aplikasi eksternal yang tidak terpasang wajib diuji di Xiaomi. Tugas `[DEVICE-ONLY]` tetap `needs-device-check` hingga pemilik mengonfirmasi hasil fisik.
