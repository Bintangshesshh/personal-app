# Dokumentasi Personal Life

## Peta proyek

- [Spesifikasi](../AGENTS.md) dan [audit cakupan desain](BLOCKERS.md)
- [Prototipe V3](design/personal-life-v3.html), [UI V3 Delta](UI_V3_DELTA.md), [arsip desain V1](design/index.html)
- [Panduan Builder](EXECUTOR.md) dan [papan tugas](tasks/INDEX.md)

HTML final V3 memuat desain, komponen, token, catatan perilaku dan font lokal. Gunakan Catatan Desain dan Design Tokens. Arsip Open Design V1 hanya untuk referensi historis. Data contoh prototipe tidak dimasukkan ke database produksi.

## Fondasi Android

Satu modul `:app` menjaga konfigurasi build sederhana. `MainActivity` menampung `LifeNavigation`. Setiap tab memiliki rute stabil, pemulihan state dan satu berkas layar di `feature/`. Layar tahap 1 hanya menampilkan judul untuk menguji rute. UI final dikembangkan per fase. Tema memakai Inter variabel hasil konversi WOFF2 ke TTF dengan lisensi terlampir, skala V3 34/22/20/17/15/13/12 sp, margin 16 dp, kartu 20 dp dan hero 28 dp. DataStore Preferences menyimpan tema. Nilai hilang atau tidak dikenal mengikuti sistem.

Gradle Wrapper 8.13, bytecode Java 17, SDK minimum 28, target dan compile 36. Versi plugin dan library langsung dipatok di [katalog](../gradle/libs.versions.toml). Entri Health Connect, lokasi, WorkManager dan MapLibre disiapkan untuk tahap integrasi. Health Connect dan lokasi hanya masuk APK debug untuk [probe Xiaomi](PROBE.md). Release tidak mendaftarkan komponen probe.

## Sistem desain V3 (T-030 dan T-031)

Gunakan [komponen Compose](../app/src/main/java/com/personallife/app/core/designsystem/) di dalam `LifeTheme`. Baca warna melalui MaterialTheme.colorScheme, lifeColors dan lifePalette. Spacing menyediakan ukuran dan Motion menyediakan animasi. LifeTheme memilih palet setiap tab dan tema terang/gelap, warna tinta untuk teks dan warna CTA untuk tombol utama. Tab bar Tinted/Solid memakai pil gelap dan penanda rona seksi. Inter variabel serta Material Symbols Rounded outline/filled dikonversi dari font WOFF2 dalam HTML final menjadi TTF lokal; lisensi berada di assets. Tidak ada dependensi runtime tambahan.

| Komponen | Kontrak pemakaian |
| --- | --- |
| AppCard | Beri satu tujuan dan testTag saat bisa ditekan, atau letakkan kontrol mandiri di dalam kartu statis. |
| ProgressRing | Gunakan nilai dan target Long. Progres visual berhenti pada 100%, angka asli tetap tampil. Target nol tidak menghasilkan busur. |
| SegmentedControl | Berikan daftar Segment dengan testTag unik, indeks terpilih dan callback. |
| RoundCheckbox | Kirim status, label aksesibilitas dan callback. Diameter visual 22 dp berada dalam area sentuh 48 dp. |
| InsetGroupedList | Gunakan key stabil, pesan kosong dan slot per baris. Pemisah hanya muncul antarbaris. |
| EmptyState | Tampilkan pesan saat daftar kosong dan tempatkan kontrol tambah di luar pesan. |
| AppBottomBar | Urutan, ikon serta rute berasal dari Tab. ID memakai TestTags.tab. |
| LargeTitleScaffold | Pasang testTag judul layar, aksi opsional dan isi. Pemanggil mengatur scroll dan insets. |
| LifeChip | Label, status pilihan, ID dan callback; bentuk pil dan warna sesuai seksi. |
| RoundIconButton | Symbol, label aksesibilitas dan ID dengan area sentuh. |
| LifeSheet | Modal solid dengan sudut atas 28 dp dan inset sistem. |
| LifeAccordion | Status terbuka dari pemanggil dan slot konten. |
| LifeCta / StickyActionLayout | CTA berbentuk kapsul; layout menyediakan badan berbobot dan aksi tetap di bawah. |

Jalankan verify.ps1 dengan flow fitur dan 00_smoke. Flow 01_design_system dan 31_design_v3 membuka `personallife-debug://components` di APK debug, menggunakan data contoh di memori dan menyimpan screenshot ke `build/maestro/`. Galeri dan tautan tidak tersedia di release. Lihat [alur PR](EXECUTOR.md) sebelum memulai tugas.

## Data dan migrasi

Hilt menyediakan satu database `personal-life.db` dan satu DataStore `settings`. [Skema Room](../app/schemas/com.personallife.app.core.data.LifeDatabase/) merupakan kontrak yang masuk Git. Nomor skema dan versi produk berjalan terpisah.

- Skema 1 menyimpan 13 tabel. Task terurut menurut tanggal, menit, lalu ID. Jurnal memakai satu tag opsional per catatan, lampiran relatif terhadap penyimpanan internal, dan satu mood per hari.
- Setiap kombinasi hari dan slot makan unik. Daftar makanan terpisah memungkinkan kalori kosong dan jam tetap tersimpan saat tidak makan. Menghapus sesi menghapus gerakan terkait. Langkah harian menyimpan sumber dan waktu sinkron. Jarak yang tidak tersedia bernilai null.
- Nilai `day` dan `dueDay` memakai `LocalDate.toEpochDay()` lokal. `minute` adalah menit sejak tengah malam. Waktu kejadian dan sinkronisasi memakai milidetik Unix. Ikon aplikasi diambil dari package saat ditampilkan.
- Skema 2 menambah `tasks.reminderMinutes` melalui AutoMigration 1→2. Nilai lama tetap null. Angka 0, 15, dan 60 menunjukkan menit sebelum tenggat. [MigrationTest](../app/src/androidTest/java/com/personallife/app/MigrationTest.kt) membuat data skema 1 dan memeriksa skema serta data hasil upgrade.
- Untuk setiap perubahan berikutnya, naikkan versi Room, sediakan migrasi dari versi sebelumnya, periksa diff JSON dan uji data lama. Gunakan SQL eksplisit untuk transformasi data. Pertahankan berkas lama. Jangan gunakan `fallbackToDestructiveMigration`.

Untuk v1.1, Quick Notes widget dapat memakai repository catatan, Habit mendapat paket dan migrasi sendiri, rest timer tetap di domain workout. Untuk v1.2, Pinjaman dan Koleksi dapat menambah paket serta tabel baru melalui migrasi. Tidak ada tabel, izin, navigasi atau kode fitur versi tersebut di v1.

## Kontrak v1.0

- Skema 3 memakai AutoMigration 2→3. Kolom nullable `anchorDay` mempertahankan tanggal bulanan sesudah bulan pendek. Indeks unik `generatedFrom` membatasi setiap tugas ke satu penerus. Tabel lama tetap ada. Instrumentasi menguji 1→2→3, pembatalan pengulangan dan rollback impor.
- Contoh lengkap di `core/data/task` dan `feature/task`. Home dan Task berbagi satu TaskViewModel milik Activity. Urutan mengikuti hari, menit, lalu ID. Hari ini termasuk tugas terlambat. Tambah cepat memakai 21.00, formulir lengkap 18.00. Saat tugas selesai, buat penerus pertama setelah waktu sekarang pada jadwal asli. Buka kembali dari pengulangan terakhir untuk membatalkan penerus yang masih tertunda.
- AlarmManager menjadwalkan alarm tidak presisi sesuai zona lokal. Penerima menghitung ulang setelah reboot, perubahan waktu dan zona. Android dapat menunda notifikasi. Pengguna dapat menolak izin tanpa kehilangan tugas. Pengingat yang sudah lewat tidak dikirim ulang.
- Repository sederhana diimplementasikan DAO Room dan diberikan melalui interface oleh StorageModule. Gunakan JournalContract, FitnessContract dan YouContract untuk state dan event. LocalSettings menyimpan tema, profil, target, interval lokasi dan preferensi backup. Nilai awal hanya default UI yang bisa diubah.
- Lima rute tab ada di Tab. Detail Task adalah lembar modal bersama Home dan Task. Destination menghubungkan placeholder Jurnal, Fitness dan You. Gunakan ID Long opsional (0 untuk entri baru). Segmen Fitness disimpan saat berganti tab. Ganti placeholder sesuai tugas saja.
- LaunchShortcut memakai paket, deep link dan fallback. BackupJson menyimpan snapshot 13 tabel lokal dalam transaksi. Mulai skema 4, ekspor memuat schemaVersion 4 dan tidak memuat moods. Cadangan format 1 skema 3 tetap dapat dipulihkan dengan mengabaikan data Mood yang dipensiunkan. Fase 8 masih memerlukan pemilih folder, persetujuan pemulihan, pengujian data rusak, lampiran, DataStore dan penjadwalan ulang alarm. Jangan hubungkan impor ke berkas eksternal sebelum validasi seluruh entitas.
- Uji integrasi melalui `scripts/verify.ps1`. Flow 02 memeriksa probe tanpa meminta izin. Flow 03 dan 04 memeriksa CRUD dan pengulangan. Flow terencana belum aktif. [Papan](tasks/INDEX.md) mencatat cakupan dan gerbang per fitur.

## Migrasi V3 (T-029)

Skema 4 menghapus tabel moods melalui AutoMigration dengan DeleteTable. Tabel dan data lain, termasuk catatan bertag Mood, tetap ada. Skema 1–3 dipertahankan. Ini menghapus riwayat mood saat database dimigrasikan. Uji migrasi 1→4 dan 3→4 serta rollback impor dijalankan di emulator.

## Task V3 (T-032 dan T-033)

Skema 5 menambah kolom isMit dan pillar melalui AutoMigration 4→5. Tugas lama mulai tanpa MIT dan pilar, kategori serta jadwalnya tetap. Ekspor schemaVersion 5 dan impor skema 3/4 mengisi default kedua kolom. Form V3 mewajibkan tanggal tenggat seperti prototipe, sehingga seluruh Task yang valid mempunyai tenggat. Progres dihitung tanpa filter: Hari ini tepat tanggal lokal, Mendatang tujuh hari berikutnya, Semua seluruh tugas bertenggat. Tugas selesai hari ini tetap tampil di tab Hari ini. Kategori V3 tersedia, kategori lama tetap dapat dipilih jika telah digunakan. Pengingat baru menawarkan 10 menit dan pilihan lama 15 menit tetap dapat diedit. Tombol play menerima ID tugas melalui Destination.FOCUS, pencatatan timer dihubungkan oleh T-035.

## Format catatan Jurnal (T-020)

`Note.body` tetap satu kolom teks. Dokumen berformat diawali `<!-- personal-life:md1 -->` dan baris baru, lalu subset Markdown. Setiap baris adalah satu blok. Awalan `## ` menandai judul, `- [ ] ` dan `- [x] ` menandai item checklist. Pasangan `**` menandai teks tebal dalam satu baris. Karakter literal `\`, `*`, `#`, dan `-` diberi awalan garis miring terbalik. Rentang tebal yang beririsan digabung saat disimpan.

Catatan tanpa penanda versi tetap berupa teks biasa meskipun mengandung sintaks Markdown. Versi tak dikenal atau penanda tebal dan escape yang rusak dibaca utuh sebagai teks. Gunakan `RichText.plainText` untuk pratinjau dan pencarian. Tidak ada perubahan skema Room.

## Pengujian dan rilis

[Workflow Android](../.github/workflows/android.yml) membangun APK debug dan menjalankan unit test pada setiap push dan pull request ke main. Push tag `v*` menjalankan job rilis setelah debug berhasil. Isi GitHub Actions Secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, dan `KEY_PASSWORD`. Simpan keystore asli beserta salinan aman di luar Git. Job membuat keystore sementara, memverifikasi tanda tangan APK, lalu membuat GitHub Release. Nomor run workflow menjadi versionCode. Pertahankan urutan meningkat saat mengganti workflow.

Periksa APK pada perangkat uji dengan membuka Home → Jurnal → Task → Fitness → You → Home. Setiap judul dan tab aktif harus sesuai. Pengujian emulator tidak menutup [gerbang perangkat](BLOCKERS.md).
