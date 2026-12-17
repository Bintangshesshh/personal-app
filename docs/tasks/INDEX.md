# Papan tugas per fitur

Mulai Tahap 2, satu branch dan satu PR per fitur dengan maksimal lima tugas. Lihat [alur Git](../EXECUTOR.md) dan [template tugas](TEMPLATE.md). Tahap Architect adalah persiapan teknis. Fase produk mengikuti [AGENTS](../../AGENTS.md). Persetujuan Tahap 1 tidak menggantikan bukti fisik Fase 0.

Status mengikuti `todo → in-progress → in-review → done`. Hanya PR terbuka berstatus `in-review`. Pastikan `gh pr view <no> --json state` menghasilkan `MERGED` sebelum `done`. Jika PR dependensi fitur belum merged, laporkan **menunggu merge** dan berhenti. Dalam satu fitur, urutkan commit sesuai dependensi internal.

## Fase 0 · Pemeriksaan manual pemilik

| Fitur | ID | Tugas | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| cek-mi-fitness | [T-001](T-001.md) | [DEVICE-ONLY] Mi Fitness → Health Connect | `chore/cek-mi-fitness` | Build uji Health Connect | todo |
| cek-lokasi | [T-002](T-002.md) | [DEVICE-ONLY] Lokasi di HyperOS | `chore/cek-lokasi` | Build uji lokasi | todo |
| spike-launcher | [T-005](T-005.md) | [DEVICE-ONLY] Launcher, gestur, idle dan pemulihan | `chore/spike-launcher` | APK spike debug | todo |

**REVIEW GATE 0** — Pemilik memeriksa hasil di Xiaomi dan mengembalikan launcher bawaan. Jangan mulai fase 5 tanpa verifikasi sumber langkah.

## Fase 1 · design-system (Tahap 2 Architect)

[PR fitur di GitHub](https://github.com/Bintangshesshh/personal-app/pulls?q=is%3Apr+head%3Afeat%2Fdesign-system) · Verifikasi melalui `gh pr view feat/design-system --json number,state`.

| ID | Tugas | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- |
| [T-006](T-006.md) | Pisahkan APK debug dan batasi verifikasi ke emulator | `feat/design-system` | none | in-review |
| [T-007](T-007.md) | Terapkan alur PR dan penjaga push ke main | `feat/design-system` | T-006 | in-review |
| [T-008](T-008.md) | Susun papan fitur dan panduan uji Xiaomi | `feat/design-system` | T-007 | in-review |
| [T-009](T-009.md) | Lengkapi delapan komponen Compose | `feat/design-system` | T-008 | in-review |
| [T-010](T-010.md) | Uji galeri komponen dua tema | `feat/design-system` | T-009 | in-review |

## Fase 1 · cek-fondasi

| ID | Tugas | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- |
| [T-003](T-003.md) | Navigasi dua tema | `chore/cek-fondasi` | T-001, T-002, T-005, T-010 | todo |
| [T-004](T-004.md) | Migrasi Room | `chore/cek-fondasi` | T-003 | todo |

**REVIEW GATE 1** — Periksa APK, desain, migrasi dan CI. Hanya pemilik yang menyetujui perpindahan fase.

## Rencana fitur selanjutnya

Tabel ini memetakan branch dan kriteria review. Tunggu kontrak dan tugas atomik Architect sebelum implementasi. Pecah fitur lebih dari lima tugas ke branch terpisah. Tinjau diff, uji, dan kesesuaian desain pada setiap gerbang.

| Fase | Fitur | Branch | REVIEW GATE akhir fase |
| --- | --- | --- | --- |
| 2 | task | `feat/task` | CRUD dan reminder |
| 2 | home-task | `feat/home-task` | Tugas dari Home muncul di Task |
| 3 | jurnal | `feat/jurnal` | Pencarian, editor dan autosave |
| 4 | nutrisi | `feat/nutrisi` | Total harian di Home |
| 4 | workout | `feat/workout` | Sesi dan gerakan tersimpan |
| 5 | steps | `feat/steps` | [DEVICE-ONLY] Jam dan sensor Xiaomi |
| 6 | rute | `feat/rute` | [DEVICE-ONLY] Pelacakan dan riwayat tujuh hari |
| 7 | you-apps | `feat/you-apps` | [DEVICE-ONLY] Pintasan aplikasi terpasang |
| 7 | you-chat | `feat/you-chat` | [DEVICE-ONLY] Kontak WhatsApp dan Telegram |
| 7 | pengaturan | `feat/pengaturan` | Tema, profil, izin dan baterai |
| 8 | backup | `feat/backup` | Pulihkan JSON dan periksa data |
| 8 | rilis | `chore/rilis` | Verifikasi APK bertanda tangan |
