# Builder Log

## 2026-12-22

- Membaca instruksi proyek, delta UI, papan tugas, dan blocker.
- Branch `feat/langkah-v3`, HEAD `a3e467b`; working tree hanya memiliki `personal-life.html` untracked.
- T-042 Maestro belum lengkap menurut handoff sesi sebelumnya. Berikutnya jalankan ulang verifikasi T-042 dan catat hasil di sini.

## 2026-12-22 — verifikasi dan T-045

- T-042 retry lulus pada empat flow; log `T042-retry-manual.log`, `history`, `delete`, `smoke` di `build/builder-logs/`.
- T-045 Apps/Chat diimplementasikan pada `feat/you-v3`, commit `e5c30cb`; build/unit lulus sebelum Maestro.
- `45_apps` lulus. Percobaan awal `45_chat` gagal karena konfirmasi dialog tidak mengekspos testTag; fix `486bf80` menambahkan test semantics, build/unit lulus, retry `45_chat` lulus.
- T-045 smoke lulus. Verifikasi memakai `emulator-5554`; `personal-life.html` tetap untracked.
- Berikutnya: T-046 pada branch yang sama; T-047 lalu buat satu PR fitur You jika kuota mengizinkan.

## 2026-12-22 — selesai fitur You

- PR #14 dan #15 diverifikasi MERGED. Branch `feat/you-v3` disinkronkan dengan `main` memakai merge commit, tanpa menulis ulang riwayat.
- Verifikasi akhir post-merge lulus: 45_apps, 45_chat, 46_settings, 47_backup, 00_smoke; run backup lulus 20 tes Room setelah `BackupRoomTest` ditambahkan; 52 YAML valid.
- PR #16 dibuka: V3 Apps, Chat, dan Pengaturan You (T-045–T-047), ke main. Status ketiga tugas `in-review`.
- T-041/T-042/T-043 ditandai done dari status PR #14/#15 MERGED. T-044 tetap needs-device-check.
- Tidak ada peringatan kuota; PR terbuka saat PR #16 dibuat: 0 sebelum pembukaan, 1 sesudahnya.

## 2026-12-22 — T-048 rilis

- T-048 panduan rilis/CI tag selesai; workflow existing diperiksa, parse YAML valid. `actionlint` tidak ada lokal.
- `assembleDebug testDebugUnitTest` dan smoke lulus; 20 tes Room, 52 flow YAML valid.
- PR #17 dibuka ke main, bertingkat di atas PR #16. PR terbuka 2/3. Tidak dibuat tag/release karena itu menunggu pemilik.
- T-049 adalah satu-satunya tugas rilis tersisa dan `[DEVICE-ONLY]`.

## 2026-12-23 — Review v1.0

- PR #16/#17 sudah MERGED; keduanya memiliki CI debug/unit test lulus dan release dilewati karena tidak ada tag. Papan T-045–T-048 diperbarui menjadi done; T-049 tetap needs-device-check.
- Branch `fix/backup-review-v1`: schemaVersion wajib, attachmentFiles harus berpasangan lengkap, exact key baris dicek sebelum DELETE, tipe settings divalidasi, gambar dibatasi ukuran/dimensi, stage foto dibersihkan, penggantian foto memakai pemulihan nama lama saat gagal, foto yatim dibersihkan setelah restore. Ada tes restore idempoten dan lampiran tanpa payload ditolak sebelum mengganti data.
- Target air divalidasi di 1–99 sebelum penyimpanan target lain; satu edit DataStore menyimpan target pilar dan air. Input backup dibatasi 64 MiB dengan loop kompatibel API 28; baseline sensor reset setelah restore. `active_focus` adalah draf sementara, URI backup adalah metadata perangkat. Restore berjalan NonCancellable dan pesan gagal tidak mengklaim data lama terjamin.
- Release guard Gradle menolak task release tanpa signing/versi; workflow memakai semver tag untuk versionCode deterministik dan checkout `persist-credentials: false`. R8 tetap nonaktif; actions belum dipin SHA karena referensi commit action belum diverifikasi. Contoh path keystore disanitasi.
- Verifikasi awal review: `47_backup` lulus dengan 21 tes Room dan flow 1/1; `00_smoke` lulus 1/1. Verifikasi pasca-commit untuk keduanya juga lulus (21 tes Room, 52 YAML valid, Maestro masing-masing 1/1). Run pertama setelah hardening foto menemukan cleanup mengasumsikan `filesDir`; diperbaiki di `5861bc5`, build/unit lulus, dan retry lulus.
- `assembleRelease` tanpa signing/version env gagal pada guard `packageRelease` seperti diharapkan; task compile dan lint sebelumnya berjalan. Log lokal lengkap ada di `build/builder-logs/review-release-guard.log`.
- Flow verify penuh dari pemilik tidak memiliki kegagalan tambahan selain temuan reviewer. Flow baru syntax-only: tidak ada.
- PR #18 dibuka ke `main`; dua run CI debug lulus, release dilewati karena tidak ada tag.
- Tambahan validasi pra-hapus: setiap row diproses melalui validator insert pada TEMP shadow tables, lalu tabel TEMP di-rollback/dihapus sebelum transaksi penggantian data utama.
- Retry `47_backup` pasca-validasi pra-hapus sekali gagal pada cold start emulator: hierarchy berisi System UI, MainActivity baru mendapat frame setelah ~35 detik dan Maestro timeout saat mencari `tab_you`. Flow diberi `extendedWaitUntil` 45 detik sebelum tab pertama (asersi tetap sama); syntax/build-unit lulus, retry `47_backup` lulus 1/1.
- Setelah perubahan terakhir, `47_backup` lulus dengan 21 tes Room, 52 YAML valid, Maestro 1/1. `00_smoke` lulus dengan hasil yang sama. Release guard tanpa env menolak build pada `packageRelease` seperti diharapkan.
