# Panduan Executor

Tahap 1 sudah diterima di main. Mulai Tahap 2, semua perubahan masuk lewat branch dan PR. Hanya pemilik yang meninjau dan melakukan merge.

## Mulai satu tugas

1. Baca [AGENTS](../AGENTS.md), [indeks tugas](tasks/INDEX.md) dan kontraknya. Aktifkan penjaga lokal sekali per clone dengan `git config core.hooksPath .githooks`. Jangan melewati hook. Dilarang commit atau push langsung ke main, merge PR sendiri, force-push, menulis ulang history, atau menghapus branch orang lain.
2. Pilih satu tugas yang ditunjuk berstatus `todo`. Periksa dependensi lintas fitur dengan `gh pr view <no> --json state`. Hanya `MERGED` membuktikan `done`. Jika belum, laporkan **menunggu merge** dan berhenti. PR tertutup tanpa merge belum selesai. Dalam satu branch, lanjutkan tugas berikutnya setelah commit sebelumnya lulus.
3. Untuk fitur baru jalankan `git checkout main`, `git pull --ff-only`, lalu `git checkout -b feat/<fitur>`. Gunakan `fix/<topik>` atau `chore/<topik>` bila tercantum di indeks. Untuk tugas lanjutan checkout branch fitur yang sama. Pastikan branch dan diff benar sebelum bekerja.

## Implementasi dan verifikasi

- Tandai `in-progress`. Batasi perubahan sesuai daftar tugas dan gunakan komponen yang ada. Jangan refactor, mengubah versi, menambah library, menebak desain atau melemahkan test. Semua kontrol interaktif memakai ID stabil dari `TestTags.kt`.
- **Executor hanya boleh menyentuh emulator-5554.** Dilarang memakai HP, perangkat lain, `-AllowPhysical`, `install-phone.ps1`, atau perintah yang memilih semua perangkat. Seluruh pemeriksaan [DEVICE-ONLY] dilakukan manual oleh pemilik. Jangan menandai lulus dari hasil emulator.
- Jalankan `.\scripts\verify.ps1 -Flow <nama>` lalu `.\scripts\verify.ps1 -Flow 00_smoke`. Maestro langsung hanya untuk `maestro --device emulator-5554 hierarchy`. Periksa laporan dan screenshot di `build/maestro/`. Jangan mengedit flow kecuali ditugaskan, menambahkan `optional` untuk meloloskan test atau memasang jeda buatan.
- Jika emulator mati, flow keliru, desain kurang, atau kesalahan yang sama gagal diperbaiki tiga kali, berhenti dan catat di [BLOCKERS](BLOCKERS.md).

## Serah terima

1. Periksa `git diff --cached --name-only`. Satu commit per tugas, subjek `T-0XX: <judul>`, nama flow di badan commit. Status satu fitur tetap `in-progress` sampai PR terbuka. Laporkan hasil dan berhenti setelah satu tugas.
2. Pada tugas terakhir (maksimal lima per fitur), periksa `git diff --name-only main...HEAD` terhadap gabungan daftar izin. Jika ada file lain, berhenti. Jalankan `git push -u origin <branch>` lalu `gh pr create --base main --head <branch>`. Gunakan [template PR](../.github/pull_request_template.md) untuk daftar tugas, flow, pemeriksaan pemilik, daftar file di luar lingkup yang harus kosong, serta kendala.
3. Catat nomor PR terbuka dan status `in-review` di indeks. Jangan mulai fitur yang bergantung padanya. Setelah pemilik merge, verifikasi `gh pr view <no> --json state`, sinkronkan main, buat branch berikutnya dan bawa pembaruan `done` pada commit tugas berikutnya. Hormati setiap REVIEW GATE.
