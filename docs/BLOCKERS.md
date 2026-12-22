# Kendala dan keputusan yang dibutuhkan

## Audit desain V3

HTML final V3, Catatan Desain dan Design Tokens menggantikan audit lama untuk fitur V3. State tiap tab sudah diperiksa. Keputusan batas rilis mengikuti AGENTS dan UI_V3_DELTA: Habit/Reading Tracker/templat/rapor terperinci ditunda, Bank Insight dasar masuk v1.0, Mode Fokus terbatas pada pintasan aplikasi, jadwal launcher/kaca ditunda. Perbedaan aturan nutrisi: HTML final menghitung Minim gula bila ada makanan dan tidak ada tag Manis/Gorengan, sesuai Catatan Desain; delta memberi ringkasan yang lebih longgar. T-039 mengikuti HTML final.

## Audit Open Design (riwayat V1)

Kedua arsip memiliki 22 berkas dengan jalur dan isi yang sama. Salinan bersama ada di [design](design/). Semua tab utama tersedia. Daftar ini membedakan rancangan yang sudah ada dari bagian yang belum boleh ditebak.

| Area | Yang ada di ekspor | Kesenjangan |
| --- | --- | --- |
| Home | `app.js` dan `library.js` memuat peta, pintasan, dua ring, tiga keadaan kartu tugas, dan tambah cepat. | Peta memakai contoh Menteng. Tampilan saat izin ditolak, GPS belum mendapat lokasi, atau tile offline belum ada. |
| Jurnal | `flows.js` memuat tag, mood, pencarian, pin, editor, format, foto, dan autosave. | Pemilik memilih FAB sesuai AGENTS.md. Gunakan `journal_new` untuk membuat catatan. Pengelolaan folder terpisah tidak ada, desain memakai tag. |
| Task | `flows.js` mencakup tab, filter, detail, hapus, prioritas, kategori, pengulangan dan empat opsi pengingat. | Tidak ada layar utama yang hilang. Keputusan pemilik untuk tugas terlambat adalah mempertahankan jadwal asli dan melewati tenggat yang sudah lewat. |
| Fitness · Aktivitas | `fitness.js` memuat grafik, rute tujuh hari, sakelar pelacakan, sumber dan status sinkron. | Kontrol interval sampling GPS dan peringatan ketika memakai sensor HP belum ada. |
| Fitness · Nutrisi dan Workout | Slot, jam, lewati, makanan, editor sesi dan riwayat tersedia. | Tidak ada tampilan riwayat workout kosong. |
| You · Chat dan Apps | `you.js` memuat kontak contoh, daftar aplikasi, tambah, hapus dan urutkan. | Tidak ada tampilan kontak favorit kosong atau alur mengisi nomor dan username. Pilihan aplikasi hanya simulasi. |
| You · Pengaturan | Profil, target, tema, sakelar izin, panduan baterai dan konfirmasi cadangan manual tersedia. | Izin disimulasikan. Belum ada panduan izin dibatasi Android 13+, pemilih folder dan status cadangan otomatis, atau penanganan izin folder dicabut. |

Jangan menyalin data contoh ke database produksi. Tunda kontrol atau layar yang belum dirancang hingga pemilik menyetujui desain. Dialog izin dan pemilih file milik Android tetap memakai UI sistem.

## Gerbang yang terpisah

[Probe debug dan panduan pemilik](PROBE.md) tersedia untuk T-001 dan T-002. Hanya Fase 5, Fase 6 dan launcher memiliki gerbang perangkat masing-masing. Fase 2, 3, 4 dan 7 dapat diselesaikan di emulator.

- **Fase 0 / 5** — Belum ada bukti sumber langkah dan jarak Mi Fitness di Health Connect. Catat asal data dan hasil pembandingan pada hari yang sama, tanpa menyalin riwayat kesehatan ke Git. Uji sensor HP secara terpisah. Jangan mulai fase 5 sebelum sumber terverifikasi.
- **Fase 0 / 6** — Uji lokasi saat layar mati dan ketika aplikasi berada di latar belakang di HyperOS/MIUI. Emulator tidak membuktikan kebijakan baterai Xiaomi.
- **Fase 0 / launcher** — Tunggu build spike khusus debug dan [hasil manual pemilik](SPIKE_LAUNCHER.md). Belum ada keputusan mengenai v1.3. Kembalikan launcher bawaan sebelum melanjutkan.
- **Fase 7** — Uji urutan intent, fallback dan pembatalan di emulator dengan aplikasi uji. Jangan mengirim pesan. Tidak ada prasyarat HP.

## Catatan Executor

Untuk setiap kendala baru, tulis ID, langkah reproduksi, hasil yang diharapkan, hasil aktual, dan upaya yang sudah dicoba. Hindari data pribadi, koordinat, dan rahasia penandatanganan.

### T-018 · Penanda `journal_pinned` tidak dapat dipasang dari file yang diizinkan — selesai/diputuskan pemilik

- **Langkah reproduksi:** jalankan flow `18_journal_pin`. Setelah menekan `editor_pin`, memilih `editor_tag_idea`, kembali lewat `editor_back`, lalu memfilter `journal_tag_idea`, flow memeriksa `assertVisible: id journal_pinned`.
- **Hasil yang diharapkan:** daftar Jurnal menampilkan penanda atau bagian "Disematkan" dengan ID stabil `journal_pinned`, sesuai desain `flows.js` (`noteList()` memisahkan bagian Disematkan dan Terbaru).
- **Hasil aktual:** `JournalScreen.kt` dan `NoteRow` saat ini tidak memasang ID `journal_pinned`; keduanya hanya memasang `journal_row_<id>` dan emoji pin. Daftar/tag berada di `JournalScreen.kt`, yang tidak termasuk daftar file yang boleh diubah pada T-018.
- **Upaya yang sudah dicoba:** menelusuri `TestTags.kt`, `JournalScreen.kt`, `NoteRow`, `InsetGroupedList`, dan flow `18_journal_pin`. Tidak ada ID `journal_pinned` di kode. Saya tidak mengubah `JournalScreen.kt`, tidak mengubah flow, dan tidak menambahkan ID palsu karena di luar lingkup serta akan menebak lokasi UI.
- **Keputusan pemilik (selesai)** — `JournalScreen.kt`, `JournalViewModel.kt` (bila perlu), dan `TestTags.kt` diizinkan pada T-018. Judul “Disematkan” memakai `journal_pinned` hanya saat ada catatan tersemat yang lolos filter tag dan pencarian. Flow hanya dipindahkan dengan penyesuaian jalur `_common/`.
