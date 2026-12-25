# Keputusan yang menunggu pemilik

## Penyelesaian cakupan parity

Tidak ada dependensi blur baru. Blur latar bar navigasi memakai graphics layer Compose Android 12+ dan memilih Solid pada perangkat lama. Rute memakai LocationManager Android dan layanan foreground. Penyimpanan backup satu ketuk ditempatkan dalam noBackupFilesDir, karena datanya terikat pada instalasi; ekspor melalui SAF disediakan untuk pemindahan. Semua pengujian aplikasi dilakukan pada emulator-5554. Rute, launcher Xiaomi, Health Connect, alarm dan izin masih menunggu verifikasi pemilik sesuai DEVICE_CHECK.md.


## F6 · Widget progres dan tambah cepat

Widget Glance memerlukan dependensi baru. Apakah pemilik menyetujui penambahan Jetpack Glance dan biaya pemeliharaan sinkronisasi widget? Sampai ada keputusan, progres dan tambah cepat tersedia di Home.

## F7 · Hari istirahat

Menghitung hari istirahat sebagai bagian dari streak akan mengubah definisi hari yang memenuhi syarat. Pemilik perlu menentukan apakah hari itu menambah atau hanya mempertahankan streak, batas frekuensinya, serta perlakuan riwayat lama. Perhitungan saat ini tetap mengikuti target pilar dan Habit yang terpenuhi.
