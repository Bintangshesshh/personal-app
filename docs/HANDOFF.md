# Handoff Builder V3

## Parity penuh · 25 Desember 2026

Branch `feat/full-parity` berangkat dari `37c4fe0`. Skrip cakupan melaporkan **45/45 state, 44/44 layar unik**. Semua baris matriks memiliki Status terisi. Laporan 45 state, tiap gambar emulator, gambar HTML, dan Home gelap 1,3 ada di [laporan parity](PARITY_REPORT.md). Detail langkah akses ada di [log parity](PARITY_LOG.md).

- Urutan commit: pemeriksa dan 45 rujukan, form/sheet, overlay, layar utama dan rute, pengaturan serta Chat.
- Build debug dan tes unit terakhir lulus. 71 tes unit lulus. Instrumentasi Android lulus 25 tes. Maestro terbatas pada `00_smoke` dan `47_backup`, keduanya lulus.
- Izin alarm tepat dipakai untuk reminder ketika diizinkan, dengan jadwal perkiraan sebagai fallback. Drawer memakai LauncherApps callback. Pilihan Jernih memberi blur di latar navigation bar Android 12+, memakai Solid pada versi lama.
- Rute direkam oleh foreground service dan disimpan lokal. Pengaturan lokasi latar belakang dibuka setelah penjelasan. **Autostart, pengiriman di latar belakang, peluncur default, sensor gerak, alarm pada HyperOS dan rute masih needs-device-check.** Langkah uji pemilik tercatat di [DEVICE_CHECK.md](DEVICE_CHECK.md).
- Backup sekali ketuk tersimpan lokal di noBackupFilesDir. Informasi di layar menjelaskan bahwa cadangan ikut terhapus saat aplikasi dihapus. Ekspor dan impor JSON memakai SAF.
- Perbedaan tampilan sisa berasal dari waktu, status izin, aplikasi emulator dan data seeder. Laporan menyertakan pasangan masing-masing state untuk dibandingkan. Ikon package yang tidak tersedia memakai ikon fallback.
- REVIEW_PROMPT.md tidak tersedia di checkout. Cek mandiri memeriksa diff, ID, tangkapan, migrasi tidak berubah dan pengujian. Tidak ada dependensi baru.
- Jangan gunakan data DemoSeeder pada build release. Tidak ada pengujian pada ponsel fisik.
- Peninjau atau pemilik masih perlu mencoba gestur launcher, pengaturan izin, sensor langkah, notifikasi timer saat layar mati dan izin lokasi di Xiaomi. Rincian ada di DEVICE_CHECK.md.

## Sprint polish · titik pemeriksaan 10 commit

## Sprint polish · titik pemeriksaan 10 commit

- Branch `feat/personal-life-polish` menuju `main`. Lihat [foto dan peringkat](polish/README.md), [18 ide dan status](IDEAS.md), serta [dua keputusan](DECISIONS.md). D1–D4 dan F1–F2 selesai. Rapor membandingkan dua periode tujuh hari. Riwayat fokus memakai target hari ini. Form makanan dan baca memakai input yang sama.
- Tiga putaran, 15 layar per tema dan ukuran teks. Rata-rata selisih RGB 8,91% → 8,63% → 8,27%. Selisih akhir terbesar ada di Home, form latihan, dan Fokus Baca. Lihat khususnya Home gelap pada 1,3. Jangan bandingkan persentase lintas data contoh sebagai ukuran murni kualitas desain.
- Review menemukan bahwa upgrade HTML menjadikan Habit otomatis. Seeder sudah mengikuti konversi ini. Pemeriksaan tambahan menunjukkan Nara 5 hari, satu dari empat Habit selesai, Coding 115 menit, sisa target dan tambah cepat lalu Urungkan berfungsi. Foto setelah perbaikan dipisahkan dari tiga pengukuran.
- Build debug dan unit test setiap commit, hasil akhir 71 lulus. Pada titik 5 dan 10 masing-masing 25 tes instrumentasi dan 00_smoke serta 47_backup lulus. Log terakhir di build/polish-10final.log, build/verify-instrument.log dan build/verify-maestro.log. Emulator kembali ke ukuran fisik 1080 × 2400 dan skala font 1,0.
- Kotlin release dikompilasi. Kelas, manifest dan aset release diperiksa tanpa seeder atau gambar contoh. Semua testTag lama dipertahankan. Tidak ada perubahan entitas, izin atau dependensi. REVIEW_PROMPT.md belum tersedia sehingga review memakai kontrak sprint, AGENTS.md dan template PR.
- Pemilik perlu memeriksa timer saat layar mati, izin notifikasi dan alarm pada HyperOS, keyboard dan TalkBack. Widget menunggu keputusan Glance.

## Sprint polish · titik pemeriksaan 5 commit

Branch `feat/personal-life-polish` berangkat dari `37c4fe0` setelah PR #19 digabung. Data tetap Room 12 dan JSON 13. Tidak ada izin aplikasi atau dependensi baru.

- Jalankan `./gradlew.bat assembleDebug -Pshots` lalu `./scripts/shots.ps1`. APK sementara memakai ID `com.personallife.app.debug.shots`. Skrip membersihkan hanya paket tersebut dan memanggil receiver debug lewat adb, dibatasi izin shell DUMP. Data contoh meniru studentExamples, termasuk ilustrasi catatan. Ikon pintasan bergantung pada aplikasi yang tersedia. Pengingat dari data contoh tidak diaktifkan.
- Gunakan Chrome lokal, Node, Python dengan Pillow yang sudah tersedia. Skrip menangkap 15 layar pada empat konfigurasi, mengembalikan ukuran awal serta font 1,0, dan menulis peringkat ke `build/shots/ranking.txt`. Selisih absolut RGB lebih kecil berarti lebih dekat. Frame sistem dipotong. Skala teks web 1,3 hanya pendekatan terhadap skala Android.
- Tiga prioritas pertama ialah Fokus Baca, form makanan, dan Home. Lihat `docs/polish/before`. Area sentuh kontrol, deskripsi grafik, dan toast nutrisi masuk dalam commit terpisah. Lihat daftar ide di IDEAS.md.
- Build biasa tanpa `-Pshots` diperlukan untuk instrumentation dan flow 00_smoke serta 47_backup. Hanya gunakan emulator-5554. Verifikasi ini dijalankan setelah Maestro selesai mengambil gambar. File REVIEW_PROMPT.md tidak ditemukan di working tree maupun riwayat Git lokal.

## Penutupan sprint v1.0 · 24 Desember 2026

Branch `feat/full-design-v3` ditujukan ke `main`. Perubahan penutupan memperbaiki fitur yang sudah ada di branch. Tidak ada perubahan launcher sistem, material kaca, atau pengesahan perangkat.

### Data dan pemulihan

- Room tetap versi 12. Migrasi 3→12 mempertahankan tugas, tag, catatan dan lampiran. Tes 11→12 memeriksa delapan tabel baru. Tidak ada fallback destruktif.
- Backup JSON versi 13 mencakup seluruh 26 tabel Room termasuk `active_focus` dan `live_workout`. Ini menggantikan kebijakan draf lama di bawah. Versi 3–12 tetap diterima. Cadangan yang dibuat sebelum versi 13 tidak memiliki draf. Impor versi itu membersihkan draf lokal setelah validasi berhasil.
- Blok templat jurnal tersimpan di `notes.body`, relasi TIL di `follow_ups`. Tindak lanjut TIL tetap memakai Coding pukul 18.00 hari ini. Tiga template latihan bawaan berasal dari kode. Rencana sesi aktif dan realisasi sementara berada di payload draf. Riwayat selesai memakai `workouts` dan `exercises`.
- Validasi awal memeriksa sumber sesi baca, ID sesi ganda dan relasi tindak lanjut. Setelah restore, alarm istirahat lama dibatalkan dan jeda yang masih berjalan dijadwalkan ulang. Pengingat tugas lama dibersihkan dan dijadwalkan ulang dari data hasil restore. Foto, DataStore dan alarm masih di luar transaksi Room.
- Durasi aktif dihitung dengan jam monotonic saat proses mati pada boot yang sama. Setelah reboot, sesi aktif dijeda dan sisa istirahat mengikuti waktu dinding. Keluar dari layar menjeda aktivitas, tetapi waktu istirahat terus berjalan. Alarm memiliki identitas per sesi. Tanpa akses alarm presisi Android dapat menunda alarm. Notifikasi memerlukan izin.
- Habit manual memakai tanggal lokal saat ketukan. Edit target atau pilar mempertahankan hasil hari sebelumnya melalui habit_logs. Halaman tanpa buku aktif masuk ke “Bacaan tanpa judul”. Satu formulir baca memakai satu ID agar pengiriman ulang tidak menggandakan log. Menit fokus mingguan mencakup Baca.
- App Drawer mengikuti perubahan paket dan resume. Hanya aplikasi dengan aktivitas launcher yang ditampilkan. Pintasan hilang ditandai dan tidak membuka toko otomatis.

### Verifikasi penutupan

- `assembleDebug`, `testDebugUnitTest` (68 lulus), `assembleDebugAndroidTest` dan 25 tes instrumentasi lulus. Tes mencakup kesetaraan JSON ekspor-impor, cadangan lama, migrasi, pemulihan sesi dan deduplikasi.
- Maestro pada `emulator-5554` hanya menjalankan `00_smoke` dan `47_backup`. Keduanya lulus. Salinan flow di build/closing-flows memakai setup yang sama untuk menjaga perubahan lokal config.yaml. Flow backup menguji navigasi layar. Tes Room menguji isi cadangan.
- Log di build/closing-gradle.log, build/closing-instrument.log dan build/closing-maestro.log. Belum ada uji nyata reboot, notifikasi layar mati atau instalasi/penghapusan paket saat drawer terbuka. T-001, T-002, T-005, T-044 dan T-049 tetap needs-device-check. Tidak ada dependensi baru.

## Fase fokus (T-034 dan T-035)

- Branch `feat/focus-pillars`, bertumpu pada `feat/task-v3` (PR #9).
- T-034 sudah dicommit (`2c607ed`). T-035 mencakup timer, stopwatch, input manual, play pada Task/Home, cincin, ringkasan dan koreksi reviewer.
- Skema Room 7 mempertahankan skema 1–6. Migrasi 6→7 menyimpan hari workout dan draf fokus, serta mengisi snapshot target historis yang belum tersedia dengan target bawaan.
- Keputusan Builder: snapshot harian pertama berlaku sepanjang hari. Perubahan target berlaku pada hari berikutnya. Timer/stopwatch masuk ke tanggal lokal saat mulai; input manual masuk ke tanggal saat dicatat. Zona waktu lama yang tidak tersedia pada data sebelum skema 7 ditetapkan sekali menggunakan zona perangkat saat migrasi atau restore.
- Stopwatch maksimal 24 jam, timer/manual 1–240 menit (timer yang dihentikan lebih awal menyimpan detik berjalan). Checkpoint tiap lima detik selama sesi terbuka. Reboot atau jeda monotonic lebih dari 24 jam memulihkan akumulasi terakhir tanpa menghitung waktu mati. Pada pembukaan draf lintas hari atau berbeda tugas/pilar, pengguna memilih sesi lama atau membuang dan memulai baru.
- Konflik insert gagal menampilkan error dan mempertahankan draf. Menit/halaman yang diketik disimpan ke Room, reset menyinkronkan field. Backup memvalidasi pilar, durasi, halaman dan hari fokus, dan menghapus draf aktif hanya pada restore yang berhasil.

## Verifikasi

Log lokal `build/builder-logs/` (diabaikan Git). Seluruh verifikasi perangkat memakai `emulator-5554`.

- Baseline: `resume-35-focus-retry.log`, `resume-35-stopwatch.log` — kedua flow lama lulus sebelum koreksi. Percobaan manual pertama terganggu peringatan SDK pada redireksi PowerShell; retry lewat `cmd` berhasil.
- Koreksi: `T035-build.log` — build/unit test lulus. `T035-35_focus.log` — manual dari tombol play lulus, 9 tes Room termasuk rantai migrasi, konflik insert, backup, snapshot, dan skema 7.
- `T035-35_focus_resume.log`, `T035-35_focus_conflict.log`, `T035-00_smoke.log` ? lulus. Setelah merapikan chip Manual supaya label Stopwatch tidak terpotong, `T035-final-build.log` dan `T035-final-manual.log` juga lulus.

- Retest tambahan setelah perubahan chip Manual menemukan modal kadang menghitung posisi dari konten loading pendek. Waktu stopwatch tetap berjalan. `FocusScreen` sekarang membuka sheet setelah Room memuat draf; `T035-sheet-resume.log` lulus (build, 9 tes Room, dan Maestro). `T035-final-other.log` mendokumentasikan regresi sebelum koreksi.

## Lanjutan

- Setelah PR fokus dibuka, lanjutkan `feat/home-v3` dari branch fokus: T-036 insight harian/Bank Insight dan T-037 dashboard, pintasan, Fokus Berikutnya. Ikuti batas tiga PR terbuka dan dependensi pada `docs/tasks/INDEX.md`.
- T-001/T-002/T-005 masih menunggu pemeriksaan pemilik pada HP. Tidak ada perubahan perangkat fisik.
- Berkas `personal-life.html` sudah ada sebagai file untracked saat melanjutkan sesi.

## Home V3

- PR #9 dan #10 MERGED pada 22 Desember 2026. PR #10 menggabungkan `0d64a20`; patch modal `2aa114b` ikut branch Home. Ulang `T035-sheet-repeat.log` lulus 3/3 flow (manual, resume, konflik).
- T-036: 40 insight dari desain sebagai aset JSON, schema 8 (ID insight unik pada Note, state favorit/penanda, ID sumber pada Task), Daily Insight dengan panah/geser, Bank Insight (pencarian, kategori, favorit, tersimpan), aksi tugas idempoten per tanggal, dan pemulihan backup. Build/unit serta 11 tes Room lulus. Screenshot bank menunjukkan favorit dan catatan tersimpan. Selector Maestro disesuaikan dengan struktur Button Compose (teks anak); ulang tercatat di `T036-final-maestro.log`.
- T-037 berikutnya merapikan dashboard, pintasan dan Fokus Berikutnya.

- T-036: `T036-final-maestro.log` lulus 2/2 flow insight (Bank Insight dan aksi tugas).
- T-037: schema 9 dengan kategori pintasan (data lama masuk Utilitas), Mode Fokus persisten DataStore, pemilihan aplikasi terpasang, header Nara/tanggal/streak dan Fokus Berikutnya. MIT didahulukan, hanya tugas aktif hari ini, maksimal tiga. `T037-final-build.log` lulus; `T037-final-37_home_focus.log` lulus termasuk 12 tes Room dan konfirmasi Batal. Regresi awal pada ID dialog sudah diperbaiki. Ikon bookmark memakai vector lokal dari prototipe karena glyph tidak ada dalam subset font.
- Verifikasi smoke dan regresi flow awal Home dijalankan sesudah pembaruan layout. Flow lama perlu scroll pada dashboard baru, tanpa menghapus asersi.

- PR #11 MERGED (`d95fc8d`, menggabungkan `2c501bc` dan perbaikan sheet fokus). Smoke Home lulus; tiga regresi Task pertama lulus. Hasil lengkap batch regresi dicatat di `T037-regressions.log`.

## Jurnal V3

- T-038: tag bawaan Akademik, Coding, Baca, Insight ditambahkan secara idempoten saat Room dibuka/restore. Tag lama dan ID sumber insight dipertahankan. Daftar memakai kartu V3, pencarian/clear, filter, pin, thumbnail lampiran dan indikator Sumber: Insight. Editor menunggu pembacaan catatan sebelum menerima perubahan, tetap mendukung format, autosave, foto dan tag buatan pengguna.
- `T038-final-build.log` lulus; `T038-38_journal_insight.log` lulus dengan 13 tes Room termasuk seed lama dan preview lampiran. `T037-regressions.log` lulus 8/8. Smoke dan regresi Jurnal berjalan.

## Nutrisi V3

- T-039: Room skema 10, slot Camilan, jam per makanan (data lama mengambil jam slot), tag otomatis sesuai kata kunci desain, porsi/kalori opsional, favorit, log air, dan target air DataStore. Status nutrisi dihitung dari makanan yang aktif (termasuk camilan) serta air. Slot Tidak makan dapat diurungkan tanpa menghapus isi sebelumnya.
- `T039-build.log` lulus build/unit. Uji Room migrasi 9?10, transaksi makanan/favorit/air dan backup masuk verifikasi fitur T-040.
- PR #12 draft (T-038), smoke dan flow sumber insight lulus. Regresi Jurnal sedang berjalan pada emulator.

- T-038: regresi Jurnal `T038-regressions.log` lulus 6/6. PR #12 siap review; smoke juga lulus.
- T-040: tampilan Nutrisi V3, 8 gelas dan target, pilar otomatis yang membuka sumber, tiga slot utama + Camilan, form jam/nama/tag/detail, edit/hapus, favorit/kemarin cepat tambah + Urungkan, grafik tujuh hari dengan catatan. Urutan Fitness diubah Workout, Nutrisi, Langkah.
- `T040-final-build.log` lulus. `T040-40_nutrition_water.log` lulus dengan 15 tes Room (termasuk skema 10, backup lama, validasi dan transaksi). `T040-nutrition-other.log` lulus 4/4 (makanan, skip/undo, quick-add/undo, sumber/riwayat). Smoke sedang berjalan di `T040-00_smoke.log`.

- T-040 smoke lulus. PR #13 terbuka, menunggu merge PR #12 terlebih dahulu.

## Workout V3

- T-041: schema 11 menyimpan jenis gerakan Repetisi/Durasi, detik tiap set, durasi sesi opsional, beban. Migrasi lama mempertahankan reps dan beban dengan jenis Repetisi. Transaksi update menjaga sesi lama jika validasi gagal; snapshot target dibuat sebelum workout pertama pada hari tersebut. Rekap tujuh hari, jumlah set dan volume set ? repetisi ? beban diuji di unit test.
- `T041-build.log` lulus. Tes Room baru (migrasi 10→11, edit/hapus/restore serta snapshot hari workout) akan berjalan saat verifikasi T-042.
- T-042: `FitnessScreen` meneruskan `PillarViewModel` ke `WorkoutScreen`. Ringkasan 7 hari (sesi, set, hari aktif, 7 titik), cincin set hari ini sesuai target tersimpan, formulir latihan manual (Hari ini/Kemarin/tanggal lain, jam, durasi opsional, salin sesi terakhir), gerakan Repetisi/Durasi dengan set, repetisi/detik, beban, tambah/hapus gerakan, ubah dan hapus sesi dengan konfirmasi. ID `workout_*`, `exercise_*`, `move_*`, `session_*` dipakai untuk uji.
- Verifikasi akhir T-042: `T042-build.log` (53 unit test), `T042-history-fix.log`, `T042-final-42_workout_manual.log`, `T042-final-42_workout_delete.log`, `T042-final-00_smoke.log` lulus; 18 tes instrumentasi Room dan 42 flow YAML valid. Kegagalan awal flow riwayat karena regex `3 × 30 dtk` tidak mencakup tanda kali; regex diperbaiki menjadi `.*3.*30 dtk.*` tanpa menghapus asersi. Tangkapan layar `workout_home_progress`, `workout_edited`, `workout_deleted` sudah diperiksa.
- PR #12 (T-038) dan #13 (T-039/T-040) sudah MERGED; status papan diperbarui menjadi done. PR fitur Workout dibuka untuk T-041/T-042; `feat/langkah-v3` (T-043) bercabang dari branch ini dan PR-nya menunggu merge PR Workout lebih dulu.

## Langkah V3

- T-043: layar Langkah dengan cincin target `Profile.steps`, ringkasan langkah/jarak hari ini, grafik 7 hari yang dapat dipilih (`bar_column_0..6`), dan kartu sumber data. Health Connect membaca `StepsRecord` dan `DistanceRecord` dengan filter `DataOrigin("com.xiaomi.wearable")` (Mi Fitness), bukan menjumlahkan semua sumber. Cache Room `steps_daily` menyimpan asal data dan waktu sinkron; data HEALTH_CONNECT tetap ditampilkan saat izin dicabut atau Health Connect perlu pembaruan.
- Fallback `TYPE_STEP_COUNTER` memakai delta per hari yang disimpan lokal, mendeteksi reboot saat counter turun, dan reset baseline saat tanggal berubah. Health Connect dan sensor tidak pernah dijumlahkan; Sensor langkah HP hanya dipakai jika Health Connect tidak tersedia atau belum mengirim data hari itu. Aksi kartu sumber meminta izin Health Connect, meminta `ACTIVITY_RECOGNITION`, atau menyinkronkan ulang.
- Dependensi Health Connect yang sudah ada di katalog dipindahkan dari `debugImplementation` ke `implementation`; izin langkah/jarak/aktivitas fisik dan rationale `HealthPrivacyActivity` dipindahkan ke manifest utama. Probe lokasi tetap khusus debug. `MainActivity` menerima `EXTRA_OPEN_STEPS` lewat `onCreate`/`onNewIntent` dan `LifeNavigation` membuka tab Fitness > Langkah sekali saja.
- Simulasi debug `StepsSimulatorActivity` (`personallife-debug://steps/health|sensor|denied`) hanya aktif di build debuggable dan menyemai cache deterministik untuk flow Maestro; release mengabaikan nilai simulasi. [DEVICE-ONLY] T-001 tetap menahan pengesahan sumber Mi Fitness/sensor HP nyata dan T-044 menangani Rute.
- Verifikasi: `verify.ps1 -Flow 43_steps_health`, `43_steps_sensor`, `43_steps_denied`, dan `00_smoke` lulus; 19 tes instrumentasi Room (termasuk `StepsRoomTest` dan 9 migrasi) serta 48 berkas YAML valid. Screenshot `steps_health`, `steps_sensor`, `steps_denied`, dan `smoke_fitness` diperiksa. Unit test `StepsLogicTest` mencakup minggu 7 hari, fraksi bar, format km/jam, counter sensor lintas reboot/hari, dan pemilihan sumber.
- PR pipa bertingkat menunggu merge PR #14 (Workout) terlebih dahulu.

## Resume sesi 2026-12-22

- Sesi sebelumnya menyatakan T-042 Maestro terputus meski log riwayat di atas mencatat hasil yang pernah lulus. Instruksi terbaru pemilik berlaku: ulangi flow pencatatan manual, riwayat/edit, hapus, dan smoke.
- Handoff awal commit ini dicatat pada commit `cb5cb8f`; riwayat sebelumnya dipertahankan.
- Branch saat ini `feat/langkah-v3`, HEAD implementasi `a3e467b` (T-043), PR #15 terbuka di atas PR #14. PR terbuka dilaporkan 2/3.
- Reviewer belum memberi temuan konkret. `personal-life.html` tetap untracked dan tidak boleh disentuh.
- T-044 `[DEVICE-ONLY]` menunggu pemilik; setelah T-042, T-045 adalah fitur independen berikutnya, bila kuota PR masih mengizinkan.

## Verifikasi lanjutan sesi

- T-042 diulang di branch lanjutan: `42_workout_manual`, `42_workout_history`, `42_workout_delete`, dan `00_smoke` lulus. Setiap run membangun debug + unit test, menjalankan 19 tes Room, dan memvalidasi 48 flow YAML. Log ada di `build/builder-logs/T042-retry-*.log` (diabaikan Git).
- T-045 dikerjakan pada branch `feat/you-v3`. Implementasi commit `e5c30cb`; perbaikan ID dialog `486bf80`. Build/unit lulus. `45_apps` dan `45_chat` lulus; `45_chat` awal menemukan dialog konfirmasi yang tag-nya tidak terekspos, diperbaiki dengan semantics `testTagsAsResourceId` dan lulus saat retry. `00_smoke` lulus. Setiap verifikasi mencatat 19 tes Room dan 50 YAML valid.
- PR T-045 belum dibuat; T-046 dan T-047 masih harus diselesaikan pada branch `feat/you-v3` sebelum PR fitur You.
- Catatan reviewer T-043 masih tidak menyebut temuan konkret. T-044 tetap `[DEVICE-ONLY]` menunggu pemilik.

## PR fitur You

- T-045, T-046, dan T-047 selesai di branch `feat/you-v3`; PR #16 dibuat terhadap `main` setelah PR #14 dan #15 berstatus MERGED.
- Verifikasi akhir setelah sinkron `main`: `45_apps`, `45_chat`, `46_settings`, `47_backup`, dan `00_smoke` lulus. Run T-047 mencakup 20 tes instrumentasi Room; YAML 52/52 valid.
- Commit utama: T-045 `e5c30cb`, T-046 `861b50f`, T-047 `8fb546d`; perbaikan dan tes tambahan tercatat pada commit berikutnya.
- Working tree menyisakan hanya `personal-life.html` sebagai untracked; tidak disentuh.

## T-048

- Panduan rilis signed dan CI tag selesai pada `chore/release`.
- PR #17 terbuka dan bertingkat di atas PR #16; PR terbuka 2/3.
- `assembleDebug testDebugUnitTest`, smoke, 20 tes Room, 52 YAML, dan parse YAML workflow lulus.
- T-049 tetap needs-device-check dan harus diuji pemilik di HP Xiaomi setelah PR rilis merged.

## Status setelah PR merge dan review backup

- PR #16 dan #17 telah merged; CI debug/unit test pada keduanya lulus, release job dilewati karena tidak ada tag. T-045–T-048 kini `done`; PR terbuka 0 pada awal review. T-049 serta T-001/T-002/T-005/T-044 tetap `needs-device-check`.
- Perbaikan review dikerjakan di branch `fix/backup-review-v1`, tanpa memulai v1.1. Cakupan: key baris backup dicocokkan tepat sebelum transaksi, backup dengan attachment wajib menyertakan semua foto, schemaVersion diwajibkan, restore dilanjutkan di NonCancellable dan pesan gagal tidak mengklaim data lama pasti utuh, target air divalidasi sebelum set, pembacaan input kompatibel API 28 dengan batas 64 MiB, metadata/URI backup tidak diekspor, baseline sensor di-reset setelah restore, seluruh row tema/material dapat dipilih, serta fallback intent izin.
- Foto dipindahkan dengan rename dan file lama dipulihkan bila penggantian gagal; foto yatim dibersihkan setelah pemulihan berhasil, stage dibersihkan di `finally`, dimensi gambar dibatasi. Exact keys dan seluruh validasi row dijalankan terhadap shadow TEMP SQLite sebelum tabel utama dihapus; pengecekan foreign key dan konsistensi lintas tabel tetap dijalankan di transaksi penggantian.
- Hardening release: task release Gradle gagal jika signing/version env atau keystore hilang; workflow menerima tag semver dan menghitung versionCode deterministik, checkout tidak menyimpan kredensial git, dan path contoh keystore digenerikkan. R8 tetap nonaktif karena APK minified belum diverifikasi. Actions belum dipin SHA; versi tag action yang ada dipertahankan karena commit SHA resminya belum diverifikasi.
- `active_focus` tetap dianggap draf sementara dan dihapus ketika restore; ini didokumentasikan sebagai kebijakan. State pengaturan dan penjadwalan reminder tetap lintas subsistem, sehingga error proses setelah commit Room tidak dapat dijamin rollback global; UI tidak lagi mengklaim data lama dipertahankan. Pemilik melaporkan tidak ada flow gagal selain temuan reviewer. Build/unit, 21 tes Room, backup/smoke Maestro, dan guard release tanpa env dicatat di `docs/BUILDER_LOG.md`; semua pemeriksaan akhir lulus sesuai hasil yang diharapkan.
- PR #18 (`fix/backup-review-v1`) terbuka terhadap `main`; dua run CI debug lulus dan release job dilewati karena tidak ada tag.

## Astra · feat/device-polish · 26 Desember 2026

- Audit awal di docs/AUDIT.md. A01–A17, dua kondisi data, gambar hanya di build/.
- A01–02, A08, A14, A17. Form menunggu sukses, dialog ekspor ID, ringkasan izin menghitung seluruh daftar.
- A03–04. Nilai manual dan kustom mengikuti input 1–240 menit. Kedua daftar memakai jeda dan konfirmasi yang sama.
- A01, A14. Sheet kontak bergulir dengan keyboard, validasi per layanan, dua pintu utama berdasarkan paket serta ilustrasi vektor lokal.
- A05–07. Aksi tambah tersedia di kedua mode. Habit manual dapat langsung dicentang. Target awal otomatis disalin dari pilar.
- A09–13, A15–16. Saran Home memakai proporsi tersisa. Cincin penuh, getar centang, konteks persen, waktu berlaku target, sumber langkah dan inset diperbarui.
- Build debug dan APK instrumentasi lulus. 76 tes unit, 25 tes Android di emulator-5554, tanpa perubahan skema.
- Flow .maestro/astra.yaml dijalankan di luar suite rutin dengan PART=empty, seeded, atau habit. Jalankan dari build/ untuk gambar lokal pada instalasi debug uji. Empat flow regresi dan konfirmasi hapus habit di emulator lulus.
- Laporan akhir di docs/ASTRA_REPORT.md. Data contoh debug HP dibersihkan. 85 pasangan dan satu tampilan baru hanya di build/report/index.html dan build/Astra-Xiaomi.zip. A02, A11 dan A14 sebagian. Telegram standar tidak memiliki aktivitas peluncur yang terdeteksi.
