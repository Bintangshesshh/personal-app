# Papan tugas Builder V3

Satu branch dan PR per fitur, bertingkat sesuai dependensi. Maksimal tiga PR terbuka. Status `done` memerlukan bukti PR MERGED, `in-review` berarti PR terbuka. `needs-device-check` ditangani pemilik. Verifikasi dan aturan Git ada di [AGENTS](../../AGENTS.md) dan [panduan Builder](../EXECUTOR.md).

## Riwayat V1

PR #1–#4 sudah MERGED. T-019 selesai secara historis dan digantikan oleh T-029. T-003/T-004 tetap dipensiunkan; pemeriksaannya masuk verify.ps1. T-023–T-027 dibatalkan karena spesifikasi V3 menggantikannya. Kontrak dan flow lama disimpan sebagai riwayat sampai fitur terkait sengaja mengganti UI.

| ID | Judul | Fitur | Branch | Dependensi | Status | Flag |
| --- | --- | --- | --- | --- | --- | --- |
| [T-001](T-001.md) | Mi Fitness dan sensor HP | cek-mi-fitness | `chore/cek-mi-fitness` | APK probe | needs-device-check | [DEVICE-ONLY] |
| [T-002](T-002.md) | Lokasi saat layar mati | cek-lokasi | `chore/cek-lokasi` | APK probe | needs-device-check | [DEVICE-ONLY] |
| [T-005](T-005.md) | Gestur launcher dan pemulihan | spike-launcher | `chore/spike-launcher` | APK spike terpisah | needs-device-check | [DEVICE-ONLY] |
| [T-006](T-006.md) | Pisahkan debug dan batasi verifikasi | design-system | `feat/design-system` | none | done | — |
| [T-007](T-007.md) | Terapkan alur PR dan hook | design-system | `feat/design-system` | T-006 | done | — |
| [T-008](T-008.md) | Susun papan dan panduan Xiaomi | design-system | `feat/design-system` | T-007 | done | — |
| [T-009](T-009.md) | Lengkapi delapan komponen | design-system | `feat/design-system` | T-008 | done | — |
| [T-010](T-010.md) | Uji galeri dua tema | design-system | `feat/design-system` | T-009 | done | — |
| [T-011](T-011.md) | Hubungkan kontrak data Room dan model UI v1 | task | `feat/task` | T-010 | done | — |
| [T-012](T-012.md) | Sediakan probe Xiaomi khusus debug | task | `feat/task` | T-011 | done | — |
| [T-013](T-013.md) | Simpan tugas berulang dan jadwalkan pengingat | task | `feat/task` | T-012 | done | — |
| [T-014](T-014.md) | Hubungkan Home, Task dan rute placeholder | task | `feat/task` | T-013 | done | — |
| [T-015](T-015.md) | Lengkapi papan Fase 2–4 dan panduan Executor | task | `feat/task` | T-014 | done | — |
| [T-016](T-016.md) | Tampilkan daftar, pencarian dan filter tag | jurnal | `feat/jurnal` | T-015 | done | — |
| [T-017](T-017.md) | Hubungkan editor dan autosave lokal | jurnal | `feat/jurnal` | T-016 | done | — |
| [T-018](T-018.md) | Kelola pin, tag dan hapus catatan | jurnal | `feat/jurnal` | T-017 | done | — |
| [T-019](T-019.md) | Simpan mood satu kali per hari | jurnal | `feat/jurnal` | T-018 | done | — |
| [T-020](T-020.md) | Simpan heading, tebal dan checklist | jurnal-editor | `feat/jurnal-editor` | T-019 | done | — |
| [T-021](T-021.md) | Gunakan teks tampilan untuk pratinjau dan pencarian | jurnal-editor | `feat/jurnal-editor` | T-020 | done | — |
| [T-022](T-022.md) | Lampirkan foto lokal dengan pemilih sistem | jurnal-editor | `feat/jurnal-editor` | T-021 | done | — |
| [T-023](T-023.md) | Atur tiga slot dan jam makan | nutrisi | `feat/nutrisi` | T-022 | cancelled | — |
| [T-024](T-024.md) | Tambah, ubah dan hapus makanan | nutrisi | `feat/nutrisi` | T-023 | cancelled | — |
| [T-025](T-025.md) | Hubungkan ring kalori Home ke Nutrisi | nutrisi | `feat/nutrisi` | T-024 | cancelled | — |
| [T-026](T-026.md) | Buat draf sesi dan daftar gerakan | workout | `feat/workout` | T-025 | cancelled | — |
| [T-027](T-027.md) | Simpan sesi dan tampilkan riwayat | workout | `feat/workout` | T-026 | cancelled | — |

## V3 (v1.0)

| ID | Judul | Fitur | Branch | Dependensi | Status | Flag |
| --- | --- | --- | --- | --- | --- | --- |
| T-028 | Integrasikan spesifikasi V3 dan papan tugas | spec-v3 | `chore/spec-v3` | T-022 | done | — |
| T-029 | Hapus Mood dan migrasikan database | remove-mood | `chore/remove-mood` | T-028 | done | — |
| T-030 | Terapkan token, Inter, ikon dan navigasi pil | design-v3 | `feat/design-v3` | T-029 | done | — |
| T-031 | Lengkapi komponen V3 | design-v3 | `feat/design-v3` | T-030 | done | — |
| T-032 | Migrasikan MIT dan pilar Task | task-v3 | `feat/task-v3` | T-031 | done | — |
| T-033 | Tampilkan Task V3 dan progres kontekstual | task-v3 | `feat/task-v3` | T-032 | done | — |
| T-034 | Simpan sesi fokus dan rekap pilar | focus-pillars | `feat/focus-pillars` | T-033 | done | — |
| T-035 | Sediakan timer, stopwatch, input manual dan cincin | focus-pillars | `feat/focus-pillars` | T-034 | done | — |
| T-036 | Bangun insight harian dan penyimpanan idempoten | home-v3 | `feat/home-v3` | T-035 | done | — |
| T-037 | Bangun dashboard dan Fokus Berikutnya | home-v3 | `feat/home-v3` | T-036 | done | — |
| T-038 | Perbarui tag dan daftar/editor Jurnal | jurnal-v3 | `feat/jurnal-v3` | T-037 | done | — |
| T-039 | Migrasikan catatan nutrisi dan air | nutrisi-v3 | `feat/nutrisi-v3` | T-038 | done | — |
| T-040 | Bangun layar nutrisi V3 | nutrisi-v3 | `feat/nutrisi-v3` | T-039 | done | — |
| T-041 | Migrasikan workout manual dan rekap | workout-v3 | `feat/workout-v3` | T-040 | done | — |
| T-042 | Bangun editor dan riwayat workout | workout-v3 | `feat/workout-v3` | T-041 | done | — |
| T-043 | Bangun langkah dan grafik dengan sumber teridentifikasi | langkah-v3 | `feat/langkah-v3` | T-042 | done | - |
| T-044 | Verifikasi dan integrasikan Rute Xiaomi | langkah-v3 | `feat/langkah-v3` | T-001, T-002, T-043 | needs-device-check | [DEVICE-ONLY] |
| T-045 | Bangun Apps dan Chat | you-v3 | `feat/you-v3` | T-043 | done | — |
| T-046 | Bangun profil, tampilan dan panduan izin | you-v3 | `feat/you-v3` | T-045 | done | — |
| T-047 | Ekspor dan impor JSON tervalidasi | you-v3 | `feat/you-v3` | T-046 | done | — |
| T-048 | Siapkan rilis signed dan CI tag | release | `chore/release` | T-047 | done | — |
| T-049 | Uji pengingat Task di HP | release | `chore/release` | T-048 | needs-device-check | [DEVICE-ONLY] |
| T-050 | Sinkron langsung Redmi Watch 5 Lite | watch-direct | `feat/redmi-watch-direct` | T-043 | in-review | — |
| T-051 | Rapikan kartu, profil, kontak, dan transisi | ui-polish | `feat/ui-polish` | T-050 | in-review | — |

### Kontrak tugas V3

Setiap tugas menyertakan build/unit test. Setiap fitur menyertakan flow kritis dan smoke. Semua perubahan skema menyertakan pengujian migrasi.

- **T-028 — Integrasikan spesifikasi V3 dan papan tugas.** Dokumen, HTML final, aturan Builder; tautan dan cakupan konsisten.
- **T-029 — Hapus Mood dan migrasikan database.** LifeDatabase, DAO/Hilt, JournalScreen/Contract/ViewModel, BackupJson; migrasi 3→4 menghapus hanya moods, uji isi tabel lain, flow Jurnal dan smoke.
- **T-030 — Terapkan token, Inter, ikon dan navigasi pil.** Theme.kt, AppBottomBar, aset font, LifeNavigation; lima rona, tema terang/gelap, insets dan ID tab asli.
- **T-031 — Lengkapi komponen V3.** AppCard, ProgressRing, chip, PillTab, sheet, accordion, tombol bulat/CTA; galeri dan flow kritis navigasi.
- **T-032 — Migrasikan MIT dan pilar Task.** Task, TaskDao, migrasi, TaskViewModel; CRUD dan pengulangan mempertahankan atribut.
- **T-033 — Tampilkan Task V3 dan progres kontekstual.** TaskScreen/Editor, TestTags; unit test progres hari ini/mendatang/semua, pembagi nol, MIT, play, Habit kosong, filter dan reminder.
- **T-034 — Simpan sesi fokus dan rekap pilar.** FocusSession, repository, DataStore dan migrasi; durasi/menit fokus, halaman, set, target dan streak lokal dengan uji pergantian hari.
- **T-035 — Sediakan timer, stopwatch, input manual dan cincin.** FocusViewModel, FocusSheet, Task play, ring pilar; sesi bertahan ketika background/proses tutup, hanya simpan saat Selesai & Catat.
- **T-036 — Bangun insight harian dan penyimpanan idempoten.** Aset 40 insight desain, InsightState, Note.insightId unik, HomeViewModel, Bank Insight dasar; favorit, navigasi hari, salin tugas/catatan.
- **T-037 — Bangun dashboard dan Fokus Berikutnya.** HomeScreen, QuickApp, LocalSettings; header/streak, empat cincin, pintasan kategori, konfirmasi Mode Fokus, MIT lalu jam (unit test), tambah cepat.
- **T-038 — Perbarui tag dan daftar/editor Jurnal.** JournalScreen, EditorScreen, repository; seed tag awal tanpa menghapus lama, sumber insight, tampilan V3, regresi foto/autosave.
- **T-039 — Migrasikan catatan nutrisi dan air.** MealEntry, Food, WaterLog dan favorit, repository; empat slot, jam, tag, air; uji pilar otomatis dan pemilihan slot.
- **T-040 — Bangun layar nutrisi V3.** NutrisiScreen/ViewModel; tambah cepat, Urungkan, edit/hapus, slot, air, sumber pilar, grafik tujuh hari dan CTA.
- **T-041 — Migrasikan workout manual dan rekap.** WorkoutSession/Exercise, repository; tipe repetisi/durasi, beban, tanggal, ringkasan 7 hari, volume dengan unit test.
- **T-042 — Bangun editor dan riwayat workout.** FitnessScreen, WorkoutScreen/ViewModel; tambah/ubah/hapus dan sinkron cincin Olahraga.
- **T-043 — Bangun langkah dan grafik dengan sumber teridentifikasi.** Health Connect/fallback sensor dan cache; emulator menguji sumber simulasi/izin ditolak, T-001 tetap mengesahkan sumber HP.
- **T-044 — Verifikasi dan integrasikan Rute Xiaomi.** Pemilik menguji layanan dan rute tujuh hari; menunggu bukti perangkat.
- **T-045 — Bangun Apps dan Chat.** YouScreen, QuickApp, FavoriteContact, PackageManager; tambah/urut/hapus, kategori dan konfirmasi fokus, intent tanpa mengirim chat.
- **T-046 — Bangun profil, tampilan dan panduan izin.** LocalSettings, YouScreen; target pilar/air, tema, Tinted, izin, panduan Xiaomi.
- **T-047 — Ekspor dan impor JSON tervalidasi.** BackupJson, PhotoStore, DataStore, AlarmManager, pemilih sistem; schemaVersion, validasi, konfirmasi, transaksi, rollback dan uji impor rusak.
- **T-048 — Siapkan rilis signed dan CI tag.** Workflow, panduan rilis, build debug dan signed yang ada; pemilik memutuskan tag.
- **T-049 — Uji pengingat Task di HP.** Pemilik menguji izin dan alarm pada Xiaomi; catat hasil manual.
- **T-050 — Sinkron langsung Redmi Watch 5 Lite.** SPP, auth key terenkripsi lokal, impor log Mi Fitness, sumber langkah langsung dan fallback; sinkron jam pemilik berhasil.
- **T-051 — Rapikan kartu, profil, kontak, dan transisi.** Progress Daily Insight tanpa titik, aksi foto profil langsung, kontak favorit tampil langsung, transisi navigasi singkat.

## Rilis selanjutnya

v1.1 dan v1.2 menunggu persetujuan v1.0. T-001 dan T-002 adalah pengesahan HP oleh pemilik sehingga implementasi manual dan You dapat maju di emulator. T-005 tetap terpisah untuk launcher. Backlog lama dibekukan.
