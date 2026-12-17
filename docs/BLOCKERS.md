# Kendala dan keputusan yang dibutuhkan

## Audit Open Design

Kedua arsip memiliki 22 berkas dengan jalur dan isi yang sama. Salinan bersama ada di [design](design/). Semua tab utama tersedia. Daftar ini membedakan rancangan yang sudah ada dari bagian yang belum boleh ditebak.

| Area | Yang ada di ekspor | Kesenjangan |
| --- | --- | --- |
| Home | `app.js` dan `library.js` memuat peta, pintasan, dua ring, tiga keadaan kartu tugas, dan tambah cepat. | Peta memakai contoh Menteng. Tampilan saat izin ditolak, GPS belum mendapat lokasi, atau tile offline belum ada. |
| Jurnal | `flows.js` memuat tag, mood, pencarian, pin, editor, format, foto, dan autosave. | Tombol baru berada di bilah judul. Spesifikasi meminta FAB. Perlu keputusan posisi sebelum implementasi. Pengelolaan folder terpisah tidak ada, desain memakai tag. |
| Task | `flows.js` mencakup tab, filter, detail, hapus, prioritas, kategori, pengulangan dan empat opsi pengingat. | Tidak ada layar utama yang hilang. Prototipe belum mendefinisikan perilaku jika tugas berulang diselesaikan terlambat. |
| Fitness · Aktivitas | `fitness.js` memuat grafik, rute tujuh hari, sakelar pelacakan, sumber dan status sinkron. | Kontrol interval sampling GPS dan peringatan ketika memakai sensor HP belum ada. |
| Fitness · Nutrisi dan Workout | Slot, jam, lewati, makanan, editor sesi dan riwayat tersedia. | Tidak ada tampilan riwayat workout kosong. |
| You · Chat dan Apps | `you.js` memuat kontak contoh, daftar aplikasi, tambah, hapus dan urutkan. | Tidak ada tampilan kontak favorit kosong atau alur mengisi nomor dan username. Pilihan aplikasi hanya simulasi. |
| You · Pengaturan | Profil, target, tema, sakelar izin, panduan baterai dan konfirmasi cadangan manual tersedia. | Izin disimulasikan. Belum ada panduan izin dibatasi Android 13+, pemilih folder dan status cadangan otomatis, atau penanganan izin folder dicabut. |

Jangan menyalin data contoh ke database produksi. Tunda kontrol atau layar yang belum dirancang hingga pemilik menyetujui desain. Dialog izin dan pemilih file milik Android tetap memakai UI sistem.

## Perangkat fisik

- **Fase 0 / 5** — Belum ada bukti sumber langkah dan jarak Mi Fitness di Health Connect. Catat asal data dan hasil pembandingan pada hari yang sama, tanpa menyalin riwayat kesehatan ke Git. Uji sensor HP secara terpisah. Jangan mulai fase 5 sebelum sumber terverifikasi.
- **Fase 0 / 6** — Uji lokasi saat layar mati dan ketika aplikasi berada di latar belakang di HyperOS/MIUI. Emulator tidak membuktikan kebijakan baterai Xiaomi.
- **Fase 0 / launcher** — Tunggu build spike khusus debug dan [hasil manual pemilik](SPIKE_LAUNCHER.md). Belum ada keputusan mengenai v1.3. Kembalikan launcher bawaan sebelum melanjutkan.
- **Fase 7** — Periksa pembukaan aplikasi terpasang dan tautan kontak dengan perangkat yang memiliki aplikasi tujuan. Jangan mengirim pesan.

## Catatan Executor

Untuk setiap kendala baru, tulis ID, langkah reproduksi, hasil yang diharapkan, hasil aktual, dan upaya yang sudah dicoba. Hindari data pribadi, koordinat, dan rahasia penandatanganan.
