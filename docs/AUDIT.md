# Audit Astra · 26 Desember 2026

Basis `ae08834`, Xiaomi, APK debug baru, tema gelap mengikuti sistem. Tidak ada keluhan spesifik yang terisi. Dampak 3 berarti risiko data atau hambatan utama, 2 berarti alur membingungkan, 1 berarti detail pengalaman. Nama gambar merujuk ke arsip lokal di `build/astra/before`. Tidak ada gambar HP di Git.

## Temuan dan rencana

| ID | Layar | Jenis | Bukti sebelum perubahan | Dampak | Rencana |
|---|---|---|---|---:|---|
| A01 | Chat | fungsi rusak | `contact` dan AppsChatScreens langsung mengosongkan nama serta alamat sebelum validasi di YouViewModel. Form berada di kolom tetap di atas daftar. | 3 | Validasi lokal, simpan input sampai berhasil, pakai sheet yang bisa digulir dengan keyboard. |
| A02 | Habit, buku, log baca, insight pribadi | fungsi rusak | HabitForm, ReadingSheet dan BankInsightScreen menutup formulir sebelum transaksi selesai. GrowthDao bisa menolak buku yang sudah berganti. | 3 | Tunggu hasil tulis, tahan pengiriman kedua, pertahankan isian saat gagal. |
| A03 | Fokus | fungsi rusak | `manual` menampilkan 00:00 untuk isian 15 menit. FocusScreen memilih elapsedSeconds untuk semua sumber selain timer. Durasi kustom juga memakai limit lama sebelum mulai. | 2 | Tampilkan nilai yang akan dicatat dan validasi rentang. |
| A04 | Home, Apps | fungsi rusak | HomeShortcuts menyaring semua hiburan saat fokus, bertentangan dengan flow 37. Apps punya konfirmasi lima detik. | 2 | Satukan jeda, status dan tombol batal di dua pintu. |
| A05 | Aplikasi | dummy | `apps0` mengatakan belum ada aplikasi sebelum pemuatan selesai. Pemilih di `picker` berisi aplikasi. Pencarian tanpa hasil memakai pesan yang sama. | 2 | Bedakan memuat, kosong, tanpa hasil dan pintasan. |
| A06 | Aplikasi | UI | `appsedit0` memperlihatkan petunjuk seret tanpa baris. Tombol tambah ada di ujung daftar edit. | 2 | Beri akses tambah langsung di daftar dan saat mengedit, tampilkan petunjuk sesuai isi. |
| A07 | Habit | UI | `habit0` menampilkan 0/0 dan ruang kosong tanpa penjelasan otomatis vs manual. `edithabit` menawarkan Mulai untuk habit manual tanpa pilar. | 2 | Panduan ringkas dan pilihan awal dari pilar, aksi sesuai jenis, sisa target. |
| A08 | Habit | fungsi rusak | `delhabit` menampilkan dialog tetapi dump UI tidak menemukan habit_confirm_delete di jendela AlertDialog. | 2 | Ekspor ID di jendela itu dan uji ulang. |
| A09 | Langkah | UI | `steps0` menonjolkan 0 langkah bahkan saat belum ada rekaman. Sumber dan izin berada di bawah grafik dan rute. | 2 | Naikkan status sumber saat data belum tersedia. Pertahankan hitungan dan grafik. |
| A10 | Home | ide | `home0` memuat empat pecahan tanpa satuan. Sisa target dan status streak hari ini perlu dibuka terpisah. | 2 | Tampilkan satuan dan satu langkah relevan dari capaian aktual, termasuk setelah semua target selesai. |
| A11 | Home, Task, Habit | detail | RoundCheckbox hanya menganimasikan centang. Cincin penuh masih berisi ikon yang sama. | 1 | Getar ringan ketika mencentang, tanda tuntas pada cincin penuh dan transisi saat capaian berubah. |
| A12 | Profil | detail | PillarViewModel membekukan target per hari. Profil menyimpan pengaturan baru tanpa menjelaskan kapan cincin mengikuti. | 2 | Nyatakan waktu berlakunya dan batas nilai. Pertahankan riwayat. |
| A13 | Task | UI | `done` menampilkan 44% di atas daftar berisi tugas selesai semua. Pembaginya sembilan tugas dari semua hari. | 2 | Pertahankan persen, tambahkan jumlah dan periode. |
| A14 | Chat | fungsi rusak | Pencocokan aplikasi memakai nama atau paket. Data contoh bernama WhatsApp bisa mengarahkan aksi ke demo.app6. | 3 | Gunakan identitas paket untuk dua pintu utama. |
| A15 | Streak, riwayat fokus, latihan | detail | `streak`, `history` dan `sessionedit` menunjukkan pegangan sheet panjang di area status Xiaomi. | 2 | Sisakan inset atas di sheet. |
| A16 | Home | UI | `quickime` memperlihatkan keyboard menutup pilihan tanggal dan Kirim. Ada dua aksi tambah dengan maksud serupa. | 2 | Gulir ke kontrol tambahan saat mengetik dan pertahankan aksi IME. |
| A17 | Izin | fungsi rusak | `permissions` mencantumkan lima akses tetapi menghitung tiga melalui take(3). | 2 | Hitung semua akses yang ditampilkan. |

Penelusuran kode utama tidak menemukan TODO, handler onClick kosong, judul buku atau kontak contoh di jalur produksi. Nara adalah nilai awal profil yang bisa diubah. Angka 6820 muncul pada preview dan seeder terisolasi. Opsi fokus ketat di Pengaturan memang terkunci. Tidak ada izin atau fitur sistem baru yang diaktifkan.

## Empat keputusan desain

### Home

1. Pindahkan tugas ke atas. Ini menghemat gulir untuk pemakai aktif tetapi membuat pembuka berubah panjang menurut jumlah tugas.
2. Ubah kartu insight menjadi karusel bergantian dengan rekomendasi. Aksi pagi mudah terlewat saat kartu berganti.
3. **Dipilih.** Pertahankan insight dan empat cincin lalu beri satu baris tindakan berdasar sisa target terkecil secara proporsional. Saat kosong tawarkan mulai, saat streak kemarin masih hidup beri petunjuk, dan setelah empat target penuh beri apresiasi tanpa menambah target.

### Chat

1. Semua input dapat berada di atas daftar. Keyboard dan banyak pintasan akan mengurangi ruang untuk memperbaiki kesalahan.
2. Halaman kontak tersendiri bisa memuat instruksi panjang, tetapi menambah navigasi untuk dua kolom.
3. **Dipilih.** Taruh pilihan aplikasi bersebelahan, sisakan daftar untuk kontak dan buka sheet saat menambah. Tampilkan contoh format dekat isian serta biarkan pengguna memperbaiki satu kolom tanpa kehilangan nama.

### Habit

1. Kalender bulanan memudahkan evaluasi, tetapi bersaing dengan detail streak yang sudah ada.
2. Daftar centang ringkas memberi ruang ekstra tetapi menyamarkan perbedaan antara habit otomatis dan manual.
3. **Dipilih.** Tawarkan mulai dari pilar atau centang manual dengan ilustrasi saat kosong. Saat ada data, tampilkan progres hari ini serta tindakan yang bisa dilakukan, lalu pertahankan strip tujuh hari.

### Aplikasi

1. Kisi ikon memuat banyak aplikasi tetapi nama panjang sulit dibedakan.
2. Dua tab terpisah membuat edit jelas tetapi menambah ketukan untuk melihat hasil pencarian.
3. **Dipilih.** Pertahankan pencarian dan daftar berlabel, tampilkan pintasan di awal, sediakan tambah tanpa masuk mode edit, serta pisahkan status kosong dan pemuatan. Nama tetap terbaca dan pintasan mudah dijangkau.

## Nilai awal

Urutannya kejelasan, hierarki, rasa hidup, kerapian dan kegunaan. Skala 1 sampai 5. Nilai menggambarkan pengamatan tampilan dan alur, bukan hasil survei. Dialog dan form dinilai bersama layar induknya bila tidak punya baris tersendiri.

| Layar | Jelas | Hierarki | Hidup | Rapi | Guna |
|---|---:|---:|---:|---:|---:|
| Home | 3 | 4 | 3 | 4 | 3 |
| Streak | 4 | 4 | 3 | 3 | 4 |
| Timer fokus | 2 | 4 | 3 | 4 | 3 |
| Riwayat fokus | 4 | 3 | 2 | 3 | 4 |
| Bank Insight | 4 | 4 | 3 | 4 | 3 |
| Jurnal | 4 | 4 | 3 | 4 | 4 |
| Editor dan templat | 4 | 4 | 3 | 4 | 4 |
| Reading Tracker | 4 | 4 | 3 | 4 | 3 |
| Task | 3 | 4 | 3 | 4 | 4 |
| Form tugas | 4 | 4 | 3 | 4 | 4 |
| Habit | 2 | 3 | 2 | 3 | 2 |
| Workout | 4 | 4 | 3 | 4 | 4 |
| Form latihan | 4 | 3 | 3 | 3 | 4 |
| Nutrisi | 4 | 4 | 3 | 4 | 4 |
| Langkah | 3 | 3 | 3 | 4 | 3 |
| Rute | 4 | 3 | 2 | 4 | 3 |
| Istirahat gerak | 4 | 4 | 4 | 4 | 4 |
| You dan rapor | 4 | 4 | 3 | 4 | 4 |
| Profil | 3 | 4 | 2 | 4 | 3 |
| Aplikasi | 2 | 3 | 2 | 3 | 2 |
| Chat | 2 | 2 | 2 | 3 | 2 |
| Latihan langsung | 4 | 4 | 4 | 4 | 4 |
| Pengaturan | 4 | 4 | 3 | 4 | 4 |
| Tampilan | 4 | 4 | 3 | 4 | 4 |
| Izin | 2 | 4 | 3 | 4 | 3 |
| Baterai Xiaomi | 4 | 4 | 3 | 4 | 3 |
| Cadangan | 4 | 4 | 3 | 4 | 3 |

## Protokol dan batas

85 gambar lokal, lebar 396 piksel, dari satu jelajah dua kondisi. Flow lokal `build/astra/astra.yaml` dibuat dari urutan interaksi. Di HP digunakan ADB dengan pemeriksaan paket aktif dan ID UI Automator karena driver Maestro tidak terpasang dan izin dibatasi satu paket. Di emulator eksekusi Maestro awal berhenti di A08. DemoSeeder memerlukan paket khusus sehingga data dibuat di emulator dan hanya database beserta dua ilustrasi contoh dipindahkan ke sandbox debug baru. Pemeriksaan SQLite setelah penghentian paksa menemukan satu fokus manual 900 detik, satu salinan insight, satu buku halaman 5, satu makanan dan satu favorit. Tugas dan kontak yang dihapus tidak tersisa. Setelah data contoh dimuat, tiga templat tersimpan, jumlah sesi latihan naik dari tiga ke empat dan ada satu draf langsung.

Pengujian mencakup tambah, ubah, batal, hapus, Back, keyboard, ketukan ganda, serta buka ulang pada alur utama. Tidak semua kombinasi input, kegagalan I/O, pilihan tanggal dan penghapusan diuji di setiap formulir. Pemilih berkas atau foto, perubahan izin, launcher, pelacakan GPS, sinkronisasi jam dan pemulihan yang menimpa data di HP tidak dijalankan. Tampilan dan log tidak membuktikan kualitas getar atau kelancaran di tangan.
