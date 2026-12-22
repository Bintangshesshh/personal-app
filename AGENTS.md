# AGENTS.md: Personal Life App (Android)

> Baca file ini di awal setiap sesi. [Desain final V3](docs/design/personal-life-v3.html) dan [UI V3 Delta](docs/UI_V3_DELTA.md) mengatur UI dan perilaku. Gunakan batas rilis di dokumen ini dan baca [audit desain](docs/BLOCKERS.md) sebelum mengubah UI.

## 1. Ringkasan

Personal Life adalah aplikasi belajar dan aktivitas harian dengan empat pilar (Akademik, Coding, Baca, Olahraga) untuk satu pengguna (pemilik), **Android only**, **offline-first**, tanpa backend dan tanpa akun. Data disimpan lokal di HP. Dirilis sebagai APK bertanda tangan lewat GitHub Release saat push tag.

**Perangkat target:** HP Xiaomi (HyperOS/MIUI) dan jam tangan Xiaomi via aplikasi Mi Fitness.

**Di luar cakupan:** fitur keuangan/wallet (sengaja dihapus), iOS, akun/login, analytics, backend.

## 2. Tech Stack

| Kebutuhan | Teknologi |
|---|---|
| Bahasa & UI | Kotlin + Jetpack Compose + Material 3 (komponen kustom warm pop minimal V3) |
| Arsitektur | MVVM, single-activity, Navigation Compose, Hilt |
| Database | Room (SQLite) |
| Settings | DataStore |
| Steps/jarak | Health Connect (fallback sensor langkah HP) |
| Tracking rute | Foreground Service + Fused Location Provider |
| Peta | MapLibre/OSM (tampilan online, data lokasi tersimpan offline) |
| Reminder | AlarmManager / WorkManager |
| Backup | Export/import JSON (otomatis ke folder pilihan) |
| CI/CD | GitHub Actions: build APK signed saat push tag `v*` |

Minimum SDK: 28. Font Inter dan Material Symbols Rounded dibundel lokal. Nama tampil Personal Life, package tetap. Nama profil awal Nara.

## 3. Navigasi

Bottom nav pil melayang, lima tab dalam urutan tetap **Home, Jurnal, Task, Fitness, You**. Material awal Tinted/Solid tanpa blur, palet per tab, token mengikuti Design Tokens di HTML final. Subhalaman memakai navigasi kembali. Jaga inset status, gestur dan IME.

## 4. Spesifikasi per Menu V3

### A. Home
- Header: "Halo, <nama>", tanggal, avatar, **lencana streak** (ketuk: ringkasan streak; riwayat 30 hari + rekor di v1.1).
- **Daily Insight:** 40 insight bawaan (aset JSON), berganti saat tanggal lokal berubah, bisa digeser atau panah (mis. 9/40). Bintang = favorit. Ikon penanda = simpan ke Jurnal sebagai catatan (indeks unik pada `insightId`, simpan dua kali tidak menggandakan). "Jadikan tugas" menyalin aksi ("Coba hari ini") menjadi tugas hari ini. Tautan "Bank Insight".
- **Progres hari ini:** empat cincin: Akademik (menit, target awal 60), Coding (menit, 60), Baca (**halaman**, 15), Olahraga (set tersimpan, 10). Tautan "Riwayat".
- **Pintasan:** chip kategori (Semua, Belajar, Komunikasi, Utilitas, Hiburan), strip aplikasi, tombol tambah, dan **Mode Fokus** (saklar). Mode Fokus aktif: membuka pintasan kategori Hiburan meminta konfirmasi (Batal / Tetap Buka). Di v1.0 hanya berlaku pada pintasan di dalam aplikasi.
- **Fokus Berikutnya:** maksimal 3 tugas aktif hari ini; bintang MIT didahulukan, lalu jam tenggat; centang, play (timer fokus), "Semua" ke Task, tambah cepat inline.

### B. Timer fokus dan pilar
- Timer, stopwatch, dan input manual memakai satu formulir. Dicatat sebagai `FocusSession(pillar, taskId?, startedAt, durationSec, source)`; yang dicatat adalah detik yang benar-benar berjalan, disimpan saat pengguna memilih **Selesai & Catat**. Gunakan `SystemClock.elapsedRealtime` untuk durasi dan simpan `startedAt` agar sesi bertahan saat aplikasi di-background atau proses dimatikan.
- Cincin Akademik dan Coding memakai menit fokus. Baca: menit masuk riwayat dan Reading Tracker, **halaman** mengisi cincin dan grafik. Olahraga: jumlah set tersimpan hari itu.
- **Streak:** hari berurutan yang memenuhi minimal satu target pilar. Sejak v1.1, satu habit tercentang juga memenuhi syarat. Streak kemarin bertahan sampai hari ini berakhir. Hari baru mengikuti jam perangkat.

### C. Task dan Jurnal
- Tugas: tab Tugas | Habit, filter kategori/prioritas, pencarian, pengulangan dan reminder yang sudah ada. Progres hanya untuk tugas bertenggat. Hari ini menghitung tugas hari ini, Mendatang hari berikutnya hingga tujuh hari ke depan, Selesai semua tugas bertenggat (label Semua). Tanpa tugas: Belum ada tugas, bar kosong. Bintang MIT, pilar dan play tersedia. Habit menampilkan state kosong sampai v1.1.
- Jurnal: tag awal Akademik, Coding, Baca, Insight, tanpa menghapus tag pengguna lama. Pertahankan sematan, pencarian, foto, format teks, autosave dan ID sumber insight. Mood dihapus dengan migrasi.

**Ditunda ke v1.1:**
- **Habit** (maksimal sekitar 5 aktif): kartu per habit dengan strip 7 hari, tombol Mulai (timer pilar terkait), lencana streak per habit. Habit selesai otomatis saat ambang tercapai (mis. Coding 30 menit, yang boleh berbeda dari target pilar 60 menit). Kartu atas: "Habit hari ini x/y" + streak.
- **Reading Tracker:** buku aktif, halaman x/y, bar, "Mulai Fokus Baca", "Update halaman", "Kelola" (daftar buku), log halaman dan menit.
- Templat TIL dan tindak lanjut menjadi tugas.

### D. Fitness: Nutrisi (v1.0)
- Slot **Pagi, Siang, Sore** dihitung tercatat bila berisi makanan atau ditandai **Tidak makan** (dapat diurungkan, tidak mengisi pilar). **Camilan** dicatat terpisah, tetap berkontribusi ke pilar, dan tampil sebagai item di daftar.
- Jam bawaan per slot: Pagi 07.30, Siang 12.15, Sore 18.30; jam tiap makanan ditampilkan berlabel.
- Sheet tambah makanan: "Cepat tambah" (Favorit + Kemarin; sekali ketuk tercatat dengan Urungkan), Nama (+bintang favorit) dan Jam, toggle tag **Protein, Sayur/Buah, Manis/Gorengan** yang disarankan otomatis dari kata kunci nama makanan dan bisa diubah (ikut tersimpan ke favorit); Porsi dan perkiraan kalori opsional di "Detail".
- **Air:** 8 gelas (1 gelas = 250 ml), ketuk gelas untuk mengisi, ketuk gelas terakhir terisi untuk mengurangi. Target dapat diubah.
- **Empat pilar otomatis** (tidak bisa dicentang manual): Air cukup (gelas mencapai target), Ada protein, Ada sayur/buah, Minim gula (ada catatan makanan dan tidak ada tag Manis/Gorengan, sesuai aturan HTML final). Ketuk chip pilar untuk melihat sumbernya; ketuk hari di grafik 7 hari untuk melihat catatannya.
- Tombol bawah memilih slot kosong terakhir yang sudah memasuki jam target, atau slot kosong terdekat berikutnya; bila semua terisi menjadi "+ Camilan".

### E. Fitness: Workout dan Langkah
- **Workout v1.0:** catat latihan yang sudah selesai (tanggal/jam, gerakan; tipe **Repetisi** atau **Durasi** per gerakan; set, repetisi atau detik, beban kg), ubah dan hapus dari riwayat, ringkasan 7 hari (sesi, total set, hari aktif, titik 7 hari), volume = repetisi × beban. Set tersimpan mengisi cincin Olahraga.
- **Workout v1.1:** template (Latihan di rumah: Full Body 15 Menit, Core & Postur, Upper Body), sesi langsung dengan timer (waktu aktif berhenti selama istirahat, set dikonfirmasi saat jeda selesai atau dilewati, realisasi per set, ringkasan akhir, sesi terakhir bisa dilanjutkan).
- **Langkah:** langkah dan jarak dari Health Connect (fallback sensor), grafik 7 hari, Rute (toggle lacak, chip hari, detail rute). **Istirahat gerak** (v1.1): panduan 3 atau 5 menit untuk empat bagian tubuh, hitung sesi hari ini.

### F. You
Profil (nama, streak), Apps (pintasan dan daftar aplikasi dalam aplikasi), Bank Insight (favorit, tersimpan), Chat (WhatsApp, Telegram, kontak favorit via `wa.me` dan `t.me`), Pengaturan (target pilar dan air, tema, material Tinted/Solid, izin, panduan baterai Xiaomi, ekspor/impor JSON berisi `schemaVersion` dengan validasi struktur dan konfirmasi sebelum menimpa). Rapor mingguan, riwayat terperinci dan fitur launcher sistem mengikuti pembagian rilis.

## 5. Quick Action (buka aplikasi lain)

Satu konfigurasi per app: `{nama, ikon, packageName, deepLink, fallbackUrl}`.
- Urutan: `PackageManager.getLaunchIntentForPackage(packageName)` → deep link → fallback web/Play Store.
- Deklarasikan `<queries>` di manifest (Android 11+).
- Ikon diambil dari app terpasang. Daftar dapat diubah dari You > Apps.

## 6. Data Model (Room)

Pertahankan data yang masih berlaku serta skema historis. Skema aktif saat mulai V3 adalah 3. Setiap perubahan memakai migrasi eksplisit atau AutoMigration yang diuji.

- Task (+isMit, pillar: AKADEMIK, CODING, BACA, OLAHRAGA, NONE), Note (+insightId nullable unik), Tag, Attachment. Hapus MoodEntry dengan migrasi khusus.
- FocusSession (pillar, taskId?, startedAt, durationSec, source). Rekap Baca membutuhkan jumlah halaman, catat halaman melalui input sesi Baca sampai Reading Tracker tersedia. Target pilar dan air di DataStore.
- Insight statis dari aset JSON, InsightState (insightId, favorite, savedNoteId?, lastShownDate). Simpan idempoten melalui indeks unik Note.insightId.
- MealEntry, Food (jam, tag, porsi, kalori opsional), WaterLog (hari, gelas), favorit makanan; Camilan slot terpisah.
- WorkoutSession, WorkoutExercise (jenis repetisi/durasi, set, reps, durationSec, weightKg), StepsDaily, LocationPoint, QuickApp (kategori), FavoriteContact.
- Habit, HabitLog, Book dan ReadingLog masuk v1.1. Format cadangan JSON wajib mencatat schemaVersion, memvalidasi seluruh isi dan mempertahankan lampiran lokal serta pengaturan saat pemulihan.

## 7. Risiko Spesifik Xiaomi (wajib ditangani)

1. **Background tracking dibunuh HyperOS/MIUI.** Sediakan panduan di dalam app: Autostart ON, Battery saver "No restrictions", kunci app di Recents, izin lokasi "Allow all the time". Pakai foreground service dengan notifikasi permanen.
2. **Sinkronisasi Mi Fitness → Health Connect harus diverifikasi sebelum mengesahkan sumber data langkah di HP.** Jika steps tidak masuk, fallback ke `TYPE_STEP_COUNTER` dan tampilkan peringatan sumber data.
3. Rute GPS dari jam hanya ada jika sesi olahraga dimulai di jam. Rute harian utama dari GPS HP.
4. Android 13+ untuk APK sideload: sebagian izin perlu diaktifkan manual lewat "Allow restricted settings".

## 8. Fase pengerjaan V3

Urutan branch mengikuti [papan tugas](docs/tasks/INDEX.md). PR dapat bertingkat dari branch sebelumnya. Semua tugas perangkat dilakukan manual oleh pemilik.

| Urutan | Branch | Isi |
| --- | --- | --- |
| 0 | chore/spec-v3 | Integrasi spesifikasi dan papan |
| 1 | chore/remove-mood | Hapus Mood dan uji migrasi |
| 2 | feat/design-v3 | Token, font, ikon, komponen, navigasi |
| 3 | feat/task-v3 | MIT, pilar, progres, play, tab Habit kosong |
| 4 | feat/focus-pillars | Timer, pencatatan, cincin dan streak |
| 5 | feat/home-v3 | Header, insight, pintasan, Mode Fokus, Fokus Berikutnya |
| 6 | feat/jurnal-v3 | Tag, insight, tampilan jurnal |
| 7 | feat/nutrisi-v3 | Slot dan camilan, air, pilar, riwayat |
| 8 | feat/workout-v3 | Workout manual dan ringkasan |
| 9 | feat/langkah-v3 | Langkah, jarak, grafik; pemeriksaan sumber dan rute oleh pemilik |
| 10 | feat/you-v3 | Apps, Chat, Pengaturan, backup |
| 11 | chore/release | CI APK signed, uji pengingat oleh pemilik |

v1.1: Habit, Reading Tracker, templat TIL, rapor mingguan, riwayat fokus dan streak lengkap, workout template/sesi langsung/rest timer, istirahat gerak. Bank Insight dasar termasuk v1.0 karena Home memiliki tautan ke sana. v1.2: launcher sistem dan Mode Fokus sistem setelah spike perangkat, material kaca setelah spike. Backlog lama dibekukan.

## 9. Ketentuan Rilis

- Keystore penandatanganan disimpan di luar repo; kredensial lewat GitHub Secrets. **Keystore tidak boleh hilang atau berubah**, karena update tidak bisa menimpa versi lama.
- Backup wajib ada karena data hanya di HP.

## 10. Aturan kerja Builder

- Builder merancang dan mengimplementasikan berurutan. Maksimal tiga PR terbuka sekaligus. Berhenti saat mencapai batas tersebut atau semua tugas tersisa terblokir.
- Satu fitur = satu branch = satu PR ke main. Branch bertingkat dari branch fitur sebelumnya diizinkan; deskripsi PR menyatakan "merge PR #N lebih dulu". Hanya pemilik yang review dan merge. Dilarang commit/push main, merge PR, force-push, menulis ulang history, dan menghapus branch. Ikuti [alur Git](docs/EXECUTOR.md).
- Builder hanya boleh memakai `emulator-5554` dan tidak pernah menyentuh HP fisik. Semua [DEVICE-ONLY] dilakukan pemilik dan berstatus needs-device-check. Build debug memakai ID `com.personallife.app.debug`. T-001 menahan pengesahan Health Connect, T-002 menahan Rute, T-005 menahan launcher. Gerbang perangkat tidak menahan fitur independen.
- Satu commit per tugas dengan subjek `T-0XX: <judul>`. Build dan unit test setelah tiap tugas. Setelah tiap fitur, jalankan verify.ps1 untuk flow fitur dan 00_smoke; Maestro cukup 3–6 langkah kritis di luar setup. Flow lama yang sengaja berubah hanya di commit terpisah berawalan `test:` dengan alasan di PR. Jangan melemahkan tes, memakai @Ignore atau Thread.sleep. Gunakan extendedWaitUntil/idling bila perlu.
- UI mengikuti HTML final di docs/design. ID `data-testid` dipakai apa adanya pada kontrol yang masuk lingkup. Material 3, thumb-friendly, empty state. Warna, font dan ukuran berasal dari core/designsystem. Jangan menambah fitur di luar spesifikasi. Tidak ada jaringan selain tile peta, analytics atau akun.
- Jika keputusan produk belum tersedia atau error sama gagal tiga kali, catat di docs/BLOCKERS.md dan lanjutkan tugas independen. Tiap PR memuat ringkasan, tugas, verifikasi, perubahan flow/test, dependensi baru, keputusan Builder, area rawan bug dan [DEVICE-ONLY].
- Backlog lama dibekukan. Jangan mengimplementasikan v1.1/v1.2 sebelum v1.0 disetujui.

### Konvensi kode

- Paket dasar `com.personallife.app`. Taruh UI di `feature/<fitur>`, data di `core/data/<fitur>`, komponen visual di `core/designsystem`, navigasi dan ID uji di `core/ui`.
- Gunakan `PascalCase` untuk kelas dan composable, `camelCase` untuk properti dan fungsi biasa. Ikuti pola `AppViewModel`, `AppUiState`, `AppEvent`. ViewModel mendapat interface repository lewat konstruktor Hilt. Composable membaca state dengan `collectAsStateWithLifecycle()` dan mengirim event, tanpa akses langsung ke DAO.

```kotlin
// core/ui/AppViewModel.kt
val state = settings.theme.map(::AppUiState)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())
```

- Ambil ID Maestro dari `TestTags.kt`, dengan format `fitur_elemen`. Pasang pada elemen interaktif, jangan gunakan teks pribadi sebagai ID.
- Simpan dan uji setiap migrasi. Jangan ubah skema historis atau memakai migrasi destruktif. Lihat [keputusan teknis](docs/INDEX.md).
- Builder mengikuti [panduan](docs/EXECUTOR.md) dan [papan tugas](docs/tasks/INDEX.md). Prioritaskan Compose/Android bawaan. Bila perlu dependensi baru, patok versi di `gradle/libs.versions.toml` dan jelaskan di PR.

Contoh Task memakai satu ViewModel dari host navigasi untuk Home dan Task. UI mengirim event, lalu Room mengalirkan hasil ke kedua layar.

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
viewModel.onEvent(TaskEvent.Toggle(task.id, !task.completed))
```

## 11. Backlog lama (DIBEKUKAN)

Daftar historis ini dipertahankan untuk referensi. Jadwal rilis mengikuti bagian 8 V3. Fitur lain dibekukan sampai pemilik memprioritaskan ulang. Navigasi tetap lima tab.

### Persiapan murah yang BOLEH masuk v1.0
- `MainActivity` menangani `onNewIntent` dan bisa mereset ke tab Home.
- Database Room memakai versi dan migrasi eksplisit sejak versi 1.
- Struktur paket per fitur (`feature/...`), sehingga fitur baru tinggal menambah paket.

### v1.1: Utilitas Cepat
| Fitur | Lokasi | Catatan teknis |
|---|---|---|
| **Quick Notes** | Widget Glance + Quick Settings Tile; catatan tersimpan sebagai `Note` yang sudah ada (tag "Quick") | Tile harus ditambahkan manual oleh pengguna ke panel. Tile membuka activity mini yang langsung fokus ke kolom ketik. |
| **Habit & Streak** | Sub-tab di Task (Task \| Habit) | Maksimal 5 habit aktif. Heatmap bergaya contribution graph, digambar dengan Canvas. Entity: `Habit`, `HabitLog(date, habitId)`. |
| **Rest timer** | Di dalam Workout (bukan fitur terpisah) | Pakai `AlarmManager` untuk bunyi saat waktu habis + notifikasi ongoing dengan chronometer. **Bukan foreground service** (lebih mudah dimatikan HyperOS dan sudah ada satu untuk tracking rute). |
| **Inbox Link "Nanti Dibaca"** | Sub-bagian di Jurnal (tab Link) | Terdaftar sebagai target Share (`ACTION_SEND` text/plain). Simpan URL + teks bagikan + kategori + status baca di entity `SavedLink`. Tanpa mengambil judul dari internet (tetap offline); judul bisa diedit manual. |

### v1.2: Hobi & Catatan Pribadi
| Fitur | Lokasi | Catatan teknis |
|---|---|---|
| **Pinjaman** | You > Pinjaman | Entity `Loan(person, item/amount, type: barang atau uang, date, returned)`. Tombol pengingat membuka `wa.me/<nomor>` dengan teks terisi. Hanya catatan, bukan pelacakan saldo. |
| **Koleksi** (buku, film, game) | You > Koleksi | Satu entity `CollectionItem(type, title, status: wishlist, berjalan, selesai, note, rating?)`. Input manual, tanpa API cover (offline). |
| **Perawatan Kendaraan** | You > Kendaraan | Entity `Vehicle(nama, plat)`, `ServiceLog(vehicleId, tanggal, odometer, jenis, biaya, catatan, nextDueKm?, nextDueDate?)`, `VehicleReminder` untuk servis berikutnya dan pajak STNK. Pengingat memakai infrastruktur reminder Task (AlarmManager). Input manual. |

### v1.3: Launcher Mode ("launcher-lite")
Aplikasi bisa dipasang sebagai launcher default, dengan Home dashboard sebagai layar utama.
- Intent filter `MAIN` + `HOME` + `DEFAULT` pada activity utama.
- **App drawer**: semua aplikasi terpasang (via `LauncherApps`), dengan pencarian. Izin `QUERY_ALL_PACKAGES` diperbolehkan karena APK tidak lewat Play Store.
- Daftar aplikasi diperbarui saat ada install/uninstall/update paket.
- Tombol Home selalu kembali ke tab Home; Back tidak menutup launcher.
- Menu tekan lama pada ikon (info aplikasi, uninstal, shortcut app).
- Pengaturan: tampilan wallpaper tembus pandang, tombol "kembali ke launcher bawaan" yang mudah ditemukan.
- **Di luar cakupan**: hosting widget aplikasi lain (`AppWidgetHost`), folder ikon, icon pack, badge notifikasi.

### v1.4: Dokumen & Scan (offline)
Satu modul "Dokumen" (You > Dokumen) dengan dua kemampuan yang berbagi alur foto:
- **Foto jadi PDF**: ambil/pilih foto, urutkan halaman, simpan PDF via `PdfDocument` + `Canvas`; lihat hasil via `PdfRenderer`. Potong/luruskan tepi dokumen adalah bagian tersulit; evaluasi ML Kit Document Scanner (on-device, tetapi butuh Google Play services dan mengunduh modul saat pemakaian pertama) atau cukup crop manual.
- **OCR offline**: ML Kit Text Recognition (varian model terbundel agar tidak perlu unduhan; menambah ukuran APK). Hasil teks bisa disimpan sebagai catatan Jurnal dan dicari.
- **Privasi wajib**: berkas disimpan di penyimpanan privat aplikasi, bukan galeri. Tambahkan kunci biometrik/PIN untuk membuka modul ini sebelum memindai KTP/ijazah. Putuskan kebijakan backup: berkas dokumen TIDAK ikut ekspor JSON default (hanya metadata), kecuali dipilih eksplisit.

### v1.5: Opsional / Bersyarat
| Fitur | Syarat | Catatan teknis |
|---|---|---|
| **Alat teks (`PROCESS_TEXT`)** | Tidak ada | Aksi di menu seleksi teks aplikasi lain. Prioritaskan **"Simpan ke Jurnal"** (paling berguna); tambahan: bersihkan tautan dari parameter pelacak, hitung kata. Mengembalikan teks hasil hanya jika sumbernya editable. |
| **Timer bertahap + aba-aba suara** | Rest timer v1.1 sudah stabil | Memakai ulang mesin timer (AlarmManager). `TextToSpeech` butuh mesin TTS dan suara Indonesia terpasang di HP (uji di Xiaomi); membacakan saat layar mati kemungkinan butuh foreground service pendek. |
| **Mode fokus otomatis berbasis lokasi** | **Hanya jika T-002 (lokasi latar belakang Xiaomi) lulus** | Geofencing + akses Do Not Disturb. Geofence dikenal tidak andal di HyperOS (hilang saat reboot atau saat izin/baterai berubah). Alternatif murah: tombol fokus manual di widget/Quick Settings Tile. |

### Tidak direncanakan
- **Local File Drop (server Ktor di jaringan lokal)**: menambah permukaan keamanan (port terbuka di Wi-Fi), melanggar prinsip "tanpa jaringan", dan Xiaomi sudah punya Mi Share/Quick Share. Evaluasi ulang hanya bila ada kebutuhan nyata.

### Backlog yang ditunda tanpa jadwal
- **Flashcard spaced repetition**: cakupannya hampir satu aplikasi sendiri; kemungkinan menjadi proyek terpisah.

### Spike launcher (bagian dari Fase 0)
Tujuan: menjawab apakah launcher pihak ketiga layak di HP Xiaomi ini **sebelum** v1.3 direncanakan.
1. Buat activity kosong dengan intent filter HOME di build debug (boleh di branch terpisah).
2. Pasang sebagai launcher default di HP Xiaomi (Pengaturan > Aplikasi default > Aplikasi layar utama).
3. Pemilik menguji: gestur navigasi layar penuh (Home, Recents, Back) apakah tetap berfungsi, atau dipaksa kembali ke 3 tombol; transisi dari/ke aplikasi lain; apakah aplikasi bertahan saat HP idle.
4. Catat hasilnya di `docs/SPIKE_LAUNCHER.md` dengan versi HyperOS/MIUI. Hasil ini menentukan apakah v1.3 dilanjutkan, diubah, atau dibatalkan.
5. Spike ini **tidak** menambah fitur ke v1.0 dan tidak boleh mengubah perilaku build release. Kembalikan launcher default sebelum lanjut.
6. Verifikasi spike bersifat `[DEVICE-ONLY]`: emulator tidak mewakili gestur HyperOS.
