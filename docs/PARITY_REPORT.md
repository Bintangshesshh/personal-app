# Parity V3 · bukti 45 state

Semua baris berstatus **ada**. Baris 30 dan 32 memakai layar yang sama. Kolom ID memberi satu contoh kontrol di layar atau jalur masuk. Daftar penuh ada di [matriks](DESIGN_COVERAGE.md) dan [metadata rujukan](design/states/states.json). Sufiks dinamis mengikuti objek aplikasi.

Tangkapan berasal dari emulator-5554 dengan varian `-Pshots`, diperkecil ke 393 × 852. [Home gelap pada skala 1,3](parity/large.png) memakai tanggal pendek agar judul, tanggal dan lencana tetap terbaca. Perbedaan isi termasuk jam, status izin, aplikasi terpasang dan riwayat langkah. Angka cakupan mengukur ID dan tidak menyatakan kecocokan tiap piksel.

| No. | Layar atau state | Status | Contoh testTag | Emulator | Rujukan |
| --- | --- | --- | --- | --- | --- |
| 1 | Daily Insight | ada | `home_insight` | [Android](parity/H00_daily-insight.png) | [HTML](design/states/H00_daily-insight.png) |
| 2 | Mode Fokus aktif | ada | `home_focus_toggle` | [Android](parity/H01_mode-fokus-aktif.png) | [HTML](design/states/H01_mode-fokus-aktif.png) |
| 3 | Focus Timer | ada | `focus_start` | [Android](parity/H02_focus-timer.png) | [HTML](design/states/H02_focus-timer.png) |
| 4 | Jeda 5 detik · Hiburan | ada | `focus_open_anyway` | [Android](parity/H03_jeda-5-detik-hiburan.png) | [HTML](design/states/H03_jeda-5-detik-hiburan.png) |
| 5 | Fokus Berikutnya | ada | `home_task_heading` | [Android](parity/H04_fokus-berikutnya.png) | [HTML](design/states/H04_fokus-berikutnya.png) |
| 6 | Input cepat | ada | `home_task_input` | [Android](parity/H05_input-cepat.png) | [HTML](design/states/H05_input-cepat.png) |
| 7 | Tanpa tugas | ada | `home_task_empty` | [Android](parity/H06_tanpa-tugas.png) | [HTML](design/states/H06_tanpa-tugas.png) |
| 8 | Streak | ada | `streak_day_29` | [Android](parity/H07_streak.png) | [HTML](design/states/H07_streak.png) |
| 9 | Reading Tracker | ada | `reading_manage` | [Android](parity/J00_reading-tracker.png) | [HTML](design/states/J00_reading-tracker.png) |
| 10 | Template Jurnal | ada | `journal_template_1` | [Android](parity/J01_template-jurnal.png) | [HTML](design/states/J01_template-jurnal.png) |
| 11 | Pencarian | ada | `journal_search` | [Android](parity/J02_pencarian.png) | [HTML](design/states/J02_pencarian.png) |
| 12 | Filter tag | ada | `journal_filter_apply` | [Android](parity/J03_filter-tag.png) | [HTML](design/states/J03_filter-tag.png) |
| 13 | Tanpa catatan | ada | `journal_create_empty` | [Android](parity/J04_tanpa-catatan.png) | [HTML](design/states/J04_tanpa-catatan.png) |
| 14 | Baca catatan | ada | `journal_edit` | [Android](parity/J05_baca-catatan.png) | [HTML](design/states/J05_baca-catatan.png) |
| 15 | Kelola buku | ada | `book_new` | [Android](parity/J06_kelola-buku.png) | [HTML](design/states/J06_kelola-buku.png) |
| 16 | Fokus Baca | ada | `focus_reading` | [Android](parity/J07_fokus-baca.png) | [HTML](design/states/J07_fokus-baca.png) |
| 17 | Update halaman | ada | `read_pages` | [Android](parity/J08_update-halaman.png) | [HTML](design/states/J08_update-halaman.png) |
| 18 | Tugas | ada | `task_tab_today` | [Android](parity/T00_tugas.png) | [HTML](design/states/T00_tugas.png) |
| 19 | Mendatang | ada | `task_tab_upcoming` | [Android](parity/T01_mendatang.png) | [HTML](design/states/T01_mendatang.png) |
| 20 | Selesai | ada | `task_tab_done` | [Android](parity/T02_selesai.png) | [HTML](design/states/T02_selesai.png) |
| 21 | Filter tugas | ada | `task_filter_apply` | [Android](parity/T03_filter-tugas.png) | [HTML](design/states/T03_filter-tugas.png) |
| 22 | Tambah tugas | ada | `task_title` | [Android](parity/T04_tambah-tugas.png) | [HTML](design/states/T04_tambah-tugas.png) |
| 23 | Habit baru | ada | `habit_link` | [Android](parity/T05_habit-baru.png) | [HTML](design/states/T05_habit-baru.png) |
| 24 | Tanpa tugas | ada | `newtask` | [Android](parity/T06_tanpa-tugas.png) | [HTML](design/states/T06_tanpa-tugas.png) |
| 25 | Habit harian | ada | `habit_add` | [Android](parity/T07_habit-harian.png) | [HTML](design/states/T07_habit-harian.png) |
| 26 | Streak | ada | `habit_streak` | [Android](parity/T08_streak.png) | [HTML](design/states/T08_streak.png) |
| 27 | Home Workout | ada | `workout_new` | [Android](parity/F00_home-workout.png) | [HTML](design/states/F00_home-workout.png) |
| 28 | Latihan aktif | ada | `actual_reps` | [Android](parity/F01_latihan-aktif.png) | [HTML](design/states/F01_latihan-aktif.png) |
| 29 | Sesi baru | ada | `workout_add_move` | [Android](parity/F02_sesi-baru.png) | [HTML](design/states/F02_sesi-baru.png) |
| 30 | Kartu Istirahat gerak | ada | `rest_break_3` | [Android](parity/F03_kartu-istirahat-gerak.png) | [HTML](design/states/F03_kartu-istirahat-gerak.png) |
| 31 | Istirahat gerak | ada | `stretch_start` | [Android](parity/F04_istirahat-gerak.png) | [HTML](design/states/F04_istirahat-gerak.png) |
| 32 | Langkah dan rute | ada | `fitness_route_toggle` | [Android](parity/F05_langkah-dan-rute.png) | [HTML](design/states/F05_langkah-dan-rute.png) |
| 33 | Minum air | ada | `water_glass_8` | [Android](parity/F06_minum-air.png) | [HTML](design/states/F06_minum-air.png) |
| 34 | Tambah makanan | ada | `food_name` | [Android](parity/F07_tambah-makanan.png) | [HTML](design/states/F07_tambah-makanan.png) |
| 35 | Rapor mingguan | ada | `weekly_report` | [Android](parity/Y00_rapor-mingguan.png) | [HTML](design/states/Y00_rapor-mingguan.png) |
| 36 | App Drawer | ada | `app_search` | [Android](parity/Y01_app-drawer.png) | [HTML](design/states/Y01_app-drawer.png) |
| 37 | Bank Insight | ada | `bank_add` | [Android](parity/Y02_bank-insight.png) | [HTML](design/states/Y02_bank-insight.png) |
| 38 | Profil dan target | ada | `profile_save` | [Android](parity/Y03_profil-dan-target.png) | [HTML](design/states/Y03_profil-dan-target.png) |
| 39 | Edit pintasan | ada | `apps_edit` | [Android](parity/Y04_edit-pintasan.png) | [HTML](design/states/Y04_edit-pintasan.png) |
| 40 | Pengaturan | ada | `go_look` | [Android](parity/Y05_pengaturan.png) | [HTML](design/states/Y05_pengaturan.png) |
| 41 | Tampilan | ada | `theme_dark` | [Android](parity/Y06_tampilan.png) | [HTML](design/states/Y06_tampilan.png) |
| 42 | Izin | ada | `permissions_0` | [Android](parity/Y07_izin.png) | [HTML](design/states/Y07_izin.png) |
| 43 | Launcher Xiaomi | ada | `battery_item_0` | [Android](parity/Y08_launcher-xiaomi.png) | [HTML](design/states/Y08_launcher-xiaomi.png) |
| 44 | Backup dan Restore | ada | `backup_create` | [Android](parity/Y09_backup-dan-restore.png) | [HTML](design/states/Y09_backup-dan-restore.png) |
| 45 | Chat | ada | `chat_open_1` | [Android](parity/Y10_chat.png) | [HTML](design/states/Y10_chat.png) |

Tidak ada keputusan baru yang menunggu pemilik untuk cakupan ini. [Langkah uji perangkat](DEVICE_CHECK.md) meliputi launcher, perubahan paket, alarm, izin, Health Connect dan perekaman rute.
