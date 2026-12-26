# Hasil Astra di Xiaomi

Lihat [audit awal dan alternatif desain](AUDIT.md) untuk bukti per layar. Perbandingan 396 piksel tersedia secara lokal di `build/report/index.html`. Gambar berisi data uji dan daftar aplikasi perangkat, jadi tidak disertakan dalam PR.

Ada 85 pasangan gambar dan satu keadaan baru untuk jeda Hiburan. Dari 17 temuan, 14 beres dalam lingkup yang diuji dan tiga masih memerlukan pembuktian tambahan. WhatsApp terdeteksi terbuka lalu aplikasi debug kembali ke depan. Tidak ada pengetikan atau pengiriman pesan di aplikasi lain. Sesudah verifikasi, data uji dibersihkan dari paket debug yang baru dipasang dan Home dibuka kembali dalam kondisi kosong.

## Temuan

| ID | Sebelum | Sesudah | Status |
|---|---|---|---|
| A01 | Isian kontak hilang saat validasi gagal | Format per layanan, tombol aktif bila valid, sheet tetap terbuka sampai transaksi sukses | Beres untuk validasi. Kegagalan disk tidak disimulasikan |
| A02 | Form ditutup sebelum transaksi selesai | Habit, buku, log dan insight menunggu hasil, pengiriman kedua ditahan | Sebagian. Jalur sukses diuji, kegagalan penyimpanan dan rotasi di tengah transaksi belum diuji |
| A03 | Durasi manual 15 menit tampil 00:00 | Pratinjau mengikuti isian manual dan kustom, batas 1–240 menit | Beres |
| A04 | Home menyembunyikan hiburan | Jeda 5 detik dan pilihan batal yang sama di Home dan Aplikasi | Beres |
| A05 | Daftar sempat mengklaim belum ada aplikasi | Status muat, daftar kosong dan hasil pencarian kosong dibedakan | Beres |
| A06 | Tambah ada di akhir daftar edit | Tombol di atas daftar, pintasan diurutkan sesuai Home | Beres |
| A07 | Habit kosong 0/0 dan timer untuk centang manual | Pilihan empat pilar, centang manual, sisa target dan status tuntas | Beres |
| A08 | Konfirmasi hapus tidak terdeteksi | ID lama diekspor dari jendela dialog | Beres |
| A09 | 0 langkah terlihat seperti hasil pengukuran | Sumber dan pesan belum ada data tampil lebih awal | Beres untuk tampilan. Sinkronisasi fisik belum disahkan |
| A10 | Rasio tanpa satuan | Satuan dan satu saran dari proporsi tersisa. Setelah empat target tercapai muncul apresiasi | Beres. Batas pertama dan terakhir diuji dengan unit test |
| A11 | Umpan balik centang dan target terbatas | Getaran ringan saat mencentang, ikon tuntas pada cincin, transisi saran | Sebagian. Sensasi fisik perlu dinilai pemilik |
| A12 | Waktu perubahan target tidak dijelaskan | Profil menjelaskan empat target mulai besok, air langsung berlaku | Beres |
| A13 | Tab Selesai hanya menampilkan persentase | Periode, pembilang dan penyebut terlihat | Beres |
| A14 | Nama pintasan bisa menggantikan aplikasi Chat | Dua tombol utama memakai paket tetap | Sebagian. WhatsApp terbuka. Android tidak menemukan aktivitas peluncur untuk org.telegram.messenger pada HP ini |
| A15 | Pegangan sheet panjang di dekat status bar | Inset atas di sheet bersama | Beres pada Xiaomi |
| A16 | Keyboard menutup kontrol tambahan | Gulir mengikuti keyboard dan tinggi konten saat input aktif | Beres pada Xiaomi |
| A17 | Ringkasan tiga izin untuk lima baris | Ringkasan memakai seluruh daftar | Beres |

## Penilaian

Setiap kolom menunjukkan nilai awal → akhir dari 5. Penilaian berdasarkan tampilan, alur yang dicoba dan pemeriksaan kode. Nilai yang sama berarti tidak ada peningkatan yang bisa dinilai pada dimensi itu.

| Layar | Jelas | Hierarki | Hidup | Rapi | Guna |
|---|---:|---:|---:|---:|---:|
| Home | 3 → 4 | 4 → 4 | 3 → 4 | 4 → 4 | 3 → 5 |
| Streak | 4 → 4 | 4 → 4 | 3 → 3 | 3 → 4 | 4 → 4 |
| Timer fokus | 2 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 3 → 4 |
| Riwayat fokus | 4 → 4 | 3 → 3 | 2 → 2 | 3 → 4 | 4 → 4 |
| Bank Insight | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 3 → 4 |
| Jurnal | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Editor dan templat | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Reading Tracker | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 3 → 4 |
| Task | 3 → 4 | 4 → 4 | 3 → 4 | 4 → 4 | 4 → 4 |
| Form tugas | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Habit | 2 → 4 | 3 → 4 | 2 → 3 | 3 → 4 | 2 → 4 |
| Workout | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Form latihan | 4 → 4 | 3 → 3 | 3 → 3 | 3 → 4 | 4 → 4 |
| Nutrisi | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Langkah | 3 → 4 | 3 → 4 | 3 → 3 | 4 → 4 | 3 → 4 |
| Rute | 4 → 4 | 3 → 3 | 2 → 2 | 4 → 4 | 3 → 3 |
| Istirahat gerak | 4 → 4 | 4 → 4 | 4 → 4 | 4 → 4 | 4 → 4 |
| You dan rapor | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Profil | 3 → 4 | 4 → 4 | 2 → 2 | 4 → 4 | 3 → 4 |
| Aplikasi | 2 → 4 | 3 → 4 | 2 → 3 | 3 → 4 | 2 → 4 |
| Chat | 2 → 4 | 2 → 4 | 2 → 3 | 3 → 4 | 2 → 4 |
| Latihan langsung | 4 → 4 | 4 → 4 | 4 → 4 | 4 → 4 | 4 → 4 |
| Pengaturan | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Tampilan | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 4 → 4 |
| Izin | 2 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 3 → 4 |
| Baterai Xiaomi | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 3 → 3 |
| Cadangan | 4 → 4 | 4 → 4 | 3 → 3 | 4 → 4 | 3 → 3 |

## Keputusan dan pembatalan

| Commit | Keputusan |
|---|---|
| `a38c9b7` | Pertahankan isian hingga sukses, ekspor ID dialog, hitung semua akses dan cocokkan paket chat |
| `2a9284b` | Pratinjau waktu dan jeda hiburan bersama |
| `26e4dfb` | Form Chat di sheet, validasi dan ilustrasi Canvas |
| `abb6c47` | Opsi pertama dari pilar, aksi manual dan prioritas pintasan |
| `70b3108` | Saran proporsional, getar, ikon tuntas, inset, kontrol input, sumber langkah dan konteks target |
| `9e7fa94` | Tes saran dan alamat kontak |

Untuk membatalkan keseluruhan perubahan aplikasi di branch kerja, gunakan `git revert --no-commit 9e7fa94 70b3108 abb6c47 26e4dfb 2a9284b a38c9b7`, tinjau diff dan buat commit baru. Untuk membatalkan satu tema, perhatikan dependensi. Habit memakai ilustrasi dari Chat. Commit Chat juga menyelesaikan pemanggilan tombol batal dan kolom waktu dari commit jeda. Saat membatalkan Chat, pertahankan kedua koreksi itu dan ilustrasi jika masih dipakai. Tidak perlu menurunkan versi database.

## Uji pemilik

1. Centang lalu batalkan satu tugas dan nilai kekuatan getarnya.
2. Uji tambah cepat satu tangan dengan keyboard favorit dan pilih Besok.
3. Sisakan satu menit pada target, selesaikan sesi dan amati cincin serta saran berikutnya.
4. Coba jeda Hiburan dan kembali ke Home tanpa membuka aplikasi.
5. Mulai timer, matikan layar beberapa menit, buka lagi dan bandingkan durasi.
6. Periksa kelancaran gulir saat daftar aplikasi panjang dan saat berpindah tab.
7. Bandingkan sumber, jam sinkron, langkah serta jarak dengan Mi Fitness pada hari yang sama.
8. Jika menggunakan pelacakan, periksa kontinuitas rute dengan layar mati secara terpisah.
## Bukti verifikasi

- Gradle menyelesaikan `assembleDebug testDebugUnitTest assembleDebugAndroidTest`. Seluruh 76 tes unit dan 25 tes instrumentasi Android lulus. Instrumentasi hanya di emulator.
- Maestro di emulator meluluskan `00_smoke`, `37_home_focus`, `45_chat`, `48_parity_forms` dan bagian `habit` pada [flow Astra](../.maestro/astra.yaml). Uji tambahan meluluskan koreksi alamat kontak tanpa kehilangan nama, pembuatan dan pembukaan ulang habit Coding, durasi 15 menit, penolakan 241 menit, serta pencatatan 60 menit.
- Di Xiaomi, paket debug awalnya tidak terpasang. Jelajah dua kondisi menggunakan ADB dengan pemeriksaan paket aktif dan ID UI Automator. Driver Maestro tidak tersedia di HP dan pemasangan paket lain di luar izin sprint. Karena DemoSeeder dibatasi untuk varian khusus, database contoh dibuat di emulator. Seluruh gambar hanya di `build/`.
- Sesudah penutupan paksa, database pengujian berisi satu sesi manual 900 detik dan satu salinan insight, meski aksi diulang. Buku dan catatan bertahan. Setelah proses hapus, jumlah tugas, habit dan kontak uji kembali nol. Pemeriksaan integritas SQLite lulus.
- Pemilih foto dan lokasi cadangan sistem, pemulihan yang menimpa data, perubahan izin dan launcher, sensor nyata serta rute latar belakang tidak diuji di HP. Tidak semua variasi simpan, edit, hapus, pembatalan, ketukan ganda atau pemulihan proses diuji di setiap form. Perubahan tidak menambah dependensi, tabel, kolom, jaringan, maupun izin.
