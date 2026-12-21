# Papan tugas per fitur

Satu branch dari main terbaru dan satu PR per fitur. Maksimal lima tugas per branch. Ikuti [panduan Executor](../EXECUTOR.md), [template](TEMPLATE.md) dan [audit desain](../BLOCKERS.md). Tahap Architect berbeda dari fase produk.

Status berjalan dari `todo` → `in-progress` → `in-review` (PR terbuka) → `done` (bukti MERGED lewat `gh pr view <no> --json state`). Dalam satu branch, commit sebelumnya harus lulus. Lintas branch, jika dependensi belum merged, laporkan **menunggu merge** dan berhenti. Hanya pemilik yang menyetujui REVIEW GATE dan merge.

## Fase 0 · Pemeriksaan terpisah oleh pemilik

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-001](T-001.md) | [DEVICE-ONLY] Mi Fitness dan sensor HP | 0 | `chore/cek-mi-fitness` | APK probe | needs-device-check |
| [T-002](T-002.md) | [DEVICE-ONLY] Lokasi saat layar mati | 0 | `chore/cek-lokasi` | APK probe | needs-device-check |
| [T-005](T-005.md) | [DEVICE-ONLY] Gestur launcher dan pemulihan | 0 | `chore/spike-launcher` | APK spike terpisah | needs-device-check |

**REVIEW GATE 0** · [Uji Xiaomi](../PROBE.md) dilakukan manual oleh pemilik. T-001 hanya untuk Fase 5. T-002 hanya untuk Fase 6. T-005 hanya untuk keputusan launcher. Fase 2, 3, 4 dan 7 cukup di emulator. Probe tersedia di APK debug T-012. Hasil perangkat tetap tertunda sampai pemilik mengujinya.

## Fase 1 · Sistem desain

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-006](T-006.md) | Pisahkan debug dan batasi verifikasi | 1 | `feat/design-system` | none | done |
| [T-007](T-007.md) | Terapkan alur PR dan hook | 1 | `feat/design-system` | T-006 | done |
| [T-008](T-008.md) | Susun papan dan panduan Xiaomi | 1 | `feat/design-system` | T-007 | done |
| [T-009](T-009.md) | Lengkapi delapan komponen | 1 | `feat/design-system` | T-008 | done |
| [T-010](T-010.md) | Uji galeri dua tema | 1 | `feat/design-system` | T-009 | done |

**REVIEW GATE 1** · [PR #1](https://github.com/Bintangshesshh/personal-app/pull/1) MERGED dan diterima. Pemeriksaan navigasi dan migrasi kini otomatis di verify.ps1. Nomor T-003 dan T-004 dipensiunkan.

## Fase 2 · Task dan contoh Architect

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-011](T-011.md) | Hubungkan kontrak data Room dan model UI v1 | 2 | `feat/task` | T-010 | done |
| [T-012](T-012.md) | Sediakan probe Xiaomi khusus debug | 2 | `feat/task` | T-011 | done |
| [T-013](T-013.md) | Simpan tugas berulang dan jadwalkan pengingat | 2 | `feat/task` | T-012 | done |
| [T-014](T-014.md) | Hubungkan Home, Task dan rute placeholder | 2 | `feat/task` | T-013 | done |
| [T-015](T-015.md) | Lengkapi papan Fase 2–4 dan panduan Executor | 2 | `feat/task` | T-014 | done |

**REVIEW GATE 2** · Periksa [PR feat/task](https://github.com/Bintangshesshh/personal-app/pulls?q=is%3Apr+head%3Afeat%2Ftask), formulir, tiga tugas terdekat, filter, pengulangan dan alarm. Uji pengingat di emulator dengan izin notifikasi dan tenggat mendatang. Setelah merge dan persetujuan pemilik, mulai T-016.

## Fase 3 · jurnal

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-016](T-016.md) | Tampilkan daftar, pencarian dan filter tag | 3 | `feat/jurnal` | T-015 | in-review |
| [T-017](T-017.md) | Hubungkan editor dan autosave lokal | 3 | `feat/jurnal` | T-016 | in-review |
| [T-018](T-018.md) | Kelola pin, tag dan hapus catatan | 3 | `feat/jurnal` | T-017 | in-review |
| [T-019](T-019.md) | Simpan mood satu kali per hari | 3 | `feat/jurnal` | T-018 | in-review |

## Fase 3 · jurnal-editor

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-020](T-020.md) | Simpan heading, tebal dan checklist | 3 | `feat/jurnal-editor` | T-019 | in-review |
| [T-021](T-021.md) | Gunakan teks tampilan untuk pratinjau dan pencarian | 3 | `feat/jurnal-editor` | T-020 | in-review |
| [T-022](T-022.md) | Lampirkan foto lokal dengan pemilih sistem | 3 | `feat/jurnal-editor` | T-021 | in-review |

**REVIEW GATE 3** · Verifikasi FAB, pencarian, autosave, tag, pin, mood, format dan lampiran setelah membuka ulang aplikasi.

## Fase 4 · nutrisi

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-023](T-023.md) | Atur tiga slot dan jam makan | 4 | `feat/nutrisi` | T-022 | todo |
| [T-024](T-024.md) | Tambah, ubah dan hapus makanan | 4 | `feat/nutrisi` | T-023 | todo |
| [T-025](T-025.md) | Hubungkan ring kalori Home ke Nutrisi | 4 | `feat/nutrisi` | T-024 | todo |

## Fase 4 · workout

| ID | Judul | Fase | Branch | Dependensi | Status |
| --- | --- | --- | --- | --- | --- |
| [T-026](T-026.md) | Buat draf sesi dan daftar gerakan | 4 | `feat/workout` | T-025 | todo |
| [T-027](T-027.md) | Simpan sesi dan tampilkan riwayat | 4 | `feat/workout` | T-026 | todo |

**REVIEW GATE 4** · Periksa slot dan jam independen, kalori harian Home dan riwayat workout. Putuskan tampilan riwayat kosong sesuai audit desain.

## Peta fase selanjutnya

Batas penugasan rinci saat ini adalah Fase 4. Tahap berikutnya memerlukan penugasan baru. Fase 7 dapat berjalan setelah Fase 4 tanpa menunggu Fase 5 atau 6.

| Fase | Fitur | Branch | REVIEW GATE |
| --- | --- | --- | --- |
| 5 | steps | `feat/steps` | [DEVICE-ONLY] T-001, sumber, jarak dan grafik mingguan |
| 6 | rute | `feat/rute` | [DEVICE-ONLY] T-002, lokasi latar belakang dan riwayat tujuh hari |
| 7 | you-apps | `feat/you-apps` | Urutan, intent dan fallback di emulator |
| 7 | you-chat | `feat/you-chat` | Intent kontak di emulator tanpa mengirim pesan |
| 7 | pengaturan | `feat/pengaturan` | Profil, tema, target dan izin di emulator |
| 8 | backup | `feat/backup` | Ekspor, pemulihan, lampiran dan pengaturan |
| 8 | rilis | `chore/rilis` | Persetujuan v1.0 dan verifikasi tanda tangan |

Backlog v1.1–v1.5 hanya tercatat di [AGENTS](../../AGENTS.md).
