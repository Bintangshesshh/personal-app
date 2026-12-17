# AGENTS.md: Personal Life App (Android)

> Baca file ini di awal setiap sesi. Struktur dan perilaku mengikuti spesifikasi ini. Sumber visual resmi ada di [docs/design](docs/design/), termasuk prototipe, pustaka komponen dan token CSS. Baca [audit desain](docs/BLOCKERS.md) sebelum mengubah UI.

## 1. Ringkasan

Aplikasi personal untuk satu pengguna (pemilik), **Android only**, **offline-first**, tanpa backend dan tanpa akun. Data disimpan lokal di HP. Dirilis sebagai APK bertanda tangan lewat GitHub Release saat push tag.

**Perangkat target:** HP Xiaomi (HyperOS/MIUI) dan jam tangan Xiaomi via aplikasi Mi Fitness.

**Di luar cakupan:** fitur keuangan/wallet (sengaja dihapus), iOS, akun/login, analytics, backend.

## 2. Tech Stack

| Kebutuhan | Teknologi |
|---|---|
| Bahasa & UI | Kotlin + Jetpack Compose + Material 3 (komponen kustom bergaya Apple) |
| Arsitektur | MVVM, single-activity, Navigation Compose, Hilt |
| Database | Room (SQLite) |
| Settings | DataStore |
| Steps/jarak | Health Connect (fallback sensor langkah HP) |
| Tracking rute | Foreground Service + Fused Location Provider |
| Peta | MapLibre/OSM (tampilan online, data lokasi tersimpan offline) |
| Reminder | AlarmManager / WorkManager |
| Backup | Export/import JSON (otomatis ke folder pilihan) |
| CI/CD | GitHub Actions: build APK signed saat push tag `v*` |

Minimum SDK: 28. Font: Inter. Ikon: Material Symbols Rounded (menyerupai SF Symbols).

## 3. Navigasi

Bottom nav, lima tab, urutan tetap: **Home, Jurnal, Task, Fitness, You**.

## 4. Spesifikasi per Menu

### HOME (dashboard)
Urutan dari atas ke bawah:
1. **Map card**: tinggi ±25% layar, lokasi saat ini, non-interaktif saat scroll. Tap membuka peta/rute di Fitness.
2. **Quick Actions**: baris ikon horizontal (isi dari You > Apps).
3. **Row dua card sejajar**: Kalori (progress ring, tap ke Fitness > Nutrisi) dan Langkah (progress ring, tap ke Fitness > Aktivitas).
4. **Task card**: 3 task terdekat (urut deadline, lalu waktu).
   - Checkbox selesai langsung dari card.
   - Merah jika overdue atau hari ini.
   - **Inline quick add** di card yang sama (input teks + chip Hari ini/Besok/Pilih tanggal); card mengembang, tidak pindah halaman.
   - Empty state: "Tidak ada tugas 🎉" dengan field tambah tetap ada.
   - "Lihat semua" menuju halaman Task; tap item menuju detail.

Aturan UX: satu card = satu tujuan navigasi.

### JURNAL (gaya Notes HP)
List catatan (pin di atas, terbaru dulu), search, folder/tag, editor rich text (heading, checklist, bold), lampiran foto, autosave, mood tracker opsional (1 tap per hari), FAB catatan baru.

### TASK
Tab Hari ini | Mendatang | Selesai. Filter kategori dan prioritas. Detail: judul, deadline, prioritas, catatan, repeat. Reminder via notifikasi. Form tambah versi lengkap.

### FITNESS
Tiga sub-bagian (segmented control atas):

**a. Aktivitas**
- Steps dan jarak harian dari Health Connect (sumber: Mi Fitness).
- Grafik mingguan.
- **Tracking rute**: titik GPS di background, digambar sebagai garis rute per hari; riwayat 7 hari. Toggle on/off dan interval sampling bisa diatur.
- Tampilkan sumber data dan status sinkron.

**b. Nutrisi (input manual)**
- Slot per hari: **Pagi, Siang, Sore**, masing-masing punya **jam sendiri**, daftar makanan, **kalori opsional**.
- Tombol **"Tidak makan"** selalu tersedia di tiap slot.
- Total kalori harian dipakai card Home. Target kalori diatur di You > Pengaturan.

**c. Workout (input manual)**
- Per sesi: tanggal/jam, daftar gerakan, tiap gerakan punya set × repetisi (beban opsional).
- Riwayat sesi.

### YOU
```
YOU
├── Chat       : shortcut WhatsApp & Telegram + kontak favorit
│                (wa.me/<nomor>, t.me/<username>); tidak membaca isi chat
├── Apps       : grid Quick Action (YouTube, game, dll), tambah/hapus/urutkan
└── Pengaturan : profil & target (kalori, steps), tema, izin,
                 panduan battery optimization, backup/restore
```

## 5. Quick Action (buka aplikasi lain)

Satu konfigurasi per app: `{nama, ikon, packageName, deepLink, fallbackUrl}`.
- Urutan: `PackageManager.getLaunchIntentForPackage(packageName)` → deep link → fallback web/Play Store.
- Deklarasikan `<queries>` di manifest (Android 11+).
- Ikon diambil dari app terpasang. Daftar dapat diubah dari You > Apps.

## 6. Data Model (Room), gambaran awal

`Task`, `Note`, `Folder/Tag`, `MoodEntry`, `MealEntry(date, slot, time, description, calories, skipped)`, `WorkoutSession`, `WorkoutExercise(sets, reps, weight)`, `LocationPoint(timestamp, lat, lng, accuracy)`, `QuickApp`, `FavoriteContact`, `StepsDaily` (cache Health Connect). Settings di DataStore.

Entity backlog (v1.1 sampai v1.5) **belum dibuat di v1.0**; lihat bagian 11. Database wajib punya skema migrasi sejak awal agar penambahan nanti tidak menghapus data.

## 7. Risiko Spesifik Xiaomi (wajib ditangani)

1. **Background tracking dibunuh HyperOS/MIUI.** Sediakan panduan di dalam app: Autostart ON, Battery saver "No restrictions", kunci app di Recents, izin lokasi "Allow all the time". Pakai foreground service dengan notifikasi permanen.
2. **Sinkronisasi Mi Fitness → Health Connect harus diverifikasi sebelum membangun fitur langkah Fase 5.** Jika steps tidak masuk, fallback ke `TYPE_STEP_COUNTER` dan tampilkan peringatan sumber data.
3. Rute GPS dari jam hanya ada jika sesi olahraga dimulai di jam. Rute harian utama dari GPS HP.
4. Android 13+ untuk APK sideload: sebagian izin perlu diaktifkan manual lewat "Allow restricted settings".

## 8. Fase Pengerjaan

| Fase | Isi | Selesai jika |
|---|---|---|
| 0 | Spike: cek Mi Fitness ↔ Health Connect, uji foreground location di HP Xiaomi, **dan spike launcher** (lihat bagian 11) | Steps dari jam terbaca di app uji; hasil uji gestur launcher tercatat |
| 1 | Setup project, tema (ikuti design tokens), bottom nav 5 tab, Room, Hilt, CI build APK | APK terpasang dan navigasi jalan |
| 2 | Task (CRUD, reminder) + task card Home + inline add | Tambah dari Home muncul di halaman Task |
| 3 | Jurnal | Catatan tersimpan, search, autosave |
| 4 | Fitness: Nutrisi dan Workout (manual) + card kalori Home | Total kalori tampil di Home |
| 5 | Fitness: Steps/jarak Health Connect + grafik mingguan | Angka cocok dengan Mi Fitness |
| 6 | Tracking rute + map card Home + riwayat 7 hari | Rute hari ini tergambar |
| 7 | You: Apps, Chat, Pengaturan | Semua shortcut membuka app tujuan |
| 8 | Backup/restore JSON, polishing, dark mode, release workflow | Tag `v1.0.0` menghasilkan APK di GitHub Release |

## 9. Ketentuan Rilis

- Keystore penandatanganan disimpan di luar repo; kredensial lewat GitHub Secrets. **Keystore tidak boleh hilang atau berubah**, karena update tidak bisa menimpa versi lama.
- Backup wajib ada karena data hanya di HP.

## 10. Aturan Kerja Agent

- Kerjakan berurutan per fase dan **berhenti di akhir tiap fase** untuk konfirmasi.
- Mulai dari **Fase 0**; jangan lanjut ke Fase 5 sebelum sumber steps terverifikasi.
- **Gerbang perangkat Fase 0 (tugas [DEVICE-ONLY]) hanya menahan Fase 5 (steps), Fase 6 (rute), dan spike/launcher.** Fase 2, 3, 4, dan 7 tidak bergantung padanya dan boleh berjalan di emulator. Tugas yang hanya butuh emulator tidak boleh punya dependensi ke tugas [DEVICE-ONLY].
- UI mengikuti ekspor Open Design di `docs/design/`. Bila ada perbedaan, catat di `docs/BLOCKERS.md` dan minta keputusan pemilik.
- Material 3, thumb-friendly, empty state di semua list.
- Tidak ada permintaan jaringan selain tile peta; tidak ada analytics atau akun.
- Jangan menambah fitur di luar spec ini tanpa persetujuan.
- **Backlog (bagian 11) tidak boleh diimplementasikan sebelum v1.0 selesai dan disetujui.** Satu-satunya pengecualian: spike launcher di Fase 0 dan persiapan struktur yang disebut di bagian 11.
- Setiap akhir fase: ringkas apa yang selesai, cara mengujinya di HP, dan masalah yang ditemukan.

- Tahap 1 di main dipertahankan. Mulai Tahap 2, gunakan branch per fitur dari main terbaru dan PR ke main. Hanya pemilik yang review dan merge. Ikuti [alur Git](docs/EXECUTOR.md).
- Executor hanya boleh memakai `emulator-5554`. Semua pengujian HP fisik bertanda [DEVICE-ONLY] dan dilakukan manual oleh pemilik. Build debug memakai ID `com.personallife.app.debug`.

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
- Executor mengikuti [panduan](docs/EXECUTOR.md) dan [papan tugas](docs/tasks/INDEX.md). Versi di `gradle/libs.versions.toml` hanya diubah oleh Architect.

Contoh Task memakai satu ViewModel dari host navigasi untuk Home dan Task. UI mengirim event, lalu Room mengalirkan hasil ke kedua layar.

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
viewModel.onEvent(TaskEvent.Toggle(task.id, !task.completed))
```

## 11. Backlog Pasca-v1.0 (JANGAN dikerjakan sebelum v1.0 disetujui)

Ditulis sekarang hanya agar struktur v1.0 (paket per fitur, migrasi Room, navigasi) tidak perlu dibongkar nanti. Navigasi tetap **5 tab**; fitur baru masuk ke tab yang sudah ada.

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
