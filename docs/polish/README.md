# Perbandingan visual Personal Life

Semua tangkapan berasal dari emulator-5554. Kolom kiri memakai versi sebelum perubahan terkait. Kolom kanan memakai versi sesudahnya. Data contoh dan jam layar dapat berbeda antarputaran.

| Layar | Sebelum | Sesudah |
| --- | --- | --- |
| Home | ![Home awal](before/home.png) | ![Home akhir](after/home.png) |
| Home gelap 1,3 | ![Home awal huruf besar](before/home-dark-large.png) | ![Home akhir huruf besar](after/home-dark-large.png) |
| Fokus Baca | ![Fokus awal](before/focus.png) | ![Fokus akhir](after/focus.png) |
| Tambah makanan | ![Makanan awal](before/food.png) | ![Makanan akhir](after/food.png) |
| Update halaman | ![Baca awal](before/reading.png) | ![Baca akhir](after/reading.png) |
| Task | ![Task awal](before/task.png) | ![Task akhir](after/task.png) |
| Rapor mingguan | ![Rapor awal](before/you.png) | ![Rapor akhir](after/you.png) |
| Riwayat fokus | ![Riwayat awal](before/history.png) | ![Riwayat akhir](after/history.png) |

## Hasil tiga putaran

Rata-rata 15 layar pada empat kombinasi turun dari 8,91% ke 8,63%, lalu 8,27%. Ini rata-rata selisih piksel, bukan persentase kesesuaian desain.

| Layar | Awal | Kedua | Ketiga |
| --- | ---: | ---: | ---: |
| Form makanan | 12,93% | 11,98% | 9,17% |
| Fokus Baca | 13,45% | 10,48% | 10,37% |
| Update halaman | 11,62% | 11,62% | 9,78% |
| Home | 12,58% | 12,27% | 11,98% |

Selisih terbesar yang tersisa ada di Home, form latihan, dan Fokus Baca. Home gelap 1,3 mencapai 16,50%. Perbesaran font dan perbedaan ikon membuat hasil pengukuran ini lebih sensitif terhadap perpindahan baris.

## Cara membaca hasil

Setiap angka adalah rata-rata selisih absolut kanal RGB terhadap HTML dalam persen setelah gambar Android disamakan ukurannya. Semakin rendah semakin dekat. Potong 4 piksel di kiri dan kanan, 40 di atas, 34 di bawah untuk mengurangi pengaruh bingkai dan bilah sistem. Skala teks 1,3 di HTML memakai pembesaran CSS. Android dapat mengatur huruf besar secara nonlinier.

- [Pengukuran awal](before/ranking.txt), [pengukuran kedua](round-2.txt), [pengukuran akhir](after/ranking.txt).
- Pengukuran awal Home diulang setelah data dan tema siap. Update halaman memakai gambar sebelum perubahan pada putaran kedua. Riwayat fokus memakai data kosong dari debug biasa dan diukur terpisah.
- Data contoh selama pengukuran masih menggunakan centang manual. Review menemukan tahap konversi Habit pada HTML. Lihat [Home sesudah koreksi seeder](after/home-seed.png) dan [Habit otomatis](after/habit.png). [Rapor Coding](after/coding.png) menunjukkan 115 menit dalam tujuh hari. Angka lama disimpan agar pembanding tetap dapat ditelusuri.
- Nilai dipengaruhi perbedaan data, ikon aplikasi terpasang, keyboard, komposisi sistem, dan konten baru. Angka tidak mengukur kemudahan penggunaan atau akurasi fungsi.
