# Ide untuk Personal Life

## Hasil sprint

| Status | Desain | Fitur |
| --- | --- | --- |
| Selesai | D1, D2, D3, D4 | F1, F2 |
| Ditunda | D5–D10 | F3, F4, F5, F8 |
| Butuh keputusan | — | [F6 dan F7](DECISIONS.md) |

Putaran visual juga mencakup Fokus Baca, form makanan, Home, dan Update halaman. Daftar di bawah memprioritaskan peningkatan di luar penyesuaian HTML.

Urutan mempertimbangkan seberapa sering pemilik menemui masalah, manfaat untuk rutinitas harian, dan kemudahan membatalkan perubahan. Usaha kecil berarti satu komponen, sedang melintasi layar, besar membutuhkan integrasi Android.

## Desain

| Urutan | Ide dan alasan | Dampak | Usaha | Risiko |
| --- | --- | --- | --- | --- |
| D1 | Perbesar sasaran sentuh chip dan pemilih. Saat berpindah latihan atau tugas, salah ketuk mengganggu fokus. | Tinggi | Kecil | Daftar lebih panjang |
| D2 | Bacakan hari, nilai dan satuan grafik rapor sebagai satu pilihan TalkBack agar progres mingguan dapat dibandingkan tanpa melihat warna. | Tinggi | Kecil | Ucapan berulang |
| D3 | Satukan konfirmasi nutrisi sekali per tindakan. Umpan balik ganda mengganggu pencatatan cepat. | Tinggi | Sedang | Aksi urungkan terlewat |
| D4 | Ringkas label cincin untuk pembaca layar agar empat target mudah ditelusuri. | Sedang | Kecil | Label ganda |
| D5 | Beri getaran ringan setelah centang tugas berhasil agar pengguna yakin saat belajar. | Sedang | Sedang | Terlalu sering |
| D6 | Animasikan pergantian batang rapor untuk menjelaskan perubahan pilar. | Sedang | Kecil | Sulit dibaca saat bergerak |
| D7 | Tata ulang kartu buku saat huruf besar agar judul dan progres sama jelas. | Sedang | Sedang | Tombol turun layar |
| D8 | Ilustrasi vektor untuk jurnal kosong beserta ajakan menulis satu hal yang dipelajari. | Sedang | Sedang | Ruang daftar berkurang |
| D9 | Kurangi komposisi ulang daftar ketika stopwatch berjalan agar latihan lebih lancar. | Sedang | Sedang | Perlu profil kinerja |
| D10 | Perjelas penanda hari terpilih pada grafik langkah tanpa mengandalkan warna. | Sedang | Kecil | Terlalu banyak penanda |

## Fitur

| Urutan | Ide dan alasan | Dampak | Usaha | Risiko |
| --- | --- | --- | --- | --- |
| F1 | Bandingkan dua periode tujuh hari untuk pilar terpilih. Angka absolut membantu melihat kemajuan belajar dan latihan. | Tinggi | Kecil | Minggu berjalan belum lengkap |
| F2 | Tampilkan sisa target pilar saat ini di riwayat agar sesi berikutnya mudah direncanakan. | Tinggi | Sedang | Terasa menekan |
| F3 | Tawarkan pencarian gabungan tugas dan jurnal agar bahan belajar mudah ditemukan. | Tinggi | Besar | Hasil ramai |
| F4 | Tampilkan kembali catatan TIL hari ke-1, 3, 7 untuk latihan mengingat. | Sedang | Sedang | Bertumpuk pada hari sibuk |
| F5 | Akses fokus dari Quick Settings untuk memulai tanpa distraksi. | Sedang | Besar | Perbedaan perilaku sistem |
| F6 | Widget Glance progres dan tambah cepat di layar utama. | Tinggi | Besar | Dependensi baru |
| F7 | Hari istirahat agar jeda latihan terencana tidak menghentikan streak. | Sedang | Besar | Mengubah definisi streak |
| F8 | Jeda dan selesaikan dari notifikasi fokus untuk mengurangi perpindahan layar. | Tinggi | Besar | Aksi ganda dan sesi kedaluwarsa |
