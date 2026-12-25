# Verifikasi pada perangkat pemilik

Status **needs-device-check**. Sprint hanya menggunakan emulator-5554. Gunakan APK biasa dengan data milik sendiri dan ekspor JSON sebelum menguji pemulihan.

| Area | Langkah pemilik | Hasil yang diharapkan |
| --- | --- | --- |
| Launcher Xiaomi | Di You → Pengaturan → Launcher dan baterai Xiaomi, buka pengaturan layar utama. Pilih Personal Life sendiri, buka subhalaman lalu tekan Home dua kali dan Back. Coba gestur penuh. | Kembali ke Home, Back di akar tetap di sana. Catat batas gestur HyperOS. Untuk mengembalikan launcher, buka menu yang sama dan pilih Peluncur sistem. |
| Izin | Tolak lalu aktifkan kembali notifikasi, alarm tepat dan pengenalan aktivitas. Coba tema Terang, Gelap dan Otomatis saat skala teks 1,3. | Penolakan tidak menutup aplikasi. Saklar mengikuti status perangkat setelah kembali. Android sebelum 12 memakai Tinted. |
| Alarm | Izinkan notifikasi dan alarm tepat. Buat pengingat, mulai istirahat antarset lalu matikan layar. Ulangi dengan Lewati dan akhiri sesi. Coba juga tanpa akses alarm tepat. | Pengingat dan akhir istirahat muncul satu kali. Lewati membatalkan alarm. Tanpa izin khusus, pengiriman bisa tertunda. |
| Health Connect | Hubungkan Mi Fitness, izinkan langkah dan jarak. Jalan dan sinkronkan, lalu periksa Fitness → Langkah. Cabut akses dan beri izin pengenalan aktivitas. | Angka dari sumber yang dipilih dan labelnya sesuai. Pastikan sensor HP berfungsi saat data jam tidak masuk. |
| Rute | Aktifkan lokasi, mulai Lacak rute dan pilih izin lokasi sepanjang waktu. Periksa notifikasi, matikan layar, jalan beberapa menit. Buka Detail dan hentikan lewat notifikasi. Ulangi dengan penolakan lokasi. | Jejak mengikuti hari dan lokasi, indikator berhenti saat dimatikan, tidak merekam saat izin ditolak. Periksa Autostart, baterai Tanpa batasan dan kunci Recents jika HyperOS menghentikan proses. |
| Drawer | Saat drawer aktif, pasang atau hapus aplikasi, kembali lalu periksa hasil pencarian. Aktifkan Ringan, coba buka Hiburan dan batalkan. | Daftar diperbarui. Pintasan yang hilang ditandai. Hiburan hilang dari Home dan muncul dengan jeda di drawer. |
