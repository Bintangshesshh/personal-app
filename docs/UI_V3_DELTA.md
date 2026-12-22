# UI V3 DELTA: perubahan spesifikasi akibat desain final

> Taruh di `docs/UI_V3_DELTA.md`. Salin desain final ke `docs/design/personal-life-v3.html` (dari `personal-life-v3_2732ec.html`) dan commit. Dokumen ini **menggantikan** bagian yang bertentangan di `AGENTS.md` (bagian 4, 6, 8, 11). Builder wajib menggabungkannya ke `AGENTS.md` tanpa menghapus tambahan yang sudah ada (konvensi kode, aturan git, aturan perangkat).

## 0. Sumber kebenaran

- **Tampilan dan perilaku:** `docs/design/personal-life-v3.html`. Buka halaman "Catatan Desain" untuk aturan perilaku (streak, pilar, nutrisi, dll). Gunakan tombol 1 sampai 5 dan menu "Kondisi layar" di prototype untuk melihat state.
- **Batas platform dan keamanan:** `AGENTS.md` (Android only, offline, emulator-5554 saja, tanpa menyentuh HP fisik, tanpa push ke main).
- Bila desain dan spesifikasi lama bertentangan, **desain menang** untuk UI dan perilaku. Bila desain menyentuh API Android yang belum terverifikasi (Health Connect, launcher, background location), ikuti jalur aman di bagian 6.
- ID di desain (`data-testid`) dipakai **apa adanya sebagai `testTag` Compose** untuk elemen yang masuk lingkup (prefiks: `tab_`, `home_`, `task_`, `journal_`, `jtag_`, `reading_`, `daily_`, `weekly_`, `fitness_`, `nutrition_`, `water_`, `workout_`, `rest_`, `you_`, `qdate_`, `bar_`, `chart_`, `reportday_`). Elemen daftar dinamis mengikuti pola yang sama (`journal_row_<id>`).

## 1. Pergeseran produk

Prototype final berjudul "Student Growth Launcher": aplikasi belajar harian dengan empat pilar (Akademik, Coding, Baca, Olahraga), insight harian, streak, dan Mode Fokus. Nama tampil default tetap **Personal Life** dan package tetap `com.personallife.app` sampai pemilik memutuskan lain (package bersifat permanen setelah aplikasi dipasang). Nama pengguna default "Nara", dapat diubah di You.

## 2. Dihapus atau diganti dari spesifikasi lama

| Lama | Sekarang |
|---|---|
| Home: Map card, kartu Kalori dan Langkah | **Dihapus.** Home diganti total (bagian 4A). Langkah dan Rute pindah ke Fitness > Langkah. |
| Task card Home "3 terdekat" | Diganti "Fokus Berikutnya" (MIT dulu, lalu jam tenggat) |
| Fitness: Aktivitas, Nutrisi, Workout | Urutan baru **Workout, Nutrisi, Langkah**; "Aktivitas" diganti nama "Langkah" |
| Nutrisi: 3 slot + kalori utama | Pagi, Siang, Sore + Camilan terpisah, air, pilar otomatis. **Kalori hanya opsional** (di Detail) |
| Mood harian | **Dihapus total** (UI, kode, entity dengan migrasi, test, flow) |
| Jurnal: tag Pribadi/Ide/Kerja | Tag awal baru: Akademik, Coding, Baca, Insight (tag buatan sendiri tetap didukung) |
| Pengaturan: target kalori | Target pilar (menit Akademik, menit Coding, halaman Baca, set Olahraga), target gelas air; kalori opsional |
| Launcher mode di backlog v1.3 | Sebagian masuk desain (App Drawer, Mode Fokus). Lihat bagian 6 |

## 3. Dampak ke kode yang sudah ada (Task dan Jurnal sudah di-merge)

- **Task:** tambah `isMit` (bintang) dan `pillar` (AKADEMIK, CODING, BACA, OLAHRAGA, NONE) via migrasi Room. Baris tugas menampilkan bintang MIT dan tombol play (mulai timer fokus). Kartu progres satu baris tetap: label konteks, persentase, bar, **mengikuti tab aktif** (Hari ini, Mendatang, Selesai/"Semua") dan **hanya menghitung tugas bertenggat**. Tab atas baru: **Tugas | Habit**. Chip tanggal cepat (`qdate_0..2`) tetap.
- **Task card inline di Home** pindah menjadi bagian "Fokus Berikutnya"; perilaku tambah cepat tetap sama.
- **Jurnal:** tag baru (seed untuk instalasi baru), kartu Reading Tracker di atas daftar, penanda sumber insight (`insightId`), editor mendukung blok templat atau editor bebas. Foto, sematan, pencarian, autosave yang sudah ada **tidak diubah**.
- **Design system:** perbarui token sesuai halaman Design Tokens di desain (palet warm pop minimal, rona per seksi, tab bar pil melayang dengan penanda tab berwarna rona seksi, Inter + Material Symbols Rounded dibundel). **Material awal = Tinted/Solid** (tanpa blur) di v1.0; mode Jernih dan Default menunggu spike kaca.
- **Flow Maestro yang ada** untuk Home dan Fitness harus diperbarui sesuai UI baru. Itu perubahan sengaja; catat di deskripsi PR dengan alasan.
- **Tugas Fase 4 lama** (Nutrisi 3 slot, Workout set × repetisi lama) **dibatalkan dan diganti** oleh bagian 4D dan 4E.

## 4. Perilaku per layar (ringkasan aturan dari Catatan Desain)

### A. Home
- Header: "Halo, <nama>", tanggal, avatar, **lencana streak** (ketuk: riwayat 30 hari + rekor).
- **Daily Insight:** 40 insight bawaan (aset JSON), berganti saat tanggal lokal berubah, bisa digeser atau panah (mis. 9/40). Bintang = favorit. Ikon penanda = simpan ke Jurnal sebagai catatan (indeks unik pada `insightId`, simpan dua kali tidak menggandakan). "Jadikan tugas" menyalin aksi ("Coba hari ini") menjadi tugas hari ini. Tautan "Bank Insight".
- **Progres hari ini:** empat cincin: Akademik (menit, target awal 60), Coding (menit, 60), Baca (**halaman**, 15), Olahraga (set tersimpan, 10). Tautan "Riwayat".
- **Pintasan:** chip kategori (Semua, Belajar, Komunikasi, Utilitas, Hiburan), strip aplikasi, tombol tambah, dan **Mode Fokus** (saklar). Mode Fokus aktif: membuka pintasan kategori Hiburan meminta konfirmasi (Batal / Tetap Buka). Di v1.0 hanya berlaku pada pintasan di dalam aplikasi.
- **Fokus Berikutnya:** maksimal 3 tugas aktif hari ini; bintang MIT didahulukan, lalu jam tenggat; centang, play (timer fokus), "Semua" ke Task, tambah cepat inline.

### B. Timer fokus dan pilar
- Timer, stopwatch, dan input manual memakai satu formulir. Dicatat sebagai `FocusSession(pillar, taskId?, startedAt, durationSec, source)`; yang dicatat adalah detik yang benar-benar berjalan, disimpan saat pengguna memilih **Selesai & Catat**. Gunakan `SystemClock.elapsedRealtime` untuk durasi dan simpan `startedAt` agar sesi bertahan saat aplikasi di-background atau proses dimatikan.
- Cincin Akademik dan Coding memakai menit fokus. Baca: menit masuk riwayat dan Reading Tracker, **halaman** mengisi cincin dan grafik. Olahraga: jumlah set tersimpan hari itu.
- **Streak:** hari berurutan yang memenuhi minimal satu target pilar **atau** satu habit tercentang. Streak kemarin bertahan sampai hari ini berakhir. Hari baru mengikuti jam perangkat.

### C. Task, Habit, Jurnal
- **Habit** (maksimal sekitar 5 aktif): kartu per habit dengan strip 7 hari, tombol Mulai (timer pilar terkait), lencana streak per habit. Habit selesai otomatis saat ambang tercapai (mis. Coding 30 menit, yang boleh berbeda dari target pilar 60 menit). Kartu atas: "Habit hari ini x/y" + streak.
- **Reading Tracker:** buku aktif, halaman x/y, bar, "Mulai Fokus Baca", "Update halaman", "Kelola" (daftar buku), log halaman dan menit.
- **Jurnal:** insight tersimpan dikenali lewat `insightId`; tindak lanjut TIL (templat) dapat dijadikan tugas.

### D. Fitness: Nutrisi (v1.0)
- Slot **Pagi, Siang, Sore** dihitung tercatat bila berisi makanan atau ditandai **Tidak makan** (dapat diurungkan, tidak mengisi pilar). **Camilan** dicatat terpisah, tetap berkontribusi ke pilar, dan tampil sebagai item di daftar.
- Jam bawaan per slot: Pagi 07.30, Siang 12.15, Sore 18.30; jam tiap makanan ditampilkan berlabel.
- Sheet tambah makanan: "Cepat tambah" (Favorit + Kemarin; sekali ketuk tercatat dengan Urungkan), Nama (+bintang favorit) dan Jam, toggle tag **Protein, Sayur/Buah, Manis/Gorengan** yang disarankan otomatis dari kata kunci nama makanan dan bisa diubah (ikut tersimpan ke favorit); Porsi dan perkiraan kalori opsional di "Detail".
- **Air:** 8 gelas (1 gelas = 250 ml), ketuk gelas untuk mengisi, ketuk gelas terakhir terisi untuk mengurangi. Target dapat diubah.
- **Empat pilar otomatis** (tidak bisa dicentang manual): Air cukup (gelas mencapai target), Ada protein, Ada sayur/buah, Minim gula (butuh minimal satu catatan makanan tanpa tag Manis/Gorengan). Ketuk chip pilar untuk melihat sumbernya; ketuk hari di grafik 7 hari untuk melihat catatannya.
- Tombol bawah memilih slot kosong terakhir yang sudah memasuki jam target, atau slot kosong terdekat berikutnya; bila semua terisi menjadi "+ Camilan".

### E. Fitness: Workout dan Langkah
- **Workout v1.0:** catat latihan yang sudah selesai (tanggal/jam, gerakan; tipe **Repetisi** atau **Durasi** per gerakan; set, repetisi atau detik, beban kg), ubah dan hapus dari riwayat, ringkasan 7 hari (sesi, total set, hari aktif, titik 7 hari), volume = repetisi × beban. Set tersimpan mengisi cincin Olahraga.
- **Workout v1.1:** template (Latihan di rumah: Full Body 15 Menit, Core & Postur, Upper Body), sesi langsung dengan timer (waktu aktif berhenti selama istirahat, set dikonfirmasi saat jeda selesai atau dilewati, realisasi per set, ringkasan akhir, sesi terakhir bisa dilanjutkan).
- **Langkah:** langkah dan jarak dari Health Connect (fallback sensor), grafik 7 hari, Rute (toggle lacak, chip hari, detail rute). **Istirahat gerak** (v1.1): panduan 3 atau 5 menit untuk empat bagian tubuh, hitung sesi hari ini.

### F. You
Profil (nama, streak) > **Rapor mingguan** (menit fokus, halaman, sesi latihan, streak terlama; grafik 7 hari per pilar, ketuk hari) > Riwayat fokus > Semua Aplikasi (App Drawer) > Bank Insight (favorit, tersimpan) > Chat (WhatsApp, Telegram, kontak favorit via `wa.me` dan `t.me`) > Pengaturan (target pilar dan air, tema, material, izin, panduan baterai Xiaomi, **ekspor/impor JSON** dengan validasi struktur dan konfirmasi sebelum menimpa).

## 5. Entity tambahan (migrasi Room, mulai dari skema sekarang)

`Task` (+`isMit`, `pillar`), `FocusSession`, `Insight` (aset statis) + `InsightState(insightId, favorite, savedNoteId?, lastShownDate)` dengan **indeks unik** `savedNoteId/insightId` pada catatan, `Habit`, `HabitLog(habitId, date)`, `Book`, `ReadingLog(bookId, pages, minutes, date)`, `MealEntry` (+`tags`, `isSnack`, `skipped`), `WaterLog(date, glasses)`, `WorkoutSession`/`WorkoutExercise` (+`type`, `durationSec`, `weightKg`), `PillarTarget` dan pengaturan di DataStore. **Hapus** `MoodEntry` dengan migrasi. Skema ekspor JSON memiliki `schemaVersion`.

## 6. Pembagian rilis (usulan; pemilik boleh mengubah)

| Rilis | Isi |
|---|---|
| **v1.0** | Design system v3 (Tinted/Solid), Home baru (header+streak, Daily Insight, Progres hari ini, Pintasan + Mode Fokus dalam aplikasi, Fokus Berikutnya), Task (+MIT, progres kontekstual, play), timer fokus + pilar + streak, Jurnal (tag baru, foto, sematan), Fitness: Workout manual + riwayat + ringkasan, Nutrisi baru, Langkah + Rute (setelah uji perangkat), You: Apps, Chat, Pengaturan, ekspor/impor JSON, hapus Mood |
| **v1.1** | Habit, Reading Tracker + log halaman, Rapor mingguan + Riwayat fokus + riwayat streak 30 hari, Bank Insight (favorit, simpan ke Jurnal, jadikan tugas) bila belum masuk v1.0, templat TIL, Workout template + sesi langsung + timer istirahat, Istirahat gerak |
| **v1.2** | Launcher mode (HOME, App Drawer dengan jeda 5 detik, Mode Fokus berlaku sistem-wide) **hanya bila spike launcher di Xiaomi lulus**; material kaca (Jernih/Default) setelah spike kaca |
| Backlog lama | Quick Notes, Pinjaman, Koleksi, Kendaraan, Dokumen/Scan, dll. dibekukan sampai pemilik memprioritaskan ulang |

Gerbang perangkat tetap berlaku: Langkah (steps) dan Rute menunggu hasil T-001 dan T-002; launcher menunggu spike. Tugas yang bergantung padanya ditandai `[DEVICE-ONLY]` dan tidak menahan fitur lain.

## 7. Keputusan pemilik yang masih terbuka (default dipakai bila tidak dijawab)

1. Nama tampil aplikasi: default **Personal Life** (package tidak berubah).
2. Pembagian rilis bagian 6: default seperti tabel.
3. Backlog lama: default **dibekukan**.
