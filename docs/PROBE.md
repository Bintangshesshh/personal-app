# Uji Xiaomi oleh pemilik

Gunakan APK debug branch `feat/task` atau APK debug sesudah PR ini di-merge. Di PowerShell, dari root repo, pemilik menjalankan `.\scripts\install-phone.ps1 -Device <serial-HP>`. Skrip memasang APK debug tanpa membersihkan data. Untuk pembaruan gunakan mesin dan kunci debug yang sama. Jika kunci berbeda, jangan menghapus aplikasi yang berisi data.

Buka **Personal Life (debug) → You → Uji Xiaomi**. Masuk ke layar ini tidak langsung meminta izin atau memulai layanan. Jangan jalankan Maestro atau `verify.ps1` pada HP.

## T-001 · Langkah dari jam

1. Hubungkan jam, sinkronkan Mi Fitness dan pastikan aplikasi itu boleh menulis langkah serta jarak ke Health Connect. Jika menu atau penyedia tidak tersedia, catat keterbatasannya.
2. Tekan **Baca hari ini**. Izinkan baca langkah dan jarak. Jika izin ditolak permanen, buka pengaturan akses Health Connect. Catat hasil awal secara lokal. Waktu yang tampil adalah waktu pembacaan.
3. Tinggalkan HP di meja, berjalan dengan jam, lalu sinkronkan ulang Mi Fitness. Periksa entri dan sumber di Health Connect. Tekan **Baca hari ini** lagi pada hari lokal yang sama. Bandingkan perubahan dari jam dan hasil pembacaan. Catat keterlambatan dan apakah jarak ikut masuk. Hasil kosong berbeda dari nol.
4. Aplikasi membaca agregat sejak tengah malam dengan filter paket [Mi Fitness](https://play.google.com/store/apps/details?id=com.xiaomi.wearable) `com.xiaomi.wearable`. Filter ini mengenali penulis data. Langkah dari jam perlu dibuktikan dengan percobaan ketika HP tidak ikut bergerak.
5. Jika data belum masuk, tekan **Uji sensor HP** dan izinkan aktivitas fisik. Bawa HP, tunggu sampel pertama dan lanjutkan berjalan sambil membuka layar uji. Selisih mulai nol dari sampel pertama dan berhenti saat layar ditinggalkan. Jangan tambahkan nilai sensor ke nilai jam. Sensor tidak membuktikan sinkronisasi jam.

**Lulus** jika perubahan langkah jam terbaca dari Mi Fitness. Catat hasil jarak terpisah. T-001 hanya menahan integrasi langkah Fase 5.

## T-002 · Lokasi saat layar terkunci

1. Catat versi OS dan pengaturan baterai awal. Aktifkan lokasi sistem. Tekan **Mulai uji lokasi** dari layar yang terlihat. Izinkan lokasi presisi saat aplikasi digunakan dan notifikasi. Periksa status aktif dan notifikasi **Uji lokasi Xiaomi aktif**. Jika gagal, periksa izin, lokasi sistem dan layanan Google Play.
2. Tunggu sampel pertama di lokasi yang mendapat sinyal. Catat jumlah dan waktu. Dengan interval permintaan 30 detik, kunci layar selama beberapa menit sambil berpindah tempat. Buka kembali layar uji. Catat apakah notifikasi bertahan, jumlah bertambah, waktu terakhir dan jeda terpanjang. Interval merupakan permintaan, bukan jaminan waktu persis.
3. Tekan **Hentikan** atau gunakan tindakan pada notifikasi. Pastikan notifikasi hilang dan jumlah tidak bertambah selama dua interval berikutnya. Setiap sesi baru memulai hitungan baru. Ringkasan terakhir tersedia setelah aplikasi dibuka lagi. Status tidak aktif dengan laporan lama tidak berarti layanannya masih berjalan.
4. Ulangi dengan Autostart, baterai Tanpa batasan dan kunci di Recents. Bandingkan kedua hasil lalu kembalikan pengaturan awal. Probe memulai foreground service dari layar aktif, tidak meminta akses lokasi sepanjang waktu, tidak memulai ulang otomatis dan tidak mencatat koordinat.

**Lulus** jika sampel terus bertambah selama layar terkunci, tidak ada jeda panjang yang tidak terjelaskan, dan layanan benar-benar berhenti saat diminta. T-002 hanya menahan Fase 6.

## Bukti

Isi hasil manual di berkas pemeriksaan masing-masing sesuai [T-001](tasks/T-001.md) dan [T-002](tasks/T-002.md). Catat versi, kondisi, lulus/gagal, kendala dan kesimpulan. Jangan mengunggah serial, angka kesehatan, koordinat, atau screenshot pribadi. Fase 2, 3, 4 dan 7 dapat berjalan tanpa hasil ini. Launcher tetap terpisah di T-005.

Referensi Android untuk [izin Health Connect](https://developer.android.com/health-and-fitness/health-connect/get-started), [agregasi per sumber](https://developer.android.com/health-and-fitness/health-connect/aggregate-data) dan [layanan lokasi](https://developer.android.com/develop/background-work/services/fgs/service-types#location).
