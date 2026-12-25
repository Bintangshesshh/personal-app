# Audit akses parity

Basis PR #20, main 37c4fe0 beserta merge polish. Pemeriksaan awal menemukan 13/45 baris dan 13/44 layar unik dengan ID lengkap. Status awal berbasis ID saja. Sumber Open Design dan docs/design/personal-life-v3.html identik (SHA-256 BFE7B967D1AD026F5C3C9A3029F1FF845965EAD0320EB2B1D2B6806A9C2B744F). Karena folder states belum tersedia, scripts/render-states.mjs memanggil fungsi state(i) HTML dan menghitung selisih ID dari layar dasar tiap tab.

| Baris | Jalur dari tab | Temuan awal |
| --- | --- | --- |
| 1–8 | Home → saklar, cincin Akademik, aplikasi hiburan, gulir ke Fokus Berikutnya, tambah cepat, lencana api | Jeda dan kalender belum mengikuti desain. |
| 9–17 | Jurnal → buat, cari, filter, buka baris, Kelola, Mulai Fokus Baca, Update halaman | Filter berupa dialog. Baca belum punya header semat dan navigasi yang sesuai. |
| 18–26 | Task → tab waktu, filter, tambah, Habit → tambah dan lencana | Form satu kolom, aksi kosong dan tutup belum sesuai. |
| 27–34 | Fitness → Mulai template atau Mulai latihan, Langkah → 3 menit, Nutrisi → tambah | Rute terkunci. Sesi langsung berupa sheet, pemilih waktu gerak dan tipe gerakan perlu tag. Baris 30 dan 32 identik. |
| 35–39 | You → rapor, Semua Aplikasi → Edit, Bank Insight, profil | Pengelolaan pintasan bercampur dengan drawer. Profil membuka Pengaturan umum. |
| 40–45 | You → roda gigi → Tampilan, Izin, Xiaomi, Backup. You → Chat | Belum ada pemisahan halaman dan backup lokal sekali ketuk. |

## Form dan sheet

18 state ditinjau berdampingan lewat scripts/shots.ps1 -Group forms dan extras. Profil kini terpisah, Edit dari App Drawer, jeda Hiburan menampilkan target dan tombol yang ditahan lima detik. Tangkapan sesi baru memakai workout_new, bukan pencatatan manual. Ikon mengikuti aplikasi terpasang. ID Choice dan Segment dibaca ulang setelah koreksi parser. Build dan unit lulus, 25 tes instrumentasi serta 00_smoke dan 48_parity_forms lulus.

## Overlay besar

Streak dari Home dan Habit memakai kalender Senin–Minggu dan rekor tiap habit. You membuka rapor, App Drawer, dan Bank Insight. Perbandingan lima tangkapan menunjukkan perbedaan isi akibat aplikasi emulator serta total menit yang juga memasukkan Baca sesuai aturan aplikasi. Build dan unit lulus, 25 tes instrumentasi, 00_smoke dan 36_insight lulus.

## Pengaturan, restore, launcher dan Chat

Pengaturan terpisah menjadi Profil, Tampilan, Izin dan panduan Xiaomi. Shortcut Jernih merekam blur latar pada navigation bar pada API 31+, tanpa library eksternal. Launcher memakai HOME, DEFAULT, onNewIntent dan BackHandler di tab Home. Cadangan lokal punya tombol buat dan pulihkan melalui validasi skema, serta pintasan ekspor/impor SAF. App Drawer mendengarkan LauncherApps callback dan menandai package tak terpasang. Kontak Chat dapat diketuk untuk membuka tautan. Instrumentasi, 00_smoke dan 47_backup lulus setelah perubahan terakhir.

## Layar dan state

Tangkapan Home, Jurnal, Task dan Fitness diperiksa bersama rujukan. Verifikasi ulang daftar kosong dengan seed terpisah, input cepat, hasil pencarian beserta sorotan, dan Home gelap 1,3. Lacak rute memakai LocationManager dan layanan foreground dengan aksi Berhenti. Build dan unit lulus, 25 tes instrumentasi, 00_smoke dan 40_nutrition_water lulus. Uji HyperOS tetap needs-device-check.
