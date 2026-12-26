# Audit UI generik

Prinsip audit: teks, testTag, contentDescription, perilaku dan area sentuh tetap dipertahankan. Separator visual dalam kalimat diganti tanda baca biasa. Ikon interaktif dan ikon status dipertahankan. Ragu berarti pertahankan.

## Hapus atau sederhanakan

| File | Elemen | Tindakan | Alasan |
|---|---|---|---|
| `feature/focus/PillarOverview.kt` | Ikon jam sebelum tombol Riwayat | Hapus ikon; pertahankan teks, tag dan aksi | Jam hanya mengulang makna riwayat dan judul tombol |
| `feature/journal/ReadingTracker.kt` | Ikon buku di header Reading Tracker | Hapus ikon | Judul sudah menyebut tracker baca; ikon bersifat dekoratif |
| `feature/focus/FocusScreen.kt` | Ikon buku sebelum judul dan progres buku | Hapus ikon | Judul dan nama buku sudah menjelaskan konteks |
| `feature/fitness/MovementCard.kt` | Ikon timer pada header Istirahat gerak | Hapus ikon | Nama bagian dan tombol waktu sudah menyampaikan fungsi |
| `feature/journal/JournalScreen.kt` | “Simpan cerita pertama hari ini.” | Hapus teks | Ajakan mengulang keadaan kosong dan tidak menambah instruksi |
| `feature/you/AppsChatScreens.kt` | “Yakin mau buka sekarang? Cek dulu target hari ini.” | Hapus kalimat | Salinan motivasional; ringkasan target tampil langsung di bawahnya |
| `feature/focus/Reports.kt` | Emoji centang pada teks Habit | Hapus emoji; pertahankan nama habit | Ornamen mengulang status yang sudah ditampilkan di kalender |
| `feature/focus/Reports.kt` | Emoji centang pada label habit dan ikon jam pada tombol Riwayat fokus | Hapus | Keduanya mengulang teks di dekatnya, sementara tombol tetap aktif dan lebar sentuh tetap sama |
| `feature/focus/Reports.kt` | Separator titik tengah pada ringkasan streak/target | Ganti dengan koma | Separator dekoratif dalam kalimat UI |
| `feature/fitness/RouteCard.kt` | Separator titik tengah pada detail rute dan “tampilan offline” | Ganti dengan koma; hilangkan keterangan “tampilan offline” | Tanda baca dekoratif dan label teknis tanpa tindakan pengguna |
| `feature/fitness/WorkoutScreen.kt` | Separator titik tengah pada ringkasan sesi dan set | Ganti dengan koma | Informasi tetap lengkap tanpa ornamen |
| `feature/fitness/TrainingScreen.kt` | Separator titik tengah pada ringkasan latihan | Ganti dengan koma | Informasi tetap lengkap tanpa ornamen |
| `feature/fitness/NutritionScreen.kt` | Em dash pada ringkasan nutrisi | Ganti dengan titik | Kalimat status tetap jelas |
| `feature/fitness/NutritionScreen.kt` | Titik tengah di antara status, waktu, makanan dan nutrisi | Ganti dengan koma | Bukan kontrol atau penanda status |
| `feature/task/TaskScreen.kt` | Titik tengah sebelum kategori dan dalam progres | Ganti dengan koma | Separator dekoratif |
| `feature/home/InsightScreens.kt` | Titik tengah antara Daily Insight dan kategori | Ganti dengan koma | Separator dekoratif |
| `feature/you/BackupScreen.kt` | Titik tengah pada label status salinan | Ganti dengan koma | Separator dekoratif |
| `feature/you/AppsChatScreens.kt` | Titik tengah antara Pintasan dan jumlah | Ganti dengan koma | Separator dekoratif |
| `feature/you/SettingsScreen.kt` | Titik tengah pada label Mode fokus terkunci | Ganti dengan koma | Separator dekoratif |
| `feature/focus/Reports.kt`, `feature/fitness/WorkoutScreen.kt`, `feature/task/HabitList.kt` | En dash pemisah tanggal | Ganti dengan “sampai” | Rentang tanggal tetap mudah dipahami |
| `feature/you/ProfilePage.kt`, `feature/you/AppsChatScreens.kt`, `feature/journal/ReadingTracker.kt` | En dash dalam rentang nilai | Ganti dengan “sampai” | Rentang input tetap eksplisit |

## Pertahankan

| File/area | Elemen | Alasan |
|---|---|---|
| Navigasi, tombol kembali, tambah, tutup, hapus, pin, favorit, play, pencarian, centang | Ikon kontrol | Ikon menjalankan aksi dan mendukung pengenalan kontrol |
| `NutritionScreen.kt`, `StepsScreen.kt`, `ProgressRing.kt`, `TaskScreen.kt` | Ikon dan centang status | Menandai capaian, kondisi sumber atau prioritas |
| `AppsChatScreens.kt`, `HomeShortcuts.kt`, `YouScreen.kt` | Ikon aplikasi dan pintasan | Membedakan aplikasi atau kategori |
| Tanggal, angka, isi jurnal, catatan pengguna dan teks placeholder kolom | Isi data | Bukan ornamen UI generik |
| Judul section tanpa ikon, label dan instruksi validasi | Teks informatif | Menjelaskan isi, status atau syarat input |
| `feature/journal/EditorScreen.kt` | Titik tengah pada judul templat dan detail buku | Ganti dengan koma | Informasi dipertahankan tanpa separator dekoratif |
| `feature/fitness/StepsScreen.kt` | Titik tengah pada label jarak dan hari | Ganti dengan koma | Pemisah dekoratif |
| `feature/you/YouScreen.kt` | Titik tengah pada label jumlah pintasan | Ganti dengan koma | Pemisah dekoratif |
| `core/data/task/AndroidReminders.kt` | Titik tengah tanggal dan jam pengingat | Ganti dengan koma | Teks notifikasi lebih natural |
## Elemen tambahan

| File | Elemen | Tindakan | Alasan |
|---|---|---|---|
| `feature/journal/EditorScreen.kt` | Titik tengah pada judul templat dan detail buku | Ganti dengan koma | Informasi tetap utuh tanpa separator dekoratif |
| `feature/fitness/StepsScreen.kt` | Titik tengah pada label jarak dan hari | Ganti dengan koma | Pemisah dekoratif |
| `feature/you/YouScreen.kt` | Titik tengah pada label jumlah pintasan | Ganti dengan koma | Pemisah dekoratif |
| `core/data/task/AndroidReminders.kt` | Titik tengah tanggal dan jam pengingat | Ganti dengan koma | Teks notifikasi lebih natural |
