# DESIGN COVERAGE: 45 baris (44 layar unik) yang harus ada di aplikasi

> Taruh di `docs/DESIGN_COVERAGE.md`, dan salin folder gambar ke `docs/design/states/` (termasuk `states.json`). Sumber: prototipe `docs/design/personal-life-v3.html`, menu **Kondisi layar** pada tiap tab (nomor di kolom "Buka di prototipe"). Gambar rujukan dirender dengan data contoh prototipe; isi data di aplikasi boleh berbeda, **tata letak, komponen, urutan, dan state harus sama**.

Aturan: sebuah state dianggap **selesai** bila (1) bisa dicapai di aplikasi lewat jalur yang sama dengan prototipe, (2) semua `testTag` khusus state ada, dan (3) tangkapan layar emulator dengan DemoSeeder tidak menyimpang secara struktural dari gambar rujukan. Isi kolom Status dengan `todo`, `ada`, atau `cocok`.

Catatan: **Kartu Istirahat gerak** dan **Langkah dan rute** adalah layar yang sama (tab Langkah); dihitung satu kali (jadi 44 layar unik).


## Home

| # | State | Jenis | Buka di prototipe | Gambar rujukan | testTag khusus state | Status |
|---|---|---|---|---|---|---|
| 1 | Daily Insight | Layar/State | Home > Kondisi layar > dasar | `states/H00_daily-insight.png` | (sama dengan layar dasar tab) | ada |
| 2 | Mode Fokus aktif | Layar/State | Home > Kondisi layar > 2 | `states/H01_mode-fokus-aktif.png` | (sama dengan layar dasar tab) | ada |
| 3 | Focus Timer | Form/Sheet/Overlay | Home > Kondisi layar > 3 | `states/H02_focus-timer.png` | `focus_academic`, `focus_coding`, `focus_finish`, `focus_reading`, `focus_reset`, `focus_start`, `sheet_close`, `timer_*`, `timer_free`, `timer_manual` (+1 lainnya di states.json) | todo |
| 4 | Jeda 5 detik · Hiburan | Form/Sheet/Overlay | Home > Kondisi layar > 4 | `states/H03_jeda-5-detik-hiburan.png` | `app_clear`, `app_search`, `apps_edit`, `drawer_app_*`, `drawer_focus_toggle`, `focus_cancel`, `focus_open_anyway`, `nav_back`, `sheet_close`, `you_apps_grid` | todo |
| 5 | Fokus Berikutnya | Layar/State | Home > Kondisi layar > 5 | `states/H04_fokus-berikutnya.png` | (sama dengan layar dasar tab) | ada |
| 6 | Input cepat | Layar/State | Home > Kondisi layar > 6 | `states/H05_input-cepat.png` | (sama dengan layar dasar tab) | ada |
| 7 | Tanpa tugas | Layar/State | Home > Kondisi layar > 7 | `states/H06_tanpa-tugas.png` | (sama dengan layar dasar tab) | ada |
| 8 | Streak | Form/Sheet/Overlay | Home > Kondisi layar > 8 | `states/H07_streak.png` | `sheet_close`, `streak_day_*` | todo |

## Jurnal

| # | State | Jenis | Buka di prototipe | Gambar rujukan | testTag khusus state | Status |
|---|---|---|---|---|---|---|
| 9 | Reading Tracker | Layar/State | Jurnal > Kondisi layar > dasar | `states/J00_reading-tracker.png` | (sama dengan layar dasar tab) | ada |
| 10 | Template Jurnal | Form/Sheet/Overlay | Jurnal > Kondisi layar > 2 | `states/J01_template-jurnal.png` | `journal_template_*`, `sheet_close` | todo |
| 11 | Pencarian | Layar/State | Jurnal > Kondisi layar > 3 | `states/J02_pencarian.png` | (sama dengan layar dasar tab) | ada |
| 12 | Filter tag | Form/Sheet/Overlay | Jurnal > Kondisi layar > 4 | `states/J03_filter-tag.png` | `journal_filter_apply`, `journal_filter_tag_*`, `sheet_close` | todo |
| 13 | Tanpa catatan | Layar/State | Jurnal > Kondisi layar > 5 | `states/J04_tanpa-catatan.png` | `journal_create_empty` | todo |
| 14 | Baca catatan | Form/Sheet/Overlay | Jurnal > Kondisi layar > 6 | `states/J05_baca-catatan.png` | `journal_edit`, `journal_pin`, `nav_back` | todo |
| 15 | Kelola buku | Form/Sheet/Overlay | Jurnal > Kondisi layar > 7 | `states/J06_kelola-buku.png` | `book_finish`, `book_new`, `sheet_close` | todo |
| 16 | Fokus Baca | Form/Sheet/Overlay | Jurnal > Kondisi layar > 8 | `states/J07_fokus-baca.png` | `focus_academic`, `focus_coding`, `focus_finish`, `focus_reading`, `focus_reset`, `focus_start`, `sheet_close`, `timer_*`, `timer_free`, `timer_manual` (+1 lainnya di states.json) | todo |
| 17 | Update halaman | Form/Sheet/Overlay | Jurnal > Kondisi layar > 9 | `states/J08_update-halaman.png` | `log_*`, `read_end`, `read_minutes`, `read_note`, `read_pages`, `read_save`, `read_timer`, `sheet_close` | todo |

## Task

| # | State | Jenis | Buka di prototipe | Gambar rujukan | testTag khusus state | Status |
|---|---|---|---|---|---|---|
| 18 | Tugas | Layar/State | Task > Kondisi layar > dasar | `states/T00_tugas.png` | (sama dengan layar dasar tab) | ada |
| 19 | Mendatang | Layar/State | Task > Kondisi layar > 2 | `states/T01_mendatang.png` | `task_check_*`, `task_focus_*`, `task_mit_*`, `task_row_*` | ada |
| 20 | Selesai | Layar/State | Task > Kondisi layar > 3 | `states/T02_selesai.png` | `task_check_*`, `task_mit_*`, `task_row_*` | ada |
| 21 | Filter tugas | Form/Sheet/Overlay | Task > Kondisi layar > 4 | `states/T03_filter-tugas.png` | `pickcat_*`, `pickpri_*`, `sheet_close`, `task_filter_apply`, `task_filter_mit`, `task_filter_reset` | todo |
| 22 | Tambah tugas | Form/Sheet/Overlay | Task > Kondisi layar > 5 | `states/T04_tambah-tugas.png` | `sheet_close`, `task_category_field`, `task_date`, `task_mit`, `task_note`, `task_priority_field`, `task_reminder`, `task_repeat`, `task_save`, `task_time` (+1 lainnya di states.json) | todo |
| 23 | Habit baru | Form/Sheet/Overlay | Task > Kondisi layar > 6 | `states/T05_habit-baru.png` | `habit_add`, `habit_check_*`, `habit_edit_*`, `habit_link`, `habit_name`, `habit_save`, `habit_start_*`, `habit_streak`, `habit_streak_*`, `habit_target` (+1 lainnya di states.json) | todo |
| 24 | Tanpa tugas | Layar/State | Task > Kondisi layar > 7 | `states/T06_tanpa-tugas.png` | `newtask` | todo |
| 25 | Habit harian | Layar/State | Task > Kondisi layar > 8 | `states/T07_habit-harian.png` | `habit_add`, `habit_check_*`, `habit_edit_*`, `habit_start_*`, `habit_streak`, `habit_streak_*` | ada |
| 26 | Streak | Form/Sheet/Overlay | Task > Kondisi layar > 9 | `states/T08_streak.png` | `habit_add`, `habit_check_*`, `habit_edit_*`, `habit_start_*`, `habit_streak`, `habit_streak_*`, `sheet_close`, `streak_day_*` | todo |

## Fitness

| # | State | Jenis | Buka di prototipe | Gambar rujukan | testTag khusus state | Status |
|---|---|---|---|---|---|---|
| 27 | Home Workout | Layar/State | Fitness > Kondisi layar > dasar | `states/F00_home-workout.png` | (sama dengan layar dasar tab) | ada |
| 28 | Latihan aktif | Form/Sheet/Overlay | Fitness > Kondisi layar > 2 | `states/F01_latihan-aktif.png` | `actual_load`, `actual_reps`, `nav_back`, `rest_*`, `workout_next`, `workout_pause`, `workout_previous`, `workout_set` | todo |
| 29 | Sesi baru | Form/Sheet/Overlay | Fitness > Kondisi layar > 3 | `states/F02_sesi-baru.png` | `exercise_*`, `moveType_0_*`, `move_0_*`, `sheet_close`, `workout_add_move`, `workout_copy`, `workout_save` | todo |
| 30 | Kartu Istirahat gerak | Layar/State | Fitness > Kondisi layar > 4 | `states/F03_kartu-istirahat-gerak.png` | `bar_column_*`, `fitness_day_*`, `fitness_route_detail`, `fitness_route_toggle`, `rest_break_*` | todo |
| 31 | Istirahat gerak | Form/Sheet/Overlay | Fitness > Kondisi layar > 5 | `states/F04_istirahat-gerak.png` | `bar_column_*`, `fitness_day_*`, `fitness_route_detail`, `fitness_route_toggle`, `rest_break_*`, `sheet_close`, `stretch_*`, `stretch_reset`, `stretch_start` | todo |
| 32 | Langkah dan rute | Layar/State | Fitness > Kondisi layar > 6 | `states/F05_langkah-dan-rute.png` | `bar_column_*`, `fitness_day_*`, `fitness_route_detail`, `fitness_route_toggle`, `rest_break_*` | todo |
| 33 | Minum air | Form/Sheet/Overlay | Fitness > Kondisi layar > 7 | `states/F06_minum-air.png` | `nutrition_day_*`, `nutrition_evening`, `nutrition_main_action`, `nutrition_morning`, `nutrition_noon`, `nutrition_pillar_*`, `nutrition_snack`, `water_glass_*`, `water_total` | todo |
| 34 | Tambah makanan | Form/Sheet/Overlay | Fitness > Kondisi layar > 8 | `states/F07_tambah-makanan.png` | `estimate_*`, `favorite_menu_*`, `food_favorite`, `food_name`, `food_quality_*`, `food_skip_action`, `food_time`, `nutrition_day_*`, `nutrition_estimate`, `nutrition_evening` (+11 lainnya di states.json) | todo |

## You

| # | State | Jenis | Buka di prototipe | Gambar rujukan | testTag khusus state | Status |
|---|---|---|---|---|---|---|
| 35 | Rapor mingguan | Layar/State | You > Kondisi layar > dasar | `states/Y00_rapor-mingguan.png` | (sama dengan layar dasar tab) | ada |
| 36 | App Drawer | Form/Sheet/Overlay | You > Kondisi layar > 2 | `states/Y01_app-drawer.png` | `app_clear`, `app_search`, `apps_edit`, `drawer_app_*`, `drawer_focus_toggle`, `nav_back`, `you_apps_grid` | todo |
| 37 | Bank Insight | Form/Sheet/Overlay | You > Kondisi layar > 3 | `states/Y02_bank-insight.png` | `bank_add`, `bank_clear`, `bank_favorite_*`, `bank_favorites`, `bank_save_*`, `bank_search`, `bankcat_*`, `nav_back` | todo |
| 38 | Profil dan target | Form/Sheet/Overlay | You > Kondisi layar > 4 | `states/Y03_profil-dan-target.png` | `nav_back`, `profile_academic`, `profile_coding`, `profile_name`, `profile_reading`, `profile_save`, `profile_water`, `profile_workout` | todo |
| 39 | Edit pintasan | Form/Sheet/Overlay | You > Kondisi layar > 5 | `states/Y04_edit-pintasan.png` | `apps_add`, `apps_down_*`, `apps_drag_*`, `apps_edit`, `apps_remove_*`, `apps_up_*`, `nav_back` | todo |
| 40 | Pengaturan | Layar/State | You > Kondisi layar > 6 | `states/Y05_pengaturan.png` | `go_backup`, `go_battery`, `go_look`, `go_permissions`, `go_profile`, `nav_back`, `settings_focus` | todo |
| 41 | Tampilan | Layar/State | You > Kondisi layar > 7 | `states/Y06_tampilan.png` | `glass_clear`, `glass_default`, `glass_solid`, `look_preview`, `nav_back`, `theme_auto`, `theme_dark`, `theme_light` | todo |
| 42 | Izin | Layar/State | You > Kondisi layar > 8 | `states/Y07_izin.png` | `nav_back`, `permissions_*` | todo |
| 43 | Launcher Xiaomi | Layar/State | You > Kondisi layar > 9 | `states/Y08_launcher-xiaomi.png` | `battery_item_*`, `nav_back` | todo |
| 44 | Backup dan Restore | Layar/State | You > Kondisi layar > 10 | `states/Y09_backup-dan-restore.png` | `backup_create`, `backup_export`, `backup_file`, `backup_import`, `backup_restore`, `nav_back` | todo |
| 45 | Chat | Layar/State | You > Kondisi layar > 11 | `states/Y10_chat.png` | `chat_contact_*`, `chat_open_*`, `nav_back` | todo |
