# Dokumentasi Personal Life

## Peta proyek

- [Spesifikasi](../AGENTS.md) dan [audit cakupan desain](BLOCKERS.md)
- [Prototipe](design/index.html), [pustaka komponen](design/library.html), [kontrak desain](design/DESIGN-HANDOFF.md), [manifest](design/DESIGN-MANIFEST.json)
- [Panduan Executor](EXECUTOR.md) dan [papan tugas](tasks/INDEX.md)

Buka HTML dari salinan lokal agar CSS dan JavaScript relatif ikut dimuat. `Desain-Personal-Life-App.zip` dan `Pustaka-Komponen.zip` memiliki isi berkas yang identik. Keduanya diwakili satu salinan di `docs/design/`. Gunakan `app.css` untuk token aplikasi dan `ui.js` untuk ikon navigasi. Bingkai perangkat, keyboard simulasi, dan contoh data hanya untuk prototipe.

## Fondasi Android

Satu modul `:app` menjaga konfigurasi build sederhana. `MainActivity` menampung `LifeNavigation`. Setiap tab memiliki rute stabil, pemulihan state dan satu berkas layar di `feature/`. Layar tahap 1 hanya menampilkan judul untuk menguji rute. UI final dikembangkan per fase. Tema memakai Inter variabel hasil konversi WOFF2 ke TTF dengan lisensi terlampir, skala 34/22/17/13 sp, margin 16 dp dan radius 20 dp. DataStore Preferences menyimpan tema. Nilai hilang atau tidak dikenal mengikuti sistem.

Gradle Wrapper 8.13, bytecode Java 17, SDK minimum 28, target dan compile 36. Versi plugin dan library langsung dipatok di [katalog](../gradle/libs.versions.toml). Entri Health Connect, lokasi, WorkManager dan MapLibre disiapkan untuk tahap integrasi. Modul aplikasi belum meminta izin lokasi, kesehatan atau jaringan.

## Data dan migrasi

Hilt menyediakan satu database `personal-life.db` dan satu DataStore `settings`. [Skema Room](../app/schemas/com.personallife.app.core.data.LifeDatabase/) merupakan kontrak yang masuk Git. Nomor skema dan versi produk berjalan terpisah.

- Skema 1 menyimpan 13 tabel. Task terurut menurut tanggal, menit, lalu ID. Jurnal memakai satu tag opsional per catatan, lampiran relatif terhadap penyimpanan internal, dan satu mood per hari.
- Setiap kombinasi hari dan slot makan unik. Daftar makanan terpisah memungkinkan kalori kosong dan jam tetap tersimpan saat tidak makan. Menghapus sesi menghapus gerakan terkait. Langkah harian menyimpan sumber dan waktu sinkron. Jarak yang tidak tersedia bernilai null.
- Nilai `day` dan `dueDay` memakai `LocalDate.toEpochDay()` lokal. `minute` adalah menit sejak tengah malam. Waktu kejadian dan sinkronisasi memakai milidetik Unix. Ikon aplikasi diambil dari package saat ditampilkan.
- Skema 2 menambah `tasks.reminderMinutes` melalui AutoMigration 1→2. Nilai lama tetap null. Angka 0, 15, dan 60 menunjukkan menit sebelum tenggat. [MigrationTest](../app/src/androidTest/java/com/personallife/app/MigrationTest.kt) membuat data skema 1 dan memeriksa skema serta data hasil upgrade.
- Untuk setiap perubahan berikutnya, naikkan versi Room, sediakan migrasi dari versi sebelumnya, periksa diff JSON dan uji data lama. Gunakan SQL eksplisit untuk transformasi data. Pertahankan berkas lama. Jangan gunakan `fallbackToDestructiveMigration`.

Untuk v1.1, Quick Notes widget dapat memakai repository catatan, Habit mendapat paket dan migrasi sendiri, rest timer tetap di domain workout. Untuk v1.2, Pinjaman dan Koleksi dapat menambah paket serta tabel baru melalui migrasi. Tidak ada tabel, izin, navigasi atau kode fitur versi tersebut di v1.

## Pengujian dan rilis

[Workflow Android](../.github/workflows/android.yml) membangun APK debug dan menjalankan unit test pada setiap push dan pull request. Push tag `v*` menjalankan job rilis setelah debug berhasil. Isi GitHub Actions Secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, dan `KEY_PASSWORD`. Simpan keystore asli beserta salinan aman di luar Git. Job membuat keystore sementara, memverifikasi tanda tangan APK, lalu membuat GitHub Release. Nomor run workflow menjadi versionCode. Pertahankan urutan meningkat saat mengganti workflow.

Periksa APK pada perangkat uji dengan membuka Home → Jurnal → Task → Fitness → You → Home. Setiap judul dan tab aktif harus sesuai. Pengujian emulator tidak menutup [gerbang perangkat](BLOCKERS.md).
